package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Persists input-channel fan-out independently from instrument-part definitions. */
public final class MidiRoutingStore {
    private static final String PREFS = "midi_routing_v1";
    private static final String KEY_ROUTES = "routes_json";
    private final SharedPreferences preferences;

    public MidiRoutingStore(Context context, InstrumentPartStore parts) {
        preferences = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (!preferences.contains(KEY_ROUTES)) migratePartAssignments(parts);
    }

    public synchronized List<MidiInputRoute> getAll() {
        List<MidiInputRoute> routes = readAll();
        return routes == null ? Collections.emptyList() : Collections.unmodifiableList(routes);
    }

    private List<MidiInputRoute> readAll() {
        try {
            JSONArray array = new JSONArray(preferences.getString(KEY_ROUTES, "[]"));
            List<MidiInputRoute> routes = new ArrayList<>();
            boolean[] seenInputs = new boolean[16];
            for (int i = 0; i < array.length(); i++) {
                JSONObject item = array.getJSONObject(i);
                int input = item.getInt("inputChannel");
                if (input < 0 || input > 15 || seenInputs[input])
                    throw new IllegalArgumentException("Canal de entrada duplicado ou inválido");
                seenInputs[input] = true;
                JSONArray ids = item.optJSONArray("partIds");
                List<String> partIds = new ArrayList<>();
                if (ids != null) for (int j = 0; j < ids.length(); j++) partIds.add(ids.getString(j));
                routes.add(new MidiInputRoute(input, partIds));
            }
            return routes;
        } catch (JSONException | IllegalArgumentException error) {
            // Keep malformed route data intact; callers may read an empty snapshot,
            // but writes are blocked until the stored data is repaired.
            return null;
        }
    }

    public synchronized List<String> getPartIdsForInput(int inputChannel) {
        if (inputChannel < 0 || inputChannel > 15)
            throw new IllegalArgumentException("Canal MIDI inválido: " + inputChannel);
        for (MidiInputRoute route : getAll())
            if (route.getInputChannel() == inputChannel) return route.getPartIds();
        return Collections.emptyList();
    }

    public synchronized boolean setRoute(int inputChannel, List<String> partIds) {
        MidiInputRoute replacement = new MidiInputRoute(inputChannel, partIds);
        List<MidiInputRoute> existing = readAll();
        if (existing == null) return false;
        List<MidiInputRoute> routes = new ArrayList<>(existing);
        boolean found = false;
        for (int i = 0; i < routes.size(); i++) {
            if (routes.get(i).getInputChannel() == inputChannel) {
                routes.set(i, replacement);
                found = true;
                break;
            }
        }
        if (!found) routes.add(replacement);
        return write(routes);
    }

    public synchronized boolean removePart(String partId) {
        if (partId == null) return false;
        List<MidiInputRoute> existing = readAll();
        if (existing == null) return false;
        List<MidiInputRoute> updated = new ArrayList<>();
        boolean changed = false;
        for (MidiInputRoute route : existing) {
            List<String> ids = new ArrayList<>(route.getPartIds());
            changed |= ids.remove(partId);
            updated.add(new MidiInputRoute(route.getInputChannel(), ids));
        }
        return changed && write(updated);
    }

    private void migratePartAssignments(InstrumentPartStore parts) {
        List<MidiInputRoute> routes = new ArrayList<>();
        for (InstrumentPart part : parts.getAll()) {
            for (Integer channel : part.getInputChannels()) {
                List<String> ids = new ArrayList<>();
                for (MidiInputRoute existing : routes)
                    if (existing.getInputChannel() == channel) ids.addAll(existing.getPartIds());
                if (!ids.contains(part.getId())) ids.add(part.getId());
                boolean replaced = false;
                for (int i = 0; i < routes.size(); i++) {
                    if (routes.get(i).getInputChannel() == channel) {
                        routes.set(i, new MidiInputRoute(channel, ids));
                        replaced = true;
                        break;
                    }
                }
                if (!replaced) routes.add(new MidiInputRoute(channel, ids));
            }
        }
        write(routes);
    }

    private boolean write(List<MidiInputRoute> routes) {
        JSONArray array = new JSONArray();
        try {
            for (MidiInputRoute route : routes) {
                JSONObject item = new JSONObject();
                item.put("inputChannel", route.getInputChannel());
                JSONArray ids = new JSONArray();
                for (String id : route.getPartIds()) ids.put(id);
                item.put("partIds", ids);
                array.put(item);
            }
            return preferences.edit().putString(KEY_ROUTES, array.toString()).commit();
        } catch (JSONException error) {
            return false;
        }
    }
}
