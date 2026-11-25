package io.github.nimsolated.armsofanotherworld.framework.damage;

/**
 * Resistance as League of Legends computes it: each point lowers damage by less than the one before, so no amount
 * of resistance ever reaches full immunity, and negative resistance raises damage up to, but never past, double.
 */
public final class DamageResistance {

    private static final double HALVING_RESISTANCE = 100.0;

    private DamageResistance() {
    }

    /** The share of damage that gets through: 1 at 0 resistance, 0.5 at 100, and up to 2 for very negative values. */
    public static double damageMultiplier(double resistance) {
        if (Double.isNaN(resistance)) {
            throw new IllegalArgumentException("resistance is not a number");
        }
        if (resistance >= 0) {
            return HALVING_RESISTANCE / (HALVING_RESISTANCE + resistance);
        }
        return 2.0 - HALVING_RESISTANCE / (HALVING_RESISTANCE - resistance);
    }

    /** Damage after resistance. Pure Damage skips this call: ignoring resistance is the caller's decision. */
    public static double apply(double damage, double resistance) {
        if (!Double.isFinite(damage) || damage < 0) {
            throw new IllegalArgumentException("damage must be a finite number that is not negative: " + damage);
        }
        return damage * damageMultiplier(resistance);
    }
}
