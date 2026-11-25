package io.github.nimsolated.armsofanotherworld.mastery;

import io.github.nimsolated.armsofanotherworld.framework.mastery.MasteryCurve;

/** The curve for the current server settings. The top level is fixed because the kits are written for ten levels. */
public final class MasteryCurves {

    public static final int MAX_LEVEL = 10;

    private record Cached(double baseXp, double exponent, MasteryCurve curve) {
    }

    /** One immutable snapshot, so a reader on another thread sees either the old curve or the new one, never half. */
    private static volatile Cached cached;

    private MasteryCurves() {
    }

    /** Asked for on every award, so the same settings return the same curve instead of rebuilding it. */
    public static MasteryCurve forSettings(double baseXp, double exponent) {
        Cached snapshot = cached;
        if (snapshot != null && snapshot.baseXp() == baseXp && snapshot.exponent() == exponent) {
            return snapshot.curve();
        }
        MasteryCurve curve = new MasteryCurve(baseXp, exponent, MAX_LEVEL);
        cached = new Cached(baseXp, exponent, curve);
        return curve;
    }
}
