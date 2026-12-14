package com.rodolphofriedrich.fluidsynth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

public class MidiSettingsUtilsTest {
    @Test
    public void clampMidiValueKeepsValidRangeAndClampsEdges() {
        assertEquals(0, MidiSettingsUtils.clampMidiValue(-20));
        assertEquals(0, MidiSettingsUtils.clampMidiValue(0));
        assertEquals(64, MidiSettingsUtils.clampMidiValue(64));
        assertEquals(127, MidiSettingsUtils.clampMidiValue(127));
        assertEquals(127, MidiSettingsUtils.clampMidiValue(200));
    }

    @Test
    public void checkChannelAcceptsOnlySixteenMidiChannels() {
        MidiSettingsUtils.checkChannel(0);
        MidiSettingsUtils.checkChannel(15);
        assertTrue(MidiSettingsUtils.isValidChannel(0));
        assertTrue(MidiSettingsUtils.isValidChannel(15));
        assertFalse(MidiSettingsUtils.isValidChannel(-1));
        assertFalse(MidiSettingsUtils.isValidChannel(16));
        assertInvalidChannel(-1);
        assertInvalidChannel(16);
    }

    @Test
    public void clampFiniteUsesMinimumForNanAndInfinity() {
        assertEquals(0.25f, MidiSettingsUtils.clampFinite(Float.NaN, 0.25f, 0.75f), 0f);
        assertEquals(0.25f, MidiSettingsUtils.clampFinite(Float.POSITIVE_INFINITY, 0.25f, 0.75f), 0f);
        assertEquals(0.25f, MidiSettingsUtils.clampFinite(Float.NEGATIVE_INFINITY, 0.25f, 0.75f), 0f);
        assertEquals(0.25f, MidiSettingsUtils.clampFinite(-1f, 0.25f, 0.75f), 0f);
        assertEquals(0.75f, MidiSettingsUtils.clampFinite(1f, 0.25f, 0.75f), 0f);
    }

    private static void assertInvalidChannel(int channel) {
        try {
            MidiSettingsUtils.checkChannel(channel);
            fail("Esperava IllegalArgumentException para canal " + channel);
        } catch (IllegalArgumentException expected) {
            // Expected.
        }
    }
}
