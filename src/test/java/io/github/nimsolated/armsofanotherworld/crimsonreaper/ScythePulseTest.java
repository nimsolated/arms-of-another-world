package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ScythePulseTest {

    @Test
    void noStacksBeatAt64AndSixStacksBeatAt128() {
        assertEquals(64.0, ScythePulse.beatsPerMinute(0, 6), 1e-9);
        assertEquals(128.0, ScythePulse.beatsPerMinute(6, 6), 1e-9);
    }

    @Test
    void theBeatSpeedGrowsInEqualStepsWithEachStack() {
        double step = (128.0 - 64.0) / 6;
        for (int stacks = 0; stacks <= 6; stacks++) {
            assertEquals(64.0 + step * stacks, ScythePulse.beatsPerMinute(stacks, 6), 1e-9, stacks + " stacks");
        }
    }

    @Test
    void theBeatSpeedFollowsTheShareOfTheCapWhenTheCapIsNotSix() {
        assertEquals(96.0, ScythePulse.beatsPerMinute(5, 10), 1e-9, "half of a cap of 10");
        assertEquals(128.0, ScythePulse.beatsPerMinute(10, 10), 1e-9);
    }

    @Test
    void stacksOutsideTheRangeAreHeldAtTheEnds() {
        assertEquals(64.0, ScythePulse.beatsPerMinute(-3, 6), 1e-9);
        assertEquals(128.0, ScythePulse.beatsPerMinute(9, 6), 1e-9);
        assertEquals(64.0, ScythePulse.beatsPerMinute(4, 0), 1e-9, "no cap known");
    }

    @Test
    void theGlowStaysBetweenDimAndFullAndReachesBoth() {
        double lowest = Double.MAX_VALUE;
        double highest = -Double.MAX_VALUE;
        for (double phase = 0; phase < 1.0; phase += 0.001) {
            double brightness = ScythePulse.brightness(phase);
            lowest = Math.min(lowest, brightness);
            highest = Math.max(highest, brightness);
        }
        assertTrue(lowest >= ScythePulse.DIM - 1e-9 && lowest < ScythePulse.DIM + 0.05, "the glow rests near " + ScythePulse.DIM + " but was " + lowest);
        assertEquals(1.0, highest, 1e-3, "the strong throb reaches full brightness");
    }

    @Test
    void aBeatHasTwoThrobsTheSecondWeakerThanTheFirst() {
        double strong = ScythePulse.brightness(0.08);
        double weak = ScythePulse.brightness(0.36);
        double between = ScythePulse.brightness(0.22);
        assertTrue(strong > weak, "the first throb is the stronger");
        assertTrue(weak > between + 0.15, "and the second still stands out from the dip between them");
        assertTrue(ScythePulse.brightness(0.7) < 0.25, "then the glow rests until the next beat");
    }

    @Test
    void oneBeatRunsSmoothlyIntoTheNext() {
        assertEquals(ScythePulse.brightness(0.0), ScythePulse.brightness(1.0), 1e-12, "a whole beat later is the same point");
        assertEquals(ScythePulse.brightness(0.25), ScythePulse.brightness(7.25), 1e-9);
        assertEquals(ScythePulse.brightness(0.9), ScythePulse.brightness(-0.1), 1e-9, "also before zero");
        assertTrue(Math.abs(ScythePulse.brightness(0.0001) - ScythePulse.brightness(0.9999)) < 0.01, "no jump at the seam");
    }

    @Test
    void aBeatTakesAsLongAsItsSpeedSays() {
        ScythePulse pulse = new ScythePulse();
        pulse.advance(0.2, 64.0);
        pulse.advance(0.2, 64.0);
        pulse.advance(0.2, 64.0);
        pulse.advance(0.2, 64.0);
        pulse.advance(0.2, 64.0);
        pulse.advance(0.2, 64.0);
        pulse.advance(0.2, 64.0);
        pulse.advance(0.2, 64.0);
        pulse.advance(0.2, 64.0);
        // 60 / 64 = 0.9375 s per beat; 1.8 s is 1.92 beats.
        assertEquals(1.92 - 1.0, pulse.phase(), 1e-9);

        ScythePulse fast = new ScythePulse();
        for (int i = 0; i < 10; i++) {
            fast.advance(0.1, 128.0);
        }
        // 1 s at 128 bpm is 2.1333 beats.
        assertEquals(128.0 / 60.0 - 2.0, fast.phase(), 1e-9);
    }

    @Test
    void aChangeOfSpeedCarriesOnFromTheSamePlaceInTheBeat() {
        ScythePulse pulse = new ScythePulse();
        pulse.advance(0.2, 64.0);
        double before = pulse.phase();
        pulse.advance(0.0, 128.0);
        assertEquals(before, pulse.phase(), 1e-12, "no jump when the stacks change");
    }

    @Test
    void aLongGapCountsAsAtMostAQuarterSecond() {
        ScythePulse pulse = new ScythePulse();
        pulse.advance(30.0, 64.0);
        assertEquals(0.25 * 64.0 / 60.0, pulse.phase(), 1e-9);
        pulse.setPhase(0.5);
        pulse.advance(-1.0, 64.0);
        assertEquals(0.5, pulse.phase(), 1e-12, "time does not run backward");
    }

    @Test
    void aSetPhaseIsKeptWithinOneBeat() {
        ScythePulse pulse = new ScythePulse();
        pulse.setPhase(3.25);
        assertEquals(0.25, pulse.phase(), 1e-9);
        assertEquals(ScythePulse.brightness(0.25), pulse.brightness(), 1e-12);
    }
}
