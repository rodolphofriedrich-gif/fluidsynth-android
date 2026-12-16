package com.rodolphofriedrich.fluidsynth;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class EffectsTabPolicyTest {
    @Test public void effectTabsShowOnlyTheirOwnPage() {
        assertTrue(EffectsTabPolicy.isEffectPageVisible(
                EffectsTabPolicy.REVERB, EffectsTabPolicy.REVERB));
        assertTrue(EffectsTabPolicy.isEffectPageVisible(
                EffectsTabPolicy.CHORUS, EffectsTabPolicy.CHORUS));
        assertFalse(EffectsTabPolicy.isEffectPageVisible(
                EffectsTabPolicy.REVERB, EffectsTabPolicy.CHORUS));
        assertFalse(EffectsTabPolicy.isEffectPageVisible(
                EffectsTabPolicy.MIDI, EffectsTabPolicy.MIDI));
    }

    @Test public void midiAndTimbreTabsShowTheirOwnPages() {
        assertTrue(EffectsTabPolicy.isMidiPageVisible(EffectsTabPolicy.MIDI));
        assertFalse(EffectsTabPolicy.isMidiPageVisible(EffectsTabPolicy.TIMBRE_EDITOR));
        assertTrue(EffectsTabPolicy.isChannelEditorVisible(EffectsTabPolicy.TIMBRE_EDITOR));
        assertFalse(EffectsTabPolicy.isChannelEditorVisible(EffectsTabPolicy.MIDI));
    }

    @Test public void onlySelectedValidTabIsMarkedSelected() {
        for (int tab = 0; tab < EffectsTabPolicy.TAB_COUNT; tab++) {
            assertTrue(EffectsTabPolicy.isTabSelected(tab, tab));
            assertFalse(EffectsTabPolicy.isTabSelected(tab,
                    (tab + 1) % EffectsTabPolicy.TAB_COUNT));
        }
        assertFalse(EffectsTabPolicy.isTabSelected(-1, -1));
        assertFalse(EffectsTabPolicy.isTabSelected(EffectsTabPolicy.TAB_COUNT,
                EffectsTabPolicy.TAB_COUNT));
    }

    @Test public void sustainIsReleasedWheneverMidiPageIsLeft() {
        assertFalse(EffectsTabPolicy.shouldReleaseMidiSustain(EffectsTabPolicy.MIDI));
        assertTrue(EffectsTabPolicy.shouldReleaseMidiSustain(EffectsTabPolicy.REVERB));
        assertTrue(EffectsTabPolicy.shouldReleaseMidiSustain(EffectsTabPolicy.CHORUS));
        assertTrue(EffectsTabPolicy.shouldReleaseMidiSustain(EffectsTabPolicy.TIMBRE_EDITOR));
    }
}
