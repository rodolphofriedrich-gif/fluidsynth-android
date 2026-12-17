package com.rodolphofriedrich.fluidsynth;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class AudioTrackWriteLoopTest {
    @Test
    public void partialWritesContinueFromThePreviousOffset() {
        FakeState state = new FakeState();
        float[] data = new float[5];
        int[] offsets = new int[3];
        int[] calls = {0};

        AudioTrackWriteLoop.Result result = AudioTrackWriteLoop.writeFully(
                (buffer, offset, length) -> {
                    offsets[calls[0]] = offset;
                    calls[0]++;
                    return Math.min(2, length);
                },
                data,
                state);

        assertEquals(AudioTrackWriteLoop.Result.COMPLETED, result);
        assertEquals(3, calls[0]);
        assertEquals(0, offsets[0]);
        assertEquals(2, offsets[1]);
        assertEquals(4, offsets[2]);
    }

    @Test
    public void zeroWriteDuringPauseWaitsForResumeAndContinues() {
        FakeState state = new FakeState();
        float[] data = new float[8];
        int[] calls = {0};

        AudioTrackWriteLoop.Result result = AudioTrackWriteLoop.writeFully(
                (buffer, offset, length) -> {
                    calls[0]++;
                    if (calls[0] == 1) {
                        state.paused = true;
                        state.transitionVersion++;
                        return 0;
                    }
                    return length;
                },
                data,
                state);

        assertEquals(AudioTrackWriteLoop.Result.COMPLETED, result);
        assertEquals(2, calls[0]);
        assertEquals(1, state.pauseWaitCount);
    }

    @Test
    public void negativeWriteWhilePlaybackIsActiveIsFailure() {
        FakeState state = new FakeState();

        AudioTrackWriteLoop.Result result = AudioTrackWriteLoop.writeFully(
                (buffer, offset, length) -> -3,
                new float[4],
                state);

        assertEquals(AudioTrackWriteLoop.Result.FAILED, result);
    }

    @Test
    public void negativeWriteAfterStopIsNotReportedAsOutputFailure() {
        FakeState state = new FakeState();

        AudioTrackWriteLoop.Result result = AudioTrackWriteLoop.writeFully(
                (buffer, offset, length) -> {
                    state.playing = false;
                    return -3;
                },
                new float[4],
                state);

        assertEquals(AudioTrackWriteLoop.Result.STOPPED, result);
    }

    @Test
    public void negativeWriteInterruptedByPauseAndResumeIsRetried() {
        FakeState state = new FakeState();
        int[] calls = {0};

        AudioTrackWriteLoop.Result result = AudioTrackWriteLoop.writeFully(
                (buffer, offset, length) -> {
                    calls[0]++;
                    if (calls[0] == 1) {
                        state.paused = true;
                        state.transitionVersion++;
                        state.paused = false;
                        return -3;
                    }
                    return length;
                },
                new float[4],
                state);

        assertEquals(AudioTrackWriteLoop.Result.COMPLETED, result);
        assertEquals(2, calls[0]);
    }

    @Test
    public void repeatedZeroWritesAreBoundedInsteadOfBusyLooping() {
        FakeState state = new FakeState();
        int[] calls = {0};

        AudioTrackWriteLoop.Result result = AudioTrackWriteLoop.writeFully(
                (buffer, offset, length) -> {
                    calls[0]++;
                    return 0;
                },
                new float[4],
                state);

        assertEquals(AudioTrackWriteLoop.Result.FAILED, result);
        assertEquals(100, calls[0]);
        assertTrue(state.retryCount > 0);
    }

    private static final class FakeState implements AudioTrackWriteLoop.PlaybackState {
        boolean playing = true;
        boolean paused;
        int pauseWaitCount;
        int retryCount;

        @Override
        public boolean awaitWritable() {
            if (playing && paused) {
                paused = false;
                pauseWaitCount++;
            }
            return playing;
        }

        @Override public boolean isPlaybackActive() { return playing && !paused; }
        @Override public boolean isPlaybackRunning() { return playing; }
        @Override public long getPlaybackTransitionVersion() { return transitionVersion; }
        @Override public void awaitWriteRetry() { retryCount++; }
        long transitionVersion;
    }
}
