package io.github.nimsolated.armsofanotherworld.mastery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.nimsolated.armsofanotherworld.framework.mastery.MasteryCurve;
import org.junit.jupiter.api.Test;

class MasteryXpTest {

    private static final double TOLERANCE = 1e-9;

    private static MasteryCurve designCurve() {
        return new MasteryCurve(150, 1.6, 10);
    }

    @Test
    void gainsAddUpAndKeepTheirFractions() {
        assertEquals(0.75, MasteryXp.add(0.5, 0.25), TOLERANCE);
        assertEquals(10.0, MasteryXp.add(0, 10), TOLERANCE);
    }

    /** Many small hits must never be rounded away: four quarter-XP gains are one whole XP. */
    @Test
    void fourQuartersMakeOne() {
        double total = 0;
        for (int i = 0; i < 4; i++) {
            total = MasteryXp.add(total, 0.25);
        }
        assertEquals(1.0, total, TOLERANCE);
    }

    @Test
    void anOverflowStopsAtTheLargestNumberInsteadOfBecomingInfinite() {
        assertEquals(Double.MAX_VALUE, MasteryXp.add(Double.MAX_VALUE, Double.MAX_VALUE), 0);
    }

    @Test
    void badXpIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> MasteryXp.add(-1, 1));
        assertThrows(IllegalArgumentException.class, () -> MasteryXp.add(1, -0.5));
        assertThrows(IllegalArgumentException.class, () -> MasteryXp.add(Double.NaN, 1));
        assertThrows(IllegalArgumentException.class, () -> MasteryXp.add(1, Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> MasteryXp.levelFor(designCurve(), -1));
        assertThrows(IllegalArgumentException.class, () -> MasteryXp.levelFor(designCurve(), Double.NaN));
    }

    /** A fraction of the next level's cost does not reach it: 149.9 XP is still level 0. */
    @Test
    void levelFloorsFractionalXp() {
        MasteryCurve curve = designCurve();

        assertEquals(0, MasteryXp.levelFor(curve, 0));
        assertEquals(0, MasteryXp.levelFor(curve, 149.99));
        assertEquals(1, MasteryXp.levelFor(curve, 150));
        assertEquals(3, MasteryXp.levelFor(curve, 2852.99));
        assertEquals(4, MasteryXp.levelFor(curve, 2853));
        assertEquals(10, MasteryXp.levelFor(curve, 26031));
        assertEquals(10, MasteryXp.levelFor(curve, Double.MAX_VALUE));
    }
}
