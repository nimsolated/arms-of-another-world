package io.github.nimsolated.armsofanotherworld.framework.hud;

import java.util.Map;

/** Shortens the name of a bound key so it fits on a slot. */
public final class KeyLabel {

    private static final int MAX_LENGTH = 5;
    private static final String EXTRA_MOUSE_BUTTON_PREFIX = "Button ";
    private static final Map<String, String> SHORT_NAMES = Map.of(
            "Right Button", "RMB",
            "Left Button", "LMB",
            "Middle Button", "MMB",
            "Left Shift", "LShift",
            "Right Shift", "RShift",
            "Left Control", "LCtrl",
            "Right Control", "RCtrl",
            "Left Alt", "LAlt",
            "Right Alt", "RAlt");

    private KeyLabel() {
    }

    /** Takes the name as the game shows it, such as "Left Shift". Anything unknown is cut to five characters. */
    public static String shorten(String keyName) {
        if (keyName == null || keyName.isBlank()) {
            return "";
        }
        String known = SHORT_NAMES.get(keyName);
        if (known != null) {
            return known;
        }
        if (keyName.startsWith(EXTRA_MOUSE_BUTTON_PREFIX)) {
            return "M" + keyName.substring(EXTRA_MOUSE_BUTTON_PREFIX.length());
        }
        return keyName.length() <= MAX_LENGTH ? keyName : keyName.substring(0, MAX_LENGTH);
    }
}
