package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executor;

/** Owns the state of the 16 independent MIDI channel strips. */
public final class TrackManager {
    public interface Engine {
        int loadSoundFont(int channel, String path);
        boolean selectPreset(int channel, int bank, int program);
        default int getBank(int channel) { return 0; }
        default int getProgram(int channel) { return 0; }
        void setEnabled(int channel, boolean enabled);
        void setActiveChannel(int channel);
    }

    private final Track[] tracks = new Track[16];
    private final Engine engine;
    private final SharedPreferences preferences;
    private final InstrumentPartStore instrumentPartStore;
    private final MidiRoutingStore midiRoutingStore;
    private final int[] loadGeneration = new int[16];
    private int activeChannel;
    private volatile int restoreFailureCount;

    public TrackManager(Context context, Engine engine) {
        this.engine = engine;
        this.preferences = context.getApplicationContext()
                .getSharedPreferences("track_state", Context.MODE_PRIVATE);
        this.instrumentPartStore = new InstrumentPartStore(context);
        this.midiRoutingStore = new MidiRoutingStore(context, instrumentPartStore);
        for (int i = 0; i < tracks.length; i++) tracks[i] = new Track(i);
        activeChannel = Math.max(0, Math.min(15, preferences.getInt("active_channel", 0)));
    }

    /** Restores persisted SoundFonts away from the UI thread and always completes. */
    public void restoreAsync(Executor executor, Runnable completion) {
        restoreAsync(executor, completion, true);
    }

    /**
     * Rebuilds the Java track model. Native SoundFonts are loaded only when the
     * engine was newly initialized; an already-running service keeps its live state.
     */
    public void restoreAsync(Executor executor, Runnable completion, boolean restoreNativeState) {
        executor.execute(() -> {
            int failures = 0;
            try {
                for (int channel = 0; channel < tracks.length; channel++) {
                    String path = preferences.getString("track_" + channel + "_path", null);
                    String name = preferences.getString("track_" + channel + "_name", null);
                    int bank = preferences.getInt("track_" + channel + "_bank", 0);
                    int program = preferences.getInt("track_" + channel + "_program", 0);
                    String presetName = preferences.getString("track_" + channel + "_preset_name", null);
                    boolean enabled = preferences.getBoolean("track_" + channel + "_enabled", true);

                    if (path != null && !path.isEmpty()) {
                        try {
                            if (new File(path).isFile()) {
                                if (restoreNativeState) {
                                    int loaded = engine.loadSoundFont(channel, path);
                                    if (loaded >= 0) {
                                        boolean presetSelected = engine.selectPreset(channel, bank, program);
                                        if (!presetSelected) {
                                            bank = engine.getBank(channel);
                                            program = engine.getProgram(channel);
                                            presetSelected = bank >= 0 && bank <= 16383
                                                    && program >= 0 && program <= 127;
                                            if (presetSelected) {
                                                presetName = "Preset " + program;
                                                preferences.edit()
                                                        .putInt("track_" + channel + "_bank", bank)
                                                        .putInt("track_" + channel + "_program", program)
                                                        .putString("track_" + channel + "_preset_name", presetName)
                                                        .apply();
                                                failures++;
                                            }
                                        }
                                        if (presetSelected) {
                                            synchronized (this) {
                                                tracks[channel].setSoundFont(path,
                                                        name == null ? new File(path).getName() : name);
                                                tracks[channel].setPreset(bank, program,
                                                        presetName == null ? "Preset " + program : presetName);
                                            }
                                        } else {
                                            failures++;
                                        }
                                    } else {
                                        failures++;
                                    }
                                } else if (bank >= 0 && bank <= 16383
                                        && program >= 0 && program <= 127) {
                                    synchronized (this) {
                                        tracks[channel].setSoundFont(path,
                                                name == null ? new File(path).getName() : name);
                                        tracks[channel].setPreset(bank, program,
                                                presetName == null ? "Preset " + program : presetName);
                                    }
                                } else {
                                    failures++;
                                }
                            } else {
                                failures++;
                            }
                        } catch (RuntimeException error) {
                            failures++;
                        }
                    }

                    synchronized (this) {
                        tracks[channel].setEnabled(enabled);
                    }
                    if (restoreNativeState) {
                        try {
                            engine.setEnabled(channel, enabled);
                        } catch (RuntimeException error) {
                            failures++;
                        }
                    }
                }
            } finally {
                if (restoreNativeState) {
                    try {
                        engine.setActiveChannel(getActiveChannel());
                    } catch (RuntimeException error) {
                        failures++;
                    }
                }
                restoreFailureCount = failures;
                if (completion != null) completion.run();
            }
        });
    }

    public int getRestoreFailureCount() {
        return restoreFailureCount;
    }

    public InstrumentPartStore getInstrumentPartStore() {
        return instrumentPartStore;
    }

    public MidiRoutingStore getMidiRoutingStore() {
        return midiRoutingStore;
    }

    public synchronized Track get(int channel) {
        MidiSettingsUtils.checkChannel(channel);
        return tracks[channel];
    }

    public synchronized List<Track> getAll() {
        List<Track> result = new ArrayList<>(16);
        Collections.addAll(result, tracks);
        return Collections.unmodifiableList(result);
    }

    public synchronized int getActiveChannel() {
        return activeChannel;
    }

