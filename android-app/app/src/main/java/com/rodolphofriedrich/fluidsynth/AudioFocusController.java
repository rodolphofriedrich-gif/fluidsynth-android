package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

/** Coordinates Android audio focus without owning or changing the FluidSynth engine. */
final class AudioFocusController implements AudioManager.OnAudioFocusChangeListener {
    interface AudioOutput {
        boolean isPlaying();
        void pause();
        void resume();
        void setDucked(boolean ducked);
    }

    interface FocusRequester {
        int request(AudioFocusController listener);
        void abandon(AudioFocusController listener);
    }

    interface FocusListener {
        void onFocusLost();
        boolean onFocusRegained();
    }

    private final AudioOutput audioEngine;
    private final FocusRequester focusRequester;
    private final FocusListener focusListener;
    private boolean focusHeld;
    private boolean transientLoss;
    private boolean permanentLoss;
    private boolean wasPlayingBeforeLoss;
    private boolean activityResumed;
    private boolean closed;

    AudioFocusController(Context context, AudioOutput audioEngine) {
        this(context, audioEngine, null);
    }

    AudioFocusController(Context context, AudioOutput audioEngine, FocusListener focusListener) {
        if (context == null || audioEngine == null) {
            throw new IllegalArgumentException("Contexto e motor de áudio são obrigatórios");
        }
        this.audioEngine = audioEngine;
        this.focusListener = focusListener;
        AudioManager manager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        if (manager == null) throw new IllegalStateException("Gerenciador de áudio indisponível");
        this.focusRequester = new PlatformFocusRequester(manager,
                new Handler(Looper.getMainLooper()));
    }

    AudioFocusController(AudioOutput audioEngine, FocusRequester focusRequester) {
        this(audioEngine, focusRequester, null);
    }

    AudioFocusController(AudioOutput audioEngine, FocusRequester focusRequester,
                         FocusListener focusListener) {
        if (audioEngine == null || focusRequester == null) {
            throw new IllegalArgumentException("Motor e solicitante de foco são obrigatórios");
        }
        this.audioEngine = audioEngine;
        this.focusRequester = focusRequester;
        this.focusListener = focusListener;
    }

    synchronized boolean requestFocus() {
        if (closed) return false;
        focusHeld = focusRequester.request(this) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
        return focusHeld;
    }

    synchronized boolean onActivityResumed() {
        if (closed) return false;
        activityResumed = true;
        if (!focusHeld) {
            focusHeld = focusRequester.request(this) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
        }
        if (focusHeld && transientLoss) {
            transientLoss = false;
            if (wasPlayingBeforeLoss && notifyFocusRegained()) audioEngine.resume();
            wasPlayingBeforeLoss = false;
        } else if (focusHeld && permanentLoss) {
            // Permanent loss requires an explicit Play action; foregrounding alone
            // must never restart audio that another app took over.
            permanentLoss = false;
            wasPlayingBeforeLoss = false;
        }
        return focusHeld;
    }

    synchronized void onActivityPaused() { activityResumed = false; }

    @Override
    public synchronized void onAudioFocusChange(int focusChange) {
        if (closed) return;
        switch (focusChange) {
            case AudioManager.AUDIOFOCUS_GAIN:
                focusHeld = true;
                audioEngine.setDucked(false);
                if (transientLoss && !permanentLoss) {
                    transientLoss = false;
                    if (wasPlayingBeforeLoss) {
                        if (notifyFocusRegained()) audioEngine.resume();
                    }
                    wasPlayingBeforeLoss = false;
                } else if (permanentLoss) {
                    // Do not auto-resume after permanent focus loss. The user must
                    // explicitly press Play after the competing audio session ends.
                    permanentLoss = false;
                    wasPlayingBeforeLoss = false;
                }
                break;

            case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT:
                wasPlayingBeforeLoss = wasPlayingBeforeLoss || audioEngine.isPlaying();
                // Activity lifecycle is not proof that Android has granted focus again.
                // Force onActivityResumed() to reacquire focus before any automatic resume.
                focusHeld = false;
                transientLoss = true;
                audioEngine.setDucked(false);
                audioEngine.pause();
                notifyFocusLost();
                break;

            case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK:
                audioEngine.setDucked(true);
                break;

            case AudioManager.AUDIOFOCUS_LOSS:
                wasPlayingBeforeLoss = wasPlayingBeforeLoss
                        || audioEngine.isPlaying() || transientLoss;
                transientLoss = false;
                permanentLoss = true;
                focusHeld = false;
                audioEngine.setDucked(false);
                audioEngine.pause();
                notifyFocusLost();
                break;

            default:
                break;
        }
    }

    synchronized void close() {
        if (closed) return;
        closed = true;
        audioEngine.setDucked(false);
        // Abandon the request even after a transient loss: the user may stop
        // playback before Android sends AUDIOFOCUS_GAIN.
        focusRequester.abandon(this);
        focusHeld = false;
    }

    private void notifyFocusLost() {
        if (focusListener != null) focusListener.onFocusLost();
    }

    private boolean notifyFocusRegained() {
        return focusListener == null || focusListener.onFocusRegained();
    }

    private static final class PlatformFocusRequester implements FocusRequester {
        private final AudioManager manager;
        private final Handler handler;
        private AudioFocusRequest request;

        PlatformFocusRequester(AudioManager manager, Handler handler) {
            this.manager = manager;
            this.handler = handler;
        }

        @Override
        public int request(AudioFocusController listener) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (request == null) {
                    AudioAttributes attributes = new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build();
                    request = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                            .setAudioAttributes(attributes)
                            .setAcceptsDelayedFocusGain(false)
                            .setWillPauseWhenDucked(false)
                            .setOnAudioFocusChangeListener(listener, handler)
                            .build();
                }
                return manager.requestAudioFocus(request);
            }
            return manager.requestAudioFocus(listener, AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN);
        }

        @Override
        public void abandon(AudioFocusController listener) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (request != null) manager.abandonAudioFocusRequest(request);
            } else {
                manager.abandonAudioFocus(listener);
            }
        }
    }
}
