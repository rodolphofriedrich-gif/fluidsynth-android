package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Tracks which imported SoundFonts are available for new instrument selections. */
public final class SoundFontLibraryStore {
    private final File directory;
    private final SharedPreferences preferences;
    private final SoundFontManager soundFontManager;

    public SoundFontLibraryStore(Context context, SoundFontManager soundFontManager) {
        Context appContext = context.getApplicationContext();
        this.directory = new File(appContext.getFilesDir(), "soundfonts");
        this.preferences = appContext.getSharedPreferences(
                "soundfont_library_state", Context.MODE_PRIVATE);
        this.soundFontManager = soundFontManager;
    }

    public List<File> getLibraries() {
        synchronized (SoundFontOperationLock.LOCK) {
            File[] files = directory.listFiles((dir, name) ->
                    name.toLowerCase(java.util.Locale.ROOT).endsWith(".sf2"));
            List<File> result = new ArrayList<>();
            if (files != null) {
                for (File file : files) {
                    if (file.isFile()) result.add(file);
                }
            }
            Collections.sort(result, (left, right) -> String.CASE_INSENSITIVE_ORDER.compare(
                    soundFontManager.getDisplayName(left), soundFontManager.getDisplayName(right)));
            return Collections.unmodifiableList(result);
        }
    }

    /** Newly imported libraries are enabled by default. */
    public boolean isEnabled(File library) {
        if (library == null) return false;
        synchronized (SoundFontOperationLock.LOCK) {
            return library.isFile() && preferences.getBoolean(preferenceKey(library), true);
        }
    }

    public void setEnabled(File library, boolean enabled) {
        if (library == null) throw new IllegalArgumentException("Biblioteca inválida");
        synchronized (SoundFontOperationLock.LOCK) {
            if (!library.isFile()) return;
            preferences.edit().putBoolean(preferenceKey(library), enabled).apply();
        }
    }

    public boolean isLibraryInUse(File library, TrackManager tracks) {
        synchronized (SoundFontOperationLock.LOCK) {
            return isLibraryInUseLocked(library, tracks);
        }
    }

    private boolean isLibraryInUseLocked(File library, TrackManager tracks) {
        if (library == null) return false;
        if (tracks == null) return true;

        // Take the TrackManager snapshot first and release its monitor before
        // entering InstrumentPartStore. This avoids reversing the lock order used
        // by TrackManager preset/mute updates.
        java.util.List<Track> trackSnapshot = tracks.getAll();
        InstrumentPartStore partStore = tracks.getInstrumentPartStore();
        // Unknown or incomplete assignment data must never make a library deletable.
        if (partStore == null || !partStore.isReadable()) return true;
        return SoundFontUsagePolicy.isInUse(library, trackSnapshot, partStore.getAll());
    }

    /** Checks assignments and deletes atomically against concurrent SF2 loads. */
    public boolean deleteLibrary(File library, TrackManager tracks) {
        synchronized (SoundFontOperationLock.LOCK) {
            if (library == null || isLibraryInUseLocked(library, tracks) || !library.isFile())
                return false;
            if (!library.delete()) return false;
            preferences.edit().remove(preferenceKey(library)).apply();
            soundFontManager.removeDisplayName(library);
            return true;
        }
    }

    private String preferenceKey(File library) {
        return "enabled_" + library.getName();
    }
}
