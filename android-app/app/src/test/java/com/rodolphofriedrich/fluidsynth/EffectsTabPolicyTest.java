package com.rodolphofriedrich.fluidsynth;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class EffectsTabPolicyTest {
    @Test
    public void globalFxShowsReverbAndChorusTogether() {
        assertTrue(EffectsTabPolicy.isEffectPageVisible(0, EffectsTabPolicy.FX_GLOBAL));
        assertTrue(EffectsTabPolicy.isEffectPageVisible(1, EffectsTabPolicy.FX_GLOBAL));
        assertFalse(EffectsTabPolicy.isMidiPageVisible(EffectsTabPolicy.FX_GLOBAL));
    }

    @Test
    public void midiTabHidesGlobalEffectsAndShowsMidiControls() {
        assertFalse(EffectsTabPolicy.isEffectPageVisible(0, EffectsTabPolicy.MIDI));
        assertFalse(EffectsTabPolicy.isEffectPageVisible(1, EffectsTabPolicy.MIDI));
        assertTrue(EffectsTabPolicy.isMidiPageVisible(EffectsTabPolicy.MIDI));
    }

    @Test
    public void navigationHasOnlyGlobalFxAndMidiTabs() {
        assertTrue(EffectsTabPolicy.isTabSelected(EffectsTabPolicy.FX_GLOBAL,
                EffectsTabPolicy.FX_GLOBAL));
        assertTrue(EffectsTabPolicy.isTabSelected(EffectsTabPolicy.MIDI,
                EffectsTabPolicy.MIDI));
        assertFalse(EffectsTabPolicy.isTabSelected(2, EffectsTabPolicy.MIDI));
    }

    @Test
    public void sustainIsReleasedWhenLeavingMidiControls() {
        assertFalse(EffectsTabPolicy.shouldReleaseMidiSustain(EffectsTabPolicy.MIDI));
        assertTrue(EffectsTabPolicy.shouldReleaseMidiSustain(EffectsTabPolicy.FX_GLOBAL));
    }
}
