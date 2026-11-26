package io.github.nimsolated.armsofanotherworld.framework.hud;

/** How much a piece of text has to shrink to fit the room it is given. */
public final class LabelFit {

    private LabelFit() {
    }

    /**
     * @param textWidth the width of the text at normal size, in pixels
     * @param maxWidth the room it has, in pixels
     * @param minScale the smallest the text may get, above 0 and at most 1, so it stays readable
     * @return 1 when the text fits, otherwise the scale that makes it fit, never below {@code minScale}. A text that still
     *         does not fit at the minimum is for the caller to clip.
     */
    public static double scale(double textWidth, double maxWidth, double minScale) {
        if (!(textWidth >= 0) || !Double.isFinite(textWidth) || !(maxWidth > 0) || !Double.isFinite(maxWidth)
                || !(minScale > 0 && minScale <= 1)) {
            throw new IllegalArgumentException("invalid fit: " + textWidth + ", " + maxWidth + ", " + minScale);
        }
        if (textWidth <= maxWidth) {
            return 1.0;
        }
        return Math.max(minScale, maxWidth / textWidth);
    }
}
