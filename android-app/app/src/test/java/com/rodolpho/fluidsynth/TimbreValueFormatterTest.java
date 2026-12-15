package com.rodolphofriedrich.fluidsynth;

import static org.junit.Assert.assertEquals;

import java.util.Locale;
import org.junit.Test;

public class TimbreValueFormatterTest {
    private static final Locale LOCALE = Locale.US;

    @Test public void cutoffUsesHzAndKHzAtExpectedBoundary() {
        assertEquals("20 Hz", TimbreValueFormatter.cutoff(20f, LOCALE));
        assertEquals("999 Hz", TimbreValueFormatter.cutoff(999f, LOCALE));
        assertEquals("1.0 kHz", TimbreValueFormatter.cutoff(1000f, LOCALE));
        assertEquals("20.0 kHz", TimbreValueFormatter.cutoff(20000f, LOCALE));
    }

    @Test public void percentagesAndSecondsKeepExistingPrecision() {
        assertEquals("42%", TimbreValueFormatter.percent(42.4f, LOCALE));
        assertEquals("0.010 s", TimbreValueFormatter.seconds(0.01f, LOCALE));
        assertEquals("10.000 s", TimbreValueFormatter.seconds(10f, LOCALE));
    }

    @Test public void lfoAndTuningValuesKeepExistingUnitsAndSigns() {
        assertEquals("8.2 Hz", TimbreValueFormatter.lfoRate(8.2f, LOCALE));
        assertEquals("35 cents", TimbreValueFormatter.cents(35f, LOCALE));
        assertEquals("+12 st", TimbreValueFormatter.signedSemitones(12, LOCALE));
        assertEquals("-24 st", TimbreValueFormatter.signedSemitones(-24, LOCALE));
        assertEquals("+25 cents", TimbreValueFormatter.signedCents(25, LOCALE));
        assertEquals("-100 cents", TimbreValueFormatter.signedCents(-100, LOCALE));
    }

    @Test public void effectSendsUseMidiSevenBitDisplay() {
        assertEquals("0 / 127", TimbreValueFormatter.effectSend(0));
        assertEquals("127 / 127", TimbreValueFormatter.effectSend(127));
    }
}
