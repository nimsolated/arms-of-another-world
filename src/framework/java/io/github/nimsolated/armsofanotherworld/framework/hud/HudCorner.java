package io.github.nimsolated.armsofanotherworld.framework.hud;

/** A corner of the screen a HUD panel can be drawn in, and where a box of a given size goes in it. All numbers are GUI pixels. */
public enum HudCorner {
    TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT;

    /** The left edge of a box {@code boxWidth} wide, {@code margin} in from the screen's side. */
    public double x(double screenWidth, double boxWidth, double margin) {
        return this == TOP_RIGHT ? screenWidth - margin - boxWidth : margin;
    }

    /**
     * The top edge of a box {@code boxHeight} high, {@code margin} in from the screen's top or bottom. A box at the top starts
     * {@code topClearance} lower, below what is drawn there already.
     */
    public double y(double screenHeight, double boxHeight, double margin, double topClearance) {
        return this == BOTTOM_LEFT ? screenHeight - margin - boxHeight : topClearance + margin;
    }
}
