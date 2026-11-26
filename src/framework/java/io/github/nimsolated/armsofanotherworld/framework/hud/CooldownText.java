package io.github.nimsolated.armsofanotherworld.framework.hud;

/** The time left on a cooldown as it is written on a slot. */
public final class CooldownText {

    private static final int TICKS_PER_SECOND = 20;
    private static final int TICKS_PER_TENTH = 2;
    /** Ten seconds in tenths, from where whole seconds are shown instead. */
    private static final int WHOLE_SECONDS_FROM_TENTHS = 100;

    private CooldownText() {
    }

    /** Empty when ready, tenths under ten seconds and whole seconds above, always rounded up so it never reads 0 early. */
    public static String of(long remainingTicks) {
        if (remainingTicks <= 0) {
            return "";
        }
        long tenths = (remainingTicks + TICKS_PER_TENTH - 1) / TICKS_PER_TENTH;
        if (tenths >= WHOLE_SECONDS_FROM_TENTHS) {
            return Long.toString((remainingTicks + TICKS_PER_SECOND - 1) / TICKS_PER_SECOND);
        }
        return (tenths / 10) + "." + (tenths % 10);
    }
}
