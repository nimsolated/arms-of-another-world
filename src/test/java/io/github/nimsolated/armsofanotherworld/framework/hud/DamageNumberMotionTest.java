package io.github.nimsolated.armsofanotherworld.framework.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DamageNumberMotionTest {

    private static final double LIFE = DamageNumberMotion.LIFE_TICKS;

    @Test
    void aNumberStartsAtItsPlaceFullyVisibleAndEndsRaisedAndGone() {
        assertEquals(0.0, DamageNumberMotion.rise(0), 1e-12);
        assertEquals(DamageNumberMotion.RISE_BLOCKS, DamageNumberMotion.rise(LIFE), 1e-12);
        assertEquals(1.0, DamageNumberMotion.alpha(0), 1e-12);
        assertEquals(0.0, DamageNumberMotion.alpha(LIFE), 1e-12);
    }

    @Test
    void itRisesFastAtFirstAndSlowsDown() {
        double firstQuarter = DamageNumberMotion.rise(LIFE / 4);
        double lastQuarter = DamageNumberMotion.rise(LIFE) - DamageNumberMotion.rise(LIFE * 3 / 4);

        assertTrue(firstQuarter > lastQuarter * 2, "rose " + firstQuarter + " at first and " + lastQuarter + " at the end");
    }

    @Test
    void itStaysFullyVisibleForTheFirstHalfAndThenFades() {
        assertEquals(1.0, DamageNumberMotion.alpha(LIFE * 0.5), 1e-12);
        assertEquals(0.5, DamageNumberMotion.alpha(LIFE * 0.75), 1e-12);
    }

    @Test
    void neitherEverGoesBackwardsAsTimePasses() {
        double previousRise = -1;
        double previousAlpha = 2;
        for (double age = 0; age <= LIFE + 5; age += 0.25) {
            double rise = DamageNumberMotion.rise(age);
            double alpha = DamageNumberMotion.alpha(age);
            assertTrue(rise >= previousRise, "rise at " + age);
            assertTrue(alpha <= previousAlpha, "alpha at " + age);
            previousRise = rise;
            previousAlpha = alpha;
        }
    }

    @Test
    void agesOutsideTheLifeAreClamped() {
        assertEquals(0.0, DamageNumberMotion.rise(-5), 1e-12);
        assertEquals(1.0, DamageNumberMotion.alpha(-5), 1e-12);
        assertEquals(DamageNumberMotion.RISE_BLOCKS, DamageNumberMotion.rise(1000), 1e-12);
        assertEquals(0.0, DamageNumberMotion.alpha(1000), 1e-12);
    }

    @Test
    void aNumberIsOverAtTheEndOfItsLife() {
        assertFalse(DamageNumberMotion.expired(LIFE - 0.01));
        assertTrue(DamageNumberMotion.expired(LIFE));
        assertTrue(DamageNumberMotion.expired(LIFE + 10));
    }
}
