package io.github.nimsolated.armsofanotherworld.crimsonreaper;

/**
 * The Otherworldly Damage of Blood Siphon, in health points (2 points are one heart), before resistance. The ability
 * drains six times, once a second (nine with the Longer Siphon pick, each drain the same size). It started as {@code 2 + level / 3} hearts per drain, 64 points over the six drains
 * at level 10, and was scaled by 19/64 so that the top level totals 19 points while every level keeps its old ratio.
 */
public final class BloodSiphon {

    public static final int BASE_INSTANCES = 6;
    /** Each drain heals the Reaper this share of what it dealt, in percent, on top of their Otherworldly Vamp. */
    public static final double HEAL_PERCENT = 100.0;
    /** The Longer Siphon pick (mastery level 1, option A) makes the link last this share longer: the same drains, more of them. */
    public static final double LONGER_DURATION_SHARE = 0.5;

    private static final double LEVEL_OFFSET = 6.0;
    private static final double TOTAL_PER_LEVEL_STEP = 19.0 / 16.0;

    private BloodSiphon() {
    }

    /** The level 10 enhancement: the link breaks this much farther away (and has no end but the target dying or the break). */
    public static final double CAPSTONE_BREAK_BONUS_BLOCKS = 6.0;

    /** How many drains a cast makes: six, or half as many more with the Longer Siphon pick. */
    public static int instances(boolean longer) {
        return longer ? (int) Math.round(BASE_INSTANCES * (1 + LONGER_DURATION_SHARE)) : BASE_INSTANCES;
    }

    /** Everything a cast of the usual six drains, which is also the most it can heal. */
    public static double totalHealth(int masteryLevel) {
        if (masteryLevel < 0) {
            throw new IllegalArgumentException("masteryLevel cannot be negative: " + masteryLevel);
        }
        return (LEVEL_OFFSET + masteryLevel) * TOTAL_PER_LEVEL_STEP;
    }

    public static double healthPerInstance(int masteryLevel) {
        return totalHealth(masteryLevel) / BASE_INSTANCES;
    }

    /** Everything a cast of this many drains takes, each the size of one of the usual six. */
    public static double totalHealth(int masteryLevel, int instances) {
        return healthPerInstance(masteryLevel) * instances;
    }
}
