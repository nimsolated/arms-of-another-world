package io.github.nimsolated.armsofanotherworld.framework.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StatTextTest {

    @ParameterizedTest
    @CsvSource({"10, 10.0", "4.317, 4.3", "0, 0.0", "-2.25, -2.3", "NaN, 0.0", "Infinity, 0.0"})
    void oneDecimal(double value, String expected) {
        assertEquals(expected, StatText.oneDecimal(value));
    }

    @ParameterizedTest
    @CsvSource({"1.25, 1.25/s", "2.5, 2.50/s", "1.3333, 1.33/s"})
    void attacksPerSecondKeepTwoDecimals(double value, String expected) {
        assertEquals(expected, StatText.perSecondFine(value));
    }

    @ParameterizedTest
    @CsvSource({"200, 200%", "27.1, 27.1%", "27.14, 27.1%", "0, 0%", "99.96, 100%", "12.5, 12.5%"})
    void percentDropsAWholeNumbersDecimal(double value, String expected) {
        assertEquals(expected, StatText.percent(value));
    }

    @ParameterizedTest
    @CsvSource({"20, 30, 20 | 30%", "0, 0, 0 | 0%", "12.5, 100, 12.5 | 100%"})
    void flatAndPercent(double flat, double percent, String expected) {
        assertEquals(expected, StatText.flatAndPercent(flat, percent));
    }

    @ParameterizedTest
    @CsvSource({"4.317, 4.3/s", "5.6122, 5.6/s", "0, 0.0/s"})
    void perSecond(double value, String expected) {
        assertEquals(expected, StatText.perSecond(value));
    }
}
