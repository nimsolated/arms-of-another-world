package io.github.nimsolated.armsofanotherworld.crimsonreaper;

/** The numbers of Crimson Pact: what it costs and what it gives, from the share of maximum health and the power per health sacrificed. */
public final class CrimsonPactMath {

    /** The Stabilized Pact pick (mastery level 5, option A): the cooldown is 6 seconds shorter and the duration 3 seconds longer. */
    public static final long STABILIZED_COOLDOWN_REDUCTION_TICKS = 6 * 20;
    public static final long STABILIZED_DURATION_BONUS_TICKS = 3 * 20;

    private CrimsonPactMath() {
    }

    /** The cooldown in ticks, shortened by the Stabilized Pact pick but never below nothing. */
    public static long cooldownTicks(long baseTicks, boolean stabilized) {
        return stabilized ? Math.max(0L, baseTicks - STABILIZED_COOLDOWN_REDUCTION_TICKS) : baseTicks;
    }

    public static long durationTicks(long baseTicks, boolean stabilized) {
        return stabilized ? baseTicks + STABILIZED_DURATION_BONUS_TICKS : baseTicks;
    }

    /** The Reaper always keeps this much health, so the sacrifice can never kill, in health points (half a heart). */
    public static final double MIN_HEALTH_LEFT = 1.0;

    /**
     * What the Reaper sacrifices: the share of their maximum health, but never more than leaves them {@code minimumLeft}. A Reaper who has
     * less than that to give pays what is left, and one at the minimum or below pays nothing. {@code shareOfMax} must be from 0 to 1.
     */
    public static double healthLost(double currentHealth, double maxHealth, double shareOfMax, double minimumLeft) {
        requireFiniteNotNegative(currentHealth, "currentHealth");
        requireFiniteNotNegative(maxHealth, "maxHealth");
        requireFiniteNotNegative(minimumLeft, "minimumLeft");
        if (!(shareOfMax >= 0 && shareOfMax <= 1)) {
            throw new IllegalArgumentException("shareOfMax must be from 0 to 1: " + shareOfMax);
        }
        return Math.min(shareOfMax * maxHealth, Math.max(0, currentHealth - minimumLeft));
    }

    /**
     * The level 10 enhancement: the Pact costs no health, but its bonus is always what the cast would have cost at full health, the share of the maximum
     * health, however little health the Reaper has. This is the health the bonus is worked out from.
     */
    public static double capstoneBonusHealth(double maxHealth, double shareOfMax) {
        requireFiniteNotNegative(maxHealth, "maxHealth");
        if (!(shareOfMax >= 0 && shareOfMax <= 1)) {
            throw new IllegalArgumentException("shareOfMax must be from 0 to 1: " + shareOfMax);
        }
        return shareOfMax * maxHealth;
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
