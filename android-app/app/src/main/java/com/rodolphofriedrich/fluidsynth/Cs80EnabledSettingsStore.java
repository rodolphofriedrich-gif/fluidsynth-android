package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.content.SharedPreferences;

/** Persistência da chave geral de processamento CS-80. */
public final class Cs80EnabledSettingsStore {
    private static final String PREFS = "cs80_global_settings_v1";
    private static final String KEY_ENABLED = "enabled";
    private static final boolean DEFAULT_ENABLED = true;

    private Cs80EnabledSettingsStore() {}

    public static boolean load(Context context) {
        return preferences(context).getBoolean(KEY_ENABLED, DEFAULT_ENABLED);
    }

    public static void save(Context context, boolean enabled) {
        preferences(context).edit().putBoolean(KEY_ENABLED, enabled).apply();
    }

    private static SharedPreferences preferences(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
