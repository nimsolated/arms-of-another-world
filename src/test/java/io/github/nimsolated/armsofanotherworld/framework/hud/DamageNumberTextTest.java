package io.github.nimsolated.armsofanotherworld.framework.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DamageNumberTextTest {

    @Test
    void tenOrMoreIsAWholeNumber() {
        assertEquals("26", DamageNumberText.format(26));
        assertEquals("18", DamageNumberText.format(17.6));
        assertEquals("10", DamageNumberText.format(10));
        assertEquals("10", DamageNumberText.format(10.4));
        assertEquals("1000", DamageNumberText.format(999.7));
    }

    @Test
    void underTenIsOneDecimalWithAWholeNumberLeftBare() {
        assertEquals("4.5", DamageNumberText.format(4.5));
        assertEquals("1.2", DamageNumberText.format(1.1875), "a Blood Siphon drain at level 0");
        assertEquals("1.5", DamageNumberText.format(1.5), "a Deep Wounds tick");
        assertEquals("6", DamageNumberText.format(6), "a combo hit");
        assertEquals("9", DamageNumberText.format(9.0));
    }

    @Test
    void roundingThatReachesTenIsWrittenAsTen() {
        assertEquals("10", DamageNumberText.format(9.96));
        assertEquals("9.9", DamageNumberText.format(9.94));
    }

    @Test
    void aTinyAmountThatWasDealtStillShowsAsAtLeastAPointOne() {
        assertEquals("0.1", DamageNumberText.format(0.04));
        assertEquals("0.1", DamageNumberText.format(0.0001));
    }

    @Test
    void nothingIsWrittenForNothingDealtOrANumberThatIsNotOne() {
        assertEquals("", DamageNumberText.format(0));
        assertEquals("", DamageNumberText.format(-3));
        assertEquals("", DamageNumberText.format(Double.NaN));
        assertEquals("", DamageNumberText.format(Double.POSITIVE_INFINITY));
    }
}
