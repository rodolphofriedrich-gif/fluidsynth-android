package com.rodolphofriedrich.fluidsynth;

/** Regras de breakpoint do mixer para bancos de oito canais. */
public final class MixerGridLayoutPolicy {
    private MixerGridLayoutPolicy() {}

    public static int columnCount(boolean landscape, int widthDp) {
        if (landscape && widthDp >= 1000) return 8;
        if (landscape && widthDp >= 600) return 4;
        if (!landscape && widthDp < 600) return 1;
        return 2;
    }

    public static boolean fillsAvailableHeight(boolean landscape, int widthDp) {
        return landscape && widthDp >= 1000;
    }

    public static int minimumStripHeightDp(boolean landscape, int widthDp) {
        return fillsAvailableHeight(landscape, widthDp) ? 0 : 360;
    }

    public static int minimumFaderHeightDp(boolean landscape, int widthDp) {
        return fillsAvailableHeight(landscape, widthDp) ? 0 : 120;
    }
}
