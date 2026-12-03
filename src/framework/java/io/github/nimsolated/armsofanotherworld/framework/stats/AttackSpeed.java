package io.github.nimsolated.armsofanotherworld.framework.stats;

/**
 * Attack Speed as bonus percent: +100% halves the time between basic attacks. Everything shown to players comes from
 * the interval after rounding to whole ticks, so the panel shows the speed the attacks really have.
 */
public final class AttackSpeed {

    private static final double FULL_PERCENT = 100.0;
    private static final double TICKS_PER_SECOND = 20.0;
    /** The lowest bonus that still means anything: -90% is ten times slower. */
    public static final double MIN_BONUS_PERCENT = -90.0;

    private AttackSpeed() {
    }

    /** The interval between basic attacks in ticks. A real interval stays at least 1 tick; 0 or below stays as it is. */
    public static long intervalTicks(long baseIntervalTicks, double bonusPercent) {
        if (Double.isNaN(bonusPercent)) {
            throw new IllegalArgumentException("bonus must be a number");
        }
        if (baseIntervalTicks <= 0) {
            return baseIntervalTicks;
        }
        double speed = 1.0 + Math.max(MIN_BONUS_PERCENT, bonusPercent) / FULL_PERCENT;
        return Math.max(1L, Math.round(baseIntervalTicks / speed));
    }

    /** Attacks per second for an interval in ticks, or 0 for no interval. */
    public static double attacksPerSecond(long intervalTicks) {
        return intervalTicks <= 0 ? 0.0 : TICKS_PER_SECOND / intervalTicks;
    }

    /** How fast the attack animations play, in percent, so a swing still fits its shorter interval. */
    public static int swingSpeedPercent(long baseIntervalTicks, long intervalTicks) {
        if (baseIntervalTicks <= 0 || intervalTicks <= 0) {
            return (int) FULL_PERCENT;
        }
        return (int) Math.round(FULL_PERCENT * baseIntervalTicks / intervalTicks);
    }
}
