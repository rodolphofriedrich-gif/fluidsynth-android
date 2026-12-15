package com.rodolphofriedrich.fluidsynth;

import android.app.Activity;

/** Monta e configura o roteador MIDI sem alterar os drivers ou o motor de áudio. */
final class MidiRoutingController {
    interface Listener {
        void onPresetChanged();
        void onMidiActivity(int channel);
    }

    private final Activity activity;
    private final NativeBridge nativeBridge;
    private final TrackManager trackManager;
    private final InstrumentPartStore instrumentPartStore;
    private final MidiRoutingStore midiRoutingStore;
    private final Listener listener;

    MidiRoutingController(Activity activity, NativeBridge nativeBridge,
            TrackManager trackManager, InstrumentPartStore instrumentPartStore,
            MidiRoutingStore midiRoutingStore, Listener listener) {
        if (activity == null || nativeBridge == null || trackManager == null
                || instrumentPartStore == null || midiRoutingStore == null || listener == null) {
            throw new IllegalArgumentException("Dependências do roteamento MIDI são obrigatórias");
        }
        this.activity = activity;
        this.nativeBridge = nativeBridge;
        this.trackManager = trackManager;
        this.instrumentPartStore = instrumentPartStore;
        this.midiRoutingStore = midiRoutingStore;
        this.listener = listener;
    }

    MidiRouter createRouter() {
        MidiRouter router = new MidiRouter(nativeBridge, (channel, bank, program) ->
                activity.runOnUiThread(() -> {
                    if (!activity.isFinishing() && !activity.isDestroyed()
                            && trackManager.updatePresetFromMidi(channel, bank, program,
                                    activity.getString(R.string.midi_program_fallback, program + 1))) {
                        listener.onPresetChanged();
                    }
                }));

        router.setPartRouter(new MidiPartRouter(instrumentPartStore, midiRoutingStore,
                (status, data1, data2) -> nativeBridge.nativeMidiEvent(status, data1, data2),
                part -> {
                    String id = part.getId();
                    if (id == null || !id.startsWith("legacy-channel-")) return -1;
                    try {
                        int channel = Integer.parseInt(id.substring("legacy-channel-".length()));
                        return channel >= 0 && channel < 16 && trackManager.get(channel).hasSoundFont()
                                ? channel : -1;
                    } catch (NumberFormatException ignored) {
                        return -1;
                    }
                }));

        for (int channel = 0; channel < 16; channel++) {
            router.setVelocityCurve(channel, VelocityCurveSettingsStore.load(activity, channel));
        }
        router.setActivityListener((channel, command) ->
                activity.runOnUiThread(() -> {
                    if (!activity.isFinishing() && !activity.isDestroyed()) {
                        listener.onMidiActivity(channel);
                    }
                }));
        return router;
    }
}
