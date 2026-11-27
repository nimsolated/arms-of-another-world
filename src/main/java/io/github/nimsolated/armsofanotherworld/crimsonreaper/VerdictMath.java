package io.github.nimsolated.armsofanotherworld.crimsonreaper;

/** The damage of Verdict of the Blood God, before the target's resistance. */
public final class VerdictMath {

    /** How high the scythe hovers over its target when it appears, in blocks. */
    public static final double HOVER_START_BLOCKS = 6.0;
    /** How high it is when its fall begins. */
    public static final double HOVER_END_BLOCKS = 2.5;
    /** How high it is once it has landed: its blade is in the ground. */
    public static final double LANDED_BLOCKS = 0.2;
    /** How many ticks the fast drop at the end lasts. */
    public static final int FALL_TICKS = 10;

    private VerdictMath() {
    }

    /**
     * How high above its target the scythe is with {@code ticksLeft} ticks to go of a delay of {@code totalTicks}: a slow sink from the
     * starting height to the height where the fall begins, and then a fast drop (slow at first and quickening) to the ground. It never
     * rises as the time runs out. A delay no longer than the fall is all fall.
     */
    public static double height(int ticksLeft, int totalTicks) {
        if (ticksLeft <= 0) {
            return LANDED_BLOCKS;
        }
        if (ticksLeft <= FALL_TICKS) {
            double share = ticksLeft / (double) FALL_TICKS;
            return LANDED_BLOCKS + (HOVER_END_BLOCKS - LANDED_BLOCKS) * share * share;
        }
        double share = Math.min(1.0, (ticksLeft - FALL_TICKS) / (double) Math.max(1, totalTicks - FALL_TICKS));
        return HOVER_END_BLOCKS + (HOVER_START_BLOCKS - HOVER_END_BLOCKS) * share;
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
