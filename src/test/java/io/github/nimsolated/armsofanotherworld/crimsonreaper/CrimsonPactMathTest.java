package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CrimsonPactMathTest {

    private static final double SHARE = 0.25;
    private static final double RATIO = 3.0;

    @Test
    void theGddWorkedExamplesHold() {
        assertEquals(5.0, CrimsonPactMath.healthLost(20, SHARE), 1e-9, "at 20 HP the Reaper loses 5");
        assertEquals(15.0, CrimsonPactMath.powerGained(5, RATIO), 1e-9, "and gains 15 power");
        assertEquals(2.0, CrimsonPactMath.healthLost(8, SHARE), 1e-9);
        assertEquals(6.0, CrimsonPactMath.powerGained(2, RATIO), 1e-9, "more health is worth more power");
    }

    @Test
    void theLossIsAShareOfCurrentHealthSoItNeverReachesZero() {
        for (double health : new double[] {0.01, 0.5, 1, 7.3, 20, 1000}) {
            double lost = CrimsonPactMath.healthLost(health, SHARE);
            assertTrue(lost < health, "health " + health);
            assertTrue(health - lost > 0, "health " + health);
        }
        assertEquals(0.25, CrimsonPactMath.healthLost(1, SHARE), 1e-9);
    }

    @Test
    void noHealthCostsNothingAndGivesNothing() {
        assertEquals(0.0, CrimsonPactMath.healthLost(0, SHARE));
        assertEquals(0.0, CrimsonPactMath.powerGained(0, RATIO));
    }

    @Test
    void aShareOfOneWouldKillSoItIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> CrimsonPactMath.healthLost(20, 1.0));
        assertThrows(IllegalArgumentException.class, () -> CrimsonPactMath.healthLost(20, 1.5));
        assertThrows(IllegalArgumentException.class, () -> CrimsonPactMath.healthLost(20, -0.1));
    }

    @Test
    void invalidInputsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> CrimsonPactMath.healthLost(-1, SHARE));
        assertThrows(IllegalArgumentException.class, () -> CrimsonPactMath.healthLost(Double.NaN, SHARE));
        assertThrows(IllegalArgumentException.class, () -> CrimsonPactMath.healthLost(Double.POSITIVE_INFINITY, SHARE));
        assertThrows(IllegalArgumentException.class, () -> CrimsonPactMath.healthLost(20, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> CrimsonPactMath.powerGained(-1, RATIO));
        assertThrows(IllegalArgumentException.class, () -> CrimsonPactMath.powerGained(5, -1));
        assertThrows(IllegalArgumentException.class, () -> CrimsonPactMath.powerGained(Double.NaN, RATIO));
    }
}
