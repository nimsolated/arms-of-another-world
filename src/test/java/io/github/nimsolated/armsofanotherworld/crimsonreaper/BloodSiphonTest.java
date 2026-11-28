package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BloodSiphonTest {

    private static final double TOLERANCE = 1e-9;

    @ParameterizedTest
    @CsvSource({
            "0, 1.1875, 7.125",
            "3, 1.78125, 10.6875",
            "5, 2.1770833333333335, 13.0625",
            "7, 2.5729166666666665, 15.4375",
            "10, 3.1666666666666665, 19.0"
    })
    void damageGrowsWithMasteryLevel(int masteryLevel, double perInstance, double total) {
        assertEquals(perInstance, BloodSiphon.healthPerInstance(masteryLevel), TOLERANCE);
        assertEquals(total, BloodSiphon.totalHealth(masteryLevel), TOLERANCE);
    }

    /** The design fixes the total at 19 HP at the top mastery level, before resistance. */
    @Test
    void totalAtMaximumMasteryIsNineteenHealth() {
        assertEquals(19.0, BloodSiphon.totalHealth(10), TOLERANCE);
    }

    @Test
    void theInstancesAddUpToTheTotalAtEveryLevel() {
        for (int level = 0; level <= 10; level++) {
            assertEquals(BloodSiphon.totalHealth(level),
                    BloodSiphon.healthPerInstance(level) * BloodSiphon.BASE_INSTANCES, TOLERANCE);
        }
    }

    /** The growth between levels keeps the old ratio: level 10 drains 8/3 times what level 0 does. */
    @Test
    void masteryScalingKeepsTheOldRatio() {
        assertEquals(8.0 / 3.0, BloodSiphon.totalHealth(10) / BloodSiphon.totalHealth(0), TOLERANCE);
    }

    @Test
    void negativeMasteryLevelIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> BloodSiphon.totalHealth(-1));
        assertThrows(IllegalArgumentException.class, () -> BloodSiphon.healthPerInstance(-1));
    }
}
