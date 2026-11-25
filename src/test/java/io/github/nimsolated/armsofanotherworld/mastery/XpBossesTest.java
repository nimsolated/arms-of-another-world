package io.github.nimsolated.armsofanotherworld.mastery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class XpBossesTest {

    @Test
    void theEnderDragonAndTheWitherAreTheTopTier() {
        assertEquals(XpRules.BossTier.TOP, XpBosses.tierOf("minecraft:ender_dragon"));
        assertEquals(XpRules.BossTier.TOP, XpBosses.tierOf("minecraft:wither"));
    }

    @Test
    void theWardenAndTheElderGuardianAreTheMiddleTier() {
        assertEquals(XpRules.BossTier.MID, XpBosses.tierOf("minecraft:warden"));
        assertEquals(XpRules.BossTier.MID, XpBosses.tierOf("minecraft:elder_guardian"));
    }

    @Test
    void everythingElseIsNotABoss() {
        assertNull(XpBosses.tierOf("minecraft:zombie"));
        assertNull(XpBosses.tierOf("minecraft:wither_skeleton"));
        assertNull(XpBosses.tierOf("armsofanotherworld:wither"));
        assertNull(XpBosses.tierOf(""));
    }
}
