package com.rodolphofriedrich.fluidsynth;

/** Regras de navegação entre FX globais e controles MIDI por canal. */
final class EffectsTabPolicy {
    static final int FX_GLOBAL = 0;
    static final int MIDI = 1;
    static final int TAB_COUNT = 2;

    private EffectsTabPolicy() {}

    static boolean isEffectPageVisible(int effect, int selectedTab) {
        return effect >= 0 && effect <= 1 && selectedTab == FX_GLOBAL;
    }

    static boolean isMidiPageVisible(int selectedTab) {
        return selectedTab == MIDI;
    }

    static boolean isTabSelected(int tab, int selectedTab) {
        return tab >= FX_GLOBAL && tab < TAB_COUNT && tab == selectedTab;
    }

    static boolean shouldReleaseMidiSustain(int selectedTab) {
        return selectedTab != MIDI;
    }
}
