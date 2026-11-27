package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

class VerdictSwingTest {

    @Test
    void theScytheHangsRaisedBehindTheTargetUntilTheSlashBeginsAndEndsStraightDown() {
        assertEquals(VerdictMath.WINDUP_DEGREES, VerdictMath.swingDegrees(60), 1e-9);
        assertEquals(VerdictMath.WINDUP_DEGREES, VerdictMath.swingDegrees(VerdictMath.FALL_TICKS), 1e-9, "the slash starts from the wind-up");
        assertEquals(0.0, VerdictMath.swingDegrees(0), 1e-9);
        assertEquals(0.0, VerdictMath.swingDegrees(-3), 1e-9, "a late tick is straight down, not past it");
    }

    @Test
    void itNeverRisesAsTheTimeRunsOutAndStaysBetweenStraightDownAndTheWindup() {
        double previous = Double.MAX_VALUE;
        for (double left = 60; left >= -1; left -= 0.25) {
            double degrees = VerdictMath.swingDegrees(left);
            assertTrue(degrees <= previous + 1e-9, "rose at " + left);
            assertTrue(degrees >= -1e-9 && degrees <= VerdictMath.WINDUP_DEGREES + 1e-9, "out of range at " + left + ": " + degrees);
            previous = degrees;
        }
    }

    @Test
    void theSlashStartsSlowlyAndQuickensSoMostOfTheArcIsInTheLastTicks() {
        double inTheFirstHalf = VerdictMath.swingDegrees(10) - VerdictMath.swingDegrees(5);
        double inTheSecondHalf = VerdictMath.swingDegrees(5) - VerdictMath.swingDegrees(0);
        assertTrue(inTheSecondHalf > inTheFirstHalf, "the last 5 ticks sweep more (" + inTheSecondHalf + ") than the 5 before (" + inTheFirstHalf + ")");
    }

    @Test
    void theSwingPassesThroughEveryKeyframeOfTheSlash() {
        double[] seconds = VerdictMath.fallSeconds();
        double[] degrees = VerdictMath.fallDegrees();
        for (int key = 0; key < seconds.length; key++) {
            double ticksLeft = VerdictMath.FALL_TICKS - seconds[key] * 20.0;
            assertEquals(degrees[key], VerdictMath.swingDegrees(ticksLeft), 1e-9, "at " + seconds[key] + " s into the slash");
        }
        assertEquals((degrees[1] + degrees[2]) / 2, VerdictMath.swingDegrees(VerdictMath.FALL_TICKS - (seconds[1] + seconds[2]) / 2 * 20.0), 1e-9,
                "and halfway between two keyframes it is halfway between their angles");
    }

    @Test
    void theAnglesAreTheOnesTheFallAnimationOfTheModelPlays() throws IOException {
        String file;
        try (InputStream stream = VerdictSwingTest.class.getResourceAsStream("/assets/armsofanotherworld/animations/entity/verdict_scythe.animation.json")) {
            assertNotNull(stream, "the animation file is missing");
            file = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        // The rotation of the swing bone in the fall animation: "seconds": [x, 0, 0], where the sign only says which way the model turns.
        int fall = file.indexOf("\"fall\"");
        int rotation = file.indexOf("\"rotation\"", fall);
        int end = file.indexOf("}", rotation);
        Matcher matcher = Pattern.compile("\"([0-9.]+)\": \\[\\s*(-?[0-9.]+),").matcher(file.substring(rotation, end));
        List<Double> seconds = new ArrayList<>();
        List<Double> degrees = new ArrayList<>();
        while (matcher.find()) {
            seconds.add(Double.parseDouble(matcher.group(1)));
            degrees.add(Math.abs(Double.parseDouble(matcher.group(2))));
        }
        double[] expectedSeconds = VerdictMath.fallSeconds();
        double[] expectedDegrees = VerdictMath.fallDegrees();
        assertEquals(expectedSeconds.length, seconds.size(), "the same number of keyframes");
        for (int key = 0; key < expectedSeconds.length; key++) {
            assertEquals(expectedSeconds[key], seconds.get(key), 1e-9, "the time of keyframe " + key);
            assertEquals(expectedDegrees[key], degrees.get(key), 1e-9, "the angle of keyframe " + key);
        }
    }
}
