package io.github.nimsolated.armsofanotherworld.mastery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** The numbers are the proposed values of the mastery XP sources table in the game design document. */
class XpRulesTest {

    private static final double TOLERANCE = 1e-9;

    @Test
    void damageGivesAQuarterOfItsAmount() {
        assertEquals(5.0, XpRules.damageXp(20), TOLERANCE);
        assertEquals(0.25, XpRules.damageXp(1), TOLERANCE);
        assertEquals(0.0, XpRules.damageXp(0), TOLERANCE);
    }

    @Test
    void aKillGivesHalfOfTheVictimsMaximumHealth() {
        assertEquals(10.0, XpRules.killXp(20), TOLERANCE);
        assertEquals(20.0, XpRules.killXp(40), TOLERANCE);
    }

    @Test
    void abilityHitsGiveTwoEachUpToFiveTargets() {
        assertEquals(0.0, XpRules.abilityHitXp(0), TOLERANCE);
        assertEquals(2.0, XpRules.abilityHitXp(1), TOLERANCE);
        assertEquals(10.0, XpRules.abilityHitXp(5), TOLERANCE);
        assertEquals(10.0, XpRules.abilityHitXp(40), TOLERANCE);
    }

    @Test
    void healingGivesAQuarterOfTheHealthRestored() {
        assertEquals(2.5, XpRules.healingXp(10), TOLERANCE);
    }

    @Test
    void bossKillsAreWorthMoreForTheTopTier() {
        assertEquals(500.0, XpRules.bossKillXp(XpRules.BossTier.TOP), TOLERANCE);
        assertEquals(250.0, XpRules.bossKillXp(XpRules.BossTier.MID), TOLERANCE);
    }

    @Test
    void playerKillsAndAssistsHalveForEveryRecentRepeat() {
        assertEquals(25.0, XpRules.playerKillXp(false, 0), TOLERANCE);
        assertEquals(12.5, XpRules.playerKillXp(false, 1), TOLERANCE);
        assertEquals(6.25, XpRules.playerKillXp(false, 2), TOLERANCE);
        assertEquals(10.0, XpRules.playerKillXp(true, 0), TOLERANCE);
        assertEquals(5.0, XpRules.playerKillXp(true, 1), TOLERANCE);
    }

    @Test
    void farmedMobsGiveATenth() {
        assertEquals(1.0, XpRules.antiFarmMultiplier(false), TOLERANCE);
        assertEquals(0.1, XpRules.antiFarmMultiplier(true), TOLERANCE);
    }

    @Test
    void theConfigMultiplierScalesAnAward() {
        assertEquals(20.0, XpRules.scale(10, 2.0), TOLERANCE);
        assertEquals(0.0, XpRules.scale(10, 0.0), TOLERANCE);
    }

    @Test
    void badInputIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> XpRules.damageXp(-1));
        assertThrows(IllegalArgumentException.class, () -> XpRules.damageXp(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> XpRules.killXp(Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> XpRules.abilityHitXp(-1));
        assertThrows(IllegalArgumentException.class, () -> XpRules.healingXp(-0.1));
        assertThrows(IllegalArgumentException.class, () -> XpRules.playerKillXp(false, -1));
        assertThrows(IllegalArgumentException.class, () -> XpRules.scale(10, -1));
        assertThrows(IllegalArgumentException.class, () -> XpRules.scale(-10, 1));
    }
}
