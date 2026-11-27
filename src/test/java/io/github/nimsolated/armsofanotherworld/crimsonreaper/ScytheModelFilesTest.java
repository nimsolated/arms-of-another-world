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
 * line in the log. These tests read the same files the game does.
 */
class ScytheModelFilesTest {

    private static final String ASSETS = "/assets/armsofanotherworld/";
    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};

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

    /**
     * GeckoLib builds each cube from -(origin.x + size.x), so the blade, which is meant to point out to the player's right in the
     * game (toward +x of the item), must be on the negative x side of the file. The blade also lies flat and bends forward, away
     * from the player, which is toward negative z, so its tip points outward and not down. This keeps both from being undone.
     */
    @Test
    void theBladeReachesTowardNegativeXAndBendsTowardNegativeZ() throws IOException {
        String geometry = read("geo/item/crimson_reaper_scythe.geo.json");
        String number = "\\s*([-0-9.]+)\\s*";
        Matcher origins = Pattern.compile("\"origin\"\\s*:\\s*\\[" + number + "," + number + "," + number + "\\]").matcher(geometry);
        Matcher sizes = Pattern.compile("\"size\"\\s*:\\s*\\[" + number + "," + number + "," + number + "\\]").matcher(geometry);

        double lowestX = Double.MAX_VALUE;
        double highestX = -Double.MAX_VALUE;
        double lowestZ = Double.MAX_VALUE;
        double highestZ = -Double.MAX_VALUE;
        double lowestBladeY = Double.MAX_VALUE;
        while (origins.find() && sizes.find()) {
            double x = Double.parseDouble(origins.group(1));
            double z = Double.parseDouble(origins.group(3));
            lowestX = Math.min(lowestX, x);
            highestX = Math.max(highestX, x + Double.parseDouble(sizes.group(1)));
            lowestZ = Math.min(lowestZ, z);
            highestZ = Math.max(highestZ, z + Double.parseDouble(sizes.group(3)));
            if (z < -12) {
                lowestBladeY = Math.min(lowestBladeY, Double.parseDouble(origins.group(2)));
            }
        }
        assertTrue(lowestX < -15, "the blade should reach far to the negative x side, but the leftmost cube starts at " + lowestX);
        assertTrue(highestX < 6, "and nothing but the vines should be on the positive x side, but a cube reaches " + highestX);
        assertTrue(lowestZ < -20, "the blade should bend far toward negative z, away from the player, but the farthest cube starts at " + lowestZ);
        assertTrue(highestZ < 4, "and nothing but the shaft should be on the player's side, but a cube reaches " + highestZ);
        assertTrue(lowestBladeY > 10, "the tip of the blade stays up at the top of the shaft instead of drooping down it: " + lowestBladeY);
    }
}
