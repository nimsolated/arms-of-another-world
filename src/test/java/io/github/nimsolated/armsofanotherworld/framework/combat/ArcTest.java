package io.github.nimsolated.armsofanotherworld.framework.combat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The attacker looks along +z, so a target at (dx, dz) with dz above 0 is in front. */
class ArcTest {

    private static boolean inFront120(double dx, double dz) {
        return Arc.contains(0, 1, dx, dz, 120);
    }

    private static double[] atAngle(double degrees) {
        double radians = Math.toRadians(degrees);
        return new double[] {Math.sin(radians) * 3, Math.cos(radians) * 3};
    }

    @Test
    void aTargetStraightAheadIsInside() {
        assertTrue(inFront120(0, 3));
    }

    @Test
    void aTargetWithinHalfTheArcOnEitherSideIsInside() {
        assertTrue(inFront120(atAngle(59)[0], atAngle(59)[1]));
        assertTrue(inFront120(atAngle(-59)[0], atAngle(-59)[1]));
    }

    @Test
    void theEdgeOfTheArcCounts() {
        assertTrue(inFront120(atAngle(60)[0], atAngle(60)[1]));
        assertTrue(inFront120(atAngle(-60)[0], atAngle(-60)[1]));
    }

    @Test
    void aTargetPastTheEdgeOrBehindIsOutside() {
        assertFalse(inFront120(atAngle(61)[0], atAngle(61)[1]));
        assertFalse(inFront120(atAngle(-61)[0], atAngle(-61)[1]));
        assertFalse(inFront120(0, -3));
        assertFalse(inFront120(3, 0));
    }

    /** A mob standing right over the attacker has no side to be on, so it is hit rather than missed. */
    @Test
    void aTargetDirectlyAboveOrBelowIsInside() {
        assertTrue(inFront120(0, 0));
        assertTrue(inFront120(1e-9, -1e-9));
    }

    @Test
    void aFullCircleIncludesEveryDirection() {
        assertTrue(Arc.contains(0, 1, 0, -3, 360));
        assertTrue(Arc.contains(0, 1, -3, 0, 360));
    }

    @Test
    void theLookDirectionNeedNotBeAUnitVector() {
        assertTrue(Arc.contains(0, 10, 0, 0.5, 120));
        assertFalse(Arc.contains(0, 10, 0, -0.5, 120));
        assertTrue(Arc.contains(5, 5, 4, 4.1, 30));
    }

    @Test
    void badInputIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> Arc.contains(0, 0, 1, 1, 120));
        assertThrows(IllegalArgumentException.class, () -> Arc.contains(Double.NaN, 1, 1, 1, 120));
        assertThrows(IllegalArgumentException.class, () -> Arc.contains(0, 1, Double.NaN, 1, 120));
        assertThrows(IllegalArgumentException.class, () -> Arc.contains(0, 1, 1, 1, -1));
        assertThrows(IllegalArgumentException.class, () -> Arc.contains(0, 1, 1, 1, 361));
        assertThrows(IllegalArgumentException.class, () -> Arc.contains(0, 1, 1, 1, Double.NaN));
    }
}
