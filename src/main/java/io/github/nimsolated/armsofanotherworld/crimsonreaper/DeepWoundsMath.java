package io.github.nimsolated.armsofanotherworld.crimsonreaper;

/** The numbers of Deep Wounds that depend on mastery. */
public final class DeepWoundsMath {

    /** A stack deals this share of the Weapon Power it stored each second, plus {@link #SHARE_PER_LEVEL} for each mastery level. */
    public static final double BASE_SHARE = 0.15;
    public static final double SHARE_PER_LEVEL = 0.015;

    /** The Deeper Wounds pick (mastery level 9, option B): a Reaper can have this many stacks on a target instead of the usual six. */
    public static final int DEEPER_MAX_STACKS = 12;

    private DeepWoundsMath() {
    }

    /** The level 10 enhancement: stacks last twice as long. */
    public static final long CAPSTONE_DURATION_FACTOR = 2;
    /** The level 10 enhancement: while any target has the maximum stacks, the Reaper's power is multiplied by this (+30%). */
    public static final double CAPSTONE_POWER_FACTOR = 1.3;

    /** How long a stack lasts: the usual six seconds, or twice that with the level 10 enhancement. */
    public static long durationTicks(boolean capstone) {
        return capstone ? DeepWoundsStacks.DURATION_TICKS * CAPSTONE_DURATION_FACTOR : DeepWoundsStacks.DURATION_TICKS;
    }

    public static int maxStacks(boolean deeper) {
        return deeper ? DEEPER_MAX_STACKS : DeepWoundsStacks.MAX_STACKS;
    }

    /** The share of its power (Weapon Power, or Otherworldly Power with the Infected Wounds pick) one stack deals each second: 15% plus 1.5% for every mastery level. */
    public static double sharePerStack(int masteryLevel) {
        if (masteryLevel < 0) {
            throw new IllegalArgumentException("masteryLevel cannot be negative: " + masteryLevel);
        }
        return BASE_SHARE + SHARE_PER_LEVEL * masteryLevel;
    }
}
