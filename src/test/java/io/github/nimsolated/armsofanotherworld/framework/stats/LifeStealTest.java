package io.github.nimsolated.armsofanotherworld.framework.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LifeStealTest {

    private static final double TOLERANCE = 1e-9;

    /** Damage dealt after resistance, the share in percent, the health healed. */
    @ParameterizedTest
    @CsvSource({
            "15, 20, 3",
            "15, 0, 0",
            "15, 100, 15",
            "15, 120, 18",
            "0, 20, 0",
            "15, -10, 0",
            "-5, 20, 0"
    })
    void healsItsShareOfTheDamageDealt(double dealt, double percent, double expected) {
        assertEquals(expected, LifeSteal.heal(dealt, percent), TOLERANCE);
    }

    @Test
    void endlessDamageHealsNothingRatherThanEndlessHealth() {
        assertEquals(0.0, LifeSteal.heal(Double.POSITIVE_INFINITY, 20), TOLERANCE);
    }

    @Test
    void notANumberIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> LifeSteal.heal(Double.NaN, 20));
        assertThrows(IllegalArgumentException.class, () -> LifeSteal.heal(10, Double.NaN));
    }
}
