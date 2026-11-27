package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** A flower animation that names a bone the model does not have plays as nothing, with only a line in the log. These read the files the game does. */
class FlowerModelFilesTest {

    private static final String ASSETS = "/assets/armsofanotherworld/";

    private static String read(String path) throws IOException {
        try (InputStream stream = FlowerModelFilesTest.class.getResourceAsStream(ASSETS + path)) {
            assertNotNull(stream, path + " is missing");
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static Set<String> matches(String pattern, String text) {
        Set<String> found = new HashSet<>();
        Matcher matcher = Pattern.compile(pattern).matcher(text);
        while (matcher.find()) {
            found.add(matcher.group(1));
        }
        return found;
    }

    @Test
    void theAnimationFileHasTheFourAnimationsTheFlowerPlays() throws IOException {
        Set<String> animations = matches("\"(sprout|idle|arming|burst)\": \\{\\s*(?:\"loop\": (?:true|false),\\s*)?\"animation_length\"", read("animations/entity/crimson_flower.animation.json"));
        assertEquals(Set.of("sprout", "idle", "arming", "burst"), animations);
    }

    @Test
    void everyBoneTheAnimationsMoveIsInTheModel() throws IOException {
        Set<String> modelBones = matches("\"name\": \"(\\w+)\"", read("geo/entity/crimson_flower.geo.json"));
        Set<String> animatedBones = matches("\"(\\w+)\": \\{\\s*\"(?:rotation|scale|position)\"", read("animations/entity/crimson_flower.animation.json"));
        assertTrue(animatedBones.size() >= 5, "the animations move flower, stem, core and the hinges: " + animatedBones);
        for (String bone : animatedBones) {
            assertTrue(modelBones.contains(bone), bone + " is animated but is not a bone of the model");
        }
    }

    @Test
    void theModelHasSixPetalsEachOnItsOwnHinge() throws IOException {
        Set<String> modelBones = matches("\"name\": \"(hinge_\\d)\"", read("geo/entity/crimson_flower.geo.json"));
        assertEquals(6, modelBones.size());
    }

    @Test
    void theTextureAndTheGlowMaskAreThere() throws IOException {
        for (String file : new String[] {"textures/entity/crimson_flower.png", "textures/entity/crimson_flower_glowmask.png"}) {
            try (InputStream stream = FlowerModelFilesTest.class.getResourceAsStream(ASSETS + file)) {
                assertNotNull(stream, file + " is missing");
                byte[] header = stream.readNBytes(8);
                assertEquals((byte) 0x89, header[0], file + " is not a PNG");
                assertEquals((byte) 'P', header[1], file + " is not a PNG");
            }
        }
    }
}
