package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScytheSwing.Params;
import org.junit.jupiter.api.Test;

class ScytheSwingTest {

    private static final double STEP = 0.005;

    private static double extreme(String animation, java.util.function.ToDoubleFunction<Params> axis, boolean max) {
        double best = max ? -1e9 : 1e9;
        for (double age = 0; age <= ScytheSwing.lengthSeconds(animation); age += STEP) {
            double value = axis.applyAsDouble(ScytheSwing.at(animation, age));
            best = max ? Math.max(best, value) : Math.min(best, value);
        }
        return best;
    }

    @Test
    void everyAnimationStartsAtTheReadyStance() {
        for (String animation : ScytheAnimations.ALL) {
            assertEquals(ScytheSwing.REST, ScytheSwing.at(animation, 0), animation);
        }
    }

    @Test
    void everyAnimationThatEndsReturnsToTheReadyStanceAndTheChargeStaysRaised() {
        for (String animation : ScytheAnimations.ALL) {
            Params end = ScytheSwing.at(animation, ScytheSwing.lengthSeconds(animation) + 10);
            if (ScytheAnimations.holdsLastPose(animation)) {
                assertNotEquals(ScytheSwing.REST, end, animation + " should stay raised");
                assertEquals(end, ScytheSwing.at(animation, ScytheSwing.lengthSeconds(animation) + 1000), "and stay there");
                assertFalse(ScytheSwing.finished(animation, 1000));
            } else {
                assertEquals(ScytheSwing.REST, end, animation + " should end at the ready stance");
                assertTrue(ScytheSwing.finished(animation, ScytheSwing.lengthSeconds(animation)));
                assertFalse(ScytheSwing.finished(animation, ScytheSwing.lengthSeconds(animation) - 0.01));
            }
        }
    }

    @Test
    void theHitsOfTheComboAreClearlyDifferentFromEachOther() {
        double hit1Left = extreme(ScytheAnimations.COMBO_1, Params::yawDegrees, true);
        double hit1Right = extreme(ScytheAnimations.COMBO_1, Params::yawDegrees, false);
        double hit2Left = extreme(ScytheAnimations.COMBO_2, Params::yawDegrees, true);
        double hit2Right = extreme(ScytheAnimations.COMBO_2, Params::yawDegrees, false);

        assertTrue(hit1Right < -40 && hit1Left > 60, "hit 1 winds up to the right and sweeps far to the left");
        assertTrue(hit2Left > 40 && hit2Right < -60, "hit 2 winds up to the left and sweeps far to the right");
        assertEquals(hit1Left, -hit2Right, 1e-9, "hit 2 is the mirror of hit 1");
        assertEquals(hit1Right, -hit2Left, 1e-9);

        assertTrue(extreme(ScytheAnimations.COMBO_3, Params::pitchDegrees, false) < -40, "hit 3 is raised overhead");
        assertTrue(extreme(ScytheAnimations.COMBO_3, Params::pitchDegrees, true) > 25, "and comes down hard");
        assertEquals(0.0, extreme(ScytheAnimations.COMBO_3, Params::yawDegrees, true), 1e-9, "without sweeping sideways");
        assertEquals(0.0, extreme(ScytheAnimations.COMBO_3, Params::yawDegrees, false), 1e-9);
    }

    @Test
    void noTwoAnimationsLookTheSameAtAnyMomentOfTheirLength() {
        for (String first : ScytheAnimations.ALL) {
            for (String second : ScytheAnimations.ALL) {
                if (first.equals(second)) {
                    continue;
                }
                double mostDifferent = 0;
                for (double age = 0; age <= 0.9; age += STEP) {
                    Params a = ScytheSwing.at(first, age);
                    Params b = ScytheSwing.at(second, age);
                    mostDifferent = Math.max(mostDifferent, Math.abs(a.yawDegrees() - b.yawDegrees()) + Math.abs(a.pitchDegrees() - b.pitchDegrees()));
                }
                assertTrue(mostDifferent > 40, first + " and " + second + " differ by at most " + mostDifferent + " degrees");
            }
        }
    }

    @Test
    void theMotionIsSmoothWithNoJumpsBetweenFrames() {
        for (String animation : ScytheAnimations.ALL) {
            Params previous = ScytheSwing.at(animation, 0);
            for (double age = STEP; age <= ScytheSwing.lengthSeconds(animation) + 0.2; age += STEP) {
                Params current = ScytheSwing.at(animation, age);
                assertTrue(Math.abs(current.yawDegrees() - previous.yawDegrees()) < 12, animation + " yaw jumps at " + age);
                assertTrue(Math.abs(current.pitchDegrees() - previous.pitchDegrees()) < 12, animation + " pitch jumps at " + age);
                previous = current;
            }
        }
    }

    @Test
    void theChargeIsFullyRaisedByTheTimeTheChargeIsReady() {
        // The pose starts once a hold is longer than a tap (0.25 s) and the charge is ready at 0.5 s, so it takes a quarter second.
        assertEquals(0.25, ScytheSwing.lengthSeconds(ScytheAnimations.CHARGE), 1e-9);
        assertEquals(ScytheSwing.at(ScytheAnimations.CHARGE, 0.25), ScytheSwing.at(ScytheAnimations.CHARGE, 5));
    }

    @Test
    void anUnknownAnimationOrANegativeAgeIsTheReadyStance() {
        assertEquals(ScytheSwing.REST, ScytheSwing.at("not_an_animation", 0.2));
        assertEquals(ScytheSwing.REST, ScytheSwing.at(ScytheAnimations.COMBO_1, -3));
        assertEquals(ScytheSwing.REST, ScytheSwing.at(ScytheAnimations.COMBO_1, Double.NaN));
        assertEquals(0.0, ScytheSwing.lengthSeconds("not_an_animation"));
    }
}
