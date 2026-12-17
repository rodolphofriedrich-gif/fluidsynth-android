package com.rodolphofriedrich.fluidsynth;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

/** Owns only the Activity's native-engine lease; playback has a separate service lease. */
final class AudioLifecycleController {
    private final NativeEngineLifecycle.Bridge nativeBridge;
    private boolean initialized;
    private boolean shouldRestoreNativeState;

    AudioLifecycleController(NativeEngineLifecycle.Bridge nativeBridge) {
        if (nativeBridge == null) throw new IllegalArgumentException("Ponte nativa obrigatória");
        this.nativeBridge = nativeBridge;
    }
    boolean acquire() {
        if (initialized) return true;
        boolean engineWasAlreadyActive = NativeEngineLifecycle.isInitialized();
        initialized = NativeEngineLifecycle.acquire(nativeBridge);
        shouldRestoreNativeState = initialized && !engineWasAlreadyActive;
        return initialized;
    }
    boolean isInitialized() { return initialized; }
    boolean shouldRestoreNativeState() { return shouldRestoreNativeState; }

    /**
     * Queues lease release behind all SF2 work submitted by this Activity. The
     * process-wide executor is shared with a recreated Activity and is not shut down.
     */
    void shutdown(ExecutorService backgroundExecutor) {
        final boolean releaseEngine = initialized;
        initialized = false;
        if (!releaseEngine) return;
        if (backgroundExecutor != null) {
            try {
                backgroundExecutor.execute(() -> NativeEngineLifecycle.release(nativeBridge));
                return;
            } catch (java.util.concurrent.RejectedExecutionException ignored) {
                // Fall through to a direct release if the executor is unavailable.
            }
        }
        NativeEngineLifecycle.release(nativeBridge);
    }
}
