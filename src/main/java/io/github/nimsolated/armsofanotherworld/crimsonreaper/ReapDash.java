package io.github.nimsolated.armsofanotherworld.crimsonreaper;

/**
 * The dash that comes before the charged attack's sweep: the player is pushed along one horizontal direction at a constant speed for a
 * whole number of ticks, then stops, and the sweep is due on the tick the dash is over. It holds no game classes, so it can be tested
 * without the game.
 *
 * <p>Time is the world's tick. The dash moves on the ticks {@code start} up to {@code start + ticks - 1}, which is {@code ticks}
 * steps of {@code blocks / ticks} each, so the whole way is {@code blocks}; on tick {@code start + ticks} it stops and the sweep is due.
 */
public final class ReapDash {

    /** What the dash asks for on one tick: the horizontal velocity to give the player, and whether the sweep is due now. */
    public record Step(double velocityX, double velocityZ, boolean sweep) {
    }

    private final long start;
    private final int ticks;
    private final double stepX;
    private final double stepZ;
    private final int maxWaitTicks;
    private boolean clientDone;

    /**
     * @param start the tick the dash begins on, which is the tick of the release
     * @param ticks how many ticks it moves for, at least 1
     * @param blocks how far it takes the player in all
     * @param yawDegrees the way the player faces, in the game's yaw: 0 is south (+z) and 90 is west (-x)
     */
    public ReapDash(long start, int ticks, double blocks, double yawDegrees) {
        this(start, ticks, blocks, yawDegrees, DEFAULT_MAX_WAIT_TICKS);
    }

    /**
     * @param maxWaitTicks how many ticks past its own time the sweep waits for the client at most; 0 means it never waits, and a
     *     negative number counts as 0
     */
    public ReapDash(long start, int ticks, double blocks, double yawDegrees, int maxWaitTicks) {
        this.maxWaitTicks = Math.max(0, maxWaitTicks);
        this.start = start;
        this.ticks = Math.max(1, ticks);
        double yaw = Math.toRadians(yawDegrees);
        double perTick = blocks / this.ticks;
        this.stepX = -Math.sin(yaw) * perTick;
        this.stepZ = Math.cos(yaw) * perTick;
    }

    public long start() {
        return start;
    }

    public int ticks() {
        return ticks;
    }

    /** The tick the sweep is due on at the earliest. */
    public long sweepTick() {
        return start + ticks;
    }

    /** How long the sweep waits for the client at most when nothing says otherwise: half a second, in ticks. */
    public static final int DEFAULT_MAX_WAIT_TICKS = 10;

    /** How many ticks past {@link #sweepTick()} the sweep waits for the client at most, so that a client that never reports cannot hold it back. */
    public int maxWaitTicks() {
        return maxWaitTicks;
    }

    /** The player's client says its dash is over. This never brings the sweep earlier than {@link #sweepTick()}. */
    public void clientDone() {
        clientDone = true;
    }

    /**
     * Whether the sweep is due at this tick: never before {@link #sweepTick()}, and from then on as soon as the client has said its dash is over,
     * or at the latest {@link #maxWaitTicks()} ticks later. The client reports later than the server's own time when it stuttered, and the
     * sweep waits for it so that it is centered where the dash ended.
     */
    public boolean sweepDue(long now) {
        return now >= sweepTick() && (clientDone || now >= sweepTick() + maxWaitTicks);
    }

    /** What to do on this tick: nothing before the dash begins, a step on each tick of it, and the stop with the sweep after it. */
    public Step step(long now) {
        long elapsed = now - start;
        if (elapsed < 0) {
            return new Step(0, 0, false);
        }
        if (elapsed < ticks) {
            return new Step(stepX, stepZ, false);
        }
        return new Step(0, 0, true);
    }

    /** How many ticks the dash moves for, for this many seconds: the nearest whole number, never less than 1. */
    public static int ticksFor(double seconds, int ticksPerSecond) {
        return (int) Math.max(1, Math.round(seconds * ticksPerSecond));
    }
}
