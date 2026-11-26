package io.github.nimsolated.armsofanotherworld.framework.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.nimsolated.armsofanotherworld.framework.hud.RadialSweep.Point;
import java.util.List;
import org.junit.jupiter.api.Test;

class RadialSweepTest {

    private static final double TOLERANCE = 1e-9;

    private static void assertPoints(List<Point> actual, double... xy) {
        assertEquals(xy.length / 2, actual.size(), "number of points: " + actual);
        for (int index = 0; index < actual.size(); index++) {
            assertEquals(xy[index * 2], actual.get(index).x(), TOLERANCE, "x of point " + index + " in " + actual);
            assertEquals(xy[index * 2 + 1], actual.get(index).y(), TOLERANCE, "y of point " + index + " in " + actual);
        }
    }

    @Test
    void aFullSweepIsTheWholeSquareStartingAndEndingAtTheTop() {
        assertPoints(RadialSweep.wedge(0, 1),
                0.5, 0.5,
                0.5, 0, 1, 0, 1, 1, 0, 1, 0, 0,
                0.5, 0);
    }

    @Test
    void eachQuarterIsOneQuadrantOfTheSquare() {
        assertPoints(RadialSweep.wedge(0, 0.25), 0.5, 0.5, 0.5, 0, 1, 0, 1, 0.5);
        assertPoints(RadialSweep.wedge(0.25, 0.5), 0.5, 0.5, 1, 0.5, 1, 1, 0.5, 1);
        assertPoints(RadialSweep.wedge(0.5, 0.75), 0.5, 0.5, 0.5, 1, 0, 1, 0, 0.5);
        assertPoints(RadialSweep.wedge(0.75, 1), 0.5, 0.5, 0, 0.5, 0, 0, 0.5, 0);
    }

    @Test
    void aSweepThatEndsOnACornerDoesNotRepeatIt() {
        assertPoints(RadialSweep.wedge(0, 0.125), 0.5, 0.5, 0.5, 0, 1, 0);
        assertPoints(RadialSweep.wedge(0.125, 0.25), 0.5, 0.5, 1, 0, 1, 0.5);
    }

    @Test
    void aSweepInsideOneSideHasOnlyItsTwoEdgePoints() {
        // 0.0625 of a turn is 22.5 degrees from the top, which hits the top side at x = 0.5 + 0.5 * tan(22.5 degrees).
        double hit = 0.5 + 0.5 * Math.tan(Math.PI / 8);
        assertPoints(RadialSweep.wedge(0, 0.0625), 0.5, 0.5, 0.5, 0, hit, 0);
    }

    @Test
    void anEmptyOrBackwardsSweepHasNoPoints() {
        assertTrue(RadialSweep.wedge(0.3, 0.3).isEmpty());
        assertTrue(RadialSweep.wedge(0.5, 0.2).isEmpty());
        assertTrue(RadialSweep.wedge(1, 1).isEmpty());
    }

    @Test
    void fractionsOutsideZeroToOneAreClamped() {
        assertEquals(RadialSweep.wedge(0, 1), RadialSweep.wedge(-3, 7));
        assertTrue(RadialSweep.wedge(2, 3).isEmpty(), "both clamp to 1");
        assertTrue(RadialSweep.wedge(Double.NaN, 0.5).isEmpty(), "a number that is not one draws nothing");
    }
}
