package io.github.nimsolated.armsofanotherworld.framework.stats;

/**
 * How much of a target's resistance an attacker ignores. The percent part is taken first and the flat part after it, so
 * flat penetration is worth the same against every target while the percent part is worth more against tanky ones.
 */
public final class Penetration {

    private static final double FULL_PERCENT = 100.0;

    private Penetration() {
    }

    /**
     * The resistance a hit is reduced by after penetration. A resistance that is 0 or below is returned unchanged,
     * because penetration only ignores protection and never turns a weakness into a bigger one; a positive resistance
     * never goes below 0. Out-of-range penetration is clamped (percent to 0 to 100, flat to 0 or more).
     */
    public static double effectiveResistance(double resistance, double percentPenetration, double flatPenetration) {
        if (Double.isNaN(resistance) || Double.isNaN(percentPenetration) || Double.isNaN(flatPenetration)) {
            throw new IllegalArgumentException("resistance and penetration must be numbers");
        }
        if (resistance <= 0) {
            return resistance;
        }
        double percent = Math.clamp(percentPenetration, 0.0, FULL_PERCENT);
        double flat = Math.max(0.0, flatPenetration);
        return Math.max(0.0, resistance * (1.0 - percent / FULL_PERCENT) - flat);
    }
}
