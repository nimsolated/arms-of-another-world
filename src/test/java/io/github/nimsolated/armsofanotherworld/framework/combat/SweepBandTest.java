package io.github.nimsolated.armsofanotherworld.framework.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The drawn slash must cover exactly the arc that hits: these tests hold its geometry to {@link Arc}, which the combat uses. */
class SweepBandTest {

    private static final double[] YAWS = {0, 45, 90, 180, -90, 137.5};

    /** The direction a player at this yaw faces, as Minecraft's {@code Vec3.directionFromRotation(0, yaw)} gives it. */
    private static double[] forward(double yawDegrees) {
        double yaw = Math.toRadians(yawDegrees);
        return new double[] {-Math.sin(yaw), Math.cos(yaw)};
    }

    private static boolean hit(double yawDegrees, double angleRadians, double arcDegrees) {
        double[] look = forward(yawDegrees);
        double[] at = SweepBand.offset(yawDegrees, angleRadians, 3.5);
        return Arc.contains(look[0], look[1], at[0], at[1], arcDegrees);
    }

    @Test
    void theEdgesSpanExactlyTheArcAndAreSymmetricAboutForward() {
        double[] edges = SweepBand.edgeAngles(120, 4);

        assertEquals(5, edges.length);
        assertEquals(-Math.toRadians(60), edges[0], 1e-12);
        assertEquals(Math.toRadians(60), edges[4], 1e-12);
        assertEquals(0.0, edges[2], 1e-12, "the middle edge is straight ahead");
        for (int index = 0; index < edges.length; index++) {
            assertEquals(-edges[edges.length - 1 - index], edges[index], 1e-12);
        }
    }

    @Test
    void theTwoEndsSitOnTheEdgeOfTheHitArcAndNothingDrawnIsOutsideIt() {
        for (double arc : new double[] {30, 90, 120, 200, 300}) {
            double half = Math.toRadians(arc / 2);
            double beyond = Math.toRadians(0.5);
            for (double yaw : YAWS) {
                assertTrue(hit(yaw, -half, arc), "left end, arc " + arc + " yaw " + yaw);
                assertTrue(hit(yaw, half, arc), "right end, arc " + arc + " yaw " + yaw);
                assertFalse(hit(yaw, half + beyond, arc), "just past the end, arc " + arc + " yaw " + yaw);
                assertFalse(hit(yaw, -half - beyond, arc), "just past the other end, arc " + arc + " yaw " + yaw);
                for (double edge : SweepBand.edgeAngles(arc, SweepBand.segments(arc))) {
                    assertTrue(hit(yaw, edge, arc), "an edge of the band is inside the hit arc: " + edge);
                }
            }
        }
    }

    @Test
    void aFullCircleReachesEverywhere() {
        double[] edges = SweepBand.edgeAngles(360, SweepBand.segments(360));

        assertEquals(-Math.PI, edges[0], 1e-12);
        assertEquals(Math.PI, edges[edges.length - 1], 1e-12);
        for (double edge : edges) {
            assertTrue(hit(30, edge, 360));
        }
    }

    @Test
    void theOffsetIsTheRadiusAwayAndZeroIsStraightAheadAtEveryYaw() {
        for (double yaw : YAWS) {
            double[] ahead = SweepBand.offset(yaw, 0, 3.5);
            double[] look = forward(yaw);
            assertEquals(look[0] * 3.5, ahead[0], 1e-9, "x ahead at yaw " + yaw);
            assertEquals(look[1] * 3.5, ahead[1], 1e-9, "z ahead at yaw " + yaw);
            for (double angle = -3.0; angle <= 3.0; angle += 0.5) {
                double[] at = SweepBand.offset(yaw, angle, 3.5);
                assertEquals(3.5, Math.hypot(at[0], at[1]), 1e-9);
            }
        }
        double[] south = SweepBand.offset(0, 0, 1);
        assertEquals(0.0, south[0], 1e-9);
        assertEquals(1.0, south[1], 1e-9, "yaw 0 faces +z");
        double[] west = SweepBand.offset(90, 0, 1);
        assertEquals(-1.0, west[0], 1e-9, "yaw 90 faces -x");
        double[] left = SweepBand.offset(0, Math.PI / 2, 1);
        assertEquals(1.0, left[0], 1e-9, "a positive angle is toward the left, which is +x when facing +z");
        assertEquals(0.0, left[1], 1e-9);
    }

    @Test
    void theNumberOfSegmentsFollowsTheArcWithinItsLimits() {
        assertEquals(1, SweepBand.segments(0.5));
        assertEquals(5, SweepBand.segments(30));
        assertEquals(20, SweepBand.segments(120));
        assertEquals(60, SweepBand.segments(360));
        assertEquals(60, SweepBand.segments(1000), "never more than the limit");
    }

    @Test
    void theBandIsAQuarterOfTheRadiusThickWithinLimits() {
        assertEquals(0.875, SweepBand.thickness(3.5), 1e-12);
        assertEquals(0.5, SweepBand.thickness(1.0), 1e-12, "never thinner than the minimum");
        assertEquals(1.1, SweepBand.thickness(8.0), 1e-12, "never thicker than the maximum");
    }

    @Test
    void badInputIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> SweepBand.edgeAngles(120, 0));
        assertThrows(IllegalArgumentException.class, () -> SweepBand.edgeAngles(-1, 4));
        assertThrows(IllegalArgumentException.class, () -> SweepBand.edgeAngles(361, 4));
        assertThrows(IllegalArgumentException.class, () -> SweepBand.edgeAngles(Double.NaN, 4));
    }
}
