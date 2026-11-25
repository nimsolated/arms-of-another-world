package io.github.nimsolated.armsofanotherworld.mastery;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/** A key the code asks for but the language file lacks reaches the player as raw text, so the keys are checked here. */
class MasteryLangTest {

    private static final List<String> KEYS = List.of(
            "class." + ModIdentity.MOD_ID + ".crimson_reaper",
            "message." + ModIdentity.MOD_ID + ".level_up",
            "commands." + ModIdentity.MOD_ID + ".mastery.get",
            "commands." + ModIdentity.MOD_ID + ".mastery.add",
            "commands." + ModIdentity.MOD_ID + ".mastery.set",
            "commands." + ModIdentity.MOD_ID + ".mastery.unknown_class");

    @Test
    void everyMasteryTextHasATranslation() throws IOException {
        try (InputStream stream = MasteryLangTest.class.getResourceAsStream("/assets/" + ModIdentity.MOD_ID + "/lang/en_us.json")) {
            assertNotNull(stream, "en_us.json must be on the classpath");
            String lang = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            for (String key : KEYS) {
                assertTrue(lang.contains("\"" + key + "\""), "missing " + key);
            }
        }
    }
}
