package io.github.nimsolated.armsofanotherworld.framework.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CooldownTextTest {

    @Test
    void aReadyAbilityShowsNothing() {
        assertEquals("", CooldownText.of(0));
        assertEquals("", CooldownText.of(-5));
    }

    @Test
    void underTenSecondsShowsTenthsRoundedUp() {
        assertEquals("0.1", CooldownText.of(1), "one tick left still shows the last tenth");
        assertEquals("0.1", CooldownText.of(2));
        assertEquals("0.2", CooldownText.of(3));
        assertEquals("1.0", CooldownText.of(20));
        assertEquals("1.1", CooldownText.of(21));
        assertEquals("9.9", CooldownText.of(197));
    }

    @Test
    void fromTenSecondsUpShowsWholeSecondsRoundedUp() {
        assertEquals("10", CooldownText.of(199), "9.95 s rounds up to 10, shown as a whole number");
        assertEquals("10", CooldownText.of(200));
        assertEquals("11", CooldownText.of(201));
        assertEquals("16", CooldownText.of(320));
        assertEquals("130", CooldownText.of(2600));
    }
}
