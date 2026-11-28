package io.github.nimsolated.armsofanotherworld.crimsonreaper;

/** The numbers of Deep Wounds that depend on mastery. */
public final class DeepWoundsMath {

    private static final double BASE_SHARE = 0.15;
    private static final double SHARE_PER_LEVEL = 0.015;

    /** The Deeper Wounds pick (mastery level 9, option B): a Reaper can have this many stacks on a target instead of the usual six. */
    public static final int DEEPER_MAX_STACKS = 12;

    private DeepWoundsMath() {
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
