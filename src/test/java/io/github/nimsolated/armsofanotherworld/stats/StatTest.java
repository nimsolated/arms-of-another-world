package io.github.nimsolated.armsofanotherworld.stats;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The files every stats panel cell needs. The ids are written out because unit tests cannot load {@link Stat} (it uses
 * Minecraft classes); {@code StatSheetGameTests} checks that the enum has exactly these ids in this order.
 */
class StatTest {

    static final List<String> IDS = List.of("weapon_power", "otherworldly_power", "attack_speed", "cooldown_reduction",
            "weapon_resistance", "otherworldly_resistance", "health", "health_regeneration", "movement_speed", "jump_height",
            "life_steal", "otherworldly_vamp", "weapon_penetration", "otherworldly_penetration", "critical_chance",
            "critical_damage");

    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};

    @Test
    void everyStatHasANameAndANineByNinePngIcon() throws IOException {
        String lang;
        try (InputStream stream = StatTest.class.getResourceAsStream("/assets/" + ModIdentity.MOD_ID + "/lang/en_us.json")) {
            assertNotNull(stream, "the language file is missing");
            lang = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        for (String id : IDS) {
            String key = "stat." + ModIdentity.MOD_ID + "." + id;
            assertTrue(lang.contains("\"" + key + "\""), "missing " + key);
            assertTrue(lang.contains("\"" + key + ".description\""), "missing " + key + ".description, which its tooltip shows");
            String path = "/assets/" + ModIdentity.MOD_ID + "/textures/gui/stat/" + id + ".png";
            try (InputStream stream = StatTest.class.getResourceAsStream(path)) {
                assertNotNull(stream, path + " is missing from the resources");
                byte[] header = stream.readNBytes(24);
                assertArrayEquals(PNG_SIGNATURE, Arrays.copyOf(header, 8), path + " is not a PNG file");
                ByteBuffer size = ByteBuffer.wrap(header, 16, 8);
                assertEquals(9, size.getInt(), path + " has the wrong width");
                assertEquals(9, size.getInt(), path + " has the wrong height");
            }
        }
    }
}
