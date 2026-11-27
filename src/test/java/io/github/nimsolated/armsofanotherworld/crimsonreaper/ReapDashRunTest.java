package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ReapDashRunTest {

    @Test
    void itGivesExactlyTheTicksPushesAndTheyAddUpToTheWholeDistance() {
        ReapDashRun run = new ReapDashRun(7, 3.0, 0);
        double z = 0;
        int pushes = 0;
        ReapDash.Step step = run.next();
        while (!step.sweep()) {
            z += step.velocityZ();
            pushes++;
            assertTrue(pushes <= 7, "never more than the dash's ticks");
            step = run.next();
        }
        assertEquals(7, pushes);
        assertEquals(3.0, z, 1e-9, "the whole distance, however the steps were asked for");
    }

    @Test
    void theStopIsGivenOnTheTickAfterTheLastPushAndAgainOnEveryCallAfterThat() {
        ReapDashRun run = new ReapDashRun(3, 1.5, 90);
        for (int tick = 0; tick < 3; tick++) {
            assertFalse(run.isStopGiven());
            assertFalse(run.next().sweep(), "a push on tick " + tick);
        }
        assertTrue(run.isOver(), "all the pushes are given");
        assertFalse(run.isStopGiven(), "but the stop is not yet");
        ReapDash.Step stop = run.next();
        assertTrue(stop.sweep());
        assertEquals(0.0, stop.velocityX(), 1e-12);
        assertEquals(0.0, stop.velocityZ(), 1e-12);
        assertTrue(run.isStopGiven());
        assertTrue(run.next().sweep(), "asked again, it stays stopped and gives no further push");
        assertTrue(run.isStopGiven());
    }

    @Test
    void aDashOfOneTickIsOnePushOfTheWholeDistance() {
        ReapDashRun run = new ReapDashRun(1, 3.0, 0);
        assertEquals(3.0, run.next().velocityZ(), 1e-9);
        assertTrue(run.next().sweep());
    }

    @Test
    void theWayItGoesIsTheFacing() {
        ReapDash.Step step = new ReapDashRun(5, 5.0, 90).next();
        assertEquals(-1.0, step.velocityX(), 1e-9, "yaw 90 is west");
        assertEquals(0.0, step.velocityZ(), 1e-9);
    }
}
