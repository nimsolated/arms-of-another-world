package io.github.nimsolated.armsofanotherworld.framework.stats;

/** Healing from damage dealt, for any stat that heals a share of a hit (life steal, vamp, an ability's own drain). */
public final class LifeSteal {

    private static final double FULL_PERCENT = 100.0;

    private LifeSteal() {
    }

    /**
     * The health healed from {@code dealt} damage (after resistance) at {@code percent}. Shares add up before this call,
     * so 20% life steal and an ability's own 100% heal 120% of the hit. Nothing is healed from no damage or a share of 0
     * or below.
     */
    public static double heal(double dealt, double percent) {
        if (Double.isNaN(dealt) || Double.isNaN(percent)) {
            throw new IllegalArgumentException("dealt damage and percent must be numbers");
        }
        if (dealt <= 0 || percent <= 0 || Double.isInfinite(dealt)) {
            return 0.0;
        }
        return dealt * percent / FULL_PERCENT;
    }
}
