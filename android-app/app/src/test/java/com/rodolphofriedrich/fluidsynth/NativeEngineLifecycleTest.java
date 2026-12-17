package com.rodolphofriedrich.fluidsynth;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class NativeEngineLifecycleTest {
    @Test
    public void activityAndServiceLeasesKeepEngineAliveUntilLastOwnerReleases() {
        FakeBridge activity = new FakeBridge();
        FakeBridge service = new FakeBridge();
        assertFalse(NativeEngineLifecycle.isInitialized());
        assertTrue(NativeEngineLifecycle.acquire(activity));
        assertTrue(NativeEngineLifecycle.isInitialized());
        assertTrue(NativeEngineLifecycle.acquire(service));
        assertEquals(1, activity.initializations);
        assertEquals(0, service.initializations);
        NativeEngineLifecycle.release(activity);
        assertEquals(0, activity.shutdowns);
        assertEquals(0, service.shutdowns);
        NativeEngineLifecycle.release(service);
        assertEquals(0, activity.shutdowns);
        assertEquals(1, service.shutdowns);
        assertFalse(NativeEngineLifecycle.isInitialized());
    }

    @Test
    public void failedInitializationDoesNotCreateALease() {
        FakeBridge failed = new FakeBridge();
        failed.initializeResult = false;
        assertFalse(NativeEngineLifecycle.acquire(failed));
        assertEquals(1, failed.initializations);
        assertEquals(0, failed.shutdowns);
        FakeBridge working = new FakeBridge();
        assertTrue(NativeEngineLifecycle.acquire(working));
        NativeEngineLifecycle.release(working);
        assertEquals(1, working.shutdowns);
    }

    private static final class FakeBridge implements NativeEngineLifecycle.Bridge {
        boolean initializeResult = true;
        int initializations;
        int shutdowns;
        @Override public boolean initialize() { initializations++; return initializeResult; }
        @Override public void shutdown() { shutdowns++; }
    }
}
