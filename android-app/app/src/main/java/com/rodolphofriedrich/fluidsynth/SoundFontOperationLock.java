package com.rodolphofriedrich.fluidsynth;

/**
 * Serializes operations that must not race with deletion of an imported SF2 file.
 * Keep the critical section outside TrackManager's monitor while native I/O runs.
 */
final class SoundFontOperationLock {
    static final Object LOCK = new Object();

    private SoundFontOperationLock() {}
}
