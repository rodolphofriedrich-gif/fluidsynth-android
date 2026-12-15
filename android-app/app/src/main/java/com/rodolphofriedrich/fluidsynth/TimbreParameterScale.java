package com.rodolphofriedrich.fluidsynth;

/** Conversões normalizadas usadas pelos controles do editor de timbre. */
public final class TimbreParameterScale {
    private TimbreParameterScale() {}

    public static float clampNormalized(float value) {
        if (Float.isNaN(value) || value == Float.NEGATIVE_INFINITY) return 0f;
        if (value == Float.POSITIVE_INFINITY) return 1f;
        return Math.max(0f, Math.min(1f, value));
    }

    public static float toNormalizedLinear(float value, float min, float max) {
        if (!validRange(min, max)) return 0f;
        float safe = clamp(value, min, max);
        return clampNormalized((safe - min) / (max - min));
    }

    public static float fromNormalizedLinear(float normalized, float min, float max) {
        if (!validRange(min, max)) return min;
        return min + (max - min) * clampNormalized(normalized);
    }

    public static float toNormalizedLog(float value, float min, float max) {
        if (!validLogRange(min, max)) return 0f;
        float safe = clamp(value, min, max);
        return clampNormalized((float) (Math.log(safe / min) / Math.log(max / min)));
    }

    public static float fromNormalizedLog(float normalized, float min, float max) {
        if (!validLogRange(min, max)) return min;
        return (float) (min * Math.pow(max / min, clampNormalized(normalized)));
    }

    private static float clamp(float value, float min, float max) {
        if (Float.isNaN(value)) return min;
        if (value == Float.POSITIVE_INFINITY) return max;
        if (value == Float.NEGATIVE_INFINITY) return min;
        return Math.max(min, Math.min(max, value));
    }

    private static boolean validRange(float min, float max) {
        return !Float.isNaN(min) && !Float.isNaN(max)
                && !Float.isInfinite(min) && !Float.isInfinite(max) && max > min;
    }

    private static boolean validLogRange(float min, float max) {
        return validRange(min, max) && min > 0f;
    }
}
