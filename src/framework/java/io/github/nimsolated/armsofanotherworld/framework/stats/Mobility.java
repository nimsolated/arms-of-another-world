package io.github.nimsolated.armsofanotherworld.framework.stats;

/**
 * Turns Minecraft's movement and jump numbers into blocks, by the same physics the game runs each tick: ground movement
 * accelerates by the speed attribute times the 0.98 input scale and keeps 0.6 x 0.91 of its velocity per tick, and a
 * jump moves by its velocity, then loses 0.08 to gravity and 2% to drag.
 */
public final class Mobility {

    private static final double TICKS_PER_SECOND = 20.0;
    private static final double INPUT_SCALE = 0.98;
    private static final double GROUND_VELOCITY_KEPT = 0.6 * 0.91;
    private static final double GRAVITY = 0.08;
    private static final double AIR_DRAG_KEPT = 0.98;
    /** What each level of Jump Boost adds to the jump's starting velocity. */
    private static final double JUMP_BOOST_PER_LEVEL = 0.1;

    private Mobility() {
    }

    /** Top speed on normal ground in blocks per second; the movement speed attribute already includes sprinting. */
    public static double blocksPerSecond(double movementSpeed) {
        if (Double.isNaN(movementSpeed)) {
            throw new IllegalArgumentException("movement speed must be a number");
        }
        return Math.max(0.0, movementSpeed) * INPUT_SCALE * TICKS_PER_SECOND / (1.0 - GROUND_VELOCITY_KEPT);
    }

    /** How many blocks up a jump rises, for the jump strength attribute and the Jump Boost level (0 for none). */
    public static double jumpHeight(double jumpStrength, int jumpBoostLevel) {
        if (!Double.isFinite(jumpStrength)) {
            throw new IllegalArgumentException("jump strength must be finite");
        }
        double velocity = jumpStrength + JUMP_BOOST_PER_LEVEL * Math.max(0, jumpBoostLevel);
        double height = 0.0;
        // Each tick the velocity falls by at least 0.0784 while it is positive, so this loop always ends.
        while (velocity > 0) {
            height += velocity;
            velocity = (velocity - GRAVITY) * AIR_DRAG_KEPT;
        }
        return height;
    }
}
