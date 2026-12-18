package com.rodolphofriedrich.fluidsynth;

import android.content.Context;

/** Creates the persisted channel and SoundFont state before MIDI routing is initialized. */
final class TrackStateInitializationController {
    static final class State {
        final SoundFontManager soundFontManager;
        final SoundFontLibraryStore soundFontLibraryStore;
        final TrackManager trackManager;
        final InstrumentPartStore instrumentPartStore;
        final MidiRoutingStore midiRoutingStore;

        State(SoundFontManager soundFontManager,
                SoundFontLibraryStore soundFontLibraryStore,
                TrackManager trackManager) {
            this.soundFontManager = soundFontManager;
            this.soundFontLibraryStore = soundFontLibraryStore;
            this.trackManager = trackManager;
            this.instrumentPartStore = trackManager.getInstrumentPartStore();
            this.midiRoutingStore = trackManager.getMidiRoutingStore();
        }
    }

    private final Context context;
    private final NativeBridge nativeBridge;

    TrackStateInitializationController(Context context, NativeBridge nativeBridge) {
        if (context == null || nativeBridge == null) {
            throw new IllegalArgumentException("Contexto e ponte nativa são obrigatórios");
        }
        this.context = context.getApplicationContext();
        this.nativeBridge = nativeBridge;
    }

    State initialize() {
        SoundFontManager soundFontManager = new SoundFontManager(context);
        SoundFontLibraryStore soundFontLibraryStore =
                new SoundFontLibraryStore(context, soundFontManager);
        TrackManager trackManager = new TrackManager(context, new TrackManager.Engine() {
            @Override public int loadSoundFont(int channel, String path) {
                int id = nativeBridge.nativeLoadTrack(channel, path);
                if (id >= 0) {
                    nativeBridge.nativeSetTrackCs80(channel,
                            Cs80TimbreSettingsStore.load(context, channel));
                }
                return id;
            }

            @Override public boolean selectPreset(int channel, int bank, int program) {
                return nativeBridge.nativeSelectTrackPreset(channel, bank, program);
            }

            @Override public int getBank(int channel) {
                return nativeBridge.nativeGetTrackBank(channel);
            }

            @Override public int getProgram(int channel) {
                return nativeBridge.nativeGetTrackProgram(channel);
            }

            @Override public void setEnabled(int channel, boolean enabled) {
                nativeBridge.nativeSetTrackEnabled(channel, enabled);
            }

            @Override public void setActiveChannel(int channel) {
                nativeBridge.nativeSetActiveTrack(channel);
            }
        });
        return new State(soundFontManager, soundFontLibraryStore, trackManager);
    }
}
