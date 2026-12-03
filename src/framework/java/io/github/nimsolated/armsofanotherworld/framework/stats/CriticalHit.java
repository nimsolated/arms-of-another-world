package io.github.nimsolated.armsofanotherworld.framework.stats;

/** Critical hits: a chance in percent (100 always crits) and a damage percent (200 doubles the hit). */
public final class CriticalHit {

    private static final double FULL_PERCENT = 100.0;

    private CriticalHit() {
    }

    /**
     * Whether a hit crits. {@code roll} is a uniform random number in [0, 1) taken by the caller, so the rule itself
     * stays deterministic and testable. A chance of 0 or below never crits and one of 100 or more always does.
     */
    public static boolean isCritical(double roll, double chancePercent) {
        if (Double.isNaN(roll) || Double.isNaN(chancePercent)) {
            throw new IllegalArgumentException("roll and chance must be numbers");
        }
        return roll * FULL_PERCENT < chancePercent;
    }

    /** The damage of a critical hit. A damage percent below 100 is treated as 100, so a crit never lowers a hit. */
    public static double damage(double damage, double damagePercent) {
        if (!Double.isFinite(damage) || damage < 0 || Double.isNaN(damagePercent)) {
            throw new IllegalArgumentException("damage must be finite and not negative, and the percent a number");
        }
        return damage * Math.max(FULL_PERCENT, damagePercent) / FULL_PERCENT;
    }
}
