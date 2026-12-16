package com.rodolphofriedrich.fluidsynth;

/** Regras de navegação entre as páginas do painel de processamento de áudio. */
final class EffectsTabPolicy {
    static final int REVERB = 0;
    static final int CHORUS = 1;
    static final int MIDI = 2;
    static final int TIMBRE_EDITOR = 3;
    static final int TAB_COUNT = 4;

    private EffectsTabPolicy() {}

    static boolean isEffectPageVisible(int effect, int selectedTab) {
        return (effect == REVERB || effect == CHORUS) && selectedTab == effect;
    }

    static boolean isMidiPageVisible(int selectedTab) {
        return selectedTab == MIDI;
    }

    static boolean isChannelEditorVisible(int selectedTab) {
        return selectedTab == TIMBRE_EDITOR;
    }

    static boolean isTabSelected(int tab, int selectedTab) {
        return tab >= REVERB && tab < TAB_COUNT && tab == selectedTab;
    }

    static boolean shouldReleaseMidiSustain(int selectedTab) {
        return selectedTab != MIDI;
    }
}
