package io.github.nimsolated.armsofanotherworld.framework.hud;

import java.util.Map;

/** Shortens the name of a bound key so it fits on a slot. */
public final class KeyLabel {

    private static final int MAX_LENGTH = 5;
    private static final String EXTRA_MOUSE_BUTTON_PREFIX = "key.mouse.";
    /** By the key's id, which is the same in every language, unlike the name the game shows. */
    private static final Map<String, String> SHORT_NAMES = Map.of(
            "key.mouse.right", "RMB",
            "key.mouse.left", "LMB",
            "key.mouse.middle", "MMB",
            "key.keyboard.left.shift", "LShift",
            "key.keyboard.right.shift", "RShift",
            "key.keyboard.left.control", "LCtrl",
            "key.keyboard.right.control", "RCtrl",
            "key.keyboard.left.alt", "LAlt",
            "key.keyboard.right.alt", "RAlt");

    private KeyLabel() {
    }

    /**
     * @param keyId the key's id, such as "key.keyboard.left.shift", or null when it should not be used (a binding with a modifier)
     * @param displayName the name as the game shows it in the player's language, cut to five characters for a key the table does not know
     */
    public static String shorten(String keyId, String displayName) {
        if (keyId != null) {
            String known = SHORT_NAMES.get(keyId);
            if (known != null) {
                return known;
            }
            String button = keyId.startsWith(EXTRA_MOUSE_BUTTON_PREFIX) ? keyId.substring(EXTRA_MOUSE_BUTTON_PREFIX.length()) : "";
            if (!button.isEmpty() && button.chars().allMatch(Character::isDigit)) {
                return "M" + button;
            }
        }
        if (displayName == null || displayName.isBlank()) {
            return "";
        }
        return displayName.length() <= MAX_LENGTH ? displayName : displayName.substring(0, MAX_LENGTH);
    }
}
