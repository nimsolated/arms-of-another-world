package io.github.nimsolated.armsofanotherworld.framework.mastery;

/** How far a player is through their current mastery level, for a bar. */
public final class MasteryProgress {

    public static final int FULL = 1000;

    private MasteryProgress() {
    }

    /**
     * The share of the way from the start of the current level to the start of the next, in thousandths, from 0 up to 999,
     * and {@link #FULL} at the top level and above. A negative experience, or one that is not a number, is an empty bar.
     */
    public static int permille(MasteryCurve curve, double totalXp) {
        if (Double.isNaN(totalXp) || totalXp < 0) {
            return 0;
        }
        if (totalXp >= curve.totalXpForLevel(curve.maxLevel())) {
            return FULL;
        }
        int level = curve.levelForTotalXp((long) Math.floor(totalXp));
        long start = curve.totalXpForLevel(level);
        long cost = curve.xpForLevel(level + 1);
        double through = (totalXp - start) / cost;
        return Math.min(FULL - 1, (int) Math.floor(through * FULL));
    }
}
