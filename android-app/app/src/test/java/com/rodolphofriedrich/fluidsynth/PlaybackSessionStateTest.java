package com.rodolphofriedrich.fluidsynth;

import org.junit.Test;
import static org.junit.Assert.*;

public class PlaybackSessionStateTest {
    @Test public void startsAndMovesToPlayingOnlyAfterOutputStarts() {
        PlaybackSessionState state = new PlaybackSessionState();
        assertTrue(state.beginStart());
        assertEquals(PlaybackSessionState.Phase.STARTING, state.getPhase());
        state.markStarted();
        assertEquals(PlaybackSessionState.Phase.PLAYING, state.getPhase());
    }

    @Test public void focusLossCanPauseAndResumeOnlyAnActiveSession() {
        PlaybackSessionState state = new PlaybackSessionState();
        assertTrue(state.beginStart());
        state.markStarted();
        assertTrue(state.pauseForFocus());
        assertEquals(PlaybackSessionState.Phase.PAUSED_FOR_FOCUS, state.getPhase());
        assertTrue(state.resumeFromFocus());
        assertEquals(PlaybackSessionState.Phase.PLAYING, state.getPhase());
    }

    @Test public void userPauseIsDistinctFromFocusPause() {
        PlaybackSessionState state = new PlaybackSessionState();
        assertTrue(state.beginStart());
        state.markStarted();
        assertTrue(state.pauseByUser());
        assertEquals(PlaybackSessionState.Phase.PAUSED_BY_USER, state.getPhase());
        assertFalse(state.resumeFromFocus());
        assertTrue(state.beginResumeByUser());
        state.markStarted();
        assertEquals(PlaybackSessionState.Phase.PLAYING, state.getPhase());
    }

    @Test public void userPauseDuringFocusLossPreventsAutomaticResume() {
        PlaybackSessionState state = new PlaybackSessionState();
        assertTrue(state.beginStart());
        state.markStarted();
        assertTrue(state.pauseForFocus());
        assertTrue(state.pauseByUser());
        assertFalse(state.resumeFromFocus());
        assertEquals(PlaybackSessionState.Phase.PAUSED_BY_USER, state.getPhase());
    }

    @Test public void explicitStopBlocksRestartUntilCleanupCompletes() {
        PlaybackSessionState state = new PlaybackSessionState();
        assertTrue(state.beginStart());
        state.markStarted();
        state.requestStop();
        assertTrue(state.isStopRequested());
        assertFalse(state.beginStart());
        state.markStopped();
        assertFalse(state.isStopRequested());
        assertTrue(state.beginStart());
    }

    @Test public void outputErrorCanBeRetriedWithoutClearingAnExplicitStop() {
        PlaybackSessionState state = new PlaybackSessionState();
        assertTrue(state.beginStart());
        state.markError();
        assertEquals(PlaybackSessionState.Phase.ERROR, state.getPhase());
        assertFalse(state.isStopRequested());
        assertTrue(state.beginStart());
        state.requestStop();
        state.markError();
        assertTrue(state.isStopRequested());
        assertFalse(state.beginStart());
    }

    @Test public void repeatedStartRequestsAreIdempotent() {
        PlaybackSessionState state = new PlaybackSessionState();
        assertTrue(state.beginStart());
        assertFalse(state.beginStart());
        state.markStarted();
        assertFalse(state.beginStart());
    }
}
