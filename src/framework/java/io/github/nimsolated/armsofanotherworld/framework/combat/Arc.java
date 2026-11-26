package io.github.nimsolated.armsofanotherworld.framework.combat;

/** A frontal arc on the ground plane, for sweeps that hit everything in front of the attacker. */
public final class Arc {

    private static final double TINY = 1e-6;
    /** Rounding of the angle, so a target exactly on the edge of the arc counts as inside. */
    private static final double EDGE_TOLERANCE = 1e-9;

    private Arc() {
    }

    /**
     * @param lookX the horizontal direction the attacker faces, any length above 0
     * @param dx the horizontal offset from the attacker to the target
     * @param arcDegrees the whole width of the arc, from 0 to 360
     */
    public static boolean contains(double lookX, double lookZ, double dx, double dz, double arcDegrees) {
        if (!Double.isFinite(lookX) || !Double.isFinite(lookZ) || !Double.isFinite(dx) || !Double.isFinite(dz)) {
            throw new IllegalArgumentException("directions must be finite numbers");
        }
        if (!(arcDegrees >= 0 && arcDegrees <= 360)) {
            throw new IllegalArgumentException("the arc must be 0 to 360 degrees: " + arcDegrees);
        }
        double lookLength = Math.hypot(lookX, lookZ);
        if (lookLength < TINY) {
            throw new IllegalArgumentException("the look direction has no length");
        }
        double targetLength = Math.hypot(dx, dz);
        if (targetLength < TINY) {
            // Straight above or below has no side, so it is hit rather than missed.
            return true;
        }
        double cosine = (lookX * dx + lookZ * dz) / (lookLength * targetLength);
        return cosine >= Math.cos(Math.toRadians(arcDegrees / 2)) - EDGE_TOLERANCE;
    }
}
