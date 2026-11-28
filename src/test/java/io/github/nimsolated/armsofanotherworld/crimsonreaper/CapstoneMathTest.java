package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/** The numbers of the level 10 enhancements. */
class CapstoneMathTest {

    private static final double TOLERANCE = 1e-9;
    private static final UUID TARGET = UUID.randomUUID();
    private static final UUID REAPER = UUID.randomUUID();

    @Test
    void deepWoundsLastTwiceAsLongAtLevelTenAndTheBoostIsThirtyPercent() {
        assertEquals(120, DeepWoundsMath.durationTicks(false));
        assertEquals(240, DeepWoundsMath.durationTicks(true));
        assertEquals(1.3, DeepWoundsMath.CAPSTONE_POWER_FACTOR, TOLERANCE);
    }

    @Test
    void aHitWithALongerDurationRefreshesToThatDuration() {
        DeepWoundsStacks stacks = DeepWoundsStacks.EMPTY.hit(REAPER, 10, false, 2, 6, 240, 100);
        assertEquals(340, stacks.owners().get(REAPER).expiresAt());
        assertEquals(390, stacks.hit(REAPER, 10, false, 1, 6, 240, 150).owners().get(REAPER).expiresAt(), "a later hit refreshes all of them");
        assertEquals(220, DeepWoundsStacks.EMPTY.hit(REAPER, 10, false, 1, 6, 100).owners().get(REAPER).expiresAt(), "the usual duration without it");
        assertThrows(IllegalArgumentException.class, () -> DeepWoundsStacks.EMPTY.hit(REAPER, 10, false, 1, 6, 0, 0));
    }

    @Test
    void anEndlessLinkNeverRunsOutOfDrainsAndKeepsItsBreakDistance() {
        SiphonLink link = SiphonLink.start(TARGET, 0, 1, 20, false, true, 24.0);
        for (int drain = 1; drain <= 100; drain++) {
            link = link.afterDrain(drain * 20L, 20);
            assertNotNull(link, "drain " + drain + " is not the last of an endless link");
        }
        assertEquals(24.0, link.breakBlocks(), TOLERANCE);
        assertTrue(link.endless());
        assertEquals(2_020, link.nextDrainAt(), "one a second");
    }

    @Test
    void aUsualLinkStillEndsAndBreaksAtEighteen() {
        SiphonLink link = SiphonLink.start(TARGET, 0, 2, 20);
        assertEquals(SiphonLink.USUAL_BREAK_BLOCKS, link.breakBlocks(), TOLERANCE);
        assertTrue(!link.endless());
        assertEquals(null, link.afterDrain(20, 20).afterDrain(40, 20), "the second drain was the last");
        assertEquals(24.0, SiphonLink.USUAL_BREAK_BLOCKS + BloodSiphon.CAPSTONE_BREAK_BONUS_BLOCKS, TOLERANCE, "6 blocks farther");
    }

    @Test
    void theCrimsonPactCostsNothingButGivesTheFullBonusWhateverTheHealth() {
        assertEquals(4.0, CrimsonPactMath.capstoneBonusHealth(20, 0.2), TOLERANCE, "a fifth of 20 maximum health");
        assertEquals(6.0, CrimsonPactMath.powerGained(CrimsonPactMath.capstoneBonusHealth(20, 0.2), 1.5), TOLERANCE, "150% of it");
        assertEquals(8.0, CrimsonPactMath.capstoneBonusHealth(40, 0.2), TOLERANCE);
        assertThrows(IllegalArgumentException.class, () -> CrimsonPactMath.capstoneBonusHealth(20, 1.5));
    }

    @Test
    void theFlowersGuardIsThirtyResistanceForTwelveSeconds() {
        assertEquals(30.0, CrimsonFlowerMath.GUARD_RESISTANCE, TOLERANCE);
        assertEquals(240, CrimsonFlowerMath.GUARD_TICKS);
    }

    @Test
    void theVerdictsMissingHealthShareGrowsByThirteenThousandthsForEachKillAndCompounds() {
        assertEquals(0.3, VerdictMath.missingShare(0.3, 0), TOLERANCE, "no kills: the usual 30%");
        assertEquals(0.3 * 1.013, VerdictMath.missingShare(0.3, 1), TOLERANCE, "one kill");
        assertEquals(0.3 * Math.pow(1.013, 10), VerdictMath.missingShare(0.3, 10), TOLERANCE, "ten, compounding");
        assertTrue(VerdictMath.missingShare(0.3, 10) > 0.3 * (1 + 10 * 0.013), "compounding is more than adding 1.3% ten times");
    }

    @Test
    void theMissingHealthShareStaysANumberHoweverManyKillsAreCounted() {
        double most = VerdictMath.missingShare(1.0, VerdictMath.MAX_COUNTED_KILLS);
        assertTrue(Double.isFinite(most) && most < Float.MAX_VALUE, "finite and a float can hold the damage made of it: " + most);
        assertEquals(most, VerdictMath.missingShare(1.0, Integer.MAX_VALUE), TOLERANCE * most, "kills past the limit add nothing");
        assertEquals(0.3, VerdictMath.missingShare(0.3, -4), TOLERANCE, "a negative count is no kills");
    }
}
