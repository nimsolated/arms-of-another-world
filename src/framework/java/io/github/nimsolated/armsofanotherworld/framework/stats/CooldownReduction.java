package io.github.nimsolated.armsofanotherworld.framework.stats;

/**
 * Cooldown Reduction as a factor that cooldowns are multiplied by. Every source multiplies the factor by
 * {@code 1 - percent / 100}, so two 20% sources give 36% rather than 40%, and no number of sources reaches 100%.
 * It applies the same way to an ability's cooldown and to a passive's.
 */
public final class CooldownReduction {

    private static final double FULL_PERCENT = 100.0;
    /** The factor never goes below this, so even a broken source cannot remove a cooldown. */
    public static final double MIN_FACTOR = 0.01;

    private CooldownReduction() {
    }

    /** The factor after one more source of {@code percent} reduction. The percent is clamped to 0 to 99. */
    public static double withReduction(double factor, double percent) {
        if (Double.isNaN(factor) || Double.isNaN(percent)) {
            throw new IllegalArgumentException("factor and percent must be numbers");
        }
        double share = Math.clamp(percent, 0.0, FULL_PERCENT - 1.0) / FULL_PERCENT;
        return Math.clamp(factor * (1.0 - share), MIN_FACTOR, 1.0);
    }

    /** The reduction shown to players, in percent: 0 for a factor of 1, 36 for 0.64. */
    public static double percent(double factor) {
        return (1.0 - Math.clamp(factor, MIN_FACTOR, 1.0)) * FULL_PERCENT;
    }

    /** A cooldown in ticks after the factor. A real cooldown stays at least 1 tick; 0 or below stays as it is. */
    public static long ticks(long baseTicks, double factor) {
        if (Double.isNaN(factor)) {
            throw new IllegalArgumentException("factor must be a number");
        }
        if (baseTicks <= 0) {
            return baseTicks;
        }
        return Math.max(1L, Math.round(baseTicks * Math.clamp(factor, MIN_FACTOR, 1.0)));
    }
}
