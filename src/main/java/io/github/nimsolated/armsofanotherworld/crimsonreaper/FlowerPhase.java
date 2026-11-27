package io.github.nimsolated.armsofanotherworld.crimsonreaper;

/**
 * Which part of its life a Crimson Flower is in, worked out from the world time and the ticks the server shared, so that every player
 * who sees the flower sees the same thing, also one who walks up to it late. Nothing here touches the game.
 */
public enum FlowerPhase {
    /** It has just grown out of the ground. */
    SPROUT,
    /** It waits, swaying. */
    IDLE,
    /** The last second before the burst. */
    ARMING,
    /** The burst has happened and the flower is falling apart. */
    BURST;

    /** How long the flower takes to grow, in ticks. */
    public static final long SPROUT_TICKS = 10;
    /** How long the arming lasts before the burst, in ticks. */
    public static final long ARMING_TICKS = 20;
    /** How long a burst flower stays before it is removed, in ticks. */
    public static final int LINGER_TICKS = 8;

    /**
     * The phase at {@code now}. A flower that is about to burst is arming even if it is also still growing (a short fuse), and one that
     * has burst is bursting whatever the clock says.
     */
    public static FlowerPhase of(long now, long plantedAt, long burstAt, boolean bursting) {
        if (bursting) {
            return BURST;
        }
        if (burstAt - now <= ARMING_TICKS) {
            return ARMING;
        }
        return now - plantedAt < SPROUT_TICKS ? SPROUT : IDLE;
    }
}
