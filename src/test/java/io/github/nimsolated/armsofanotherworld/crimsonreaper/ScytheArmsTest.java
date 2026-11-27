package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScytheArms.Angles;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScytheArms.Pose;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScytheArms.Vec;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class ScytheArmsTest {

    private static final double STEP = 0.01;

    private static void assertNear(Vec expected, Vec actual, double tolerance, String what) {
        assertTrue(Math.abs(expected.x() - actual.x()) <= tolerance && Math.abs(expected.y() - actual.y()) <= tolerance
                && Math.abs(expected.z() - actual.z()) <= tolerance, what + ": expected " + expected + " but was " + actual);
    }

    @Test
    void aimingAnArmAtADirectionPointsItThere() {
        for (double x = -1.0; x <= 1.0; x += 0.25) {
            for (double y = -1.0; y <= 1.0; y += 0.25) {
                for (double z = -1.0; z <= -0.2; z += 0.2) {
                    Vec direction = new Vec(x, y, z).times(1 / new Vec(x, y, z).length());
                    Vec reached = ScytheArms.rotate(new Vec(0, 1, 0), ScytheArms.aim(direction));
                    assertNear(direction, reached, 1e-9, "aiming at " + direction);
                }
            }
        }
    }

    @Test
    void anArmHangingStraightDownNeedsNoTurn() {
        Angles hanging = ScytheArms.aim(new Vec(0, 1, 0));
        assertEquals(0.0, hanging.xRot(), 1e-9);
        assertEquals(0.0, hanging.yRot(), 1e-9);
    }

    @Test
    void inTheReadyStanceTheRightHandIsAtTheChestInFrontAndTheShaftRunsUpAndToThePlayersRight() {
        Vec grip = ScytheArms.mainGrip(ScytheArms.idle());
        assertNear(new Vec(-1.1, 5.0, -9.0), grip, 0.3, "the right hand");

        Vec shaft = ScytheArms.shaftDirection(ScytheArms.idle());
        assertEquals(1.0, shaft.length(), 1e-9);
        assertTrue(shaft.y() < -0.5, "the blade end is up (negative y)");
        assertTrue(shaft.x() < -0.5, "and out to the player's right (negative x)");
        assertTrue(shaft.z() < 0 && shaft.z() > -0.5, "and only a little forward");
    }

    @Test
    void theLeftHandIsOnTheShaftBelowTheRightHandInTheReadyStance() {
        Pose idle = ScytheArms.idle();
        assertEquals(0.0, ScytheArms.supportMiss(idle), 1e-6, "the left hand misses the shaft");
        double gap = ScytheArms.supportGap(idle);
        assertTrue(gap > 5 && gap < 12, "the hands are " + gap + " apart");
        Vec leftHand = ScytheArms.supportHand(idle);
        Vec rightHand = ScytheArms.mainGrip(idle);
        assertTrue(leftHand.y() > rightHand.y(), "the left hand is lower (larger y) than the right");
        assertTrue(leftHand.x() > rightHand.x(), "and nearer the player's left");
        assertEquals(ScytheArms.REACH, leftHand.minus(idle.leftShoulder()).length(), 1e-9, "the arm keeps its length");
    }

    @Test
    void theLeftHandStaysOnTheShaftThroughEveryAnimation() {
        double worstMiss = 0;
        String worst = "";
        for (String animation : ScytheAnimations.ALL) {
            for (double age = 0; age <= ScytheSwing.lengthSeconds(animation); age += STEP) {
                Pose pose = ScytheArms.pose(ScytheSwing.at(animation, age));
                double miss = ScytheArms.supportMiss(pose);
                if (miss > worstMiss) {
                    worstMiss = miss;
                    worst = animation + " at " + age;
                }
                double gap = ScytheArms.supportGap(pose);
                assertTrue(gap > 0 && gap < 16, animation + " at " + age + ": the hands are " + gap + " apart");
            }
        }
        assertTrue(worstMiss < 2.0, "the left hand is " + worstMiss + " sixteenths of a block off the shaft in " + worst);
    }

    @Test
    void theTorsoTakesTheSweepUpToItsLimitAndTheArmDoesTheRest() {
        Pose gentle = ScytheArms.pose(new ScytheSwing.Params(40, 0, 0, 0));
        assertEquals(Math.toRadians(-40), gentle.bodyYaw(), 1e-9, "a sweep of 40 degrees to the left turns the torso 40 degrees that way");
        Pose wide = ScytheArms.pose(new ScytheSwing.Params(110, 0, 0, 0));
        assertEquals(Math.toRadians(-ScytheArms.TWIST_LIMIT_DEGREES), wide.bodyYaw(), 1e-9, "the torso stops at its limit");
        assertEquals(0.0, ScytheArms.idle().bodyYaw(), 1e-12, "and does not turn at rest");
        assertTrue(ScytheArms.supportMiss(wide) < 2.0, "and the left hand still follows");
    }

    @Test
    void aMirroredPoseHasTheSameShapeWithLeftAndRightExchanged() {
        Pose pose = ScytheArms.pose(ScytheSwing.at(ScytheAnimations.COMBO_1, 0.2));
        Pose mirrored = pose.mirrored();

        assertEquals(-pose.bodyYaw(), mirrored.bodyYaw(), 1e-12);
        assertEquals(pose.right().xRot(), mirrored.left().xRot(), 1e-12);
        assertEquals(-pose.right().yRot(), mirrored.left().yRot(), 1e-12);
        assertEquals(-pose.left().yRot(), mirrored.right().yRot(), 1e-12);
        assertEquals(-pose.rightShoulder().x(), mirrored.leftShoulder().x(), 1e-12);
        // A mirrored arm points at the mirrored direction: x flips.
        Vec direction = ScytheArms.rotate(new Vec(0, 1, 0), pose.right());
        Vec mirroredDirection = ScytheArms.rotate(new Vec(0, 1, 0), mirrored.left());
        assertNear(new Vec(-direction.x(), direction.y(), direction.z()), mirroredDirection, 1e-9, "the mirrored arm");
    }

    @Test
    void theItemModelTurnsTheScytheInTheHandByTheNumbersTheGeometryAssumes() throws IOException {
        String model;
        try (InputStream stream = ScytheArmsTest.class.getResourceAsStream("/assets/armsofanotherworld/models/item/crimson_reaper_scythe.json")) {
            model = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        Matcher right = Pattern.compile("\"thirdperson_righthand\"\\s*:\\s*\\{[^}]*\"rotation\"\\s*:\\s*\\[\\s*([-0-9.]+)\\s*,\\s*([-0-9.]+)\\s*,\\s*([-0-9.]+)\\s*\\]").matcher(model);
        assertTrue(right.find(), "the item model has no thirdperson_righthand rotation");
        for (int axis = 0; axis < 3; axis++) {
            assertEquals(ScytheArms.RIGHT_HAND_DISPLAY_ROTATION[axis], Double.parseDouble(right.group(axis + 1)), 1e-9, "axis " + axis);
        }
        // The game turns a left-hand item's y and z the other way itself, so the left-hand numbers are the same.
        Matcher left = Pattern.compile("\"thirdperson_lefthand\"\\s*:\\s*\\{[^}]*\"rotation\"\\s*:\\s*\\[\\s*([-0-9.]+)\\s*,\\s*([-0-9.]+)\\s*,\\s*([-0-9.]+)\\s*\\]").matcher(model);
        assertTrue(left.find(), "the item model has no thirdperson_lefthand rotation");
        for (int axis = 0; axis < 3; axis++) {
            assertEquals(ScytheArms.RIGHT_HAND_DISPLAY_ROTATION[axis], Double.parseDouble(left.group(axis + 1)), 1e-9, "left axis " + axis);
        }
    }
}
