package io.github.nimsolated.armsofanotherworld.framework.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class LabelFitTest {

    @Test
    void aTextThatFitsIsNotScaled() {
        assertEquals(1.0, LabelFit.scale(18, 24, 0.5));
        assertEquals(1.0, LabelFit.scale(24, 24, 0.5), "exactly as wide as the room");
        assertEquals(1.0, LabelFit.scale(0, 24, 0.5), "an empty text");
    }

    @Test
    void aWiderTextIsScaledToExactlyFit() {
        assertEquals(24.0 / 36.0, LabelFit.scale(36, 24, 0.5), 1e-12);
        assertEquals(0.6, LabelFit.scale(50, 30, 0.5), 1e-12);
    }

    @Test
    void theScaleNeverGoesBelowTheMinimum() {
        assertEquals(0.5, LabelFit.scale(100, 24, 0.5), "the caller clips what still does not fit");
    }

    @Test
    void invalidInputsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> LabelFit.scale(-1, 24, 0.5));
        assertThrows(IllegalArgumentException.class, () -> LabelFit.scale(10, 0, 0.5));
        assertThrows(IllegalArgumentException.class, () -> LabelFit.scale(10, 24, 0));
        assertThrows(IllegalArgumentException.class, () -> LabelFit.scale(10, 24, 1.5));
        assertThrows(IllegalArgumentException.class, () -> LabelFit.scale(Double.NaN, 24, 0.5));
    }
}
