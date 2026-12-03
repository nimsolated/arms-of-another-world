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
    void aCriticalNumberPopsInBigAndSettlesToItsSizeWithoutBouncing() {
        assertEquals(DamageNumberMotion.CRITICAL_POP_START, DamageNumberMotion.criticalPop(0), 1e-12);
        assertEquals(1.0, DamageNumberMotion.criticalPop(DamageNumberMotion.CRITICAL_POP_TICKS), 1e-12);
        assertEquals(1.0, DamageNumberMotion.criticalPop(LIFE), 1e-12);
        assertEquals(DamageNumberMotion.CRITICAL_POP_START, DamageNumberMotion.criticalPop(-3), 1e-12);
        double previous = Double.MAX_VALUE;
        for (double age = 0; age <= DamageNumberMotion.CRITICAL_POP_TICKS + 1; age += 0.25) {
            double pop = DamageNumberMotion.criticalPop(age);
            assertTrue(pop <= previous && pop >= 1.0, "pop at " + age);
            previous = pop;
        }
    }

    @Test
    void aCriticalNumberStartsInTheFlashColourAndTurnsIntoItsOwn() {
        assertEquals(1.0, DamageNumberMotion.criticalFlash(0), 1e-12);
        assertEquals(0.5, DamageNumberMotion.criticalFlash(DamageNumberMotion.CRITICAL_FLASH_TICKS / 2), 1e-12);
        assertEquals(0.0, DamageNumberMotion.criticalFlash(DamageNumberMotion.CRITICAL_FLASH_TICKS), 1e-12);
        assertEquals(0.0, DamageNumberMotion.criticalFlash(LIFE), 1e-12);
    }

    @Test
    void mixingTakesEachChannelItsShareOfTheWayAndLeavesNoAlpha() {
        assertEquals(0x102030, DamageNumberMotion.mix(0x102030, 0xFFFFFF, 0.0));
        assertEquals(0xFFFFFF, DamageNumberMotion.mix(0x102030, 0xFFFFFF, 1.0));
        assertEquals(0x80FF00, DamageNumberMotion.mix(0x00FF00, 0xFFFF00, 0.5));
        assertEquals(0x102030, DamageNumberMotion.mix(0xFF102030, 0xFF102030, 0.7), "the caller adds its own alpha");
    }

    @Test
    void aNumberIsOverAtTheEndOfItsLife() {
        assertFalse(DamageNumberMotion.expired(LIFE - 0.01));
        assertTrue(DamageNumberMotion.expired(LIFE));
        assertTrue(DamageNumberMotion.expired(LIFE + 10));
    }
}
