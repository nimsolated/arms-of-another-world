package io.github.nimsolated.armsofanotherworld.crimsonreaper;

/** The damage of Verdict of the Blood God, before the target's resistance. */
public final class VerdictMath {

    /** How high above the ground the scythe's pommel, which it swings about, is when it hangs over its target, in blocks. */
    public static final double PIVOT_BLOCKS = 6.1;
    /** How high the blade is once the scythe has landed: its tip is in the ground. */
    public static final double LANDED_BLOCKS = 0.2;
    /** How many ticks the slash lasts, at the end of the delay. */
    public static final int FALL_TICKS = 10;
    /** The angle the scythe hangs at before it slashes, in degrees from hanging straight down, raised behind the target. */
    public static final double WINDUP_DEGREES = 130.0;

    // The slash as keyframes: seconds into it, and the angle at that moment. They are the numbers of the `fall` animation of the model
    // (written by Assets/Models/build_verdict.py), which the model plays and a test compares them with.
    private static final double[] FALL_SECONDS = {0.0, 0.2, 0.35, 0.45, 0.5};
    private static final double[] FALL_DEGREES = {130.0, 112.0, 60.0, 15.0, 0.0};
    private static final double TICKS_PER_SECOND = 20.0;

    /** Both level 7 picks make the cooldown 30 seconds shorter. */
    public static final long PICK_COOLDOWN_REDUCTION_TICKS = 30 * 20;
    /** The Reaching Verdict pick (option A): twice the cast range, and 200% of the Otherworldly Power. */
    public static final double REACHING_RANGE_FACTOR = 2.0;
    public static final double REACHING_POWER_SHARE = 2.0;

    /** The level 10 enhancement: each kill by the Verdict's own landing raises its missing health share by this much, compounding. */
    public static final double KILL_GROWTH = 1.013;
    /**
     * The kills that count towards the share, so that the number stays a number that damage can be made of (1.013 to this power is about 10^28). It is far
     * beyond what anyone reaches: the Verdict can kill once in 100 seconds.
     */
    public static final int MAX_COUNTED_KILLS = 5_000;

    private VerdictMath() {
    }

    /** The share of the target's missing health the landing adds: the usual share, grown by 1.3% for each kill the Verdict has made (the level 10 enhancement). */
    public static double missingShare(double baseShare, int kills) {
        requireFiniteNotNegative(baseShare, "baseShare");
        return baseShare * Math.pow(KILL_GROWTH, Math.min(Math.max(kills, 0), MAX_COUNTED_KILLS));
    }

    /** The cooldown in ticks, shortened by either level 7 pick but never below nothing. */
    public static long cooldownTicks(long baseTicks, boolean picked) {
        return picked ? Math.max(0L, baseTicks - PICK_COOLDOWN_REDUCTION_TICKS) : baseTicks;
    }

    /** How far away the target can be picked, twice as far with the Reaching Verdict pick. */
    public static double castRange(double baseBlocks, boolean reaching) {
        return reaching ? baseBlocks * REACHING_RANGE_FACTOR : baseBlocks;
    }

    /** The seconds of the keyframes of the slash. */
    static double[] fallSeconds() {
        return FALL_SECONDS.clone();
    }

    /** The angles of the keyframes of the slash. */
    static double[] fallDegrees() {
        return FALL_DEGREES.clone();
    }

    /**
     * The angle of the scythe, in degrees from hanging straight down, with {@code ticksLeft} ticks to go before it lands: raised behind
     * its target until the slash begins, and then swinging down through them, slowly at first and quickening, to straight down. It never
     * rises as the time runs out. Fractions of a tick are allowed, so a trail can be laid between two ticks.
     */
    public static double swingDegrees(double ticksLeft) {
        if (ticksLeft >= FALL_TICKS) {
            return WINDUP_DEGREES;
        }
        if (ticksLeft <= 0) {
            return 0.0;
        }
        double seconds = (FALL_TICKS - ticksLeft) / TICKS_PER_SECOND;
        for (int key = 1; key < FALL_SECONDS.length; key++) {
            if (seconds <= FALL_SECONDS[key]) {
                double share = (seconds - FALL_SECONDS[key - 1]) / (FALL_SECONDS[key] - FALL_SECONDS[key - 1]);
                return FALL_DEGREES[key - 1] + (FALL_DEGREES[key] - FALL_DEGREES[key - 1]) * share;
            }
        }
        return 0.0;
    }

    /**
     * @param powerAtCast the power stored when the ultimate was cast: Otherworldly Power, or Weapon Power with the Objective Verdict pick
     * @param healthAtLanding the target's health when the scythe lands, not when it was cast
     */
    public static double damage(double powerAtCast, double powerShare, double maxHealth, double healthAtLanding, double missingShare) {
        requireFiniteNotNegative(powerAtCast, "powerAtCast");
        requireFiniteNotNegative(powerShare, "powerShare");
        requireFiniteNotNegative(maxHealth, "maxHealth");
        requireFiniteNotNegative(healthAtLanding, "healthAtLanding");
        requireFiniteNotNegative(missingShare, "missingShare");
        // More health than the maximum (absorption, a changed maximum) is not negative missing health.
        double missingHealth = Math.max(0, maxHealth - healthAtLanding);
        return powerShare * powerAtCast + missingShare * missingHealth;
    }

    private static void requireFiniteNotNegative(double value, String name) {
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException(name + " must be finite and not negative: " + value);
        }
    }
}
