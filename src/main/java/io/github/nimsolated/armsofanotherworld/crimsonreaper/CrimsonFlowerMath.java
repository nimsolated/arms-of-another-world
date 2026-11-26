package io.github.nimsolated.armsofanotherworld.crimsonreaper;

/** The damage of Crimson Flower's burst, before the target's resistance. */
public final class CrimsonFlowerMath {

    private CrimsonFlowerMath() {
    }

    /** {@code op} is the Otherworldly Power stored when the flower was planted, not the power at the burst. */
    public static double burstDamage(double op, double share) {
        if (!Double.isFinite(op) || op < 0 || !Double.isFinite(share) || share < 0) {
            throw new IllegalArgumentException("op and share must be finite and not negative: " + op + ", " + share);
        }
        return op * share;
    }
}
