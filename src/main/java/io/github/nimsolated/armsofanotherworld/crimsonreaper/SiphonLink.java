package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import java.util.UUID;

/**
 * A Blood Siphon that is running: who it drains, how many drains are left, when the next one lands, whether each drain also puts a
 * Deep Wounds stack on the target (the Deeper Siphon pick), whether it has no end but the target dying or the link breaking (the level 10
 * enhancement) and how far away it breaks. The picks and the enhancement are read at the cast, so a reset does not change a link that is running. Immutable.
 */
public record SiphonLink(UUID target, int instancesLeft, long nextDrainAt, boolean stacksDeepWounds, boolean endless, double breakBlocks) {

    /** The usual distance a link breaks at, which a link started without one is given. */
    public static final double USUAL_BREAK_BLOCKS = 18.0;

    public static SiphonLink start(UUID target, long now, int instances, long intervalTicks) {
        return start(target, now, instances, intervalTicks, false);
    }

    /** The first drain lands one interval after the cast. */
    public static SiphonLink start(UUID target, long now, int instances, long intervalTicks, boolean stacksDeepWounds) {
        if (instances < 1 || intervalTicks < 1) {
            throw new IllegalArgumentException("a link needs at least one instance and a positive interval: " + instances + ", " + intervalTicks);
        }
        return new SiphonLink(target, instances, now + intervalTicks, stacksDeepWounds, false, USUAL_BREAK_BLOCKS);
    }

    /** A link with everything given: with {@code endless} it never runs out of drains, and it breaks past {@code breakBlocks}. */
    public static SiphonLink start(UUID target, long now, int instances, long intervalTicks, boolean stacksDeepWounds, boolean endless, double breakBlocks) {
        SiphonLink usual = start(target, now, instances, intervalTicks, stacksDeepWounds);
        return new SiphonLink(usual.target, usual.instancesLeft, usual.nextDrainAt, stacksDeepWounds, endless, breakBlocks);
    }

    public boolean due(long now) {
        return now >= nextDrainAt;
    }

    /**
     * The link after a drain at {@code now}, or null when that was the last one (an endless link has none). A late tick does not make up for the
     * drains it missed.
     */
    public SiphonLink afterDrain(long now, long intervalTicks) {
        if (instancesLeft <= 1 && !endless) {
            return null;
        }
        long next = nextDrainAt + intervalTicks;
        if (next <= now) {
            next = now + intervalTicks;
        }
        return new SiphonLink(target, endless ? instancesLeft : instancesLeft - 1, next, stacksDeepWounds, endless, breakBlocks);
    }
}
