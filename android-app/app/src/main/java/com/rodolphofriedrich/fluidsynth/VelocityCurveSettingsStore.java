package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.content.SharedPreferences;

/** Persiste e aplica curvas de resposta de velocidade MIDI independentes por canal. */
public final class VelocityCurveSettingsStore {
    public static final int LINEAR = VelocityCurvePolicy.LINEAR;
    public static final int SOFT = VelocityCurvePolicy.SOFT;
    public static final int HARD = VelocityCurvePolicy.HARD;
    public static final int DEFAULT = LINEAR;

    private static final String PREFS = "channel_midi_controls";

    private VelocityCurveSettingsStore() {}

    public static int normalize(int curve) {
        return VelocityCurvePolicy.normalize(curve);
    }

    public static int load(Context context, int channel) {
        if (channel < 0 || channel > 15) return DEFAULT;
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return normalize(prefs.getInt(key(channel), DEFAULT));
    }

    public static void save(Context context, int channel, int curve) {
        if (channel < 0 || channel > 15) return;
        context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putInt(key(channel), normalize(curve))
                .apply();
    }

    /** Aplica a curva à velocidade de Note On (1..127). */
    public static int apply(int velocity, int curve) {
        return VelocityCurvePolicy.apply(velocity, curve);
    }

    private static String key(int channel) {
        return "ch_" + channel + "_velocity_curve";
    }
}
