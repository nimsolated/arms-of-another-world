package io.github.nimsolated.armsofanotherworld.framework.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.nimsolated.armsofanotherworld.framework.combat.ComboTracker.Timings;
import org.junit.jupiter.api.Test;

/** The design document's numbers in ticks: a 0.8 s hit interval is 16 ticks and a 0.8 s window is 16 more. */
class ComboTrackerTest {

    private static final Timings TIMINGS = new Timings(16, 16);

    private final ComboTracker combo = new ComboTracker(3);

    @Test
    void theFirstPressIsTheFirstHit() {
        assertEquals(0, combo.registerHit(1000, TIMINGS));
    }

    @Test
    void pressesInsideTheWindowWalkThroughTheStringAndWrapAround() {
        assertEquals(0, combo.registerHit(0, TIMINGS));
        assertEquals(1, combo.registerHit(16, TIMINGS));
        assertEquals(2, combo.registerHit(40, TIMINGS));
        assertEquals(0, combo.registerHit(56, TIMINGS), "after the last hit the string starts again");
        assertEquals(1, combo.registerHit(72, TIMINGS));
    }

    @Test
    void aPressBeforeTheIntervalHasEndedIsIgnoredAndChangesNothing() {
        combo.registerHit(0, TIMINGS);

        assertEquals(-1, combo.registerHit(1, TIMINGS));
        assertEquals(-1, combo.registerHit(15, TIMINGS));
        assertEquals(1, combo.registerHit(16, TIMINGS), "the ignored presses must not have restarted the interval");
    }

    @Test
    void theWindowEndsAtTheIntervalPlusTheWindow() {
        combo.registerHit(0, TIMINGS);

        assertEquals(1, combo.registerHit(32, TIMINGS), "the last tick of the window still continues the string");

        ComboTracker other = new ComboTracker(3);
        other.registerHit(0, TIMINGS);
        assertEquals(0, other.registerHit(33, TIMINGS), "one tick later the string has been forgotten");
    }

    @Test
    void resetStartsTheStringAgainAtOnce() {
        combo.registerHit(0, TIMINGS);
        combo.registerHit(16, TIMINGS);

        combo.reset();

        assertEquals(0, combo.registerHit(17, TIMINGS), "no interval applies after a reset");
    }

    @Test
    void aClockThatRunsBackwardsIsTreatedAsStandingStill() {
        combo.registerHit(100, TIMINGS);

        assertEquals(-1, combo.registerHit(50, TIMINGS));
    }

    @Test
    void aZeroIntervalAllowsEveryTick() {
        Timings instant = new Timings(0, 16);

        assertEquals(0, combo.registerHit(5, instant));
        assertEquals(1, combo.registerHit(5, instant));
    }

    @Test
    void aSingleHitStringAlwaysReturnsZero() {
        ComboTracker single = new ComboTracker(1);

        assertEquals(0, single.registerHit(0, TIMINGS));
        assertEquals(0, single.registerHit(16, TIMINGS));
    }

    @Test
    void badSettingsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ComboTracker(0));
        assertThrows(IllegalArgumentException.class, () -> new Timings(-1, 16));
        assertThrows(IllegalArgumentException.class, () -> new Timings(16, -1));
    }
}
