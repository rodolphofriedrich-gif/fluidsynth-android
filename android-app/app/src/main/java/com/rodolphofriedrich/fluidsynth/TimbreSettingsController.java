package com.rodolphofriedrich.fluidsynth;

import android.content.Context;

/**
 * Coordena os parâmetros de timbre por canal, mantendo persistência e aplicação
 * ao motor fora da Activity. Não altera a implementação nativa do áudio.
 */
final class TimbreSettingsController implements TimbreScreen.Listener {
    interface EngineState {
        boolean isInitialized();
    }

    interface StatusListener {
        void onStatus(String message);
    }

    private final Context context;
    private final NativeBridge nativeBridge;
    private final EngineState engineState;
    private final StatusListener statusListener;

    TimbreSettingsController(Context context, NativeBridge nativeBridge,
            EngineState engineState, StatusListener statusListener) {
        this.context = context.getApplicationContext();
        this.nativeBridge = nativeBridge;
        this.engineState = engineState;
        this.statusListener = statusListener;
    }

    /** Restaura os parâmetros persistidos de um canal após a inicialização do motor. */
    void restoreChannel(int channel) {
        MidiSettingsUtils.checkChannel(channel);
        nativeBridge.nativeSetTrackTuning(channel,
                SampleTuningSettingsStore.loadCoarse(context, channel),
                SampleTuningSettingsStore.loadFine(context, channel));
        // Do not send UI fallback values to FluidSynth: set_gen is additive and
        // the unmodified SoundFont envelope must remain in control by default.
        if (TimbreFilterAdsrSettingsStore.hasSaved(context, channel)) {
            nativeBridge.nativeSetTrackFilterAdsr(channel,
                    TimbreFilterAdsrSettingsStore.load(context, channel, "cutoff",
                            TimbreFilterAdsrSettingsStore.DEFAULT_CUTOFF_HZ),
                    TimbreFilterAdsrSettingsStore.load(context, channel, "resonance",
                            TimbreFilterAdsrSettingsStore.DEFAULT_RESONANCE),
                    TimbreFilterAdsrSettingsStore.load(context, channel, "attack",
                            TimbreFilterAdsrSettingsStore.DEFAULT_ATTACK_SECONDS),
                    TimbreFilterAdsrSettingsStore.load(context, channel, "decay",
                            TimbreFilterAdsrSettingsStore.DEFAULT_DECAY_SECONDS),
                    TimbreFilterAdsrSettingsStore.load(context, channel, "sustain",
                            TimbreFilterAdsrSettingsStore.DEFAULT_SUSTAIN_PERCENT),
                    TimbreFilterAdsrSettingsStore.load(context, channel, "release",
                            TimbreFilterAdsrSettingsStore.DEFAULT_RELEASE_SECONDS));
        }
        nativeBridge.nativeSetTrackLfo(channel,
                TimbreLfoSettingsStore.loadRate(context, channel),
                TimbreLfoSettingsStore.loadDepth(context, channel));
        nativeBridge.nativeSetTrackEffectSends(channel,
                TimbreEffectSendSettingsStore.loadReverb(context, channel),
                TimbreEffectSendSettingsStore.loadChorus(context, channel));
        if (Cs80TimbreSettingsStore.hasSaved(context, channel)) {
            nativeBridge.nativeSetTrackCs80(channel, Cs80TimbreSettingsStore.load(context, channel));
        }
    }

    @Override public void onSampleTuningChanged(int channel, int coarseSemitones,
            int fineCents, boolean tracking) {
        if (engineState.isInitialized()) {
            nativeBridge.nativeSetTrackTuning(channel, coarseSemitones, fineCents);
        }
        if (!tracking) {
            SampleTuningSettingsStore.save(context, channel, coarseSemitones, fineCents);
            statusListener.onStatus("Canal " + (channel + 1) + ": afinação salva.");
        }
    }

    @Override public void onFilterAdsrChanged(int channel, float cutoff, float resonance,
            float attack, float decay, float sustain, float release, boolean tracking) {
        if (engineState.isInitialized()) {
            nativeBridge.nativeSetTrackFilterAdsr(channel, cutoff, resonance,
                    attack, decay, sustain, release);
        }
        if (!tracking) {
            TimbreFilterAdsrSettingsStore.save(context, channel, cutoff, resonance,
                    attack, decay, sustain, release);
            statusListener.onStatus("Canal " + (channel + 1) + ": filtro e envelope salvos.");
        }
    }

    @Override public void onLfoChanged(int channel, float rateHz, float depthCents,
            boolean tracking) {
        if (engineState.isInitialized()) {
            nativeBridge.nativeSetTrackLfo(channel, rateHz, depthCents);
        }
        if (!tracking) {
            TimbreLfoSettingsStore.save(context, channel, rateHz, depthCents);
            statusListener.onStatus("Canal " + (channel + 1) + ": LFO salvo.");
        }
    }

    @Override public void onEffectSendsChanged(int channel, int reverbSend,
            int chorusSend, boolean tracking) {
        if (engineState.isInitialized()) {
            nativeBridge.nativeSetTrackEffectSends(channel, reverbSend, chorusSend);
        }
        if (!tracking) {
            TimbreEffectSendSettingsStore.save(context, channel, reverbSend, chorusSend);
            statusListener.onStatus("Canal " + (channel + 1) + ": envios de efeitos salvos.");
        }
    }

    @Override public void onCs80SettingsChanged(int channel, float[] values, boolean tracking) {
        if (engineState.isInitialized()) {
            nativeBridge.nativeSetTrackCs80(channel, values);
        }
        if (!tracking) {
            Cs80TimbreSettingsStore.save(context, channel, values);
            statusListener.onStatus("Canal " + (channel + 1) + ": síntese avançada salva.");
        }
    }
}
