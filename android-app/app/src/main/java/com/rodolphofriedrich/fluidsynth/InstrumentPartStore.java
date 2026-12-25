package com.rodolphofriedrich.fluidsynth;

import android.annotation.SuppressLint;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Persists instrument-part definitions and performs a one-time, non-destructive legacy migration. */
public final class InstrumentPartStore {
    private static final String PREFS = "instrument_parts_v1";
    private static final String KEY_PARTS = "parts_json";
    private static final String KEY_MIGRATED = "legacy_tracks_migrated";
    private final SharedPreferences preferences;

    public InstrumentPartStore(Context context) {
        Context app = context.getApplicationContext();
        preferences = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        synchronized (this) {
            if (!preferences.getBoolean(KEY_MIGRATED, false)) migrateLegacyTracks(app);
            else upgradeLegacyMidiDefaults();
        }
    }

    /** True only when persisted part definitions can be safely inspected. */
    public synchronized boolean isReadable() {
        // readAll() intentionally treats a missing document as an empty list.
        // For deletion safety, however, absence may mean that legacy migration
        // did not finish, so require both the migration marker and stored document.
        return SoundFontUsagePolicy.isReadableSnapshot(
                preferences.getBoolean(KEY_MIGRATED, false),
                preferences.contains(KEY_PARTS),
                readAll() != null);
    }

    public synchronized List<InstrumentPart> getAll() {
        List<InstrumentPart> result = readAll();
        return result == null ? Collections.emptyList() : Collections.unmodifiableList(result);
    }

    public synchronized InstrumentPart get(String id) {
        if (id == null) return null;
        List<InstrumentPart> parts = readAll();
        if (parts == null) return null;
        for (InstrumentPart part : parts) if (id.equals(part.getId())) return part;
        return null;
    }

    public synchronized boolean save(InstrumentPart part) {
        if (part == null) throw new IllegalArgumentException("Parte inválida");
        List<InstrumentPart> parts = readAll();
        if (parts == null) return false;
        boolean replaced = false;
        for (int i = 0; i < parts.size(); i++) {
            if (parts.get(i).getId().equals(part.getId())) {
                parts.set(i, part);
                replaced = true;
                break;
            }
        }
        if (!replaced) parts.add(part);
        return write(parts);
    }

    public synchronized boolean delete(String id) {
        if (id == null) return false;
        List<InstrumentPart> parts = readAll();
        if (parts == null) return false;
        boolean removed = false;
        for (int i = parts.size() - 1; i >= 0; i--) {
            if (id.equals(parts.get(i).getId())) {
                parts.remove(i);
                removed = true;
            }
        }
        return removed && write(parts);
    }

    private List<InstrumentPart> readAll() {
        String json = preferences.getString(KEY_PARTS, "[]");
        try {
            JSONArray array = new JSONArray(json);
            List<InstrumentPart> result = new ArrayList<>();
            for (int i = 0; i < array.length(); i++) result.add(fromJson(array.getJSONObject(i)));
            return result;
        } catch (JSONException | IllegalArgumentException error) {
            // Preserve malformed data: callers may read an empty snapshot, but writes are blocked.
            return null;
        }
    }

    // Synchronous commit is required: the migration marker must never reach disk before its document.
    @SuppressLint("ApplySharedPref")
    private void migrateLegacyTracks(Context context) {
        // Never overwrite a previously created part document, even if the migration
        // marker was not committed by an earlier app version.
        if (preferences.contains(KEY_PARTS)) {
            if (readAll() != null)
                preferences.edit().putBoolean(KEY_MIGRATED, true).commit();
            return;
        }
        SharedPreferences legacy = context.getSharedPreferences("track_state", Context.MODE_PRIVATE);
        List<InstrumentPart> migrated = new ArrayList<>();
        for (int channel = 0; channel < 16; channel++) {
            String path = legacy.getString("track_" + channel + "_path", null);
            if (path == null || path.trim().isEmpty()) continue;
            String name = legacy.getString("track_" + channel + "_name", "SoundFont");
            int bank = clamp(legacy.getInt("track_" + channel + "_bank", 0), 0, 16383);
            int program = clamp(legacy.getInt("track_" + channel + "_program", 0), 0, 127);
            String preset = legacy.getString("track_" + channel + "_preset_name", null);
            boolean enabled = legacy.getBoolean("track_" + channel + "_enabled", true);
            migrated.add(new InstrumentPart("legacy-channel-" + channel,
                    preset == null || preset.trim().isEmpty() ? name : preset,
                    path, name, bank, program, enabled, Collections.singletonList(channel),
                    true, InstrumentPart.defaultForwardedControllers()));
        }
        if (write(migrated)) preferences.edit().putBoolean(KEY_MIGRATED, true).commit();
    }

    private void upgradeLegacyMidiDefaults() {
        List<InstrumentPart> parts = readAll();
        if (parts == null) return;
        boolean changed = false;
        for (int i = 0; i < parts.size(); i++) {
            InstrumentPart part = parts.get(i);
            if (part.getId().startsWith("legacy-channel-")
                    && !part.acceptsProgramChange()
                    && part.getForwardedControllers().equals(java.util.Collections.singletonList(64))) {
                parts.set(i, part.withMidiFilters(true, InstrumentPart.defaultForwardedControllers()));
                changed = true;
            }
        }
        if (changed) write(parts);
    }

    private boolean write(List<InstrumentPart> parts) {
        JSONArray array = new JSONArray();
        try {
            for (InstrumentPart part : parts) array.put(toJson(part));
            return preferences.edit().putString(KEY_PARTS, array.toString()).commit();
        } catch (JSONException error) {
            return false;
        }
    }

    private static JSONObject toJson(InstrumentPart part) throws JSONException {
        JSONObject object = new JSONObject();
        object.put("id", part.getId());
        object.put("name", part.getName());
        object.put("soundFontPath", part.getSoundFontPath());
        object.put("soundFontName", part.getSoundFontName());
        object.put("bank", part.getBank());
        object.put("program", part.getProgram());
        object.put("enabled", part.isEnabled());
        object.put("inputChannels", toArray(part.getInputChannels()));
        object.put("acceptProgramChange", part.acceptsProgramChange());
        object.put("forwardedControllers", toArray(part.getForwardedControllers()));
        return object;
    }

    private static InstrumentPart fromJson(JSONObject object) throws JSONException {
        return new InstrumentPart(object.getString("id"), object.optString("name", "Instrumento"),
                object.optString("soundFontPath", null), object.optString("soundFontName", null),
                object.optInt("bank", 0), object.optInt("program", 0),
                object.optBoolean("enabled", true), fromArray(object.optJSONArray("inputChannels")),
                object.optBoolean("acceptProgramChange", false),
                fromArray(object.optJSONArray("forwardedControllers")));
    }

    private static JSONArray toArray(List<Integer> values) {
        JSONArray array = new JSONArray();
        for (Integer value : values) array.put(value);
        return array;
    }

    private static List<Integer> fromArray(JSONArray array) throws JSONException {
        List<Integer> values = new ArrayList<>();
        if (array != null) for (int i = 0; i < array.length(); i++) values.add(array.getInt(i));
        return values;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
