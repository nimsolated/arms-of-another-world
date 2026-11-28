package io.github.nimsolated.armsofanotherworld.framework.hud;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * The HUD draws each ability icon at its own size, so a missing file shows as a missing-texture square and a wrong size shows as a
 * stretched one. This checks the files in the mod's resources, by the name of the ability each belongs to.
 */
class AbilityIconFilesTest {

    private static final String FOLDER = "/assets/armsofanotherworld/textures/gui/";
    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};

    /**
     * The icon file of each ability and of the passive, which are 32 by 32 with their own frame, and of the Crimson Pact's and the Crimson Flower resistance's
     * effects, which are 16 by 16. Each is drawn at the size it has.
     */
    private static final Map<String, Integer> ICONS = Map.of(
            "ability/deep_wounds.png", 32,
            "ability/blood_siphon.png", 32,
            "ability/crimson_pact.png", 32,
            "ability/crimson_flower.png", 32,
            "ability/verdict_of_the_blood_god.png", 32,
            "effect/crimson_pact.png", 16,
            "effect/crimson_flower_guard.png", 16);

    @Test
    void everyAbilityHasAPngIconOfTheSizeItIsDrawnAt() throws IOException {
        for (Map.Entry<String, Integer> icon : ICONS.entrySet()) {
            try (InputStream stream = AbilityIconFilesTest.class.getResourceAsStream(FOLDER + icon.getKey())) {
                assertNotNull(stream, icon.getKey() + " is missing from the resources");
                byte[] header = stream.readNBytes(24);
                assertArrayEquals(PNG_SIGNATURE, java.util.Arrays.copyOf(header, 8), icon.getKey() + " is not a PNG file");
                ByteBuffer size = ByteBuffer.wrap(header, 16, 8);
                assertEquals(icon.getValue(), size.getInt(), icon.getKey() + " has the wrong width");
                assertEquals(icon.getValue(), size.getInt(), icon.getKey() + " has the wrong height");
            }
        }
    }
}
