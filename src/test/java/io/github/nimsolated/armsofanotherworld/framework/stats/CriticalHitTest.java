package io.github.nimsolated.armsofanotherworld.framework.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CriticalHitTest {

    private static final double TOLERANCE = 1e-9;
    /** The highest value a uniform roll in [0, 1) can take. */
    private static final double HIGHEST_ROLL = Math.nextDown(1.0);

    @ParameterizedTest
    @CsvSource({
            "0.0, 25, true",
            "0.2499, 25, true",
            "0.25, 25, false",
            "0.9, 25, false",
            "0.0, 0, false"
    })
    void aRollBelowTheChanceCrits(double roll, double chance, boolean expected) {
        assertEquals(expected, CriticalHit.isCritical(roll, chance));
    }

    @Test
    void oneHundredPercentAlwaysCritsAndZeroNeverDoes() {
        assertTrue(CriticalHit.isCritical(HIGHEST_ROLL, 100));
        assertFalse(CriticalHit.isCritical(0.0, 0));
        assertFalse(CriticalHit.isCritical(0.0, -10));
    }

    @ParameterizedTest
    @CsvSource({
            "10, 200, 20",
            "10, 250, 25",
            "10, 100, 10",
            "10, 50, 10",
            "0, 200, 0"
    })
    void critDamageIsAPercentOfTheHitAndNeverLowersIt(double damage, double percent, double expected) {
        assertEquals(expected, CriticalHit.damage(damage, percent), TOLERANCE);
    }

    @Test
    void badInputIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> CriticalHit.isCritical(Double.NaN, 25));
        assertThrows(IllegalArgumentException.class, () -> CriticalHit.damage(-1, 200));
        assertThrows(IllegalArgumentException.class, () -> CriticalHit.damage(Double.POSITIVE_INFINITY, 200));
        assertThrows(IllegalArgumentException.class, () -> CriticalHit.damage(10, Double.NaN));
    }
}
