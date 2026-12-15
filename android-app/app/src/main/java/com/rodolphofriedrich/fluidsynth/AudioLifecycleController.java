package com.rodolphofriedrich.fluidsynth;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

/** Owns acquisition, playback, and asynchronous release of the native audio engine. */
final class AudioLifecycleController {
    private final NativeEngineLifecycle.Bridge nativeBridge;
    private boolean initialized;
    private AudioEngine audioEngine;

    AudioLifecycleController(NativeEngineLifecycle.Bridge nativeBridge) {
        if (nativeBridge == null) {
            throw new IllegalArgumentException("Ponte nativa obrigatória");
        }
        this.nativeBridge = nativeBridge;
    }

    boolean acquire() {
        initialized = NativeEngineLifecycle.acquire(nativeBridge);
        return initialized;
    }

    boolean isInitialized() {
        return initialized;
    }

    AudioEngine getAudioEngine() {
        return audioEngine;
    }

    void start(AudioEngine engine) {
        if (!initialized) {
            throw new IllegalStateException("Motor nativo não inicializado");
        }
        if (engine == null) {
            throw new IllegalArgumentException("Motor de áudio obrigatório");
        }
        audioEngine = engine;
        audioEngine.start();
    }

    boolean isAudioPlaying() {
        return audioEngine != null && audioEngine.isPlaying();
    }

    void shutdown(ExecutorService backgroundExecutor) {
        if (audioEngine != null) audioEngine.stop();
        if (backgroundExecutor != null) backgroundExecutor.shutdown();

        final AudioEngine pendingAudioEngine = audioEngine;
        audioEngine = null;
        final boolean releaseEngine = initialized;
        initialized = false;

        Thread cleanup = new Thread(() -> {
            boolean interrupted = false;
            try {
                if (backgroundExecutor != null) {
                    while (!backgroundExecutor.isTerminated()) {
                        try {
                            backgroundExecutor.awaitTermination(1, TimeUnit.DAYS);
                        } catch (InterruptedException error) {
                            interrupted = true;
                        }
                    }
                }
                if (pendingAudioEngine != null) {
                    pendingAudioEngine.awaitStoppedAndRelease();
                }
                if (releaseEngine) NativeEngineLifecycle.release(nativeBridge);
            } finally {
                if (interrupted) Thread.currentThread().interrupt();
            }
        }, "FluidSynth-Shutdown");
        cleanup.start();
    }
}
