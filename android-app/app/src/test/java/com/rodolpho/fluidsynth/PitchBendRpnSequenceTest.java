package com.rodolphofriedrich.fluidsynth;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class PitchBendRpnSequenceTest {
    @Test public void emitsRpnSelectionDataAndNullInCorrectOrder() {
        assertArrayEquals(new int[][] {
                {101, 0}, {100, 0}, {6, 12}, {38, 0}, {101, 127}, {100, 127}
        }, PitchBendRpnSequence.messagesForRange(12));
    }

    @Test public void clampsRangeToSupportedSemitones() {
        assertEquals(PitchBendRpnSequence.MIN_SEMITONES,
                PitchBendRpnSequence.messagesForRange(0)[2][1]);
        assertEquals(PitchBendRpnSequence.MAX_SEMITONES,
                PitchBendRpnSequence.messagesForRange(99)[2][1]);
    }

    @Test public void keepsOneSemitoneAsMinimum() {
        assertEquals(1, PitchBendRpnSequence.messagesForRange(1)[2][1]);
    }
}
