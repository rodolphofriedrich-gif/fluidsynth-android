package com.rodolphofriedrich.fluidsynth;

import java.util.concurrent.ExecutorService;

/** Owns only the Activity's native-engine lease; playback has a separate service lease. */
final class AudioLifecycleController {
    private final NativeEngineLifecycle.Bridge nativeBridge;
    private NativeEngineLifecycle.Lease lease;
    private boolean initialized;
    private boolean shouldRestoreNativeState;

    AudioLifecycleController(NativeEngineLifecycle.Bridge nativeBridge) {
        if (nativeBridge == null) throw new IllegalArgumentException("Ponte nativa obrigatória");
        this.nativeBridge = nativeBridge;
    }
    boolean acquire() {
        if (initialized) return true;
        boolean engineWasAlreadyActive = NativeEngineLifecycle.isInitialized();
        lease = NativeEngineLifecycle.acquireLease(nativeBridge);
        initialized = lease != null;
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
        final NativeEngineLifecycle.Lease pendingLease = lease;
        lease = null;
        initialized = false;
        if (pendingLease == null) return;
        if (backgroundExecutor != null) {
            try {
                backgroundExecutor.execute(pendingLease::close);
                return;
            } catch (java.util.concurrent.RejectedExecutionException ignored) {
                // Fall through to a direct release if the executor is unavailable.
            }
        }
        pendingLease.close();
    }
}
