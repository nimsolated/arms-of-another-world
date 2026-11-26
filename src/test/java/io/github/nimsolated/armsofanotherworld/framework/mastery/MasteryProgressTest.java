package io.github.nimsolated.armsofanotherworld.framework.mastery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MasteryProgressTest {

    /** The default curve of the GDD: 150 base, exponent 1.6 and ten levels. */
    private static final MasteryCurve CURVE = new MasteryCurve(150, 1.6, 10);

    @Test
    void theStartOfALevelIsZero() {
        assertEquals(0, MasteryProgress.permille(CURVE, 0));
        assertEquals(0, MasteryProgress.permille(CURVE, CURVE.totalXpForLevel(4)), "exactly at level 4, which is 2,853");
        assertEquals(2_853, CURVE.totalXpForLevel(4), "the number the GDD gives");
    }

    @Test
    void theMiddleOfALevelIsAboutHalf() {
        long start = CURVE.totalXpForLevel(4);
        long cost = CURVE.xpForLevel(5);

        assertEquals(500, MasteryProgress.permille(CURVE, start + cost / 2.0), 1);
        assertEquals(250, MasteryProgress.permille(CURVE, start + cost / 4.0), 1);
    }

    @Test
    void justBeforeTheNextLevelIsBelowAFullBar() {
        long next = CURVE.totalXpForLevel(5);

        int progress = MasteryProgress.permille(CURVE, next - 1);

        assertTrue(progress > 900 && progress < 1000, "was " + progress);
        assertEquals(0, MasteryProgress.permille(CURVE, next), "and the next level starts empty again");
    }

    @Test
    void theTopLevelAndAboveIsAFullBar() {
        assertEquals(1000, MasteryProgress.permille(CURVE, CURVE.totalXpForLevel(10)));
        assertEquals(26_031, CURVE.totalXpForLevel(10), "the number the GDD gives");
        assertEquals(1000, MasteryProgress.permille(CURVE, 1_000_000));
    }

    @Test
    void anExperienceThatIsNotAFiniteNumberOrIsNegativeIsAnEmptyBar() {
        assertEquals(0, MasteryProgress.permille(CURVE, -5));
        assertEquals(0, MasteryProgress.permille(CURVE, Double.NaN));
        assertEquals(1000, MasteryProgress.permille(CURVE, Double.POSITIVE_INFINITY), "more than any level needs");
    }

    @Test
    void progressNeverGoesDownAsExperienceGoesUpWithinALevel() {
        int previous = 0;
        long start = CURVE.totalXpForLevel(6);
        for (long xp = start; xp < CURVE.totalXpForLevel(7); xp += 37) {
            int progress = MasteryProgress.permille(CURVE, xp);
            assertTrue(progress >= previous, "at " + xp);
            previous = progress;
        }
    }
}
