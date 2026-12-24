package com.rodolphofriedrich.fluidsynth;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.util.Collections;
import org.junit.Test;

public class SoundFontUsagePolicyTest {
    @Test public void detectsLegacyTrackAssignment() {
        File library = new File("/soundfonts/piano.sf2");
        Track track = new Track(0);
        track.setSoundFont(library.getAbsolutePath(), "Piano");

        assertTrue(SoundFontUsagePolicy.isInUse(library,
                Collections.singletonList(track), Collections.emptyList()));
    }

    @Test public void detectsCustomPartAssignmentEvenWhenPartIsDisabled() {
        File library = new File("/soundfonts/strings.sf2");
        InstrumentPart part = new InstrumentPart("strings", "Strings",
                library.getAbsolutePath(), "Strings", 0, 0, false,
                Collections.singletonList(0), false, Collections.emptyList());

        assertTrue(SoundFontUsagePolicy.isInUse(library,
                Collections.emptyList(), Collections.singletonList(part)));
    }

    @Test public void blocksDeletionWhenPartAssignmentsCannotBeRead() {
        File library = new File("/soundfonts/unknown.sf2");

        assertTrue(SoundFontUsagePolicy.isInUse(library,
                Collections.emptyList(), null));
    }

    @Test public void allowsDeletionWhenNoTrackOrPartReferencesLibrary() {
        File library = new File("/soundfonts/unused.sf2");

        assertFalse(SoundFontUsagePolicy.isInUse(library,
                Collections.emptyList(), Collections.emptyList()));
    }
}