    public void select(int channel) {
        MidiSettingsUtils.checkChannel(channel);
        synchronized (this) {
            activeChannel = channel;
            preferences.edit().putInt("active_channel", channel).apply();
        }
        engine.setActiveChannel(channel);
    }

    /** Serializes file loading against library deletion without holding the track monitor. */
    public boolean loadSoundFont(int channel, String path, String displayName) {
        synchronized (SoundFontOperationLock.LOCK) {
            MidiSettingsUtils.checkChannel(channel);
            if (path == null || path.trim().isEmpty() || !new File(path).isFile()) return false;

            final int generation;
            synchronized (this) {
                generation = ++loadGeneration[channel];
            }

            int loadedId = engine.loadSoundFont(channel, path);
            if (loadedId < 0) return false;

            int bank = engine.getBank(channel);
            int program = engine.getProgram(channel);
            if (bank < 0 || bank > 16383 || program < 0 || program > 127) return false;

            boolean enabled;
            synchronized (this) {
                if (generation != loadGeneration[channel]) return false;
                tracks[channel].setSoundFont(path, displayName);
                tracks[channel].setPreset(bank, program, null);
                // Replacing the SoundFont must not silently unmute a channel.
                enabled = tracks[channel].isEnabled();
                preferences.edit()
                        .putString("track_" + channel + "_path", path)
                        .putString("track_" + channel + "_name", displayName)
                        .putInt("track_" + channel + "_bank", bank)
                        .putInt("track_" + channel + "_program", program)
                        .remove("track_" + channel + "_preset_name")
                        .putBoolean("track_" + channel + "_enabled", enabled)
                        .apply();
            }
            syncInstrumentPart(channel, path, displayName, bank, program, enabled);
            // Native loading preserves the previous mute state. Do not issue a second
            // native call here: it could race with a user mute operation.
            return true;
        }
    }

    public void updatePreset(int channel, int bank, int program, String name) {
        MidiSettingsUtils.checkChannel(channel);
        synchronized (this) {
            tracks[channel].setPreset(bank, program, name);
            preferences.edit().putInt("track_" + channel + "_bank", bank)
                    .putInt("track_" + channel + "_program", program)
                    .putString("track_" + channel + "_preset_name", name).apply();
            Track track = tracks[channel];
            if (track.hasSoundFont()) syncInstrumentPart(channel, track.getSoundFontPath(),
                    track.getSoundFontName(), bank, program, track.isEnabled());
        }
    }

    /** Updates persisted track state only when an external Program Change was applied. */
    public synchronized boolean updatePresetFromMidi(int channel, int bank, int program, String name) {
        MidiSettingsUtils.checkChannel(channel);
        Track track = tracks[channel];
        if (!track.hasSoundFont()
                || (track.getBank() == bank && track.getProgram() == program)) {
            return false;
        }
        track.setPreset(bank, program, name);
        syncInstrumentPart(channel, track.getSoundFontPath(), track.getSoundFontName(),
                bank, program, track.isEnabled());
        preferences.edit().putInt("track_" + channel + "_bank", bank)
                .putInt("track_" + channel + "_program", program)
                .putString("track_" + channel + "_preset_name", name).apply();
        return true;
    }

    public void setEnabled(int channel, boolean enabled) {
        MidiSettingsUtils.checkChannel(channel);
        synchronized (this) {
            tracks[channel].setEnabled(enabled);
            preferences.edit()
                    .putBoolean("track_" + channel + "_enabled", enabled)
                    .apply();
        }
        engine.setEnabled(channel, enabled);
        Track track = get(channel);
        if (track.hasSoundFont()) syncInstrumentPart(channel, track.getSoundFontPath(),
                track.getSoundFontName(), track.getBank(), track.getProgram(), enabled);
    }

    private static List<Integer> defaultForwardedControllers() {
        List<Integer> controllers = new ArrayList<>();
        for (int cc = 0; cc <= 127; cc++) {
            if (cc < 102 || cc > 117) controllers.add(cc);
        }
        return Collections.unmodifiableList(controllers);
    }

    private void syncInstrumentPart(int channel, String path, String name, int bank,
                                    int program, boolean enabled) {
        String id = "legacy-channel-" + channel;
        String partName = name == null || name.trim().isEmpty() ? "Canal " + (channel + 1) : name;
        InstrumentPart previous = instrumentPartStore.get(id);
        boolean acceptProgramChange = previous == null || previous.acceptsProgramChange();
        List<Integer> forwardedControllers = previous == null
                ? defaultForwardedControllers() : previous.getForwardedControllers();
        List<Integer> inputChannels = previous == null
                ? Collections.singletonList(channel) : previous.getInputChannels();
        InstrumentPart part = new InstrumentPart(id, partName, path, name, bank, program,
                enabled, inputChannels, acceptProgramChange, forwardedControllers);
        if (!instrumentPartStore.save(part)) return;
        // Only a newly created legacy part receives the default 1:1 route.
        // Existing user routing (including an intentionally unassigned part)
        // must survive preset, SoundFont and mute-state updates.
        if (previous == null) {
            List<String> ids = new ArrayList<>(midiRoutingStore.getPartIdsForInput(channel));
            if (!ids.contains(id)) ids.add(id);
            midiRoutingStore.setRoute(channel, ids);
        }
    }
}