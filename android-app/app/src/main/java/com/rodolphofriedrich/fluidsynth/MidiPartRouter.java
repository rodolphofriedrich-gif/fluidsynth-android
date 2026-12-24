package com.rodolphofriedrich.fluidsynth;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Optional Java-side MIDI fan-out dispatcher. It only addresses existing native
 * channels; channel allocation and native engine expansion are deliberately external.
 */
public final class MidiPartRouter {
    public interface EventSink {
        boolean send(int status, int data1, int data2);
    }

    public interface EngineChannelResolver {
        /** Returns an existing native channel [0..15], or -1 if the part is not allocated. */
        int resolve(InstrumentPart part);
    }

    public interface ProgramChangeListener {
        void onProgramChange(int engineChannel, int program);
    }

    interface SnapshotProvider {
        List<InstrumentPart> getParts();
        List<MidiInputRoute> getRoutes();
    }

    private final SnapshotProvider snapshots;
    private final EventSink sink;
    private final EngineChannelResolver resolver;
    private ProgramChangeListener programChangeListener;
    private final Map<Object, SourceState> sources = new IdentityHashMap<>();
    @SuppressWarnings("unchecked")
    private final List<Target>[] targetsByInput = new List[16];
    private final int[][] owners = new int[16][128];
    private final int[][] pendingOffs = new int[16][128];
    @SuppressWarnings("unchecked")
    private final IdentityHashMap<Object, Integer>[] sustainOwners = new IdentityHashMap[16];
    private boolean closed;

    public MidiPartRouter(InstrumentPartStore parts, MidiRoutingStore routes,
                          EventSink sink, EngineChannelResolver resolver) {
        this(createSnapshotProvider(parts, routes), sink, resolver);
    }

    MidiPartRouter(SnapshotProvider snapshots, EventSink sink, EngineChannelResolver resolver) {
        if (snapshots == null || sink == null || resolver == null)
            throw new IllegalArgumentException("Dependência de roteamento nula");
        this.snapshots = snapshots;
        this.sink = sink;
        this.resolver = resolver;
        for (int i = 0; i < sustainOwners.length; i++) {
            sustainOwners[i] = new IdentityHashMap<>();
            targetsByInput[i] = Collections.emptyList();
        }
        refresh();
    }

    private static SnapshotProvider createSnapshotProvider(
            InstrumentPartStore parts, MidiRoutingStore routes) {
        if (parts == null || routes == null)
            throw new IllegalArgumentException("Dependência de roteamento nula");
        return new SnapshotProvider() {
            @Override public List<InstrumentPart> getParts() { return parts.getAll(); }
            @Override public List<MidiInputRoute> getRoutes() { return routes.getAll(); }
        };
    }

    /** Rebuilds route targets after part state or routing preferences change. */
    public synchronized void refresh() {
        Map<String, InstrumentPart> partsById = new java.util.HashMap<>();
        for (InstrumentPart part : snapshots.getParts()) partsById.put(part.getId(), part);

        @SuppressWarnings("unchecked")
        List<String>[] idsByInput = new List[16];
        for (int input = 0; input < 16; input++) idsByInput[input] = new ArrayList<>();
        for (MidiInputRoute route : snapshots.getRoutes())
            idsByInput[route.getInputChannel()].addAll(route.getPartIds());

        for (int input = 0; input < 16; input++) {
            List<Target> targets = new ArrayList<>();
            for (String id : idsByInput[input]) {
                InstrumentPart part = partsById.get(id);
                if (part == null || !part.isEnabled() || !part.hasSoundFont()) continue;
                int channel = resolver.resolve(part);
                if (!MidiSettingsUtils.isValidChannel(channel)) continue;
                targets.add(new Target(part, channel));
            }
            targetsByInput[input] = Collections.unmodifiableList(targets);
        }
    }

    public synchronized void setProgramChangeListener(ProgramChangeListener listener) {
        programChangeListener = listener;
    }

