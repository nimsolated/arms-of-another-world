package io.github.nimsolated.armsofanotherworld.crimsonreaper;

/** The damage of Verdict of the Blood God, before the target's resistance. */
public final class VerdictMath {

    private VerdictMath() {
    }

    /**
     * @param opAtCast the Otherworldly Power stored when the ultimate was cast
     * @param healthAtLanding the target's health when the scythe lands, not when it was cast
     */
    public static double damage(double opAtCast, double opShare, double maxHealth, double healthAtLanding, double missingShare) {
        requireFiniteNotNegative(opAtCast, "opAtCast");
        requireFiniteNotNegative(opShare, "opShare");
        requireFiniteNotNegative(maxHealth, "maxHealth");
        requireFiniteNotNegative(healthAtLanding, "healthAtLanding");
        requireFiniteNotNegative(missingShare, "missingShare");
        // More health than the maximum (absorption, a changed maximum) is not negative missing health.
        double missingHealth = Math.max(0, maxHealth - healthAtLanding);
        return opShare * opAtCast + missingShare * missingHealth;
    }

    private static void requireFiniteNotNegative(double value, String name) {
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException(name + " must be finite and not negative: " + value);
        }
    }
}
