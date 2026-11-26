package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DeepWoundsMathTest {

    private static final double TOLERANCE = 1e-9;

    @ParameterizedTest
    @CsvSource({
            "0, 0.15",
            "3, 0.195",
            "4, 0.21",
            "5, 0.225",
            "10, 0.30"
    })
    void eachMasteryLevelAddsOneAndAHalfPercent(int masteryLevel, double expectedShare) {
        assertEquals(expectedShare, DeepWoundsMath.sharePerStack(masteryLevel), TOLERANCE);
    }

    /** The table of the design document, with the Reaper's power of 10 plus 0.5 for each mastery level. */
    @ParameterizedTest
    @CsvSource({
            "0, 10.0, 1.5, 9.0, 54.0",
            "4, 12.0, 2.52, 15.12, 90.72",
            "10, 15.0, 4.5, 27.0, 162.0"
    })
    void damageForOneAndSixStacksMatchesTheDesignTable(int masteryLevel, double power, double perStack, double sixStacks, double overSixSeconds) {
        double share = DeepWoundsMath.sharePerStack(masteryLevel);

        assertEquals(perStack, share * power, TOLERANCE);
        assertEquals(sixStacks, 6 * share * power, TOLERANCE);
        assertEquals(overSixSeconds, 6 * 6 * share * power, TOLERANCE);
    }

    @Test
    void aNegativeLevelIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> DeepWoundsMath.sharePerStack(-1));
    }
}
