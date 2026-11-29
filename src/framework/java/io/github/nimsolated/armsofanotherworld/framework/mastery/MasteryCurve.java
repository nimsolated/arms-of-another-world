package io.github.nimsolated.armsofanotherworld.framework.mastery;

import java.util.Arrays;

/**
 * How much experience each mastery level costs: level {@code n} costs {@code round(baseXp * n^exponent)}. Level 0 is a
 * player who has not earned anything yet. The running totals are worked out once so lookups never repeat the power.
 */
public final class MasteryCurve {

    private final int maxLevel;
    private final long[] costPerLevel;
    private final long[] totalPerLevel;

    /** Rejects settings that would give a level that costs nothing or a total too large for a long. */
    public MasteryCurve(double baseXp, double exponent, int maxLevel) {
        if (!(baseXp > 0) || !Double.isFinite(baseXp)) {
            throw new IllegalArgumentException("baseXp must be above 0: " + baseXp);
        }
        if (!(exponent > 0) || !Double.isFinite(exponent)) {
            throw new IllegalArgumentException("exponent must be above 0: " + exponent);
        }
        if (maxLevel < 1) {
            throw new IllegalArgumentException("maxLevel must be at least 1: " + maxLevel);
        }
        this.maxLevel = maxLevel;
        this.costPerLevel = new long[maxLevel + 1];
        this.totalPerLevel = new long[maxLevel + 1];

        // Each cost stays under this share of a long, so the running total cannot overflow either.
        double largestAllowedCost = (double) (Long.MAX_VALUE / maxLevel);
        for (int level = 1; level <= maxLevel; level++) {
            // round() as the design document writes it: a half goes up, where rint would go to the nearest even number.
            double cost = Math.floor(baseXp * Math.pow(level, exponent) + 0.5);
            if (!(cost >= 1) || cost > largestAllowedCost) {
                throw new IllegalArgumentException("level " + level + " would cost " + cost + " experience");
            }
            costPerLevel[level] = (long) cost;
            totalPerLevel[level] = totalPerLevel[level - 1] + costPerLevel[level];
        }
    }

    public int maxLevel() {
        return maxLevel;
    }

    /** The experience needed to go from the level below to this one. */
    public long xpForLevel(int level) {
        requireLevel(level, 1);
        return costPerLevel[level];
    }

    /** All the experience a player needs to have earned to be at this level. */
    public long totalXpForLevel(int level) {
        requireLevel(level, 0);
        return totalPerLevel[level];
    }

    /** The highest level these totals reach, never above the maximum. */
    public int levelForTotalXp(long totalXp) {
        if (totalXp < 0) {
            throw new IllegalArgumentException("experience cannot be negative: " + totalXp);
        }
        int found = Arrays.binarySearch(totalPerLevel, totalXp);
        // A miss returns -(insertion point) - 1, and the level reached is the one just before that point.
        return found >= 0 ? found : -found - 2;
    }

    private void requireLevel(int level, int lowest) {
        if (level < lowest || level > maxLevel) {
            throw new IllegalArgumentException("level must be " + lowest + " to " + maxLevel + ": " + level);
        }
    }
}
