package com.rodolphofriedrich.fluidsynth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

public class SettingsNormalizationTest {
    @Test public void masterVolumeIsClampedToPercentRange() {
        assertEquals(0, MasterVolumeSettingsStore.normalize(-1));
        assertEquals(0, MasterVolumeSettingsStore.normalize(0));
        assertEquals(64, MasterVolumeSettingsStore.normalize(64));
        assertEquals(100, MasterVolumeSettingsStore.normalize(101));
    }

    @Test public void channelVolumeIsClampedToPercentRange() {
        assertEquals(0, ChannelVolumeSettingsStore.normalize(-10));
        assertEquals(75, ChannelVolumeSettingsStore.normalize(75));
        assertEquals(100, ChannelVolumeSettingsStore.normalize(150));
    }

    @Test public void polyphonyIsBoundedAndAlignedToEightVoiceSteps() {
        assertEquals(8, PolyphonySettingsStore.normalize(-1));
        assertEquals(8, PolyphonySettingsStore.normalize(8));
        assertEquals(16, PolyphonySettingsStore.normalize(12));
        assertEquals(512, PolyphonySettingsStore.normalize(512));
        assertEquals(2048, PolyphonySettingsStore.normalize(4096));
    }

    @Test public void sampleTuningIsClampedToDocumentedRanges() {
        assertEquals(-24, SampleTuningSettingsStore.clampCoarse(-30));
        assertEquals(24, SampleTuningSettingsStore.clampCoarse(30));
        assertEquals(-100, SampleTuningSettingsStore.clampFine(-150));
        assertEquals(100, SampleTuningSettingsStore.clampFine(150));
    }

    @Test public void pitchBendRangeIsClampedToSupportedSemitones() {
        assertEquals(ChannelMidiSettingsStore.MIN_PITCH_BEND_RANGE,
                ChannelMidiSettingsStore.clampPitchBendRange(0));
        assertEquals(12, ChannelMidiSettingsStore.clampPitchBendRange(12));
        assertEquals(ChannelMidiSettingsStore.MAX_PITCH_BEND_RANGE,
                ChannelMidiSettingsStore.clampPitchBendRange(48));
    }

    @Test public void effectsParametersUseBoundsPrecisionAndFiniteFallbacks() {
        assertEquals(1.2f, EffectsSettingsStore.normalize(0, 0, 2f), 0.0001f);
        assertEquals(0.2f, EffectsSettingsStore.normalize(0, 0, Float.NaN), 0.0001f);
        assertEquals(0.1f, EffectsSettingsStore.normalize(1, 2, 0f), 0.0001f);
        assertEquals(0.3f, EffectsSettingsStore.normalize(1, 2, Float.POSITIVE_INFINITY), 0.0001f);
        assertEquals(0.56f, EffectsSettingsStore.normalize(0, 2, 0.556f), 0.0001f);
    }

    @Test public void cs80ParametersUsePerParameterBoundsAndDefaults() {
        assertEquals(0.001f, Cs80TimbreSettingsStore.clamp(4, 0f), 0.0001f);
        assertEquals(10f, Cs80TimbreSettingsStore.clamp(4, 20f), 0.0001f);
        assertEquals(8.176f, Cs80TimbreSettingsStore.clamp(14, Float.NaN), 0.0001f);
        assertThrows(IllegalArgumentException.class,
                () -> Cs80TimbreSettingsStore.clamp(Cs80TimbreSettingsStore.PARAM_COUNT, 1f));
    }

    @Test public void velocityCurvesKeepNoteOnVelocityWithinMidiRange() {
        assertEquals(VelocityCurveSettingsStore.LINEAR,
                VelocityCurveSettingsStore.normalize(-1));
        assertEquals(VelocityCurveSettingsStore.HARD,
                VelocityCurveSettingsStore.normalize(99));
        for (int curve = VelocityCurveSettingsStore.LINEAR;
                curve <= VelocityCurveSettingsStore.HARD; curve++) {
            assertEquals(1, VelocityCurveSettingsStore.apply(0, curve));
            assertEquals(127, VelocityCurveSettingsStore.apply(127, curve));
        }
    }
}
