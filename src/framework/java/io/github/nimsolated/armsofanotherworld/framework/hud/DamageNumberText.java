package io.github.nimsolated.armsofanotherworld.framework.hud;

import java.util.Locale;

/** How a damage number is written. */
public final class DamageNumberText {

    private static final double WHOLE_FROM = 10.0;
    private static final double SMALLEST_SHOWN = 0.1;

    private DamageNumberText() {
    }

    /**
     * Ten or more is a whole number, and less than ten has one decimal, left off when it would be zero: 26, 4.5, 1.2, 6.
     * An amount so small that it would round to nothing still shows as 0.1, since something was dealt. Nothing at all is
     * written for no damage, or for an amount that is negative or not a number.
     */
    public static String format(double amount) {
        if (!Double.isFinite(amount) || amount <= 0) {
            return "";
        }
        double tenths = Math.max(SMALLEST_SHOWN, Math.round(amount * 10) / 10.0);
        if (tenths >= WHOLE_FROM) {
            return Long.toString(Math.round(amount));
        }
        return tenths == Math.rint(tenths)
                ? Long.toString(Math.round(tenths))
                : String.format(Locale.ROOT, "%.1f", tenths);
    }
}
