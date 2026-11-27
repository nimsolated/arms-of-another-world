package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CrimsonPactMathTest {

    private static final double SHARE = 0.20;
    private static final double RATIO = 1.5;
    private static final double LEFT = CrimsonPactMath.MIN_HEALTH_LEFT;

    private static double lost(double health, double max) {
        return CrimsonPactMath.healthLost(health, max, SHARE, LEFT);
    }

    @Test
    void theGddWorkedExamplesHold() {
        assertEquals(4.0, lost(20, 20), 1e-9, "a fifth of 20 maximum health is lost");
        assertEquals(6.0, CrimsonPactMath.powerGained(4, RATIO), 1e-9, "and 150% of it is gained");
        assertEquals(8.0, lost(40, 40), 1e-9, "with 40 maximum health the cost is 8");
        assertEquals(12.0, CrimsonPactMath.powerGained(8, RATIO), 1e-9);
    }

    @Test
    void theCostIsAShareOfMaximumHealthNotOfWhatIsLeft() {
        assertEquals(4.0, lost(15, 20), 1e-9, "hurt, the cost is still a fifth of 20");
        assertEquals(4.0, lost(5, 20), 1e-9, "also at 5 health, which leaves 1");
    }

    @Test
    void aReaperWithLessThanTheCostPaysWhatLeavesThemTheMinimum() {
        assertEquals(2.0, lost(3, 20), 1e-9, "at 3 health the cost is capped at 2, leaving 1");
        assertEquals(0.5, lost(1.5, 20), 1e-9);
        assertEquals(3.0, CrimsonPactMath.powerGained(lost(3, 20), RATIO), 1e-9, "and the power follows what was paid");
    }

    @Test
    void aReaperAtTheMinimumOrBelowPaysNothingAndGainsNothing() {
        assertEquals(0.0, lost(1, 20), 1e-9);
        assertEquals(0.0, lost(0.5, 20), 1e-9, "below the minimum is not a negative cost");
        assertEquals(0.0, lost(0, 20), 1e-9);
        assertEquals(0.0, CrimsonPactMath.powerGained(0, RATIO));
    }

    @Test
    void theSacrificeNeverLeavesLessThanTheMinimumForAnyHealthMaximumOrShare() {
        for (double max : new double[] {1, 2, 10, 20, 40, 1000}) {
            for (double share : new double[] {0.01, 0.2, 0.5, 1.0}) {
                for (double health = 0; health <= max; health += max / 40) {
                    double lost = CrimsonPactMath.healthLost(health, max, share, LEFT);
                    assertTrue(lost >= 0, "never negative: " + health + "/" + max + " share " + share);
                    assertTrue(health - lost >= Math.min(health, LEFT) - 1e-9,
                            "left " + (health - lost) + " of " + health + "/" + max + " share " + share);
                }
            }
        }
    }

    @Test
    void aShareOutsideZeroToOneIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> CrimsonPactMath.healthLost(20, 20, 1.5, LEFT));
        assertThrows(IllegalArgumentException.class, () -> CrimsonPactMath.healthLost(20, 20, -0.1, LEFT));
        assertThrows(IllegalArgumentException.class, () -> CrimsonPactMath.healthLost(20, 20, Double.NaN, LEFT));
    }

    @Test
    void invalidInputsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> CrimsonPactMath.healthLost(-1, 20, SHARE, LEFT));
        assertThrows(IllegalArgumentException.class, () -> CrimsonPactMath.healthLost(Double.NaN, 20, SHARE, LEFT));
        assertThrows(IllegalArgumentException.class, () -> CrimsonPactMath.healthLost(20, Double.POSITIVE_INFINITY, SHARE, LEFT));
        assertThrows(IllegalArgumentException.class, () -> CrimsonPactMath.healthLost(20, -20, SHARE, LEFT));
        assertThrows(IllegalArgumentException.class, () -> CrimsonPactMath.healthLost(20, 20, SHARE, -1));
        assertThrows(IllegalArgumentException.class, () -> CrimsonPactMath.powerGained(-1, RATIO));
        assertThrows(IllegalArgumentException.class, () -> CrimsonPactMath.powerGained(5, -1));
        assertThrows(IllegalArgumentException.class, () -> CrimsonPactMath.powerGained(Double.NaN, RATIO));
    }
}
