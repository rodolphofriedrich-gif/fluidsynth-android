package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.content.SharedPreferences;

/** Persistência das quatro rotas da matriz de modulação por canal MIDI. */
public final class Cs80ModulationMatrixStore {
    public static final int ROUTE_COUNT = 4;
    public static final int VALUE_COUNT = ROUTE_COUNT * 3;
    private static final String PREFS = "cs80_modulation_matrix_v1";
    private static final int[] SOURCES = {0, 1, 2, 3, 4, 101, 102, 104, 111, 174};

    private Cs80ModulationMatrixStore() {}

    public static float[] defaults() {
        return new float[VALUE_COUNT];
    }

    public static float[] load(Context context, int channel) {
        check(channel);
        SharedPreferences prefs = prefs(context);
        float[] values = defaults();
        for (int route = 0; route < ROUTE_COUNT; route++) {
            int offset = route * 3;
            values[offset] = prefs.getBoolean(key(channel, route, "enabled"), false) ? 1f : 0f;
            values[offset + 1] = clampSource(prefs.getInt(key(channel, route, "source"), 0));
            values[offset + 2] = clampAmount(prefs.getFloat(key(channel, route, "amount"), 0f));
        }
        return values;
    }

    public static void save(Context context, int channel, float[] values) {
        check(channel);
        if (values == null || values.length < VALUE_COUNT) {
            throw new IllegalArgumentException("Matriz de modulação incompleta");
        }
        SharedPreferences.Editor editor = prefs(context).edit();
        for (int route = 0; route < ROUTE_COUNT; route++) {
            int offset = route * 3;
            editor.putBoolean(key(channel, route, "enabled"), values[offset] >= 0.5f);
            editor.putInt(key(channel, route, "source"), (int) clampSource(values[offset + 1]));
            editor.putFloat(key(channel, route, "amount"), clampAmount(values[offset + 2]));
        }
        editor.apply();
    }

    public static float clampSource(float source) {
        int value = Math.round(source);
        for (int allowed : SOURCES) if (allowed == value) return value;
        return 0f;
    }

    public static float clampAmount(float amount) {
        if (Float.isNaN(amount) || Float.isInfinite(amount)) return 0f;
        return Math.max(-100f, Math.min(100f, amount));
    }

    private static String key(int channel, int route, String field) {
        return "channel_" + channel + "_route_" + route + "_" + field;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static void check(int channel) {
        if (channel < 0 || channel >= 16) throw new IllegalArgumentException("Canal MIDI inválido: " + channel);
    }
}
