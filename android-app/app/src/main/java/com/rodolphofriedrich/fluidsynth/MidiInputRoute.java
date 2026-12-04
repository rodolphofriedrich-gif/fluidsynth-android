package com.rodolphofriedrich.fluidsynth;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Immutable mapping from one external MIDI input channel to one or more instrument parts. */
public final class MidiInputRoute {
    private final int inputChannel;
    private final List<String> partIds;

    public MidiInputRoute(int inputChannel, List<String> partIds) {
        if (inputChannel < 0 || inputChannel > 15)
            throw new IllegalArgumentException("Canal MIDI inválido: " + inputChannel);
        this.inputChannel = inputChannel;
        List<String> copy = new ArrayList<>();
        if (partIds != null) for (String id : partIds) {
            if (id == null || id.trim().isEmpty())
                throw new IllegalArgumentException("ID de parte inválido");
            if (!copy.contains(id)) copy.add(id);
        }
        this.partIds = Collections.unmodifiableList(copy);
    }

    public int getInputChannel() { return inputChannel; }
    public List<String> getPartIds() { return partIds; }
}
