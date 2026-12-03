package io.github.nimsolated.armsofanotherworld.framework.hud;

import java.util.Locale;

/** How the stats panel writes a value, the same in every language so the panel's width does not jump. */
public final class StatText {

    private StatText() {
    }

    /** One decimal: "10.0". */
    public static String oneDecimal(double value) {
        return String.format(Locale.ROOT, "%.1f", finite(value));
    }

    /** Two decimals: "1.25". */
    public static String twoDecimals(double value) {
        return String.format(Locale.ROOT, "%.2f", finite(value));
    }

    /** One decimal and "/s": "4.3/s". */
    public static String perSecond(double value) {
        return oneDecimal(value) + "/s";
    }

    /** Two decimals and "/s", for attacks per second where 1.25 and 1.33 must differ: "1.25/s". */
    public static String perSecondFine(double value) {
        return twoDecimals(value) + "/s";
    }

    /** At most one decimal, none when it is whole: "200%", "27.1%". */
    public static String percent(double value) {
        return trimmed(value) + "%";
    }

    /** A flat and a percent part of one stat: "20 | 30%". */
    public static String flatAndPercent(double flat, double percent) {
        return trimmed(flat) + " | " + percent(percent);
    }

    /** At most one decimal, none when it rounds to a whole number: "20", "12.5". */
    public static String trimmed(double value) {
        double tenths = Math.round(finite(value) * 10.0) / 10.0;
        if (tenths == Math.rint(tenths)) {
            return String.format(Locale.ROOT, "%d", (long) tenths);
        }
        return String.format(Locale.ROOT, "%.1f", tenths);
    }

    /** A stat can be huge or broken by a command; the panel shows 0 rather than "NaN" or "Infinity". */
    private static double finite(double value) {
        return Double.isFinite(value) ? value : 0.0;
    }
}
