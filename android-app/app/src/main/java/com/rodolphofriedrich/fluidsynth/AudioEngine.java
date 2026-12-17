package com.rodolphofriedrich.fluidsynth;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Process;
import android.os.Build;

/**
 * Owns Android audio output and its render thread.
 *
 * FluidSynth calls are delegated to NativeBridge. This class deliberately
 * contains no UI or track-selection logic.
 */
public final class AudioEngine implements AudioFocusController.AudioOutput, AudioTrackWriteLoop.PlaybackState {
    public interface Listener {
        void onAudioError(String message);
        void onAudioUnderruns(int totalUnderruns);
    }

    private static final int SAMPLE_RATE = 48000;
    private static final int FRAMES_PER_BLOCK = 256;

    private final NativeBridge nativeBridge;
    private final Listener listener;
    private volatile boolean playing;
    private volatile boolean paused;
    private volatile boolean ducked;
    private volatile long playbackTransitionVersion;
    private volatile float masterVolume = 1f;
    private final Object playbackStateLock = new Object();
    private AudioTrack outputTrack;
    private Thread renderThread;

    public AudioEngine(NativeBridge nativeBridge, Listener listener) {
        if (nativeBridge == null) throw new IllegalArgumentException("NativeBridge nulo");
        this.nativeBridge = nativeBridge;
        this.listener = listener;
    }

    public synchronized void start() {
        if (playing || (renderThread != null && renderThread.isAlive())) return;
        releaseCompletedOutputLocked();

        int minimumBuffer = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_FLOAT);
        if (minimumBuffer <= 0) {
            reportError("Dispositivo não oferece saída PCM float.");
            return;
        }

