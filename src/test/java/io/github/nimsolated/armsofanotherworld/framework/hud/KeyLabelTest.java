package io.github.nimsolated.armsofanotherworld.framework.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class KeyLabelTest {

    @Test
    void theDefaultKeysGetTheirShortNamesFromTheirIds() {
        assertEquals("RMB", KeyLabel.shorten("key.mouse.right", "Right Button"));
        assertEquals("LMB", KeyLabel.shorten("key.mouse.left", "Left Button"));
        assertEquals("MMB", KeyLabel.shorten("key.mouse.middle", "Middle Button"));
        assertEquals("LShift", KeyLabel.shorten("key.keyboard.left.shift", "Left Shift"));
        assertEquals("RShift", KeyLabel.shorten("key.keyboard.right.shift", "Right Shift"));
        assertEquals("LCtrl", KeyLabel.shorten("key.keyboard.left.control", "Left Control"));
        assertEquals("RAlt", KeyLabel.shorten("key.keyboard.right.alt", "Right Alt"));
        assertEquals("E", KeyLabel.shorten("key.keyboard.e", "E"));
        assertEquals("R", KeyLabel.shorten("key.keyboard.r", "R"));
    }

    /** The id is the same in every language, so a translated name never decides the label of a key the table knows. */
    @Test
    void translatedNamesOfKnownKeysStillGiveTheShortNames() {
        assertEquals("LShift", KeyLabel.shorten("key.keyboard.left.shift", "Linke Umschalttaste"));
        assertEquals("LCtrl", KeyLabel.shorten("key.keyboard.left.control", "Linke Strg-Taste"));
        assertEquals("LAlt", KeyLabel.shorten("key.keyboard.left.alt", "Linke Alt-Taste"));
        assertEquals("RMB", KeyLabel.shorten("key.mouse.right", "Rechte Maustaste"));
    }

    @Test
    void extraMouseButtonsBecomeM() {
        assertEquals("M4", KeyLabel.shorten("key.mouse.4", "Button 4"));
        assertEquals("M12", KeyLabel.shorten("key.mouse.12", "Taste 12"));
    }

    @Test
    void otherKeysShowTheirNameCutToFiveCharacters() {
        assertEquals("Space", KeyLabel.shorten("key.keyboard.space", "Space"));
        assertEquals("Keypa", KeyLabel.shorten("key.keyboard.keypad.7", "Keypad 7"));
        assertEquals("Tab", KeyLabel.shorten(null, "Tab"));
    }

    @Test
    void nothingBoundGivesAnEmptyLabel() {
        assertEquals("", KeyLabel.shorten("key.keyboard.unknown", ""));
        assertEquals("", KeyLabel.shorten(null, null));
        assertEquals("", KeyLabel.shorten(null, "   "));
    }
}
