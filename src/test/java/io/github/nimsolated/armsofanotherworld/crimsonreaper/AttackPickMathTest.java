package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.nimsolated.armsofanotherworld.framework.stats.AttackSpeed;
import org.junit.jupiter.api.Test;

/** The numbers of the attack button's picks (mastery level 8) and of the Deeper Wounds pick (level 9). */
class AttackPickMathTest {

    private static final double TOLERANCE = 1e-9;

    @Test
    void theInfusedBladeAddsHalfOfTheWeaponDamageAsBonusDamage() {
        assertEquals(3.0, AttackPickMath.bonusDamage(6.0), TOLERANCE, "hit 1 at the base Weapon Power");
        assertEquals(4.5, AttackPickMath.bonusDamage(9.0), TOLERANCE, "hit 3");
        assertEquals(6.0, AttackPickMath.bonusDamage(12.0), TOLERANCE, "the charged attack");
        assertEquals(0.0, AttackPickMath.bonusDamage(0.0), TOLERANCE);
    }

    /** Its Attack Speed gives the same 0.4 s and twice as fast swings that the pick gave before it was a stat; the rounding is in AttackSpeedTest. */
    @Test
    void theAgileReapersAttackSpeedHalvesTheIntervalAndItDashesTwiceAsFar() {
        long interval = AttackSpeed.intervalTicks(16, AttackPickMath.AGILE_ATTACK_SPEED_PERCENT);
        assertEquals(8, interval, "0.8 s becomes 0.4 s");
        assertEquals(200, AttackSpeed.swingSpeedPercent(16, interval));
        assertEquals(3.0, AttackPickMath.dashBlocks(3.0, false), TOLERANCE);
        assertEquals(6.0, AttackPickMath.dashBlocks(3.0, true), TOLERANCE);
    }

    @Test
    void theDeeperWoundsPickMakesTheCapTwelve() {
        assertEquals(6, DeepWoundsMath.maxStacks(false));
        assertEquals(12, DeepWoundsMath.maxStacks(true));
    }
}
