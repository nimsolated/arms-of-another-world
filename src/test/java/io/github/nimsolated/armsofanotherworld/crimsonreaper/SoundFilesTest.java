package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * A sound event whose file is missing is silent, and a file that is not Ogg Vorbis (which is the only format the game plays) is
 * silent too, with only a line in the log. These tests read the same files the game does.
 */
class SoundFilesTest {

    private static final String ASSETS = "/assets/armsofanotherworld/";
    private static final List<String> EVENTS = List.of("reaper_swing", "reaper_reap", "deep_wounds_apply", "deep_wounds_tick", "blood_siphon_cast", "blood_siphon_drain",
            "blood_siphon_heal", "blood_siphon_end", "crimson_pact_cast", "crimson_pact_end", "crimson_flower_plant", "crimson_flower_arm", "crimson_flower_burst", "verdict_cast", "verdict_fall", "verdict_impact", "critical_hit");

    private static String read(String path) throws IOException {
        try (InputStream stream = SoundFilesTest.class.getResourceAsStream(ASSETS + path)) {
            assertNotNull(stream, path + " is missing");
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /** The part of sounds.json that belongs to one event, from its name to the next event's name or the end. */
    private static String entryOf(String soundsJson, String event) {
        int start = soundsJson.indexOf("\"" + event + "\"");
        assertTrue(start >= 0, "sounds.json has no entry for " + event);
        int next = soundsJson.indexOf("\n  \"", start + 1);
        return next < 0 ? soundsJson.substring(start) : soundsJson.substring(start, next);
    }

    @Test
    void everyEventHasASubtitleThatTheLangFileTranslates() throws IOException {
        String soundsJson = read("sounds.json");
        String lang = read("lang/en_us.json");
        for (String event : EVENTS) {
            String key = "subtitles.armsofanotherworld." + event;
            assertTrue(entryOf(soundsJson, event).contains("\"subtitle\": \"" + key + "\""), event + " names no subtitle");
            assertTrue(lang.contains("\"" + key + "\""), key + " is not translated");
        }
    }

    @Test
    void everyEventNamesAtLeastOneFileAndEachFileIsOggVorbis() throws IOException {
        String soundsJson = read("sounds.json");
        for (String event : EVENTS) {
            List<String> files = new ArrayList<>();
            Matcher quoted = Pattern.compile("\"armsofanotherworld:([a-z0-9_/]+)\"").matcher(entryOf(soundsJson, event));
            while (quoted.find()) {
                files.add(quoted.group(1));
            }
            assertFalse(files.isEmpty(), event + " plays nothing");

            for (String file : files) {
                String path = ASSETS + "sounds/" + file + ".ogg";
                try (InputStream stream = SoundFilesTest.class.getResourceAsStream(path)) {
                    assertNotNull(stream, path + " is missing");
                    byte[] header = stream.readNBytes(64);
                    assertEquals("OggS", new String(header, 0, 4, StandardCharsets.ISO_8859_1), path + " is not an Ogg file");
                    assertTrue(new String(header, StandardCharsets.ISO_8859_1).contains("vorbis"), path + " is not Vorbis audio");
                }
            }
        }
    }

    @Test
    void theSwingHasSeveralVariantsSoRepeatedHitsDoNotSoundIdentical() throws IOException {
        Matcher quoted = Pattern.compile("\"armsofanotherworld:reaper_swing_\\d\"").matcher(entryOf(read("sounds.json"), "reaper_swing"));
        int variants = 0;
        while (quoted.find()) {
            variants++;
        }
        assertTrue(variants >= 3, "the swing has " + variants + " variants");
    }
}
