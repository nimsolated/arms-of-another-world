package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import io.github.nimsolated.armsofanotherworld.framework.combat.ComboTracker;
import org.junit.jupiter.api.Test;

/** The numbers of the attack button's picks (mastery level 8) and of the Deeper Wounds pick (level 9). */
class AttackPickMathTest {

    private static final double TOLERANCE = 1e-9;
    private static final ComboTracker.Timings USUAL = new ComboTracker.Timings(16, 16);

    @Test
    void theInfusedBladeAddsHalfOfTheWeaponDamageAsBonusDamage() {
        assertEquals(3.0, AttackPickMath.bonusDamage(6.0), TOLERANCE, "hit 1 at the base Weapon Power");
        assertEquals(4.5, AttackPickMath.bonusDamage(9.0), TOLERANCE, "hit 3");
        assertEquals(6.0, AttackPickMath.bonusDamage(12.0), TOLERANCE, "the charged attack");
        assertEquals(0.0, AttackPickMath.bonusDamage(0.0), TOLERANCE);
    }

    @Test
    void theAgileReaperHalvesTheIntervalAndKeepsTheWindow() {
        assertSame(USUAL, AttackPickMath.comboTimings(USUAL, false), "without the pick nothing changes");
        ComboTracker.Timings agile = AttackPickMath.comboTimings(USUAL, true);
        assertEquals(8, agile.intervalTicks(), "0.8 s becomes 0.4 s");
        assertEquals(16, agile.windowTicks(), "the window after it stays");
    }

    @Test
    void theHalvedIntervalNeverGoesBelowNothingAndRoundsToATick() {
        assertEquals(0, AttackPickMath.comboTimings(new ComboTracker.Timings(0, 5), true).intervalTicks());
        assertEquals(1, AttackPickMath.comboTimings(new ComboTracker.Timings(1, 5), true).intervalTicks(), "half of one tick rounds up");
        assertEquals(3, AttackPickMath.comboTimings(new ComboTracker.Timings(5, 5), true).intervalTicks(), "2.5 rounds to 3");
    }

    @Test
    void theAgileReaperPlaysTheSwingsTwiceAsFastAndDashesTwiceAsFar() {
        assertEquals(100, AttackPickMath.swingSpeedPercent(false));
        assertEquals(200, AttackPickMath.swingSpeedPercent(true));
        assertEquals(3.0, AttackPickMath.dashBlocks(3.0, false), TOLERANCE);
        assertEquals(6.0, AttackPickMath.dashBlocks(3.0, true), TOLERANCE);
    }

    @Test
    void theDeeperWoundsPickMakesTheCapTwelve() {
        assertEquals(6, DeepWoundsMath.maxStacks(false));
        assertEquals(12, DeepWoundsMath.maxStacks(true));
    }
}
