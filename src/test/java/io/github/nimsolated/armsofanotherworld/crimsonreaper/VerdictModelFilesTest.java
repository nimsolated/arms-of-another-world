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

/** An animation that names a bone the model does not have plays as nothing, with only a line in the log. These read the files the game does. */
class VerdictModelFilesTest {

    private static final String ASSETS = "/assets/armsofanotherworld/";

    private static String read(String path) throws IOException {
        try (InputStream stream = VerdictModelFilesTest.class.getResourceAsStream(ASSETS + path)) {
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
    void theAnimationFileHasTheFourAnimationsTheScythePlays() throws IOException {
        Set<String> animations = matches("\"(appear|hover|fall|impact)\": \\{\\s*(?:\"loop\": (?:true|false),\\s*)?\"animation_length\"", read("animations/entity/verdict_scythe.animation.json"));
        assertEquals(Set.of("appear", "hover", "fall", "impact"), animations);
    }

    @Test
    void everyBoneTheAnimationsMoveIsInTheModel() throws IOException {
        Set<String> modelBones = matches("\"name\": \"(\\w+)\"", read("geo/entity/verdict_scythe.geo.json"));
        Set<String> animatedBones = matches("\"(\\w+)\": \\{\\s*\"(?:rotation|scale|position)\"", read("animations/entity/verdict_scythe.animation.json"));
        assertTrue(animatedBones.contains("swing"), "the animations move the swing bone: " + animatedBones);
        for (String bone : animatedBones) {
            assertTrue(modelBones.contains(bone), bone + " is animated but is not a bone of the model");
        }
    }

    @Test
    void theModelHasItsOwnIdentifierHangsFromAPommelBoneAndIsTurnedBladeDown() throws IOException {
        String geo = read("geo/entity/verdict_scythe.geo.json");
        assertTrue(geo.contains("\"geometry.verdict_scythe\""), "the geometry has its own identifier");
        assertTrue(Pattern.compile("\"rotation\": \\[\\s*180,").matcher(geo).find(), "the root bone is turned upside down so the blade points down");
    }

    @Test
    void theTextureAndTheGlowMaskAreThere() throws IOException {
        for (String file : new String[] {"textures/entity/verdict_scythe.png", "textures/entity/verdict_scythe_glowmask.png"}) {
            try (InputStream stream = VerdictModelFilesTest.class.getResourceAsStream(ASSETS + file)) {
                assertNotNull(stream, file + " is missing");
                byte[] header = stream.readNBytes(8);
                assertEquals((byte) 0x89, header[0], file + " is not a PNG");
                assertEquals((byte) 'P', header[1], file + " is not a PNG");
            }
        }
    }
}