    public synchronized void send(Object source, int status, int data1, int data2) {
        if (closed || source == null || status < 0x80 || status > 0xEF) return;
        int command = status & 0xF0;
        int input = status & 0x0F;
        int a = MidiSettingsUtils.clampMidiValue(data1), b = MidiSettingsUtils.clampMidiValue(data2);
        // Reserved internal gates for the per-channel CS-80 modulation matrix.
        if (command == 0xB0 && a >= 102 && a <= 117) return;
        SourceState state = sources.get(source);
        if (state == null) {
            state = new SourceState();
            sources.put(source, state);
        }

        if (command == 0x90 && b > 0) {
            for (Target target : targets(input)) {
                // Only account for notes accepted by the engine. A muted/SOLO-
                // excluded channel rejects note-on; recording it here could make
                // later note-off and source cleanup affect a note never started.
                if (!sink.send(0x90 | target.channel, a, b)) continue;
                state.active[input][target.channel][a]++;
                owners[target.channel][a]++;
            }
            return;
        }
        if (command == 0x80 || (command == 0x90 && b == 0)) {
            for (int channel = 0; channel < 16; channel++) {
                int count = state.active[input][channel][a];
                if (count == 0) continue;
                state.active[input][channel][a] = count - 1;
                owners[channel][a] = Math.max(0, owners[channel][a] - 1);
                pendingOffs[channel][a]++;
                flushOffs(channel, a);
            }
            return;
        }
        if (command == 0xB0 && a == 64) {
            sustain(source, state, input, b);
            return;
        }
        if (command == 0xB0 && (a == 120 || a == 123)) {
            for (Target target : targets(input)) {
                if (!target.part.getForwardedControllers().contains(a)) continue;
                releaseInputNotes(state, input, target.channel);
                // Channel-wide panic CCs must not silence notes owned by another
                // input/source routed to this same destination channel.
                if (!hasOtherActiveNotes(target.channel, source, input)
                        && !hasOtherSustainOwners(target.channel, source, input))
                    sink.send(0xB0 | target.channel, a, b);
            }
            return;
        }
        if (command == 0xB0 && a == 121) {
            clearInputSustain(source, state, input);
            for (Target target : targets(input)) {
                // CC121 resets channel-wide controllers, including Sustain. Do not
                // let one source cancel a pedal that another source still owns.
                if (target.part.getForwardedControllers().contains(121)
                        && !hasOtherSustainOwners(target.channel, source, input)) {
                    sink.send(0xB0 | target.channel, 121, b);
                }
            }
            return;
        }

        for (Target target : targets(input)) {
            if (command == 0xC0) {
                if (!target.part.acceptsProgramChange()) continue;
            } else if (command == 0xB0) {
                if (a == 0 || a == 32) {
                    if (!target.part.acceptsProgramChange()
                            || !target.part.getForwardedControllers().contains(a)) continue;
                } else if (!target.part.getForwardedControllers().contains(a)) {
                    continue;
                }
            }
            boolean applied = sink.send((status & 0xF0) | target.channel, a, b);
            if (command == 0xC0 && applied && programChangeListener != null)
                programChangeListener.onProgramChange(target.channel, a);
        }
    }

    public synchronized void releaseSource(Object source) {
        SourceState state = sources.remove(source);
        if (state == null) return;
        for (int channel = 0; channel < 16; channel++) {
            for (int input = 0; input < 16; input++) {
                if (state.sustain[input][channel]) {
                    state.sustain[input][channel] = false;
                    removeSustainOwner(channel, source, input);
                    if (sustainOwners[channel].isEmpty())
                        sink.send(0xB0 | channel, 64, 0);
                }
            }
            for (int note = 0; note < 128; note++) {
                int count = 0;
                for (int input = 0; input < 16; input++) {
                    count += state.active[input][channel][note];
                    state.active[input][channel][note] = 0;
                }
                if (count == 0) continue;
                owners[channel][note] = Math.max(0, owners[channel][note] - count);
                pendingOffs[channel][note] += count;
                flushOffs(channel, note);
            }
        }
    }

    public synchronized void panic() {
        Object[] active = sources.keySet().toArray();
        for (Object source : active) releaseSource(source);
        for (int channel = 0; channel < 16; channel++) {
            sustainOwners[channel].clear();
            for (int note = 0; note < 128; note++) {
                owners[channel][note] = 0;
                pendingOffs[channel][note] = 0;
            }
            sink.send(0xB0 | channel, 120, 0);
            sink.send(0xB0 | channel, 64, 0);
        }
    }

