package io.github.nimsolated.armsofanotherworld.stats;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The damage types, the vanilla tags that make them bypass defences and the language keys are plain files, so a typo
 * in one only shows up in the game (a missing type, a defence that still applies, or a raw translation key). These
 * tests read the same files the game does.
 */
class StatDataFilesTest {

    private static final List<String> DAMAGE_TYPES = List.of("weapon_damage", "otherworldly_damage", "pure_damage");
    private static final List<String> ATTRIBUTES = List.of(
            "otherworldly_power", "weapon_power", "weapon_resistance", "otherworldly_resistance", "attack_speed", "cooldown_factor",
            "health_regeneration", "life_steal", "otherworldly_vamp", "weapon_penetration_flat", "weapon_penetration_percent",
            "otherworldly_penetration_flat", "otherworldly_penetration_percent", "critical_chance", "critical_damage");

    private static String read(String resourcePath) throws IOException {
        try (InputStream stream = StatDataFilesTest.class.getResourceAsStream(resourcePath)) {
            assertNotNull(stream, resourcePath + " must be on the classpath");
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"weapon_damage", "otherworldly_damage", "pure_damage"})
    void everyDamageTypeHasADefinitionWithItsOwnMessageAndNoDifficultyScaling(String name) throws IOException {
        String json = read("/data/" + ModIdentity.MOD_ID + "/damage_type/" + name + ".json");

        assertTrue(json.contains("\"message_id\": \"" + ModIdentity.MOD_ID + "." + name + "\""), name + " message_id");
        assertTrue(json.contains("\"scaling\": \"never\""), name + " must not scale with difficulty");
    }

    /** Shields are bypassed through vanilla's own nesting of bypasses_armor inside bypasses_shield. */
    @ParameterizedTest
    @ValueSource(strings = {"bypasses_armor", "bypasses_enchantments", "bypasses_resistance", "bypasses_cooldown"})
    void everyBypassTagListsAllThreeDamageTypesAndKeepsVanillasEntries(String tag) throws IOException {
        String json = read("/data/minecraft/tags/damage_type/" + tag + ".json");

        assertTrue(json.contains("\"replace\": false"), tag + " must not replace the vanilla tag");
        for (String type : DAMAGE_TYPES) {
            assertTrue(json.contains("\"" + ModIdentity.MOD_ID + ":" + type + "\""), tag + " must list " + type);
        }
    }

    @Test
    void everyAttributeAndEveryDeathMessageHasATranslation() throws IOException {
        String lang = read("/assets/" + ModIdentity.MOD_ID + "/lang/en_us.json");

        for (String attribute : ATTRIBUTES) {
            String key = "attribute.name." + ModIdentity.MOD_ID + "." + attribute;
            assertTrue(lang.contains("\"" + key + "\""), "missing " + key);
        }
        for (String type : DAMAGE_TYPES) {
            String key = "death.attack." + ModIdentity.MOD_ID + "." + type;
            assertTrue(lang.contains("\"" + key + "\""), "missing " + key);
            assertTrue(lang.contains("\"" + key + ".player\""), "missing " + key + ".player");
        }
    }
}
