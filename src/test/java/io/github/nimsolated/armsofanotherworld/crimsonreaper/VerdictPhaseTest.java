package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class VerdictPhaseTest {

    /** A 60 tick delay started at tick 100 lands at tick 160. */
    private static VerdictPhase at(long now) {
        return VerdictPhase.of(now, 100, 160, false);
    }

    @Test
    void theScytheAppearsHoversForMostOfTheDelayAndFallsForTheLastHalfSecond() {
        assertEquals(VerdictPhase.APPEAR, at(100));
        assertEquals(VerdictPhase.APPEAR, at(107));
        assertEquals(VerdictPhase.HOVER, at(108));
        assertEquals(VerdictPhase.HOVER, at(149));
        assertEquals(VerdictPhase.FALL, at(150), "10 ticks before the landing");
        assertEquals(VerdictPhase.FALL, at(159));
    }

    @Test
    void aLandedScytheIsInItsImpactWhateverTheClockSays() {
        assertEquals(VerdictPhase.IMPACT, VerdictPhase.of(100, 100, 160, true));
        assertEquals(VerdictPhase.IMPACT, VerdictPhase.of(160, 100, 160, true));
        assertEquals(VerdictPhase.IMPACT, VerdictPhase.of(9_999, 100, 160, true));
    }

    @Test
    void aShortDelayFallsAtOnceInsteadOfAppearing() {
        assertEquals(VerdictPhase.FALL, VerdictPhase.of(100, 100, 108, false));
        assertEquals(VerdictPhase.APPEAR, VerdictPhase.of(100, 100, 111, false), "11 ticks leaves one tick before the fall");
        assertEquals(VerdictPhase.FALL, VerdictPhase.of(101, 100, 111, false));
    }

    @Test
    void aScythePastItsLandingTickThatHasNotBeenToldItLandedKeepsFalling() {
        assertEquals(VerdictPhase.FALL, at(161));
        assertEquals(VerdictPhase.FALL, at(5_000));
    }

    @Test
    void aScytheLoadedFromASaveDoesNotReplayTheAppearing() {
        // The entity sets its start time APPEAR_TICKS in the past when it loads.
        assertEquals(VerdictPhase.HOVER, VerdictPhase.of(500, 500 - VerdictPhase.APPEAR_TICKS, 500 + 40, false));
    }
}
