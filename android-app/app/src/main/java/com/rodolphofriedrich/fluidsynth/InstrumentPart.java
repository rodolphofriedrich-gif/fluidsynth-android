package com.rodolphofriedrich.fluidsynth;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Java-side instrument part definition. Does not allocate or address a native synth channel. */
public final class InstrumentPart {
    private final String id;
    private final String name;
    private final String soundFontPath;
    private final String soundFontName;
    private final int bank;
    private final int program;
    private final boolean enabled;
    private final List<Integer> inputChannels;
    private final boolean acceptProgramChange;
    private final List<Integer> forwardedControllers;

    public InstrumentPart(String id, String name, String soundFontPath, String soundFontName,
                          int bank, int program, boolean enabled, List<Integer> inputChannels,
                          boolean acceptProgramChange, List<Integer> forwardedControllers) {
        if (id == null || id.trim().isEmpty()) throw new IllegalArgumentException("ID da parte inválido");
        if (bank < 0 || bank > 16383) throw new IllegalArgumentException("Banco inválido");
        if (program < 0 || program > 127) throw new IllegalArgumentException("Programa inválido");
        this.id = id;
        this.name = name == null || name.trim().isEmpty() ? "Instrumento" : name.trim();
        this.soundFontPath = emptyToNull(soundFontPath);
        this.soundFontName = emptyToNull(soundFontName);
        this.bank = bank;
        this.program = program;
        this.enabled = enabled;
        this.inputChannels = normalize(inputChannels, 0, 15, "Canal MIDI inválido");
        this.acceptProgramChange = acceptProgramChange;
        this.forwardedControllers = normalize(forwardedControllers, 0, 127, "Control Change inválido");
    }

    private static String emptyToNull(String value) {
        return value == null || value.trim().isEmpty() ? null : value;
    }

    static List<Integer> defaultForwardedControllers() {
        List<Integer> result = new ArrayList<>();
        for (int cc = 0; cc <= 127; cc++) if (cc < 102 || cc > 117) result.add(cc);
        return Collections.unmodifiableList(result);
    }

    private static List<Integer> normalize(List<Integer> values, int min, int max, String error) {
        List<Integer> result = new ArrayList<>();
        if (values != null) for (Integer value : values) {
            if (value == null || value < min || value > max) throw new IllegalArgumentException(error);
            if (!result.contains(value)) result.add(value);
        }
        return Collections.unmodifiableList(result);
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getSoundFontPath() { return soundFontPath; }
    public String getSoundFontName() { return soundFontName; }
    public int getBank() { return bank; }
    public int getProgram() { return program; }
    public boolean isEnabled() { return enabled; }
    public List<Integer> getInputChannels() { return inputChannels; }
    public boolean acceptsProgramChange() { return acceptProgramChange; }
    public List<Integer> getForwardedControllers() { return forwardedControllers; }
    public boolean hasSoundFont() { return soundFontPath != null; }

    public InstrumentPart withInputChannels(List<Integer> channels) {
        return new InstrumentPart(id, name, soundFontPath, soundFontName, bank, program,
                enabled, channels, acceptProgramChange, forwardedControllers);
    }

    public InstrumentPart withMidiFilters(boolean acceptProgramChange,
                                          List<Integer> forwardedControllers) {
        return new InstrumentPart(id, name, soundFontPath, soundFontName, bank, program,
                enabled, inputChannels, acceptProgramChange, forwardedControllers);
    }
}
