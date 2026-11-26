package io.github.nimsolated.armsofanotherworld.framework.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class KeyLabelTest {

    @Test
    void theDefaultKeysGetTheirShortNames() {
        assertEquals("RMB", KeyLabel.shorten("Right Button"));
        assertEquals("LMB", KeyLabel.shorten("Left Button"));
        assertEquals("MMB", KeyLabel.shorten("Middle Button"));
        assertEquals("LShift", KeyLabel.shorten("Left Shift"));
        assertEquals("RShift", KeyLabel.shorten("Right Shift"));
        assertEquals("LCtrl", KeyLabel.shorten("Left Control"));
        assertEquals("RAlt", KeyLabel.shorten("Right Alt"));
        assertEquals("E", KeyLabel.shorten("E"));
        assertEquals("R", KeyLabel.shorten("R"));
    }

    @Test
    void extraMouseButtonsBecomeM() {
        assertEquals("M4", KeyLabel.shorten("Button 4"));
        assertEquals("M12", KeyLabel.shorten("Button 12"));
    }

    @Test
    void otherNamesAreCutToFiveCharacters() {
        assertEquals("Space", KeyLabel.shorten("Space"));
        assertEquals("Keypa", KeyLabel.shorten("Keypad 7"));
        assertEquals("Tab", KeyLabel.shorten("Tab"));
    }

    @Test
    void nothingBoundGivesAnEmptyLabel() {
        assertEquals("", KeyLabel.shorten(""));
        assertEquals("", KeyLabel.shorten(null));
        assertEquals("", KeyLabel.shorten("   "));
    }
}
