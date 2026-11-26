package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class CrimsonFlowerMathTest {

    private static final double SHARE = 2.6;

    @Test
    void theGddTableHolds() {
        assertEquals(26.0, CrimsonFlowerMath.burstDamage(10, SHARE), 1e-9, "level 0");
        assertEquals(39.0, CrimsonFlowerMath.burstDamage(15, SHARE), 1e-9, "level 10");
        assertEquals(65.0, CrimsonFlowerMath.burstDamage(25, SHARE), 1e-9, "level 0 during Crimson Pact");
        assertEquals(78.0, CrimsonFlowerMath.burstDamage(30, SHARE), 1e-9, "level 10 during Crimson Pact");
    }

    @Test
    void noPowerOrNoShareMeansNoDamage() {
        assertEquals(0.0, CrimsonFlowerMath.burstDamage(0, SHARE));
        assertEquals(0.0, CrimsonFlowerMath.burstDamage(10, 0));
    }

    @Test
    void invalidInputsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> CrimsonFlowerMath.burstDamage(-1, SHARE));
        assertThrows(IllegalArgumentException.class, () -> CrimsonFlowerMath.burstDamage(10, -0.1));
        assertThrows(IllegalArgumentException.class, () -> CrimsonFlowerMath.burstDamage(Double.NaN, SHARE));
        assertThrows(IllegalArgumentException.class, () -> CrimsonFlowerMath.burstDamage(10, Double.POSITIVE_INFINITY));
    }
}
