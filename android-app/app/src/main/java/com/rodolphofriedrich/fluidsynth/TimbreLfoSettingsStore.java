package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.content.SharedPreferences;

/** Persiste velocidade e profundidade do LFO independentemente nos 16 canais. */
public final class TimbreLfoSettingsStore {
    public static final float DEFAULT_RATE_HZ = 8.176f;
    public static final float DEFAULT_DEPTH_CENTS = 0f;
    private static final String PREFS = "timbre_lfo";

    private TimbreLfoSettingsStore() {}

    public static float loadRate(Context context, int channel) {
        MidiSettingsUtils.checkChannel(channel);
        return MidiSettingsUtils.clampFinite(preferences(context).getFloat("channel_" + channel + "_rate", DEFAULT_RATE_HZ), 0.1f, 20f);
    }

    public static float loadDepth(Context context, int channel) {
        MidiSettingsUtils.checkChannel(channel);
        return MidiSettingsUtils.clampFinite(preferences(context).getFloat("channel_" + channel + "_depth", DEFAULT_DEPTH_CENTS), 0f, 100f);
    }

    public static void save(Context context, int channel, float rateHz, float depthCents) {
        MidiSettingsUtils.checkChannel(channel);
        preferences(context).edit()
                .putFloat("channel_" + channel + "_rate", MidiSettingsUtils.clampFinite(rateHz, 0.1f, 20f))
                .putFloat("channel_" + channel + "_depth", MidiSettingsUtils.clampFinite(depthCents, 0f, 100f))
                .apply();
    }

    private static SharedPreferences preferences(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
