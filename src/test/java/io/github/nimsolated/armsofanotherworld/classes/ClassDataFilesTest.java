package io.github.nimsolated.armsofanotherworld.classes;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The item model and the language keys are plain files, and a mistake in one only shows in the game as a purple and
 * black cube or as raw key text. These tests read the same files the game does.
 */
class ClassDataFilesTest {

    private static final List<String> KEYS = List.of(
            "item." + ModIdentity.MOD_ID + ".crimson_reaper_scythe",
            "itemGroup." + ModIdentity.MOD_ID,
            "message." + ModIdentity.MOD_ID + ".class_attuning",
            "message." + ModIdentity.MOD_ID + ".class_ready",
            "message." + ModIdentity.MOD_ID + ".class_locked");

    private static String read(String resourcePath) throws IOException {
        try (InputStream stream = ClassDataFilesTest.class.getResourceAsStream(resourcePath)) {
            assertNotNull(stream, resourcePath + " must be on the classpath");
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void theScytheHasAPlaceholderModelThatUsesAVanillaTexture() throws IOException {
        String model = read("/assets/" + ModIdentity.MOD_ID + "/models/item/crimson_reaper_scythe.json");

        assertTrue(model.contains("\"parent\": \"minecraft:item/handheld\""), "held like a tool");
        assertTrue(model.contains("\"layer0\": \"minecraft:item/netherite_hoe\""), "placeholder texture");
    }

    @Test
    void everyClassWeaponTextHasATranslation() throws IOException {
        String lang = read("/assets/" + ModIdentity.MOD_ID + "/lang/en_us.json");

        for (String key : KEYS) {
            assertTrue(lang.contains("\"" + key + "\""), "missing " + key);
        }
    }
}
