package io.github.nimsolated.armsofanotherworld.framework.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AttackSpeedTest {

    private static final double TOLERANCE = 1e-9;

    /** Base interval, bonus percent, interval after. 16 to 8 at +100% is what the Agile Reaper pick does today. */
    @ParameterizedTest
    @CsvSource({
            "16, 0, 16",
            "16, 100, 8",
            "16, 30, 12",
            "16, 300, 4",
            "16, -50, 32",
            "16, -200, 160",
            "1, 100, 1",
            "5, 100, 3",
            "0, 100, 0"
    })
    void theIntervalShrinksWithTheBonusAndStaysAtLeastOneTick(long base, double bonus, long expected) {
        assertEquals(expected, AttackSpeed.intervalTicks(base, bonus));
    }

    @ParameterizedTest
    @CsvSource({
            "16, 1.25",
            "8, 2.5",
            "12, 1.6666666666666667",
            "0, 0"
    })
    void attacksPerSecondComeFromTheRoundedInterval(long interval, double expected) {
        assertEquals(expected, AttackSpeed.attacksPerSecond(interval), TOLERANCE);
    }

    @ParameterizedTest
    @CsvSource({
            "16, 16, 100",
            "16, 8, 200",
            "16, 12, 133",
            "16, 32, 50",
            "0, 8, 100"
    })
    void swingsPlayFastEnoughToFitTheInterval(long base, long interval, int expected) {
        assertEquals(expected, AttackSpeed.swingSpeedPercent(base, interval));
    }

    @Test
    void notANumberIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> AttackSpeed.intervalTicks(16, Double.NaN));
    }
}
