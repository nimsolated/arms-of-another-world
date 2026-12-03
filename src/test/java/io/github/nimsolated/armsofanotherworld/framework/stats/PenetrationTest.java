package io.github.nimsolated.armsofanotherworld.framework.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PenetrationTest {

    private static final double TOLERANCE = 1e-9;

    /** The design document's table: resistance, percent penetration, flat penetration, resistance left. */
    @ParameterizedTest
    @CsvSource({
            "100, 0, 0, 100",
            "100, 30, 0, 70",
            "100, 0, 20, 80",
            "100, 30, 20, 50",
            "10, 0, 25, 0",
            "200, 50, 50, 50",
            "100, 100, 0, 0",
            "0, 30, 20, 0",
            "-50, 30, 20, -50"
    })
    void percentComesFirstThenFlatAndNegativeResistanceIsUntouched(double resistance, double percent, double flat, double expected) {
        assertEquals(expected, Penetration.effectiveResistance(resistance, percent, flat), TOLERANCE);
    }

    @Test
    void flatFirstWouldGiveADifferentAnswerSoTheOrderMatters() {
        // Flat first: (100 - 20) * 0.7 = 56. Percent first, as decided: 100 * 0.7 - 20 = 50.
        assertEquals(50.0, Penetration.effectiveResistance(100, 30, 20), TOLERANCE);
    }

    @Test
    void outOfRangePenetrationIsClamped() {
        assertEquals(0.0, Penetration.effectiveResistance(100, 150, 0), TOLERANCE);
        assertEquals(100.0, Penetration.effectiveResistance(100, -20, -5), TOLERANCE);
    }

    @Test
    void notANumberIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> Penetration.effectiveResistance(Double.NaN, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> Penetration.effectiveResistance(100, Double.NaN, 0));
        assertThrows(IllegalArgumentException.class, () -> Penetration.effectiveResistance(100, 0, Double.NaN));
    }
}
