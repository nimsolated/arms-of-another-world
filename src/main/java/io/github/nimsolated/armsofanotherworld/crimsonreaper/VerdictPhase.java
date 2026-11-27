package io.github.nimsolated.armsofanotherworld.crimsonreaper;

/**
 * Which part of its life the giant scythe of Verdict of the Blood God is in, worked out from the world time and the ticks the server
 * shared, so that every player who sees it sees the same thing, also one who walks up late. Nothing here touches the game.
 */
public enum VerdictPhase {
    /** It has just appeared and grows and spins in. */
    APPEAR,
    /** It hovers above its target, following them. */
    HOVER,
    /** The last half second before the landing: it drops fast. */
    FALL,
    /** It has landed and is stuck in the ground for a moment before it goes. */
    IMPACT;

    /** How long the scythe takes to appear, in ticks. */
    public static final long APPEAR_TICKS = 8;
    /** How long the fall lasts before the landing, in ticks. */
    public static final long FALL_TICKS = VerdictMath.FALL_TICKS;
    /** How long a landed scythe stays before it is removed, in ticks. */
    public static final int LINGER_TICKS = 10;

    /**
     * The phase at {@code now}. A scythe that is about to land is falling even if it has only just appeared (a short delay), and one
     * that has landed is in its impact whatever the clock says.
     */
    public static VerdictPhase of(long now, long startedAt, long landsAt, boolean landed) {
        if (landed) {
            return IMPACT;
        }
        if (landsAt - now <= FALL_TICKS) {
            return FALL;
        }
        return now - startedAt < APPEAR_TICKS ? APPEAR : HOVER;
    }
}
