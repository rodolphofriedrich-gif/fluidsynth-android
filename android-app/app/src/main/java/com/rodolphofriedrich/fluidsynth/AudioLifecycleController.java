package com.rodolphofriedrich.fluidsynth;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

/** Owns only the Activity's native-engine lease; playback has a separate service lease. */
final class AudioLifecycleController {
    private final NativeEngineLifecycle.Bridge nativeBridge;
    private boolean initialized;

    AudioLifecycleController(NativeEngineLifecycle.Bridge nativeBridge) {
        if (nativeBridge == null) throw new IllegalArgumentException("Ponte nativa obrigatória");
        this.nativeBridge = nativeBridge;
    }
    boolean acquire() {
        if (initialized) return true;
        initialized = NativeEngineLifecycle.acquire(nativeBridge);
        return initialized;
    }
    boolean isInitialized() { return initialized; }

    /** Waits for queued SF2 work before releasing this Activity's native lease. */
    void shutdown(ExecutorService backgroundExecutor) {
        if (backgroundExecutor != null) backgroundExecutor.shutdown();
        final boolean releaseEngine = initialized;
        initialized = false;
        Thread cleanup = new Thread(() -> {
            boolean interrupted = false;
            try {
                if (backgroundExecutor != null) {
                    while (!backgroundExecutor.isTerminated()) {
                        try { backgroundExecutor.awaitTermination(1, TimeUnit.DAYS); }
                        catch (InterruptedException error) { interrupted = true; }
                    }
                }
                if (releaseEngine) NativeEngineLifecycle.release(nativeBridge);
            } finally {
                if (interrupted) Thread.currentThread().interrupt();
            }
        }, "FluidSynth-Activity-Lease-Release");
        cleanup.start();
    }
}
