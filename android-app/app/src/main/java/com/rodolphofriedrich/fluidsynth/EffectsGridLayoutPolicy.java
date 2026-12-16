package com.rodolphofriedrich.fluidsynth;

/** Política responsiva de colunas para os controles de Reverb e Chorus. */
final class EffectsGridLayoutPolicy {
    static final int TWO_COLUMNS = 2;
    static final int FOUR_COLUMNS = 4;
    static final int FOUR_COLUMN_MIN_WIDTH_DP = 520;

    private EffectsGridLayoutPolicy() {}

    static int columnCount(boolean landscape, int availableWidthDp) {
        return landscape && availableWidthDp >= FOUR_COLUMN_MIN_WIDTH_DP
                ? FOUR_COLUMNS : TWO_COLUMNS;
    }
}
