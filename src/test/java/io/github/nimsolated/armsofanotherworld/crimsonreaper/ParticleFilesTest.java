package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** A particle whose definition names a frame that is missing, or the wrong size, shows as a purple and black square. */
class ParticleFilesTest {

    private static final String ASSETS = "/assets/armsofanotherworld/";
    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
    /** Each frame is the slash unrolled into a strip, which the particle bends along the arc of the sweep. */
    private static final int FRAME_WIDTH = 64;
    private static final int FRAME_HEIGHT = 16;

    @Test
    void theBloodSweepNamesEveryFrameItPlaysAndEachIsA64By16Png() throws IOException {
        String definition;
        try (InputStream stream = ParticleFilesTest.class.getResourceAsStream(ASSETS + "particles/blood_sweep.json")) {
            assertNotNull(stream, "particles/blood_sweep.json is missing");
            definition = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        List<String> frames = new ArrayList<>();
        Matcher quoted = Pattern.compile("\"([a-z_]+:[a-z0-9_/]+)\"").matcher(definition);
        while (quoted.find()) {
            frames.add(quoted.group(1));
        }
        assertFalse(frames.isEmpty(), "a particle with no frames never shows");

        for (int index = 0; index < frames.size(); index++) {
            String texture = frames.get(index);
            assertEquals("armsofanotherworld:blood_sweep_" + index, texture, "the frames play in order");
            String path = ASSETS + "textures/particle/" + texture.substring(texture.indexOf(':') + 1) + ".png";
            try (InputStream stream = ParticleFilesTest.class.getResourceAsStream(path)) {
                assertNotNull(stream, path + " is missing");
                byte[] header = stream.readNBytes(24);
                assertArrayEquals(PNG_SIGNATURE, Arrays.copyOf(header, 8), path + " is not a PNG file");
                ByteBuffer size = ByteBuffer.wrap(header, 16, 8);
                assertEquals(FRAME_WIDTH, size.getInt(), path + " has the wrong width");
                assertEquals(FRAME_HEIGHT, size.getInt(), path + " has the wrong height");
            }
        }
    }
}
