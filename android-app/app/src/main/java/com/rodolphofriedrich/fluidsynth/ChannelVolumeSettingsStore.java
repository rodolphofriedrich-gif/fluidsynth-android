package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.content.SharedPreferences;

/** Armazena separadamente o volume de cada canal MIDI. */
public final class ChannelVolumeSettingsStore {
    private static final int DEFAULT_VOLUME = 100;
    private static final int MIN_VOLUME = 0;
    private static final int MAX_VOLUME = 100;
    private static final String PREFERENCES = "channel_volume";

    private ChannelVolumeSettingsStore() {}

    public static int normalize(int volume) {
        return Math.max(MIN_VOLUME, Math.min(MAX_VOLUME, volume));
    }

    public static int load(Context context, int channel) {
        MidiSettingsUtils.checkChannel(channel);
        int saved = preferences(context).getInt(key(channel), DEFAULT_VOLUME);
        return normalize(saved);
    }

    public static void save(Context context, int channel, int volume) {
        MidiSettingsUtils.checkChannel(channel);
        preferences(context).edit().putInt(key(channel), normalize(volume)).apply();
    }

    private static SharedPreferences preferences(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
    }

    private static String key(int channel) {
        return "channel_" + channel;
    }
}
