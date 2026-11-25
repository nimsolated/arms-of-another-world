package io.github.nimsolated.armsofanotherworld.framework.damage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DamageResistanceTest {

    private static final double TOLERANCE = 1e-9;

    /** The League of Legends table: 100 resistance halves damage, and each extra point matters less. */
    @ParameterizedTest
    @CsvSource({
            "-50, 1.3333333333333333",
            "0, 1.0",
            "25, 0.8",
            "50, 0.6666666666666666",
            "100, 0.5",
            "200, 0.3333333333333333"
    })
    void multiplierFollowsTheLeagueFormula(double resistance, double expectedMultiplier) {
        assertEquals(expectedMultiplier, DamageResistance.damageMultiplier(resistance), TOLERANCE);
    }

    /** The same table in damage terms, which is what the design document prints. */
    @ParameterizedTest
    @CsvSource({
            "-50, 40",
            "0, 30",
            "25, 24",
            "50, 20",
            "100, 15",
            "200, 10"
    })
    void aThirtyDamageHitIsReducedByResistance(double resistance, double expectedDamage) {
        assertEquals(expectedDamage, DamageResistance.apply(30, resistance), TOLERANCE);
    }

    /** More resistance must never mean more damage, across the switch from the negative to the positive formula. */
    @Test
    void multiplierNeverRisesAsResistanceRises() {
        double previous = DamageResistance.damageMultiplier(-500);
        for (double resistance = -493; resistance <= 500; resistance += 7) {
            double current = DamageResistance.damageMultiplier(resistance);
            assertTrue(current <= previous, "multiplier rose at resistance " + resistance);
            previous = current;
        }
    }

    @Test
    void thereIsNoJumpWhereTheFormulaSwitchesAtZero() {
        assertEquals(1.0, DamageResistance.damageMultiplier(-1e-9), 1e-6);
        assertEquals(1.0, DamageResistance.damageMultiplier(1e-9), 1e-6);
    }

    @Test
    void infiniteResistanceBlocksEverythingAndNegativeInfinityDoublesDamage() {
        assertEquals(0.0, DamageResistance.damageMultiplier(Double.POSITIVE_INFINITY), TOLERANCE);
        assertEquals(2.0, DamageResistance.damageMultiplier(Double.NEGATIVE_INFINITY), TOLERANCE);
    }

    @Test
    void zeroDamageStaysZero() {
        assertEquals(0.0, DamageResistance.apply(0, 75), TOLERANCE);
    }

    @Test
    void nanResistanceIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> DamageResistance.damageMultiplier(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> DamageResistance.apply(10, Double.NaN));
    }

    @Test
    void badDamageIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> DamageResistance.apply(Double.NaN, 10));
        assertThrows(IllegalArgumentException.class, () -> DamageResistance.apply(-1, 10));
        assertThrows(IllegalArgumentException.class, () -> DamageResistance.apply(Double.POSITIVE_INFINITY, 10));
    }
}
