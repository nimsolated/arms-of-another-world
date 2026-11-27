package io.github.nimsolated.armsofanotherworld.framework.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.nimsolated.armsofanotherworld.framework.combat.AttackHold.Result;
import io.github.nimsolated.armsofanotherworld.framework.combat.AttackHold.Timings;
import org.junit.jupiter.api.Test;

class AttackHoldTest {

    /** A tap is up to 5 ticks, a charge needs 20, and a second charge needs 30 ticks after the first. */
    private static final Timings TIMINGS = new Timings(5, 20, 30);

    private final AttackHold hold = new AttackHold();

    private Result pressAndRelease(long pressAt, long releaseAt) {
        hold.press(pressAt);
        return hold.release(releaseAt, TIMINGS);
    }

    @Test
    void aHoldUpToTheTapThresholdIsATapAndOneTickLongerIsNot() {
        assertEquals(Result.TAP, pressAndRelease(100, 100), "released the same tick");
        assertEquals(Result.TAP, pressAndRelease(100, 105), "exactly the threshold");
        assertEquals(Result.NONE, pressAndRelease(100, 106), "one tick over");
    }

    @Test
    void aHoldBetweenTheTapAndTheChargeDoesNothing() {
        assertEquals(Result.NONE, pressAndRelease(0, 12));
        assertEquals(Result.NONE, pressAndRelease(0, 19));
    }

    @Test
    void aHoldOfTheChargeTimeOrMoreIsCharged() {
        assertEquals(Result.CHARGED, pressAndRelease(0, 20), "exactly the charge time");
        assertEquals(Result.CHARGED, pressAndRelease(1000, 5000), "a very long hold");
    }

    @Test
    void aReleaseWithoutAPressDoesNothing() {
        assertEquals(Result.NONE, hold.release(50, TIMINGS));
        pressAndRelease(0, 3);
        assertEquals(Result.NONE, hold.release(10, TIMINGS), "the first release used up the press");
    }

    @Test
    void cancellingForgetsThePress() {
        hold.press(0);
        hold.cancel();
        assertEquals(Result.NONE, hold.release(25, TIMINGS), "a cancelled long hold must not fire");
    }

    @Test
    void aSecondPressRestartsTheHold() {
        hold.press(0);
        hold.press(15);
        assertEquals(Result.TAP, hold.release(18, TIMINGS), "3 ticks since the last press, not 18");
    }

    @Test
    void aChargedAttackBlocksTheNextOneUntilTheCooldownHasPassedButNotTaps() {
        assertEquals(Result.CHARGED, pressAndRelease(0, 20));
        assertEquals(Result.NONE, pressAndRelease(21, 49), "29 ticks after the first");
        assertEquals(Result.TAP, pressAndRelease(40, 42), "a tap inside the cooldown still works");
        assertEquals(Result.CHARGED, pressAndRelease(30, 50), "exactly 30 ticks after the first");
    }

    @Test
    void clearingTheChargedCooldownLetsTheNextChargeThroughAtOnce() {
        assertEquals(Result.CHARGED, pressAndRelease(0, 20));
        assertEquals(Result.NONE, pressAndRelease(25, 45), "inside the cooldown of 30 ticks");
        hold.clearChargedCooldown();
        assertEquals(Result.CHARGED, pressAndRelease(60, 80), "the cooldown was cleared");
        assertEquals(Result.NONE, pressAndRelease(85, 105), "and the new charge starts its own");
    }

    @Test
    void clearingTheChargedCooldownOfAHoldThatNeverChargedChangesNothing() {
        hold.clearChargedCooldown();
        assertEquals(Result.CHARGED, pressAndRelease(0, 20));
    }

    @Test
    void aBlockedChargeDoesNotRestartTheCooldown() {
        assertEquals(Result.CHARGED, pressAndRelease(0, 20));
        assertEquals(Result.NONE, pressAndRelease(0, 45));
        assertEquals(Result.CHARGED, pressAndRelease(10, 50), "30 ticks after the first, not after the blocked one");
    }

    @Test
    void aZeroCooldownAllowsBackToBackCharges() {
        Timings noCooldown = new Timings(5, 20, 0);
        hold.press(0);
        assertEquals(Result.CHARGED, hold.release(20, noCooldown));
        hold.press(20);
        assertEquals(Result.CHARGED, hold.release(40, noCooldown));
    }

    @Test
    void aBackwardsClockCountsAsNoTimePassed() {
        hold.press(100);
        assertEquals(Result.TAP, hold.release(40, TIMINGS), "a release before the press is a zero length hold");
        assertEquals(Result.CHARGED, pressAndRelease(200, 220));
        assertEquals(Result.NONE, pressAndRelease(0, 20), "a clock that jumped back is still inside the cooldown");
    }

    @Test
    void timingsThatCannotWorkAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Timings(-1, 20, 30));
        assertThrows(IllegalArgumentException.class, () -> new Timings(5, -1, 30));
        assertThrows(IllegalArgumentException.class, () -> new Timings(5, 20, -1));
        assertThrows(IllegalArgumentException.class, () -> new Timings(20, 20, 30), "a tap must be shorter than a charge");
        assertThrows(IllegalArgumentException.class, () -> new Timings(25, 20, 30));
    }

    @Test
    void aHoldStartsChargingOnlyOnceItIsLongerThanATapAndOnlyOnce() {
        hold.press(100);

        assertFalse(hold.startedCharging(100, TIMINGS), "the moment of the press");
        assertFalse(hold.startedCharging(105, TIMINGS), "exactly the tap threshold is still a tap");
        assertTrue(hold.startedCharging(106, TIMINGS), "one tick over, so it can no longer be a tap");
        assertFalse(hold.startedCharging(107, TIMINGS), "only the first time");
        assertFalse(hold.startedCharging(500, TIMINGS), "however long it goes on");
    }

    @Test
    void aTapNeverStartsChargingAndANewPressStartsTheCountAgain() {
        hold.press(0);
        assertFalse(hold.startedCharging(3, TIMINGS));
        assertEquals(Result.TAP, hold.release(4, TIMINGS));
        assertFalse(hold.startedCharging(50, TIMINGS), "a released hold is over");

        hold.press(100);
        assertTrue(hold.startedCharging(110, TIMINGS));
        hold.press(120);
        assertFalse(hold.startedCharging(122, TIMINGS), "a press while holding restarts the count");
        assertTrue(hold.startedCharging(130, TIMINGS), "and it can show the charge again");
    }

    @Test
    void aCancelledOrNeverPressedHoldNeverStartsCharging() {
        assertFalse(hold.startedCharging(1000, TIMINGS), "nothing pressed");
        hold.press(0);
        hold.cancel();
        assertFalse(hold.startedCharging(1000, TIMINGS), "cancelled");
        hold.press(2000);
        assertEquals(Result.CHARGED, hold.release(2020, TIMINGS));
        assertFalse(hold.startedCharging(2025, TIMINGS), "released");
    }

    @Test
    void aClockThatRunsBackwardsDoesNotStartACharge() {
        hold.press(100);
        assertFalse(hold.startedCharging(50, TIMINGS));
    }
}
