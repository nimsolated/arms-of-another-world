package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The numbers of the Crimson Flower and Verdict of the Blood God picks. */
class FlowerVerdictPickMathTest {

    private static final double TOLERANCE = 1e-9;

    @Test
    void theQuickerBloomIsSixSecondsShorterToCoolDownAndHalfTheFuse() {
        assertEquals(660, CrimsonFlowerMath.cooldownTicks(660, false), "33 s as it is");
        assertEquals(540, CrimsonFlowerMath.cooldownTicks(660, true), "27 s");
        assertEquals(60, CrimsonFlowerMath.fuseTicks(60, false), "3 s as it is");
        assertEquals(30, CrimsonFlowerMath.fuseTicks(60, true), "1.5 s");
    }

    @Test
    void theQuickerBloomNeverGoesBelowNothingOrOneTick() {
        assertEquals(0, CrimsonFlowerMath.cooldownTicks(100, true));
        assertEquals(0, CrimsonFlowerMath.cooldownTicks(0, true));
        assertEquals(1, CrimsonFlowerMath.fuseTicks(1, true), "half of one tick is still a tick");
        assertEquals(1, CrimsonFlowerMath.fuseTicks(2, true));
        assertEquals(2, CrimsonFlowerMath.fuseTicks(3, true), "1.5 rounds to 2");
    }

    @Test
    void theSharpenedPetalsReachHalfAsFarAgain() {
        assertEquals(6.0, CrimsonFlowerMath.radius(6.0, false), TOLERANCE);
        assertEquals(9.0, CrimsonFlowerMath.radius(6.0, true), TOLERANCE);
    }

    @Test
    void theStacksFollowTheDistanceInThreeBandsOfTheNineBlockRadius() {
        double radius = CrimsonFlowerMath.radius(6.0, true);

        assertEquals(6, CrimsonFlowerMath.stacksAt(0.0, radius), "on the flower");
        assertEquals(6, CrimsonFlowerMath.stacksAt(3.0, radius), "exactly 3 blocks is still the core");
        assertEquals(4, CrimsonFlowerMath.stacksAt(3.01, radius), "just past it");
        assertEquals(4, CrimsonFlowerMath.stacksAt(4.5, radius), "exactly half of the radius is still the middle");
        assertEquals(2, CrimsonFlowerMath.stacksAt(4.51, radius), "just past it");
        assertEquals(2, CrimsonFlowerMath.stacksAt(9.0, radius), "at the edge");
    }

    @Test
    void aVerySmallRadiusStillGivesTheCoreItsSixAndTheRestAtMostFour() {
        assertEquals(6, CrimsonFlowerMath.stacksAt(2.0, 2.0), "the core is 3 blocks whatever the radius");
        assertEquals(2, CrimsonFlowerMath.stacksAt(3.5, 2.0));
    }

    @Test
    void bothVerdictPicksTakeThirtySecondsOffTheCooldownAndNeverMoreThanThereIs() {
        assertEquals(2600, VerdictMath.cooldownTicks(2600, false), "130 s as it is");
        assertEquals(2000, VerdictMath.cooldownTicks(2600, true), "100 s");
        assertEquals(0, VerdictMath.cooldownTicks(500, true));
    }

    @Test
    void theReachingVerdictDoublesTheRange() {
        assertEquals(6.0, VerdictMath.castRange(6.0, false), TOLERANCE);
        assertEquals(12.0, VerdictMath.castRange(6.0, true), TOLERANCE);
    }

    @Test
    void theReachingVerdictDealsTwoHundredPercentOfThePowerPlusAThirdOfTheMissingHealth() {
        assertEquals(10 + 0.3 * 30, VerdictMath.damage(10, 1.0, 40, 10, 0.3), TOLERANCE, "the usual 19");
        assertEquals(20 + 0.3 * 30, VerdictMath.damage(10, VerdictMath.REACHING_POWER_SHARE, 40, 10, 0.3), TOLERANCE, "200% of the 10 plus the same 9");
        assertEquals(20, VerdictMath.damage(10, VerdictMath.REACHING_POWER_SHARE, 40, 40, 0.3), TOLERANCE, "nothing missing at full health");
    }
}