        int bufferBytes = Math.max(minimumBuffer, FRAMES_PER_BLOCK * 2 * 4 * 4);
        AudioTrack candidate = null;
        try {
            AudioTrack.Builder builder = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build())
                    .setAudioFormat(new AudioFormat.Builder()
                            .setSampleRate(SAMPLE_RATE)
                            .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build())
                    .setBufferSizeInBytes(bufferBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                try {
                    builder.setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY);
                } catch (RuntimeException ignored) {
                    // Keep the standard AudioTrack configuration if the device rejects the hint.
                }
            }
            candidate = builder.build();

            if (candidate.getState() != AudioTrack.STATE_INITIALIZED) {
                throw new IllegalStateException("AudioTrack não inicializado");
            }

            outputTrack = candidate;
            candidate.setVolume(effectiveVolume());
            paused = false;
            playing = true;
            candidate.play();

            AudioTrack activeTrack = candidate;
            renderThread = new Thread(() -> renderLoop(activeTrack),
                    "FluidSynth-Audio");
            renderThread.start();
        } catch (Exception error) {
            playing = false;
            if (candidate != null) {
                try { candidate.release(); } catch (RuntimeException ignored) {}
            }
            outputTrack = null;
            if (renderThread != null && !renderThread.isAlive()) renderThread = null;
            reportError("Falha na saída de áudio: " + error.getMessage());
        }
    }

    private void renderLoop(AudioTrack activeTrack) {
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO);
        } catch (RuntimeException error) {
            playing = false;
            reportError("Não foi possível priorizar a thread de áudio.");
            try { activeTrack.pause(); } catch (RuntimeException ignored) {}
            return;
        }
        float[] buffer = new float[FRAMES_PER_BLOCK * 2];
        boolean outputFailed = false;
        int lastReportedUnderruns = 0;
        int blocksSinceUnderrunCheck = 0;

        while (playing) {
            synchronized (playbackStateLock) {
                while (playing && paused) {
                    try {
                        playbackStateLock.wait();
                    } catch (InterruptedException error) {
                        Thread.currentThread().interrupt();
                        playing = false;
                        break;
                    }
                }
            }
            if (!playing) break;
            try {
                nativeBridge.nativeRender(buffer, FRAMES_PER_BLOCK);
                AudioTrackWriteLoop.Result writeResult = AudioTrackWriteLoop.writeFully(
                        (data, offset, length) -> activeTrack.write(
                                data, offset, length, AudioTrack.WRITE_BLOCKING),
                        buffer,
                        this);
                if (writeResult == AudioTrackWriteLoop.Result.FAILED) {
                    outputFailed = true;
                }
                if (writeResult != AudioTrackWriteLoop.Result.COMPLETED) break;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N
                        && ++blocksSinceUnderrunCheck >= 20) {
                    blocksSinceUnderrunCheck = 0;
                    try {
                        int underruns = activeTrack.getUnderrunCount();
                        if (underruns > lastReportedUnderruns
                                && (lastReportedUnderruns == 0 || underruns - lastReportedUnderruns >= 10)) {
                            lastReportedUnderruns = underruns;
                            reportUnderruns(underruns);
                        }
                    } catch (RuntimeException ignored) {
                        // Diagnostics must never interrupt the audio render loop.
                    }
                }
            } catch (RuntimeException error) {
                outputFailed = true;
                break;
            }
        }

        playing = false;
        synchronized (playbackStateLock) {
            playbackStateLock.notifyAll();
        }
        if (outputFailed) {
            reportError("A saída de áudio foi interrompida. Verifique o dispositivo de áudio.");
        }
    }

    /** Sets output gain on AudioTrack only; MIDI velocity and FluidSynth state are untouched. */
    public synchronized void setMasterVolume(float volume) {
        masterVolume = Math.max(0f, Math.min(1f, volume));
        AudioTrack current = outputTrack;
        if (current != null) {
            try { current.setVolume(effectiveVolume()); }
            catch (RuntimeException ignored) {
                // The output thread must not be affected by a UI volume adjustment.
            }
        }
    }

    /** Applies temporary system ducking without changing the user's master-volume setting. */
    public synchronized void setDucked(boolean shouldDuck) {
        ducked = shouldDuck;
        AudioTrack current = outputTrack;
        if (current != null) {
            try { current.setVolume(effectiveVolume()); }
            catch (RuntimeException ignored) {
                // Focus changes must not interrupt the render thread.
            }
        }
    }

    private float effectiveVolume() {
        return masterVolume * (ducked ? 0.2f : 1f);
    }

    /** Pauses AudioTrack and suspends new FluidSynth render blocks. */
    public void pause() {
        synchronized (playbackStateLock) {
            if (!playing || paused) return;
            paused = true;
            playbackTransitionVersion++;
        }
        AudioTrack current;
        synchronized (this) {
            current = outputTrack;
        }
        if (current != null) {
            try { current.pause(); } catch (IllegalStateException ignored) {}
        }
    }

    /** Resumes output after a transient audio-focus interruption. */
    public void resume() {
        if (!playing || !paused) return;
        AudioTrack current;
        synchronized (this) {
            current = outputTrack;
        }
        if (current != null) {
            try { current.play(); } catch (IllegalStateException ignored) { return; }
        }
        synchronized (playbackStateLock) {
            if (playing) {
                paused = false;
                playbackStateLock.notifyAll();
            }
        }
    }

    /** Returns whether the audio render loop is currently active. */
    public boolean isPlaying() {
        return playing && !paused;
    }

    /** Requests an immediate stop without waiting on the calling thread. */
    public void stop() {
        synchronized (playbackStateLock) {
            playing = false;
            paused = false;
            playbackTransitionVersion++;
            playbackStateLock.notifyAll();
        }
        AudioTrack current;
        synchronized (this) {
            current = outputTrack;
        }
        if (current == null) return;

        try { current.pause(); } catch (IllegalStateException ignored) {}
        try { current.flush(); } catch (IllegalStateException ignored) {}
        try { current.stop(); } catch (IllegalStateException ignored) {}
    }

    /** Waits for the render thread and releases AudioTrack; call off the UI thread. */
    public void awaitStoppedAndRelease() {
        final Thread pendingThread;
        final AudioTrack pendingTrack;
        synchronized (this) {
            pendingThread = renderThread;
            pendingTrack = outputTrack;
        }

        boolean interrupted = false;
        if (pendingThread != null && pendingThread != Thread.currentThread()) {
            while (pendingThread.isAlive()) {
                try {
                    pendingThread.join();
                } catch (InterruptedException error) {
                    interrupted = true;
                }
            }
        }

        synchronized (this) {
            if (renderThread == pendingThread) renderThread = null;
            if (outputTrack == pendingTrack) {
                outputTrack = null;
                if (pendingTrack != null) {
                    try { pendingTrack.release(); } catch (RuntimeException ignored) {}
                }
            }
        }

        if (interrupted) Thread.currentThread().interrupt();
    }

    /**
     * Releases an output left behind by a render thread that has already terminated.
     * This runs under the same monitor used by start(), preventing replacement races.
     */
    private void releaseCompletedOutputLocked() {
        if (renderThread != null && renderThread.isAlive()) return;
        AudioTrack completedTrack = outputTrack;
        renderThread = null;
        outputTrack = null;
        if (completedTrack != null) {
            try { completedTrack.release(); } catch (RuntimeException ignored) {}
        }
    }

    @Override
    public boolean awaitWritable() {
        synchronized (playbackStateLock) {
            while (playing && paused) {
                try {
                    playbackStateLock.wait();
                } catch (InterruptedException error) {
                    playing = false;
                    playbackStateLock.notifyAll();
                    Thread.currentThread().interrupt();
                    return false;
                }
            }
            return playing;
        }
    }

    @Override
    public boolean isPlaybackActive() {
        return playing && !paused;
    }

    @Override
    public boolean isPlaybackRunning() {
        return playing;
    }

    @Override
    public long getPlaybackTransitionVersion() {
        return playbackTransitionVersion;
    }

    @Override
    public void awaitWriteRetry() {
        synchronized (playbackStateLock) {
            if (!playing || paused) return;
            try {
                playbackStateLock.wait(AudioTrackWriteLoop.ZERO_WRITE_RETRY_MS);
            } catch (InterruptedException error) {
                playing = false;
                playbackStateLock.notifyAll();
                Thread.currentThread().interrupt();
            }
        }
    }

    /** Returns AudioTrack underruns, or -1 on Android versions without this metric. */
    public int getUnderrunCount() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return -1;
        AudioTrack current;
        synchronized (this) {
            current = outputTrack;
        }
        if (current == null) return -1;
        try {
            return current.getUnderrunCount();
        } catch (RuntimeException ignored) {
            return -1;
        }
    }

    private void reportUnderruns(int totalUnderruns) {
        if (listener != null) listener.onAudioUnderruns(totalUnderruns);
    }

    private void reportError(String message) {
        if (listener != null) listener.onAudioError(message);
    }
}
