package io.github.nimsolated.armsofanotherworld.crimsonreaper;

/**
 * The Otherworldly Damage of Blood Siphon, in health points (2 points are one heart), before resistance. The ability
 * drains six times, once a second. It started as {@code 2 + level / 3} hearts per drain, 64 points over the six drains
 * at level 10, and was scaled by 19/64 so that the top level totals 19 points while every level keeps its old ratio.
 */
public final class BloodSiphon {

    public static final int INSTANCES = 6;

    private static final double LEVEL_OFFSET = 6.0;
    private static final double TOTAL_PER_LEVEL_STEP = 19.0 / 16.0;

    private BloodSiphon() {
    }

    /** Everything one cast drains, which is also the most it can heal. */
    public static double totalHealth(int masteryLevel) {
        if (masteryLevel < 0) {
            throw new IllegalArgumentException("masteryLevel cannot be negative: " + masteryLevel);
        }
        return (LEVEL_OFFSET + masteryLevel) * TOTAL_PER_LEVEL_STEP;
    }

    public static double healthPerInstance(int masteryLevel) {
        return totalHealth(masteryLevel) / INSTANCES;
    }
}
