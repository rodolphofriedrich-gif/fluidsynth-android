package com.rodolphofriedrich.fluidsynth;

/** Política pura para normalizar curvas e transformar velocidade de Note On. */
final class VelocityCurvePolicy {
    static final int LINEAR = 0;
    static final int SOFT = 1;
    static final int HARD = 2;

    private VelocityCurvePolicy() {}

    static int normalize(int curve) {
        return Math.max(LINEAR, Math.min(HARD, curve));
    }

    /** Recebe velocidade Note On no intervalo MIDI 1..127. */
    static int apply(int velocity, int curve) {
        int safeVelocity = Math.max(1, Math.min(127, velocity));
        int safeCurve = normalize(curve);
        if (safeCurve == LINEAR) return safeVelocity;

        double exponent = safeCurve == SOFT ? 0.68d : 1.45d;
        double normalized = (safeVelocity - 1) / 126.0d;
        int mapped = 1 + (int) Math.round(126.0d * Math.pow(normalized, exponent));
        return Math.max(1, Math.min(127, mapped));
    }
}
