package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class VerdictMathTest {

    private static final double OP_SHARE = 1.0;
    private static final double MISSING_SHARE = 0.3;

    @Test
    void theGddWorkedExamplesHold() {
        assertEquals(21.0, VerdictMath.damage(12, OP_SHARE, 40, 10, MISSING_SHARE), 1e-9, "level 4 against 10 of 40 HP");
        assertEquals(36.0, VerdictMath.damage(27, OP_SHARE, 40, 10, MISSING_SHARE), 1e-9, "the same during Crimson Pact");
    }

    @Test
    void aFullHealthTargetTakesOnlyThePowerShare() {
        assertEquals(12.0, VerdictMath.damage(12, OP_SHARE, 40, 40, MISSING_SHARE), 1e-9);
    }

    @Test
    void healthAboveTheMaximumNeverCountsAsNegativeMissingHealth() {
        assertEquals(12.0, VerdictMath.damage(12, OP_SHARE, 40, 60, MISSING_SHARE), 1e-9, "absorption or a changed maximum");
    }

    @Test
    void theSharesScaleTheirOwnTerm() {
        assertEquals(24.0 + 0.0, VerdictMath.damage(12, 2.0, 40, 40, MISSING_SHARE), 1e-9);
        assertEquals(12.0 + 15.0, VerdictMath.damage(12, OP_SHARE, 40, 10, 0.5), 1e-9);
        assertEquals(12.0, VerdictMath.damage(12, OP_SHARE, 40, 10, 0), 1e-9, "no missing health share");
    }

    @Test
    void invalidInputsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> VerdictMath.damage(-1, OP_SHARE, 40, 10, MISSING_SHARE));
        assertThrows(IllegalArgumentException.class, () -> VerdictMath.damage(12, -1, 40, 10, MISSING_SHARE));
        assertThrows(IllegalArgumentException.class, () -> VerdictMath.damage(12, OP_SHARE, -40, 10, MISSING_SHARE));
        assertThrows(IllegalArgumentException.class, () -> VerdictMath.damage(12, OP_SHARE, 40, -10, MISSING_SHARE));
        assertThrows(IllegalArgumentException.class, () -> VerdictMath.damage(12, OP_SHARE, 40, 10, -0.3));
        assertThrows(IllegalArgumentException.class, () -> VerdictMath.damage(Double.NaN, OP_SHARE, 40, 10, MISSING_SHARE));
        assertThrows(IllegalArgumentException.class, () -> VerdictMath.damage(12, OP_SHARE, Double.POSITIVE_INFINITY, 10, MISSING_SHARE));
    }
}
