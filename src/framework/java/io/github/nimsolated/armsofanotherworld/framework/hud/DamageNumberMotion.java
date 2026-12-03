package io.github.nimsolated.armsofanotherworld.framework.hud;

/** How a floating damage number moves and fades over its short life. Ages are in ticks and may be fractions. */
public final class DamageNumberMotion {

    /** About a second and a fifth. */
    public static final double LIFE_TICKS = 24;
    /** How high it ends up above where it started, in blocks. */
    public static final double RISE_BLOCKS = 0.8;
    /** It stays fully visible for this share of its life and then fades out. */
    private static final double VISIBLE_SHARE = 0.5;
    /** A critical number pops in this many times its size... */
    public static final double CRITICAL_POP_START = 2.0;
    /** ...and settles to its size over this many ticks, so the hit lands with a punch and is then read at its usual size. */
    public static final double CRITICAL_POP_TICKS = 4;
    /** A critical number starts in the flash colour and turns into its own over this many ticks. */
    public static final double CRITICAL_FLASH_TICKS = 8;

    private DamageNumberMotion() {
    }

    /** How many times its size a critical number is drawn: {@link #CRITICAL_POP_START} at once, easing down to 1. */
    public static double criticalPop(double ageTicks) {
        double left = 1 - Math.clamp(ageTicks / CRITICAL_POP_TICKS, 0.0, 1.0);
        return 1 + (CRITICAL_POP_START - 1) * left * left;
    }

    /** The share of the flash colour in a critical number, from 1 at once down to 0. */
    public static double criticalFlash(double ageTicks) {
        return 1 - Math.clamp(ageTicks / CRITICAL_FLASH_TICKS, 0.0, 1.0);
    }

    /** {@code rgb} with {@code share} (0 to 1) of {@code towardRgb} mixed in, channel by channel. */
    public static int mix(int rgb, int towardRgb, double share) {
        int mixed = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = (rgb >> shift) & 0xFF;
            int to = (towardRgb >> shift) & 0xFF;
            mixed |= (int) Math.round(from + (to - from) * share) << shift;
        }
        return mixed;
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
