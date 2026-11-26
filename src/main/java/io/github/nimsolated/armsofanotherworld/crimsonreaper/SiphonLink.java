package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import java.util.UUID;

/** A Blood Siphon that is running: who it drains, how many drains are left and when the next one lands. Immutable. */
public record SiphonLink(UUID target, int instancesLeft, long nextDrainAt) {

    /** The first drain lands one interval after the cast. */
    public static SiphonLink start(UUID target, long now, int instances, long intervalTicks) {
        if (instances < 1 || intervalTicks < 1) {
            throw new IllegalArgumentException("a link needs at least one instance and a positive interval: " + instances + ", " + intervalTicks);
        }
        return new SiphonLink(target, instances, now + intervalTicks);
    }

    public boolean due(long now) {
        return now >= nextDrainAt;
    }

    /**
     * The link after a drain at {@code now}, or null when that was the last one. A late tick does not make up for the
     * drains it missed.
     */
    public SiphonLink afterDrain(long now, long intervalTicks) {
        if (instancesLeft <= 1) {
            return null;
        }
        long next = nextDrainAt + intervalTicks;
        if (next <= now) {
            next = now + intervalTicks;
        }
        return new SiphonLink(target, instancesLeft - 1, next);
    }
}
