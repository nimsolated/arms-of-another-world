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
     * The blade leaves the top of the shaft going forward, away from the player (toward negative z of the file, which GeckoLib does
     * not flip), and only curves a little down the shaft, so its tip points outward and not down. It is thin from side to side.
     * (GeckoLib does flip x, which is why the file stores the vines mirrored; the blade is the same on both sides of it.)
     */
    @Test
    void theBladeReachesForwardAndOnlyCurvesALittleDown() throws IOException {
        String geometry = read("geo/item/crimson_reaper_scythe.geo.json");
        String number = "\\s*([-0-9.]+)\\s*";
        Matcher origins = Pattern.compile("\"origin\"\\s*:\\s*\\[" + number + "," + number + "," + number + "\\]").matcher(geometry);
        Matcher sizes = Pattern.compile("\"size\"\\s*:\\s*\\[" + number + "," + number + "," + number + "\\]").matcher(geometry);

        double farthestForward = 0;
        double highestAny = -Double.MAX_VALUE;
        double lowestBladeY = Double.MAX_VALUE;
        double widestAcross = 0;
        double mostBackward = -Double.MAX_VALUE;
        while (origins.find() && sizes.find()) {
            double x = Double.parseDouble(origins.group(1));
            double y = Double.parseDouble(origins.group(2));
            double z = Double.parseDouble(origins.group(3));
            highestAny = Math.max(highestAny, y + Double.parseDouble(sizes.group(2)));
            mostBackward = Math.max(mostBackward, z + Double.parseDouble(sizes.group(3)));
            farthestForward = Math.min(farthestForward, z);
            if (z < -6) {
                lowestBladeY = Math.min(lowestBladeY, y);
                widestAcross = Math.max(widestAcross, Math.max(Math.abs(x), Math.abs(x + Double.parseDouble(sizes.group(1)))));
            }
        }
        double drop = highestAny - lowestBladeY;
        assertTrue(farthestForward < -22, "the blade should reach far forward (negative z), but the farthest cube starts at " + farthestForward);
        // The collar has a short spur on its back, opposite the blade, which reaches about 5 sixteenths.
        assertTrue(mostBackward < 6, "and nothing but the shaft and that spur should be on the player's side, but a cube reaches " + mostBackward);
        assertTrue(drop < 0.6 * -farthestForward, "the blade reaches " + -farthestForward + " forward but droops " + drop + " down the shaft, so its tip would point down");
        assertTrue(widestAcross <= 3, "the blade is thin from side to side, but a cube of it is " + widestAcross + " from the middle");
    }
}
