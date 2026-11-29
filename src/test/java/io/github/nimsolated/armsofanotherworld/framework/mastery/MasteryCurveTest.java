package io.github.nimsolated.armsofanotherworld.framework.mastery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MasteryCurveTest {

    /** The numbers the design document prints: base 150, exponent 1.6, ten levels. */
    private static MasteryCurve designCurve() {
        return new MasteryCurve(150, 1.6, 10);
    }

    @ParameterizedTest
    @CsvSource({
            "1, 150, 150",
            "2, 455, 605",
            "3, 870, 1475",
            "4, 1378, 2853",
            "5, 1970, 4823",
            "6, 2637, 7460",
            "7, 3375, 10835",
            "8, 4179, 15014",
            "9, 5045, 20059",
            "10, 5972, 26031"
    })
    void eachLevelCostsTheRoundedCurveAndTotalsAdd(int level, long expectedCost, long expectedTotal) {
        MasteryCurve curve = designCurve();

        assertEquals(expectedCost, curve.xpForLevel(level));
        assertEquals(expectedTotal, curve.totalXpForLevel(level));
    }

    /** The design document's round(): a cost that ends in exactly .5 goes up, never to the nearest even number. */
    @Test
    void aCostThatEndsInAHalfRoundsUpAsTheFormulaSays() {
        MasteryCurve curve = new MasteryCurve(10.5, 1, 2);

        assertEquals(11, curve.xpForLevel(1), "round(10.5)");
        assertEquals(21, curve.xpForLevel(2), "round(21.0)");
        assertEquals(13, new MasteryCurve(12.5, 1, 1).xpForLevel(1), "round(12.5)");
    }

    @Test
    void levelZeroCostsNothing() {
        assertEquals(0, designCurve().totalXpForLevel(0));
    }

    @Test
    void levelIsTheHighestOneWhoseTotalIsReached() {
        MasteryCurve curve = designCurve();

        assertEquals(0, curve.levelForTotalXp(0));
        assertEquals(0, curve.levelForTotalXp(149));
        assertEquals(1, curve.levelForTotalXp(150));
        assertEquals(1, curve.levelForTotalXp(604));
        assertEquals(2, curve.levelForTotalXp(605));
        assertEquals(2, curve.levelForTotalXp(1474));
        assertEquals(3, curve.levelForTotalXp(1475));
        assertEquals(3, curve.levelForTotalXp(2852));
        assertEquals(4, curve.levelForTotalXp(2853));
    }

    @Test
    void levelStopsAtTheMaximum() {
        MasteryCurve curve = designCurve();

        assertEquals(9, curve.levelForTotalXp(26030));
        assertEquals(10, curve.levelForTotalXp(26031));
        assertEquals(10, curve.levelForTotalXp(Long.MAX_VALUE));
        assertEquals(10, curve.maxLevel());
    }

    @Test
    void everyTotalMapsBackToItsOwnLevel() {
        MasteryCurve curve = designCurve();

        for (int level = 0; level <= curve.maxLevel(); level++) {
            assertEquals(level, curve.levelForTotalXp(curve.totalXpForLevel(level)));
        }
    }

    @Test
    void levelsOutsideTheCurveAreRejected() {
        MasteryCurve curve = designCurve();

        assertThrows(IllegalArgumentException.class, () -> curve.xpForLevel(0));
        assertThrows(IllegalArgumentException.class, () -> curve.xpForLevel(11));
        assertThrows(IllegalArgumentException.class, () -> curve.totalXpForLevel(-1));
        assertThrows(IllegalArgumentException.class, () -> curve.totalXpForLevel(11));
    }

    @Test
    void negativeXpIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> designCurve().levelForTotalXp(-1));
    }

    @Test
    void badCurveSettingsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new MasteryCurve(0, 1.6, 10));
        assertThrows(IllegalArgumentException.class, () -> new MasteryCurve(-5, 1.6, 10));
        assertThrows(IllegalArgumentException.class, () -> new MasteryCurve(Double.NaN, 1.6, 10));
        assertThrows(IllegalArgumentException.class, () -> new MasteryCurve(150, 0, 10));
        assertThrows(IllegalArgumentException.class, () -> new MasteryCurve(150, Double.NaN, 10));
        assertThrows(IllegalArgumentException.class, () -> new MasteryCurve(150, 1.6, 0));
    }

    /** A level that rounds to zero XP would make two levels share one threshold. */
    @Test
    void aLevelThatCostsNothingIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new MasteryCurve(0.1, 1, 10));
    }

    /** A config with a huge exponent must fail at load, not overflow into a negative total later. */
    @Test
    void aCurveThatOverflowsIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new MasteryCurve(1e15, 8, 100));
    }
}
