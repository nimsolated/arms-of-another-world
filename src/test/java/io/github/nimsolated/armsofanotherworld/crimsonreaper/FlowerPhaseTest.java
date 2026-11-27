package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FlowerPhaseTest {

    /** A 60 tick fuse planted at tick 100 bursts at tick 160. */
    private static FlowerPhase at(long now) {
        return FlowerPhase.of(now, 100, 160, false);
    }

    @Test
    void aFlowerSproutsForItsFirstHalfSecondThenWaitsThenArmsForTheLastSecond() {
        assertEquals(FlowerPhase.SPROUT, at(100));
        assertEquals(FlowerPhase.SPROUT, at(109));
        assertEquals(FlowerPhase.IDLE, at(110));
        assertEquals(FlowerPhase.IDLE, at(139));
        assertEquals(FlowerPhase.ARMING, at(140), "20 ticks before the burst");
        assertEquals(FlowerPhase.ARMING, at(159));
    }

    @Test
    void aBurstFlowerIsBurstingWhateverTheClockSays() {
        assertEquals(FlowerPhase.BURST, FlowerPhase.of(100, 100, 160, true));
        assertEquals(FlowerPhase.BURST, FlowerPhase.of(160, 100, 160, true));
        assertEquals(FlowerPhase.BURST, FlowerPhase.of(1_000, 100, 160, true));
    }

    @Test
    void aShortFuseArmsAtOnceInsteadOfSproutingBecauseTheBurstIsNearer() {
        assertEquals(FlowerPhase.ARMING, FlowerPhase.of(100, 100, 115, false), "a fuse of 15 ticks is all arming");
        assertEquals(FlowerPhase.SPROUT, FlowerPhase.of(100, 100, 121, false), "21 ticks leaves one tick of sprouting");
        assertEquals(FlowerPhase.ARMING, FlowerPhase.of(101, 100, 121, false));
    }

    @Test
    void aFlowerThatHasPassedItsBurstTickWithoutBeingToldIsStillArmingNotWaitingAgain() {
        assertEquals(FlowerPhase.ARMING, at(161));
        assertEquals(FlowerPhase.ARMING, at(5_000));
    }

    @Test
    void aFlowerLoadedFromASaveDoesNotReplayTheSprout() {
        // The entity sets its planting time SPROUT_TICKS in the past when it loads.
        assertEquals(FlowerPhase.IDLE, FlowerPhase.of(500, 500 - FlowerPhase.SPROUT_TICKS, 500 + 40, false));
    }
}
