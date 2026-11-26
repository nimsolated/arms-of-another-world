package io.github.nimsolated.armsofanotherworld.crimsonreaper;

/** The numbers of Deep Wounds that depend on mastery. */
public final class DeepWoundsMath {

    private static final double BASE_SHARE = 0.15;
    private static final double SHARE_PER_LEVEL = 0.015;

    private DeepWoundsMath() {
    }

    /** The share of Otherworldly Power one stack deals each second: 15% plus 1.5% for every mastery level. */
    public static double sharePerStack(int masteryLevel) {
        if (masteryLevel < 0) {
            throw new IllegalArgumentException("masteryLevel cannot be negative: " + masteryLevel);
        }
        return BASE_SHARE + SHARE_PER_LEVEL * masteryLevel;
    }
}
