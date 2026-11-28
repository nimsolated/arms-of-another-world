package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReapDash.Step;
import org.junit.jupiter.api.Test;

class ReapDashTest {

    private static double[] walk(ReapDash dash, long from, long to) {
        double x = 0;
        double z = 0;
        for (long tick = from; tick <= to; tick++) {
            Step step = dash.step(tick);
            x += step.velocityX();
            z += step.velocityZ();
        }
        return new double[] {x, z};
    }

    @Test
    void theSweepIsNeverDueBeforeItsTimeEvenIfTheClientHasAlreadyReported() {
        ReapDash dash = new ReapDash(100, 7, 3.0, 0);
        dash.clientDone();
        for (long tick = 90; tick < 107; tick++) {
            assertFalse(dash.sweepDue(tick), "not due on tick " + tick + ": a report cannot bring the sweep forward");
        }
        assertTrue(dash.sweepDue(107), "due on its own tick once the client has reported");
        assertTrue(dash.sweepDue(108));
    }

    @Test
    void theSweepWaitsForTheClientAfterItsTimeButOnlyForTheCap() {
        ReapDash dash = new ReapDash(100, 7, 3.0, 0);
        assertEquals(ReapDash.DEFAULT_MAX_WAIT_TICKS, dash.maxWaitTicks(), "half a second unless told otherwise");
        for (long tick = 107; tick < 107 + ReapDash.DEFAULT_MAX_WAIT_TICKS; tick++) {
            assertFalse(dash.sweepDue(tick), "still waiting for the client on tick " + tick);
        }
        assertTrue(dash.sweepDue(107 + ReapDash.DEFAULT_MAX_WAIT_TICKS), "the wait is over exactly " + ReapDash.DEFAULT_MAX_WAIT_TICKS + " ticks after its time");
        assertTrue(dash.sweepDue(1_000), "and stays over");
    }

    @Test
    void theCapIsTheOneGivenAndAWaitOfZeroNeverWaits() {
        ReapDash longer = new ReapDash(100, 7, 3.0, 0, 25);
        assertFalse(longer.sweepDue(107 + 24), "still waiting one tick before a cap of 25");
        assertTrue(longer.sweepDue(107 + 25), "over at 25");

        ReapDash never = new ReapDash(100, 7, 3.0, 0, 0);
        assertFalse(never.sweepDue(106), "not before its own time");
        assertTrue(never.sweepDue(107), "and then at once, without a report");
    }

    @Test
    void aNegativeCapCountsAsNoWaitAtAll() {
        ReapDash dash = new ReapDash(100, 7, 3.0, 0, -5);
        assertEquals(0, dash.maxWaitTicks());
        assertTrue(dash.sweepDue(107));
    }

    @Test
    void aReportDuringTheWaitMakesTheSweepDueAtOnce() {
        ReapDash dash = new ReapDash(100, 7, 3.0, 0);
        assertFalse(dash.sweepDue(110));
        dash.clientDone();
        assertTrue(dash.sweepDue(110));
    }

    @Test
    void theWaitDoesNotChangeWhatTheClientRuns() {
        ReapDash dash = new ReapDash(100, 7, 3.0, 0);
        dash.clientDone();
        assertTrue(dash.step(106).velocityZ() > 0, "the last push is still a push");
        assertTrue(dash.step(107).sweep(), "and the stop is still on the tick after it");
    }

    @Test
    void theStepsAddUpToTheDistanceAlongTheFacing() {
        ReapDash south = new ReapDash(100, 7, 3.0, 0);
        double[] way = walk(south, 100, 120);
        assertEquals(0.0, way[0], 1e-9, "facing south (yaw 0) does not move sideways");
        assertEquals(3.0, way[1], 1e-9, "and goes 3 blocks toward +z");

        double[] west = walk(new ReapDash(0, 7, 3.0, 90), 0, 20);
        assertEquals(-3.0, west[0], 1e-9, "yaw 90 is west, toward -x");
        assertEquals(0.0, west[1], 1e-9);

        double[] northEast = walk(new ReapDash(0, 6, 3.0, 225), 0, 20);
        assertEquals(3.0, Math.hypot(northEast[0], northEast[1]), 1e-9, "any facing goes the same distance");
        assertTrue(northEast[0] > 0 && northEast[1] < 0, "yaw 225 is north-east, toward +x and -z");
    }

    @Test
    void itMovesForExactlyTheTicksAndThenStopsWithTheSweepDue() {
        ReapDash dash = new ReapDash(100, 7, 3.0, 0);
        assertEquals(107, dash.sweepTick());
        for (long tick = 100; tick < 107; tick++) {
            Step step = dash.step(tick);
            assertTrue(step.velocityZ() > 0, "moving on tick " + tick);
            assertFalse(step.sweep(), "no sweep during the dash, tick " + tick);
        }
        Step end = dash.step(107);
        assertTrue(end.sweep(), "the sweep is due when the dash is over");
        assertEquals(0.0, end.velocityZ(), 1e-12, "and the player stops instead of sliding on");
        assertEquals(0.0, end.velocityX(), 1e-12);
        assertTrue(dash.step(120).sweep(), "a late tick still reports the sweep as due");
    }

    @Test
    void nothingHappensBeforeTheDashBegins() {
        Step before = new ReapDash(100, 7, 3.0, 0).step(99);
        assertEquals(0.0, before.velocityZ(), 1e-12);
        assertFalse(before.sweep());
    }

    @Test
    void oneTickOrNoDistanceStillWorks() {
        ReapDash oneTick = new ReapDash(10, 1, 3.0, 0);
        assertEquals(3.0, oneTick.step(10).velocityZ(), 1e-9, "all the way in one tick");
        assertTrue(oneTick.step(11).sweep());

        ReapDash noDistance = new ReapDash(10, 7, 0.0, 0);
        assertEquals(0.0, noDistance.step(12).velocityZ(), 1e-12, "no distance means no push");
        assertFalse(noDistance.step(12).sweep());
        assertTrue(noDistance.step(17).sweep(), "but the sweep still waits for the time");

        assertEquals(1, new ReapDash(0, 0, 3.0, 0).ticks(), "a dash is at least one tick");
    }

    @Test
    void theTimeBecomesTheNearestWholeNumberOfTicks() {
        assertEquals(7, ReapDash.ticksFor(0.33, 20), "0.33 s is 6.6 ticks, so 7");
        assertEquals(1, ReapDash.ticksFor(0.0, 20), "never less than one tick");
        assertEquals(1, ReapDash.ticksFor(0.04, 20));
        assertEquals(40, ReapDash.ticksFor(2.0, 20));
    }
}
