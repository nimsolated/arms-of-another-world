package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class VerdictHeightTest {

    @Test
    void theScytheStartsAtTheTopAndEndsOnTheGround() {
        assertEquals(VerdictMath.HOVER_START_BLOCKS, VerdictMath.height(60, 60), 1e-9);
        assertEquals(VerdictMath.LANDED_BLOCKS, VerdictMath.height(0, 60), 1e-9);
        assertEquals(VerdictMath.LANDED_BLOCKS, VerdictMath.height(-5, 60), 1e-9, "a late tick is on the ground, not under it");
    }

    @Test
    void itNeverRisesAsTheTimeRunsOutAndStaysBetweenTheGroundAndTheTop() {
        for (int total : new int[] {1, 5, 10, 11, 20, 60, 600}) {
            double previous = Double.MAX_VALUE;
            for (int left = total; left >= 0; left--) {
                double height = VerdictMath.height(left, total);
                assertTrue(height <= previous + 1e-9, "rose at " + left + " of " + total);
                assertTrue(height >= VerdictMath.LANDED_BLOCKS - 1e-9 && height <= VerdictMath.HOVER_START_BLOCKS + 1e-9, "out of range at " + left + " of " + total + ": " + height);
                previous = height;
            }
        }
    }

    @Test
    void mostOfTheHeightIsLostInTheLastHalfSecond() {
        double beforeTheFall = VerdictMath.height(10, 60);
        assertEquals(VerdictMath.HOVER_END_BLOCKS, beforeTheFall, 1e-9, "the fall starts from the lower hovering height");
        assertTrue(VerdictMath.height(5, 60) < 0.8, "a quarter of the fall left is still above the ground by less than a block");
        assertTrue(VerdictMath.height(9, 60) > 2.0, "and the first tick of the fall drops only a little");
    }

    @Test
    void theHeightIsContinuousWhereTheFallBegins() {
        assertEquals(VerdictMath.height(10, 60), VerdictMath.height(11, 60), 0.1);
    }
}
