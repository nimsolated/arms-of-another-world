package io.github.nimsolated.armsofanotherworld.framework.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ComboDisplayTest {

    private static final long NOW = 500;

    @Test
    void eachHitOfTheStringLightsOnePipWhileTheWindowIsOpen() {
        assertEquals(1, ComboDisplay.litPips(1, 3, NOW + 30, NOW));
        assertEquals(2, ComboDisplay.litPips(2, 3, NOW + 30, NOW));
        assertEquals(3, ComboDisplay.litPips(3, 3, NOW + 30, NOW));
    }

    @Test
    void theComboIsStillRunningOnTheLastTickOfItsWindowAndOverOneTickLater() {
        assertEquals(2, ComboDisplay.litPips(2, 3, NOW, NOW), "the last tick still continues the string");
        assertEquals(0, ComboDisplay.litPips(2, 3, NOW - 1, NOW), "one tick later it is over");
    }

    @Test
    void aResetOrNoComboLightsNothing() {
        assertEquals(0, ComboDisplay.litPips(0, 3, 0, NOW), "the message that a charged attack reset the string");
        assertEquals(0, ComboDisplay.litPips(-1, 3, NOW + 30, NOW));
    }

    @Test
    void aHitNumberAboveTheStringIsCappedAtItsLength() {
        assertEquals(3, ComboDisplay.litPips(9, 3, NOW + 30, NOW));
    }

    @Test
    void aStringNeedsAtLeastOneHit() {
        assertThrows(IllegalArgumentException.class, () -> ComboDisplay.litPips(1, 0, NOW + 30, NOW));
    }
}
