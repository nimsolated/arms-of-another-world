package io.github.nimsolated.armsofanotherworld.framework.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Walking (4.317), sprinting (5.612) and the plain jump (1.2522) are the Minecraft Wiki's numbers. The game computes in
 * floats, so its Jump Boost heights differ from these double-precision ones in the fourth decimal.
 */
class MobilityTest {

    private static final double TOLERANCE = 1e-3;

    @ParameterizedTest
    @CsvSource({
            "0.1, 4.317",
            "0.13, 5.612",
            "0.0, 0.0",
            "-0.1, 0.0"
    })
    void movementSpeedInBlocksPerSecond(double speed, double expected) {
        assertEquals(expected, Mobility.blocksPerSecond(speed), TOLERANCE);
    }

    @ParameterizedTest
    @CsvSource({
            "0.42, 0, 1.2522",
            "0.42, 1, 1.8361",
            "0.42, 2, 2.5168",
            "0.0, 0, 0.0",
            "0.42, -3, 1.2522"
    })
    void jumpHeightInBlocks(double strength, int boost, double expected) {
        assertEquals(expected, Mobility.jumpHeight(strength, boost), TOLERANCE);
    }

    @Test
    void badInputIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> Mobility.blocksPerSecond(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> Mobility.jumpHeight(Double.POSITIVE_INFINITY, 0));
    }
}
