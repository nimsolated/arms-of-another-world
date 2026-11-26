package io.github.nimsolated.armsofanotherworld.framework.hud;

/** How a floating damage number moves and fades over its short life. Ages are in ticks and may be fractions. */
public final class DamageNumberMotion {

    /** About a second and a fifth. */
    public static final double LIFE_TICKS = 24;
    /** How high it ends up above where it started, in blocks. */
    public static final double RISE_BLOCKS = 0.8;
    /** It stays fully visible for this share of its life and then fades out. */
    private static final double VISIBLE_SHARE = 0.5;

    private DamageNumberMotion() {
    }

    /** Blocks risen after this long: fast at first and slowing down, from 0 up to {@link #RISE_BLOCKS}. */
    public static double rise(double ageTicks) {
        double left = 1 - progress(ageTicks);
        return RISE_BLOCKS * (1 - left * left);
    }

    /** How opaque it is, from 1 down to 0. */
    public static double alpha(double ageTicks) {
        double progress = progress(ageTicks);
        return progress <= VISIBLE_SHARE ? 1.0 : 1.0 - (progress - VISIBLE_SHARE) / (1.0 - VISIBLE_SHARE);
    }

    public static boolean expired(double ageTicks) {
        return ageTicks >= LIFE_TICKS;
    }

    private static double progress(double ageTicks) {
        return Math.clamp(ageTicks / LIFE_TICKS, 0.0, 1.0);
    }
}
