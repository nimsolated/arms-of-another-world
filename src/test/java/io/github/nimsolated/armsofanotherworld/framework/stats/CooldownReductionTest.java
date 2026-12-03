package io.github.nimsolated.armsofanotherworld.framework.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CooldownReductionTest {

    private static final double TOLERANCE = 1e-9;

    @Test
    void sourcesMultiplyRatherThanAdd() {
        double twoTwenties = CooldownReduction.withReduction(CooldownReduction.withReduction(1.0, 20), 20);
        assertEquals(0.64, twoTwenties, TOLERANCE);
        assertEquals(36.0, CooldownReduction.percent(twoTwenties), TOLERANCE);
    }

    /** Three 10% picks: 0.9^3 = 0.729, so 27.1% shown. */
    @Test
    void threeTenPercentPicksGiveTwentySevenPointOnePercent() {
        double factor = 1.0;
        for (int pick = 0; pick < 3; pick++) {
            factor = CooldownReduction.withReduction(factor, 10);
        }
        assertEquals(0.729, factor, TOLERANCE);
        assertEquals(27.1, CooldownReduction.percent(factor), TOLERANCE);
    }

    @Test
    void noNumberOfSourcesReachesOneHundredPercent() {
        double factor = 1.0;
        for (int source = 0; source < 1_000; source++) {
            factor = CooldownReduction.withReduction(factor, 90);
        }
        assertEquals(CooldownReduction.MIN_FACTOR, factor, TOLERANCE);
        assertTrue(CooldownReduction.percent(factor) < 100.0);
        assertEquals(0.01, CooldownReduction.withReduction(1.0, 100), TOLERANCE);
        assertEquals(1.0, CooldownReduction.withReduction(1.0, -50), TOLERANCE);
    }

    /** Base ticks, factor, ticks after. The four Reaper cooldowns at 27.1%, a passive's cooldown, and the edges. */
    @ParameterizedTest
    @CsvSource({
            "320, 1.0, 320",
            "320, 0.729, 233",
            "520, 0.729, 379",
            "660, 0.729, 481",
            "2600, 0.729, 1895",
            "200, 0.9, 180",
            "1, 0.01, 1",
            "0, 0.5, 0",
            "-5, 0.5, -5"
    })
    void cooldownTicksAreRoundedAndNeverReachZero(long base, double factor, long expected) {
        assertEquals(expected, CooldownReduction.ticks(base, factor));
    }

    /**
     * One rule for every class cooldown: an ability's and a passive's (when the passive has one) both go through {@code ticks} with the
     * class's factor, so a 20 s cooldown of either at 10% and 20% reduction is 14.4 s.
     */
    @Test
    void aTwentySecondCooldownOfAnAbilityOrAPassiveAtTenAndTwentyPercentIsFourteenPointFourSeconds() {
        double factor = CooldownReduction.withReduction(CooldownReduction.withReduction(1.0, 10), 20);
        assertEquals(288, CooldownReduction.ticks(400, factor));
    }

    @Test
    void notANumberIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> CooldownReduction.withReduction(Double.NaN, 10));
        assertThrows(IllegalArgumentException.class, () -> CooldownReduction.withReduction(1.0, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> CooldownReduction.ticks(100, Double.NaN));
    }
}
