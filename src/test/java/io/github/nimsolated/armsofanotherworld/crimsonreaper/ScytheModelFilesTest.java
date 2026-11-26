package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * The scythe's model is found by file name, and a missing or wrong file shows as nothing or a purple and black cube, with only a
 * line in the log. These tests read the same files the game does and tie them to the names in the code.
 */
class ScytheModelFilesTest {

    private static final String ASSETS = "/assets/armsofanotherworld/";
    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
    private static final String ANIMATION_PREFIX = "animation.crimson_reaper_scythe.";

    private static byte[] readBytes(String path) throws IOException {
        try (InputStream stream = ScytheModelFilesTest.class.getResourceAsStream(ASSETS + path)) {
            assertNotNull(stream, path + " is missing");
            return stream.readAllBytes();
        }
    }

    private static String read(String path) throws IOException {
        return new String(readBytes(path), StandardCharsets.UTF_8);
    }

    private static int number(String json, String key) {
        Matcher matcher = Pattern.compile("\"" + key + "\"\\s*:\\s*(\\d+)").matcher(json);
        assertTrue(matcher.find(), key + " is missing");
        return Integer.parseInt(matcher.group(1));
    }

    @Test
    void theAnimationFileHasExactlyTheAnimationsTheCodeTriggers() throws IOException {
        String animations = read("animations/item/crimson_reaper_scythe.animation.json");

        Matcher names = Pattern.compile("\"(animation\\.[a-z0-9_.]+)\"\\s*:").matcher(animations);
        int found = 0;
        while (names.find()) {
            found++;
            String trigger = names.group(1).substring(ANIMATION_PREFIX.length());
            assertTrue(names.group(1).startsWith(ANIMATION_PREFIX) && ScytheAnimations.ALL.contains(trigger), names.group(1) + " is not one the code plays");
        }
        assertEquals(ScytheAnimations.ALL.size(), found, "every trigger needs an animation, and no animation may be left over");
        for (String trigger : ScytheAnimations.ALL) {
            assertTrue(animations.contains("\"" + ScytheAnimations.animationName(trigger) + "\""), trigger + " has no animation");
        }
    }

    @Test
    void everyAnimationHasALengthAndMovesTheScytheBone() throws IOException {
        String animations = read("animations/item/crimson_reaper_scythe.animation.json");

        Matcher lengths = Pattern.compile("\"animation_length\"\\s*:\\s*([0-9.]+)").matcher(animations);
        int counted = 0;
        while (lengths.find()) {
            counted++;
            assertTrue(Double.parseDouble(lengths.group(1)) > 0, "an animation with no length never plays");
        }
        assertEquals(ScytheAnimations.ALL.size(), counted);
        assertEquals(ScytheAnimations.ALL.size(), animations.split("\"scythe\"", -1).length - 1, "each animation moves the scythe bone");
        assertTrue(animations.contains("\"rotation\""), "there is something to see");
    }

    @Test
    void theModelHasTheScytheBoneAndCubesWhoseFacesPointInsideTheTexture() throws IOException {
        String geometry = read("geo/item/crimson_reaper_scythe.geo.json");

        assertTrue(geometry.contains("\"identifier\": \"geometry.crimson_reaper_scythe\""), "the geometry's name");
        assertTrue(geometry.contains("\"name\": \"scythe\""), "the bone the animations move");
        assertTrue(geometry.contains("\"cubes\""), "a model with no cubes is invisible");

        int width = number(geometry, "texture_width");
        int height = number(geometry, "texture_height");
        Matcher faces = Pattern.compile("\"uv\"\\s*:\\s*\\[\\s*(\\d+)\\s*,\\s*(\\d+)\\s*\\]").matcher(geometry);
        int count = 0;
        while (faces.find()) {
            count++;
            assertTrue(Integer.parseInt(faces.group(1)) < width && Integer.parseInt(faces.group(2)) < height, "a face points outside the texture: " + faces.group());
        }
        assertTrue(count >= 6, "at least one cube with its six faces");
        assertEquals(0, count % 6, "every cube has six faces");
    }

    @Test
    void theTextureIsAPngOfTheSizeTheModelSays() throws IOException {
        String geometry = read("geo/item/crimson_reaper_scythe.geo.json");
        byte[] texture = readBytes("textures/item/crimson_reaper_scythe.png");

        assertArrayEquals(PNG_SIGNATURE, Arrays.copyOf(texture, 8), "not a PNG file");
        ByteBuffer size = ByteBuffer.wrap(texture, 16, 8);
        assertEquals(number(geometry, "texture_width"), size.getInt(), "the texture's width");
        assertEquals(number(geometry, "texture_height"), size.getInt(), "the texture's height");
    }

    @Test
    void theItemModelHandsDrawingToTheAnimatedRenderer() throws IOException {
        String model = read("models/item/crimson_reaper_scythe.json");

        assertTrue(model.contains("\"parent\": \"minecraft:builtin/entity\""), "the item is drawn by its renderer, not by a flat model");
        assertFalse(model.contains("\"textures\""), "a flat texture would not be used");
        assertTrue(model.contains("\"firstperson_righthand\"") && model.contains("\"thirdperson_righthand\""), "how it is held");
    }
}
