package io.github.nimsolated.armsofanotherworld.framework.hud;

/** How big the HUD may be drawn, so that it does not run off the edge of a narrow screen. */
public final class HudFit {

    /** The HUD is never shrunk below this, so it stays visible even with almost no room. */
    private static final double MIN_SCALE = 0.25;

    private HudFit() {
    }

    /**
     * @param configuredScale the scale the player asked for, above 0
     * @param availableWidth the room there is for the HUD, which may be zero or negative on a very narrow screen
     * @param neededWidth how wide the HUD is at scale 1, above 0
     * @return the configured scale, or the smaller scale at which the HUD fits in the room, but never below a quarter
     */
    public static double scale(double configuredScale, double availableWidth, double neededWidth) {
        if (!(configuredScale > 0) || !Double.isFinite(configuredScale) || Double.isNaN(availableWidth) || !(neededWidth > 0)
                || !Double.isFinite(neededWidth)) {
            throw new IllegalArgumentException("invalid fit: " + configuredScale + ", " + availableWidth + ", " + neededWidth);
        }
        double fitting = availableWidth / neededWidth;
        return Math.max(MIN_SCALE, Math.min(configuredScale, fitting));
    }
}
