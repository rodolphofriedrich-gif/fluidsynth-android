package com.rodolphofriedrich.fluidsynth;

/**
 * Writes a complete PCM block while respecting playback state transitions.
 * Kept independent from Android APIs so interruption behavior can be unit tested.
 */
final class AudioTrackWriteLoop {
    static final long ZERO_WRITE_RETRY_MS = 10L;
    private static final int MAX_CONSECUTIVE_ZERO_WRITES = 100;

    interface Writer {
        int write(float[] data, int offset, int length);
    }

    interface PlaybackState {
        boolean awaitWritable();
        boolean isPlaybackActive();
        boolean isPlaybackRunning();
        long getPlaybackTransitionVersion();
        void awaitWriteRetry();
    }

    enum Result {
        COMPLETED,
        STOPPED,
        FAILED
    }

    private AudioTrackWriteLoop() {}

    static Result writeFully(Writer writer, float[] data, PlaybackState state) {
        int offset = 0;
        int consecutiveZeroWrites = 0;

        while (offset < data.length) {
            if (!state.awaitWritable()) return Result.STOPPED;

            final long transitionBeforeWrite = state.getPlaybackTransitionVersion();
            final int written;
            try {
                written = writer.write(data, offset, data.length - offset);
            } catch (RuntimeException error) {
                if (!state.isPlaybackRunning()) return Result.STOPPED;
                if (state.getPlaybackTransitionVersion() != transitionBeforeWrite
                        || !state.isPlaybackActive()) continue;
                return Result.FAILED;
            }

            if (written < 0) {
                if (!state.isPlaybackRunning()) return Result.STOPPED;
                if (state.getPlaybackTransitionVersion() != transitionBeforeWrite
                        || !state.isPlaybackActive()) continue;
                return Result.FAILED;
            }
            if (written == 0) {
                if (!state.isPlaybackRunning()) return Result.STOPPED;
                if (!state.isPlaybackActive()) continue;
                if (++consecutiveZeroWrites >= MAX_CONSECUTIVE_ZERO_WRITES) {
                    return Result.FAILED;
                }
                state.awaitWriteRetry();
                continue;
            }
            if (written > data.length - offset) return Result.FAILED;

            offset += written;
            consecutiveZeroWrites = 0;
        }

        return Result.COMPLETED;
    }
}
