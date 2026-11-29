package io.github.nimsolated.armsofanotherworld.framework.combat;

/**
 * Which hit of a string the next press is. A press before the hit interval has ended is ignored, a press inside the
 * window after it continues the string, and a press after the window starts the string again. Knows nothing of the game:
 * the caller passes the time.
 */
public final class ComboTracker {

    /** Both in ticks. The window is the time after the interval during which the string still continues. */
    public record Timings(long intervalTicks, long windowTicks) {
        public Timings {
            if (intervalTicks < 0 || windowTicks < 0) {
                throw new IllegalArgumentException("timings cannot be negative: " + intervalTicks + ", " + windowTicks);
            }
        }
    }

    private final int hits;
    private int next;
    private boolean hasHit;
    private long lastHitAt;

    public ComboTracker(int hits) {
        if (hits < 1) {
            throw new IllegalArgumentException("a string needs at least one hit: " + hits);
        }
        this.hits = hits;
    }

    /**
     * @return the index of the hit to perform, from 0, or -1 when the press came too early and must be ignored
     */
    public int registerHit(long now, Timings timings) {
        if (hasHit) {
            long sinceLastHit = now - lastHitAt;
            // A clock that runs backwards gives a negative gap, which is also "too early".
            if (sinceLastHit < timings.intervalTicks()) {
                return -1;
            }
            if (sinceLastHit > timings.intervalTicks() + timings.windowTicks()) {
                next = 0;
            }
        }
        int index = next;
        next = (next + 1) % hits;
        lastHitAt = now;
        hasHit = true;
        return index;
    }

    /**
     * Forgets the string, for when the class is left, the weapon is dropped or the player dies.
     *
     * @return whether there was a string to forget
     */
    public boolean reset() {
        boolean hadString = hasHit;
        next = 0;
        hasHit = false;
        return hadString;
    }
}
