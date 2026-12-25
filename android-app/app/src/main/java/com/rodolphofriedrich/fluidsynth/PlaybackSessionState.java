package com.rodolphofriedrich.fluidsynth;

/** Single source of truth for the service-owned playback session. */
final class PlaybackSessionState {
    enum Phase { IDLE, STARTING, PLAYING, PAUSED_BY_USER, PAUSED_FOR_FOCUS, STOPPING, ERROR }

    private Phase phase = Phase.IDLE;
    private boolean userStopRequested;

    synchronized Phase getPhase() { return phase; }
    synchronized boolean isPlaying() { return phase == Phase.PLAYING; }
    synchronized boolean isPaused() {
        return phase == Phase.PAUSED_BY_USER || phase == Phase.PAUSED_FOR_FOCUS;
    }
    synchronized boolean isStopRequested() { return userStopRequested; }

    synchronized boolean beginStart() {
        if (userStopRequested || phase == Phase.STARTING || phase == Phase.PLAYING
                || phase == Phase.PAUSED_BY_USER || phase == Phase.PAUSED_FOR_FOCUS
                || phase == Phase.STOPPING) return false;
        phase = Phase.STARTING;
        return true;
    }

    synchronized void markStarted() {
        if (phase == Phase.STARTING) phase = Phase.PLAYING;
    }

    synchronized boolean pauseByUser() {
        if (phase != Phase.PLAYING && phase != Phase.PAUSED_FOR_FOCUS) return false;
        phase = Phase.PAUSED_BY_USER;
        return true;
    }

    synchronized boolean beginResumeByUser() {
        if (phase != Phase.PAUSED_BY_USER || userStopRequested) return false;
        phase = Phase.STARTING;
        return true;
    }

    synchronized boolean pauseForFocus() {
        if (phase != Phase.PLAYING) return false;
        phase = Phase.PAUSED_FOR_FOCUS;
        return true;
    }

    synchronized boolean resumeFromFocus() {
        if (phase != Phase.PAUSED_FOR_FOCUS || userStopRequested) return false;
        phase = Phase.PLAYING;
        return true;
    }

    synchronized void requestStop() {
        userStopRequested = true;
        phase = Phase.STOPPING;
    }

    synchronized void markStopped() {
        phase = Phase.IDLE;
        userStopRequested = false;
    }

    /** An output error is visible but may be retried after a new focus/start attempt. */
    synchronized void markError() { phase = Phase.ERROR; }
}
