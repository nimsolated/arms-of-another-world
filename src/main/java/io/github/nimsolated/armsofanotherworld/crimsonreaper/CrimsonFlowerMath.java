package io.github.nimsolated.armsofanotherworld.crimsonreaper;

/** The numbers of Crimson Flower: the damage of its burst before resistance, and what its picks change. */
public final class CrimsonFlowerMath {

    /** The Quicker Bloom pick (mastery level 6, option A): the cooldown is 6 seconds shorter and the fuse half as long. */
    public static final long QUICKER_COOLDOWN_REDUCTION_TICKS = 6 * 20;
    public static final double QUICKER_FUSE_SHARE = 0.5;
    /** The Sharpened Petals pick (option B): the burst reaches half as far again, and stacks Deep Wounds by how close the target is. */
    public static final double SHARPENED_RADIUS_SHARE = 0.5;
    public static final double CORE_BLOCKS = 3.0;
    /** Within this share of the radius (and outside the core) a target gets the middle number of stacks. */
    public static final double MIDDLE_SHARE_OF_RADIUS = 0.5;
    public static final int CORE_STACKS = 6;
    public static final int MIDDLE_STACKS = 4;
    public static final int EDGE_STACKS = 2;

    /** The level 10 enhancement: a Reaper inside the burst of their own flower gets this much Weapon and Otherworldly Resistance for this long (12 seconds). */
    public static final double GUARD_RESISTANCE = 30.0;
    public static final long GUARD_TICKS = 12 * 20;

    private CrimsonFlowerMath() {
    }

    /** {@code op} is the Otherworldly Power stored when the flower was planted, not the power at the burst. */
    public static double burstDamage(double op, double share) {
        if (!Double.isFinite(op) || op < 0 || !Double.isFinite(share) || share < 0) {
            throw new IllegalArgumentException("op and share must be finite and not negative: " + op + ", " + share);
        }
        return op * share;
    }

    /** The cooldown in ticks, shortened by the Quicker Bloom pick but never below nothing. */
    public static long cooldownTicks(long baseTicks, boolean quicker) {
        return quicker ? Math.max(0L, baseTicks - QUICKER_COOLDOWN_REDUCTION_TICKS) : baseTicks;
    }

    /** The fuse in ticks, half as long with the Quicker Bloom pick but never less than one tick. */
    public static int fuseTicks(int baseTicks, boolean quicker) {
        return quicker ? Math.max(1, (int) Math.round(baseTicks * QUICKER_FUSE_SHARE)) : baseTicks;
    }

    /** How far the burst reaches, half as far again with the Sharpened Petals pick. */
    public static double radius(double baseBlocks, boolean sharpened) {
        return sharpened ? baseBlocks * (1 + SHARPENED_RADIUS_SHARE) : baseBlocks;
    }

    /**
     * How many Deep Wounds stacks a target at this distance from the flower gets with the Sharpened Petals pick: 6 within 3 blocks, 4 within half of
     * the radius, and 2 beyond that, out to the edge. The distance is to the nearest point of the target, as the burst measures who is hit.
     */
    public static int stacksAt(double distanceBlocks, double radiusBlocks) {
        if (distanceBlocks <= CORE_BLOCKS) {
            return CORE_STACKS;
        }
        return distanceBlocks <= radiusBlocks * MIDDLE_SHARE_OF_RADIUS ? MIDDLE_STACKS : EDGE_STACKS;
    }
}
