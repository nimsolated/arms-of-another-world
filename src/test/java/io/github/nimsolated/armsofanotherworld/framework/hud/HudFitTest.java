package io.github.nimsolated.armsofanotherworld.framework.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class HudFitTest {

    @Test
    void theConfiguredScaleIsKeptWhenTheHudFits() {
        assertEquals(1.0, HudFit.scale(1.0, 300, 180));
        assertEquals(1.0, HudFit.scale(1.0, 180, 180), "exactly the room it needs");
        assertEquals(0.5, HudFit.scale(0.5, 300, 180), "a smaller configured scale is never made bigger");
    }

    @Test
    void theHudShrinksToTheRoomThereIs() {
        assertEquals(141.0 / 180.0, HudFit.scale(1.0, 141, 180), 1e-12);
        assertEquals(0.5, HudFit.scale(2.0, 90, 180), 1e-12, "a configured scale of 2 does not fit either");
    }

    @Test
    void aBiggerConfiguredScaleIsStillLimitedToTheRoom() {
        assertEquals(1.0, HudFit.scale(2.0, 180, 180));
        assertEquals(1.5, HudFit.scale(2.0, 270, 180), 1e-12);
    }

    @Test
    void theHudNeverShrinksBelowAQuarterSoItStaysVisible() {
        assertEquals(0.25, HudFit.scale(1.0, 10, 180));
        assertEquals(0.25, HudFit.scale(1.0, 0, 180));
        assertEquals(0.25, HudFit.scale(1.0, -20, 180), "no room at all");
    }

    @Test
    void invalidInputsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> HudFit.scale(0, 300, 180));
        assertThrows(IllegalArgumentException.class, () -> HudFit.scale(Double.NaN, 300, 180));
        assertThrows(IllegalArgumentException.class, () -> HudFit.scale(1, 300, 0));
        assertThrows(IllegalArgumentException.class, () -> HudFit.scale(1, Double.NaN, 180));
    }
}
