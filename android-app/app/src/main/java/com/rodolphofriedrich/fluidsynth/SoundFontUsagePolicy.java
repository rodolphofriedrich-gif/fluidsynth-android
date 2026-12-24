package com.rodolphofriedrich.fluidsynth;

import java.io.File;
import java.util.List;

/** Checks every persisted assignment before an imported SoundFont can be deleted. */
final class SoundFontUsagePolicy {
    private SoundFontUsagePolicy() {}

    static boolean isReadableSnapshot(boolean migrationComplete,
            boolean documentPresent, boolean parseable) {
        return migrationComplete && documentPresent && parseable;
    }

    static boolean isInUse(File library, List<Track> tracks, List<InstrumentPart> parts) {
        if (library == null) return false;
        // Missing snapshots mean assignments are unknown; block deletion.
        if (tracks == null || parts == null) return true;
        String path = library.getAbsolutePath();
        if (tracks != null) {
            for (Track track : tracks) {
                if (track != null && path.equals(track.getSoundFontPath())) return true;
            }
        }
        if (parts != null) {
            for (InstrumentPart part : parts) {
                if (part != null && path.equals(part.getSoundFontPath())) return true;
            }
        }
        return false;
    }
}
