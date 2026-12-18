package com.rodolphofriedrich.fluidsynth;

/**
 * Coordinates ownership of the process-wide native FluidSynth instance.
 *
 * An Activity may be recreated while its previous audio thread is still
 * shutting down. Reference counting prevents the previous instance from
 * destroying the engine while a replacement Activity is already using it.
 */
public final class NativeEngineLifecycle {
    /** Idempotent handle for one process-wide engine reference. */
    public static final class Lease implements AutoCloseable {
        private final Bridge bridge;
        private final java.util.concurrent.atomic.AtomicBoolean released =
                new java.util.concurrent.atomic.AtomicBoolean();

        private Lease(Bridge bridge) { this.bridge = bridge; }

        @Override public void close() {
            if (released.compareAndSet(false, true)) NativeEngineLifecycle.release(bridge);
        }
    }
    public interface Bridge {
        boolean initialize();
        void shutdown();
    }

    private static final Object LOCK = new Object();
    private static int activeClients;
    private static boolean engineReady;

    private NativeEngineLifecycle() {}

    public static Lease acquireLease(Bridge bridge) {
        return acquire(bridge) ? new Lease(bridge) : null;
    }

    public static boolean acquire(Bridge bridge) {
        if (bridge == null) throw new IllegalArgumentException("Bridge nula");

        synchronized (LOCK) {
            if (activeClients == 0) {
                try {
                    engineReady = bridge.initialize();
                } catch (RuntimeException error) {
                    engineReady = false;
                    return false;
                }
                if (!engineReady) return false;
            } else if (!engineReady) {
                return false;
            }

            activeClients++;
            return true;
        }
    }

    /** Returns whether an existing Activity or service currently owns an initialized engine. */
    public static boolean isInitialized() {
        synchronized (LOCK) {
            return engineReady && activeClients > 0;
        }
    }

    public static void release(Bridge bridge) {
        if (bridge == null) return;

        synchronized (LOCK) {
            if (activeClients <= 0) return;

            activeClients--;
            if (activeClients == 0 && engineReady) {
                // Mark unavailable before shutdown so a later acquire waits
                // for this synchronized operation and then initializes anew.
                engineReady = false;
                try {
                    bridge.shutdown();
                } catch (RuntimeException ignored) {
                    // A failed shutdown must not leave a phantom process-wide lease.
                }
            }
        }
    }
}
