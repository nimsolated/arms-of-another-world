package io.github.nimsolated.armsofanotherworld.crimsonreaper;

/** The numbers of Crimson Pact: what it costs and what it gives, from the share of health and the power per health. */
public final class CrimsonPactMath {

    private CrimsonPactMath() {
    }

    /** A share of what is left, so the Reaper can never be taken to zero. {@code share} must be at least 0 and below 1. */
    public static double healthLost(double currentHealth, double share) {
        requireFiniteNotNegative(currentHealth, "currentHealth");
        if (!(share >= 0 && share < 1)) {
            throw new IllegalArgumentException("share must be at least 0 and below 1: " + share);
        }
        return currentHealth * share;
    }

    public static double powerGained(double healthLost, double powerPerHealth) {
        requireFiniteNotNegative(healthLost, "healthLost");
        requireFiniteNotNegative(powerPerHealth, "powerPerHealth");
        return healthLost * powerPerHealth;
    }

    private static void requireFiniteNotNegative(double value, String name) {
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException(name + " must be finite and not negative: " + value);
        }
    }
}
