package com.rodolphofriedrich.fluidsynth;

import android.content.Context;

/**
 * Encapsula as interações da tela de efeitos globais e dos controles MIDI por canal.
 * Mantém callbacks da interface fora da Activity sem alterar o roteamento MIDI.
 */
final class EffectsInteractionController {
    private final Context context;
    private final NativeBridge nativeBridge;
    private final EffectsScreen effectsScreen;
    private final EffectsSettingsController settingsController;
    private final TrackManager trackManager;
    private final MidiRouter midiRouter;
    private final Object midiSource;

    EffectsInteractionController(Context context, NativeBridge nativeBridge,
            EffectsScreen effectsScreen, EffectsSettingsController settingsController,
            TrackManager trackManager, MidiRouter midiRouter, Object midiSource) {
        this.context = context;
        this.nativeBridge = nativeBridge;
        this.effectsScreen = effectsScreen;
        this.settingsController = settingsController;
        this.trackManager = trackManager;
        this.midiRouter = midiRouter;
        this.midiSource = midiSource;
    }

    void bind() {
        effectsScreen.setListener(new EffectsScreen.Listener() {
            @Override public void onMidiPageSelected() {
                if (trackManager == null) return;
                int channel = trackManager.getActiveChannel();
                effectsScreen.setMidiChannel(channel,
                        ChannelMidiSettingsStore.load(context, channel));
            }

            @Override public void onEffectActive(int effect, boolean active) {
                EffectsSettingsStore.saveActive(context, effect, active);
                if (effect == EffectsScreen.REVERB) {
                    nativeBridge.nativeSetReverbActive(active);
                } else {
                    nativeBridge.nativeSetChorusActive(active);
                }
            }

            @Override public void onParamChanged(int effect, int param, float value) {
                settingsController.apply(effect);
            }

            @Override public void onPresetApplied(int effect) {
                settingsController.apply(effect);
            }
        });

        effectsScreen.setMidiListener(new ChannelMidiEffectsPage.Listener() {
            @Override public void onControlChanged(int channel, int controller, int value) {
                midiRouter.send(midiSource, 0xB0 | channel, controller, value);
            }

            @Override public void onControlCommitted(int channel, int controller, int value) {
                ChannelMidiSettingsStore.save(context, channel, controller, value);
            }

            @Override public void onSustainChanged(int channel, boolean active) {
                midiRouter.send(midiSource, 0xB0 | channel, 64, active ? 127 : 0);
            }

            @Override public void onVelocityCurveChanged(int channel, int curve) {
                midiRouter.setVelocityCurve(channel, curve);
            }
        });
    }
}
