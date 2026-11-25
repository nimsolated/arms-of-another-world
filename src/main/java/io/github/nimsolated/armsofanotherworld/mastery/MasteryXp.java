package io.github.nimsolated.armsofanotherworld.mastery;

import io.github.nimsolated.armsofanotherworld.framework.mastery.MasteryCurve;

/**
 * Mastery experience is a decimal, because many of its sources are fractions (a quarter of the damage dealt) and
 * rounding each gain would lose them. The level only counts whole experience.
 */
public final class MasteryXp {

    private MasteryXp() {
    }

    /** The sum of two amounts, stopping at the largest number so a huge award never becomes infinite. */
    public static double add(double total, double gain) {
        requireXp(total, "total");
        requireXp(gain, "gain");
        double sum = total + gain;
        return Double.isFinite(sum) ? sum : Double.MAX_VALUE;
    }

    public static int levelFor(MasteryCurve curve, double totalXp) {
        requireXp(totalXp, "totalXp");
        // A cast of a huge double saturates at the largest long, which is above every level's total.
        return curve.levelForTotalXp((long) Math.floor(totalXp));
    }

    static void requireXp(double xp, String name) {
        if (!Double.isFinite(xp) || xp < 0) {
            throw new IllegalArgumentException(name + " must be a finite number that is not negative: " + xp);
        }
    }
}
