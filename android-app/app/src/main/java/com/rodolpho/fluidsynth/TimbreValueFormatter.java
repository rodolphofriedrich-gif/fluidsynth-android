package com.rodolphofriedrich.fluidsynth;

import java.util.Locale;

/** Formatação consistente dos valores exibidos no editor de timbre. */
final class TimbreValueFormatter {
    private TimbreValueFormatter() {}

    static String cutoff(float hz, Locale locale) {
        return hz >= 1000f
                ? String.format(locale, "%.1f kHz", hz / 1000f)
                : String.format(locale, "%.0f Hz", hz);
    }

    static String percent(float value, Locale locale) {
        return String.format(locale, "%.0f%%", value);
    }

    static String seconds(float value, Locale locale) {
        return String.format(locale, "%.3f s", value);
    }

    static String lfoRate(float hz, Locale locale) {
        return String.format(locale, "%.1f Hz", hz);
    }

    static String cents(float value, Locale locale) {
        return String.format(locale, "%.0f cents", value);
    }

    static String signedSemitones(int value, Locale locale) {
        return String.format(locale, "%+d st", value);
    }

    static String signedCents(int value, Locale locale) {
        return String.format(locale, "%+d cents", value);
    }

    static String effectSend(int value) {
        return value + " / 127";
    }
}
