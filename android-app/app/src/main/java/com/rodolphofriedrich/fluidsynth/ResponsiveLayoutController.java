package com.rodolphofriedrich.fluidsynth;

import android.app.Activity;
import android.content.res.Configuration;
import android.view.View;

/** Reaplica os ajustes responsivos quando a configuração da tela muda. */
final class ResponsiveLayoutController {
    private final Activity activity;
    private final MidiScreen midiScreen;
    private final TimbreScreen timbreScreen;
    private final EffectsScreen effectsScreen;
    private final EffectsWorkspaceController effectsWorkspaceController;

    ResponsiveLayoutController(Activity activity, MidiScreen midiScreen,
            TimbreScreen timbreScreen, EffectsScreen effectsScreen,
            EffectsWorkspaceController effectsWorkspaceController) {
        if (activity == null || midiScreen == null || timbreScreen == null
                || effectsScreen == null || effectsWorkspaceController == null) {
            throw new IllegalArgumentException("Dependências do layout responsivo são obrigatórias");
        }
        this.activity = activity;
        this.midiScreen = midiScreen;
        this.timbreScreen = timbreScreen;
        this.effectsScreen = effectsScreen;
        this.effectsWorkspaceController = effectsWorkspaceController;
    }

    void onConfigurationChanged(Configuration configuration) {
        if (configuration == null) return;

        // Recalcula as grades e os painéis que dependem da orientação ou largura.
        midiScreen.updateTrackGridOrientation(configuration);
        timbreScreen.onConfigurationChanged(configuration);
        effectsScreen.onConfigurationChanged(configuration);
        effectsWorkspaceController.onConfigurationChanged();

        // Mantém a folha SoundFont aberta e adapta seu formato à nova tela.
        ChannelInstrumentSheet.onConfigurationChanged(activity);

        View decor = activity.getWindow().getDecorView();
        decor.requestLayout();
        decor.requestApplyInsets();
    }
}
