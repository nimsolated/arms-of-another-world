package io.github.nimsolated.armsofanotherworld.framework.combat;

/**
 * The geometry of the slash that is drawn for a sweep: a band bent along the same arc that the sweep hits, as an {@link Arc}
 * describes it. Angles are in radians from straight ahead, positive toward the left, and the band is laid out on the ground
 * plane around the attacker.
 */
public final class SweepBand {

    private static final double DEGREES_PER_SEGMENT = 6.0;
    private static final int MAX_SEGMENTS = 60;
    private static final double THICKNESS_SHARE = 0.25;
    private static final double MIN_THICKNESS = 0.5;
    private static final double MAX_THICKNESS = 1.1;

    private SweepBand() {
    }

    /** How many pieces the band is drawn in: about one every 6 degrees, so it looks round, and never more than 60. */
    public static int segments(double arcDegrees) {
        return (int) Math.max(1, Math.min(MAX_SEGMENTS, Math.ceil(arcDegrees / DEGREES_PER_SEGMENT)));
    }

    /** The angle of every edge between pieces: {@code segments + 1} values from -arc/2 to +arc/2. */
    public static double[] edgeAngles(double arcDegrees, int segments) {
        if (segments < 1) {
            throw new IllegalArgumentException("a band needs at least one segment: " + segments);
        }
        if (!(arcDegrees >= 0 && arcDegrees <= 360)) {
            throw new IllegalArgumentException("the arc must be 0 to 360 degrees: " + arcDegrees);
        }
        double half = Math.toRadians(arcDegrees / 2);
        double[] edges = new double[segments + 1];
        for (int index = 0; index <= segments; index++) {
            edges[index] = -half + 2 * half * index / segments;
        }
        return edges;
    }

    /** How far the band reaches inward from its outer edge, in blocks: a quarter of the radius, within limits. */
    public static double thickness(double radius) {
        return Math.max(MIN_THICKNESS, Math.min(MAX_THICKNESS, radius * THICKNESS_SHARE));
    }

    /**
     * The horizontal offset {x, z} from the attacker to the point at this angle and radius, for an attacker facing
     * {@code yawDegrees} the way Minecraft does: yaw 0 faces +z and yaw 90 faces -x.
     */
    public static double[] offset(double yawDegrees, double angleRadians, double radius) {
        double yaw = Math.toRadians(yawDegrees);
        double forwardX = -Math.sin(yaw);
        double forwardZ = Math.cos(yaw);
        double leftX = Math.cos(yaw);
        double leftZ = Math.sin(yaw);
        double along = Math.cos(angleRadians) * radius;
        double aside = Math.sin(angleRadians) * radius;
        return new double[] {forwardX * along + leftX * aside, forwardZ * along + leftZ * aside};
    }
}
