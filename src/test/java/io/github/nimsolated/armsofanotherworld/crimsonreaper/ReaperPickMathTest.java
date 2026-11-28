package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/** The numbers of the Blood Siphon and Crimson Pact picks. */
class ReaperPickMathTest {

    private static final double TOLERANCE = 1e-9;

    @Test
    void theLongerSiphonDrainsNineTimesInsteadOfSixAndEachDrainIsTheSameSize() {
        assertEquals(6, BloodSiphon.instances(false));
        assertEquals(9, BloodSiphon.instances(true), "50% longer is nine seconds of drains");
        for (int level = 0; level <= 10; level++) {
            assertEquals(BloodSiphon.healthPerInstance(level), BloodSiphon.totalHealth(level, 9) / 9, TOLERANCE, "the same size at level " + level);
        }
    }

    @Test
    void theLongerSiphonTakesAndHealsHalfAgainAsMuch() {
        assertEquals(19.0, BloodSiphon.totalHealth(10, BloodSiphon.instances(false)), TOLERANCE);
        assertEquals(28.5, BloodSiphon.totalHealth(10, BloodSiphon.instances(true)), TOLERANCE, "19 and a half again");
        assertEquals(BloodSiphon.totalHealth(5), BloodSiphon.totalHealth(5, 6), TOLERANCE, "the usual total is the six drains");
    }

    @Test
    void theStabilizedPactIsSixSecondsShorterToCoolDownAndThreeSecondsLonger() {
        assertEquals(520, CrimsonPactMath.cooldownTicks(520, false), "26 s as it is");
        assertEquals(400, CrimsonPactMath.cooldownTicks(520, true), "20 s");
        assertEquals(180, CrimsonPactMath.durationTicks(180, false), "9 s as it is");
        assertEquals(240, CrimsonPactMath.durationTicks(180, true), "12 s");
    }

    @Test
    void theStabilizedCooldownNeverGoesBelowNothing() {
        assertEquals(0, CrimsonPactMath.cooldownTicks(100, true), "a cooldown shorter than the cut is gone");
        assertEquals(0, CrimsonPactMath.cooldownTicks(120, true));
        assertEquals(1, CrimsonPactMath.cooldownTicks(121, true));
        assertEquals(0, CrimsonPactMath.cooldownTicks(0, true));
    }

    @Test
    void aPactRemembersHowLongItLastsInAll() {
        PactBuff buff = PactBuff.startedAt(100, 240);

        assertEquals(340, buff.expiresAt());
        assertEquals(240, buff.totalTicks());
        assertFalse(buff.expired(339));
        assertTrue(buff.expired(340));
    }

    @Test
    void aLinkKeepsWhetherItPutsStacksOnTheTargetThroughEveryDrain() {
        SiphonLink link = SiphonLink.start(UUID.randomUUID(), 0, 3, 20, true);

        assertTrue(link.stacksDeepWounds());
        SiphonLink second = link.afterDrain(20, 20);
        assertTrue(second.stacksDeepWounds(), "after the first drain");
        assertTrue(second.afterDrain(40, 20).stacksDeepWounds(), "after the second");
        assertFalse(SiphonLink.start(UUID.randomUUID(), 0, 3, 20).stacksDeepWounds(), "without the pick it does not");
    }
}
