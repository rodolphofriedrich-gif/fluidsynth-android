package com.rodolphofriedrich.fluidsynth;

/**
 * Sequência de mensagens MIDI para configurar Pitch Bend Sensitivity via RPN 0,0.
 * Não envia mensagens; apenas descreve a sequência para a camada responsável pelo transporte.
 */
final class PitchBendRpnSequence {
    static final int MIN_SEMITONES = 1;
    static final int MAX_SEMITONES = 24;

    private PitchBendRpnSequence() {}

    static int clampSemitones(int semitones) {
        return Math.max(MIN_SEMITONES, Math.min(MAX_SEMITONES, semitones));
    }

    /** Retorna RPN 0,0, valor em semitons, zero cents e seleção RPN null. */
    static int[][] messagesForRange(int semitones) {
        int safeRange = clampSemitones(semitones);
        return new int[][] {
                {101, 0},
                {100, 0},
                {6, safeRange},
                {38, 0},
                {101, 127},
                {100, 127}
        };
    }
}
