package io.github.nimsolated.armsofanotherworld.mastery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import io.github.nimsolated.armsofanotherworld.framework.mastery.MasteryCurve;
import org.junit.jupiter.api.Test;

class MasteryCurvesTest {

    @Test
    void theCurveHasTenLevelsAndTheDesignCosts() {
        MasteryCurve curve = MasteryCurves.forSettings(150, 1.6);

        assertEquals(10, curve.maxLevel());
        assertEquals(26031, curve.totalXpForLevel(10));
    }

    /** The curve is asked for on every award, so the same settings must not rebuild it. */
    @Test
    void sameSettingsGiveTheSameCurve() {
        assertSame(MasteryCurves.forSettings(150, 1.6), MasteryCurves.forSettings(150, 1.6));
    }

    @Test
    void changedSettingsGiveANewCurve() {
        MasteryCurve first = MasteryCurves.forSettings(150, 1.6);
        MasteryCurve second = MasteryCurves.forSettings(200, 1.6);

        assertNotSame(first, second);
        assertEquals(200, second.xpForLevel(1));
        assertEquals(150, MasteryCurves.forSettings(150, 1.6).xpForLevel(1));
    }
}
