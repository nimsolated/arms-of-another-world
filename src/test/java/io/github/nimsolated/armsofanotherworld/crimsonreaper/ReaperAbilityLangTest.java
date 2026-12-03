package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The texts the inspect tooltips ask for. A key the language file lacks reaches the player as raw text. That each description has as many
 * placeholders as it is given numbers is checked in the game tests, where the config the numbers come from is loaded.
 */
class ReaperAbilityLangTest {

    private static final String MOD = ModIdentity.MOD_ID;
    private static final List<String> ABILITIES = List.of("deep_wounds", "blood_siphon", "crimson_pact", "crimson_flower", "verdict_of_the_blood_god");
    private static final List<String> OTHER_KEYS = List.of("damage_kind." + MOD + ".weapon", "damage_kind." + MOD + ".otherworldly",
            "damage_kind." + MOD + ".pure", "tooltip." + MOD + ".passive", "tooltip." + MOD + ".key", "tooltip." + MOD + ".cooldown",
            "tooltip." + MOD + ".unlocks_at", "tooltip." + MOD + ".damage_taken", "tooltip." + MOD + ".capstone", "key." + MOD + ".inspect");

    @Test
    void everyAbilityHasANameAndADescriptionAndEveryTooltipTextIsThere() throws IOException {
        String lang;
        try (InputStream stream = ReaperAbilityLangTest.class.getResourceAsStream("/assets/" + MOD + "/lang/en_us.json")) {
            assertNotNull(stream, "en_us.json must be on the classpath");
            lang = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        for (String ability : ABILITIES) {
            String key = "ability." + MOD + "." + ability;
            assertTrue(lang.contains("\"" + key + "\""), "missing " + key);
            assertTrue(lang.contains("\"" + key + ".description\""), "missing " + key + ".description");
            String capstone = "pick." + MOD + ".crimson_reaper.10.capstone." + ability;
            assertTrue(lang.contains("\"" + capstone + "\""), "missing " + capstone + ", the capstone's line in its tooltip");
        }
        for (String key : OTHER_KEYS) {
            assertTrue(lang.contains("\"" + key + "\""), "missing " + key);
        }
    }
}
