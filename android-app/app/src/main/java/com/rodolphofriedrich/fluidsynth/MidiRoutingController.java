package com.rodolphofriedrich.fluidsynth;

import android.app.Activity;
import android.content.Context;
import java.lang.ref.WeakReference;

/** Configures MIDI routing while keeping Activity callbacks weakly attached. */
final class MidiRoutingController {
    private interface UiCallback { void invoke(Listener target); }

    interface Listener {
        void onPresetChanged();
        void onMidiActivity(int channel);
    }

    private final Context appContext;
    private final NativeBridge nativeBridge;
    private final TrackManager trackManager;
    private final InstrumentPartStore instrumentPartStore;
    private final MidiRoutingStore midiRoutingStore;
    private WeakReference<Activity> activity = new WeakReference<>(null);
    private WeakReference<Listener> listener = new WeakReference<>(null);

    MidiRoutingController(Activity activity, NativeBridge nativeBridge,
            TrackManager trackManager, InstrumentPartStore instrumentPartStore,
            MidiRoutingStore midiRoutingStore, Listener listener) {
        if (activity == null || nativeBridge == null || trackManager == null
                || instrumentPartStore == null || midiRoutingStore == null || listener == null) {
            throw new IllegalArgumentException("Dependências do roteamento MIDI são obrigatórias");
        }
        appContext = activity.getApplicationContext();
        this.nativeBridge = nativeBridge;
        this.trackManager = trackManager;
        this.instrumentPartStore = instrumentPartStore;
        this.midiRoutingStore = midiRoutingStore;
        attach(activity, listener);
    }

    void attach(Activity host, Listener callbacks) {
        activity = new WeakReference<>(host);
        listener = new WeakReference<>(callbacks);
    }

    void detach(Activity expected) {
        if (expected == null || activity.get() == expected) {
            activity.clear();
            listener.clear();
        }
    }

    MidiRouter createRouter() {
        MidiRouter router = new MidiRouter(nativeBridge, (channel, bank, program) -> {
            String fallback = appContext.getString(R.string.midi_program_fallback, program + 1);
            if (trackManager.updatePresetFromMidi(channel, bank, program, fallback)) {
                dispatchUi(callback -> callback.onPresetChanged());
            }
        });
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
            router.setVelocityCurve(channel, VelocityCurveSettingsStore.load(appContext, channel));
        }
        router.setActivityListener((channel, command) ->
                dispatchUi(callback -> callback.onMidiActivity(channel)));
        return router;
    }

    private void dispatchUi(UiCallback callback) {
        Activity host = activity.get();
        if (host == null || host.isFinishing() || host.isDestroyed()) return;
        host.runOnUiThread(() -> {
            Activity current = activity.get();
            Listener target = listener.get();
            if (current != null && !current.isFinishing() && !current.isDestroyed()
                    && target != null) callback.invoke(target);
        });
    }
}