    public synchronized void close() {
        if (closed) return;
        panic();
        closed = true;
    }

    private void sustain(Object source, SourceState state, int input, int value) {
        if (value < 64) {
            // Always release a previously accepted pedal, even if the part was
            // muted or its CC filter changed while sustain was held.
            for (int channel = 0; channel < 16; channel++) {
                if (!state.sustain[input][channel]) continue;
                state.sustain[input][channel] = false;
                removeSustainOwner(channel, source, input);
                if (sustainOwners[channel].isEmpty())
                    sink.send(0xB0 | channel, 64, 0);
            }
            return;
        }
        for (Target target : targets(input)) {
            if (!target.part.getForwardedControllers().contains(64)) continue;
            // A newly held pedal is tracked only after the engine accepts it.
            // If this source already owned sustain, retain that ownership across
            // a mute transition: disabling a channel resets native sustain, while
            // a later accepted value can restore it before pedal release.
            boolean alreadyOwned = state.sustain[input][target.channel];
            boolean applied = sink.send(0xB0 | target.channel, 64, value);
            if (applied && !alreadyOwned) {
                state.sustain[input][target.channel] = true;
                addSustainOwner(target.channel, source, input);
            }
        }
    }

    private void clearInputSustain(Object source, SourceState state, int input) {
        // CC 121 is a reset, so it must clear any pedal state previously owned
        // by this input even if the destination is no longer in the route list.
        for (int channel = 0; channel < 16; channel++) {
            if (!state.sustain[input][channel]) continue;
            state.sustain[input][channel] = false;
            removeSustainOwner(channel, source, input);
            if (sustainOwners[channel].isEmpty())
                sink.send(0xB0 | channel, 64, 0);
        }
    }

    private void addSustainOwner(int channel, Object source, int input) {
        IdentityHashMap<Object, Integer> owners = sustainOwners[channel];
        int mask = owners.containsKey(source) ? owners.get(source) : 0;
        owners.put(source, mask | (1 << input));
    }

    private void removeSustainOwner(int channel, Object source, int input) {
        IdentityHashMap<Object, Integer> owners = sustainOwners[channel];
        Integer current = owners.get(source);
        if (current == null) return;
        int remaining = current & ~(1 << input);
        if (remaining == 0) owners.remove(source);
        else owners.put(source, remaining);
    }

    private boolean hasOtherActiveNotes(int channel, Object source, int input) {
        for (Map.Entry<Object, SourceState> entry : sources.entrySet()) {
            SourceState candidate = entry.getValue();
            for (int candidateInput = 0; candidateInput < 16; candidateInput++) {
                if (entry.getKey() == source && candidateInput == input) continue;
                for (int note = 0; note < 128; note++)
                    if (candidate.active[candidateInput][channel][note] > 0) return true;
            }
        }
        return false;
    }

    private boolean hasOtherSustainOwners(int channel, Object source, int input) {
        for (Map.Entry<Object, Integer> entry : sustainOwners[channel].entrySet()) {
            int mask = entry.getValue();
            if (entry.getKey() != source || (mask & ~(1 << input)) != 0) return true;
        }
        return false;
    }

    private void releaseInputNotes(SourceState state, int input, int channel) {
            for (int note = 0; note < 128; note++) {
                int count = state.active[input][channel][note];
                if (count == 0) continue;
                state.active[input][channel][note] = 0;
                owners[channel][note] = Math.max(0, owners[channel][note] - count);
                pendingOffs[channel][note] += count;
                flushOffs(channel, note);
            }
    }

    private List<Target> targets(int input) {
        return targetsByInput[input];
    }

    private void flushOffs(int channel, int note) {
        if (owners[channel][note] != 0) return;
        int pending = pendingOffs[channel][note];
        pendingOffs[channel][note] = 0;
        while (pending-- > 0) sink.send(0x80 | channel, note, 0);
    }

    private static final class Target {
        final InstrumentPart part;
        final int channel;
        Target(InstrumentPart part, int channel) { this.part = part; this.channel = channel; }
    }

    private static final class SourceState {
        final int[][][] active = new int[16][16][128];
        final boolean[][] sustain = new boolean[16][16];
    }
}
