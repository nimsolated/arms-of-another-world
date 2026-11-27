package io.github.nimsolated.armsofanotherworld.crimsonreaper;

/**
 * The geometry of holding the scythe with two hands, in the player model's own space: sixteenths of a block, x toward the
 * player's left, y down and z backward, so a player faces -z. It works as if the player were right-handed; a left-handed
 * player gets the mirror image. Nothing here touches the game.
 *
 * <p>The right arm is the one that holds the item, so the item (and the shaft) is fixed to it. The left arm cannot move the
 * shaft, so it is aimed at the point of the shaft that is exactly one arm's reach from the left shoulder.
 */
public final class ScytheArms {

    /** A point or a direction. */
    public record Vec(double x, double y, double z) {

        Vec plus(Vec other) {
            return new Vec(x + other.x, y + other.y, z + other.z);
        }

        Vec minus(Vec other) {
            return new Vec(x - other.x, y - other.y, z - other.z);
        }

        Vec times(double factor) {
            return new Vec(x * factor, y * factor, z * factor);
        }

        double dot(Vec other) {
            return x * other.x + y * other.y + z * other.z;
        }

        public double length() {
            return Math.sqrt(dot(this));
        }

        Vec unit() {
            return times(1 / length());
        }
    }

    /** How an arm is turned about its shoulder, in radians, as the player model turns its arm parts. */
    public record Angles(double xRot, double yRot, double zRot) {

        /** The same turn for the other arm: the model's x flips, so the sideways and the twisting turns reverse. */
        public Angles mirrored() {
            return new Angles(xRot, -yRot, -zRot);
        }
    }

    /**
     * Everything the player model needs for one moment: how far the torso is turned (negative turns it toward the player's
     * left) and where each shoulder is and how each arm is turned, all including the torso's turn.
     */
    public record Pose(double bodyYaw, Vec rightShoulder, Angles right, Vec leftShoulder, Angles left) {

        /** The same pose for a left-handed player, who holds the scythe in the left hand: everything mirrored. */
        public Pose mirrored() {
            return new Pose(-bodyYaw, mirror(leftShoulder), left.mirrored(), mirror(rightShoulder), right.mirrored());
        }

        private static Vec mirror(Vec v) {
            return new Vec(-v.x(), v.y(), v.z());
        }
    }

    public static final Vec RIGHT_SHOULDER = new Vec(-5, 2, 0);
    public static final Vec LEFT_SHOULDER = new Vec(5, 2, 0);
    /** From a shoulder to where a hand grips, along the arm. */
    public static final double REACH = 10;
    /** Where the held item's grip is in the right arm's own frame, from the translation the hand layer applies. */
    public static final Vec MAIN_GRIP = new Vec(-1, 10, -2);

    /**
     * The right arm in the ready stance: forward and up so the hand is at the chest, a little toward the middle. The left arm
     * comes from this one.
     */
    public static final Angles IDLE_RIGHT = new Angles(-1.08, -0.51, 0.0);

    /**
     * How the item is turned in the right hand, in degrees (the {@code thirdperson_righthand} rotation of the item model),
     * chosen so that in the ready stance the shaft runs diagonally across the body, up and to the player's right, and the blade
     * leaves the top of it going straight forward, away from the player. The item model repeats these numbers and a test keeps
     * the two equal.
     */
    public static final double[] RIGHT_HAND_DISPLAY_ROTATION = {15.6607, -14.0107, -54.8409};

    /** About how far apart the hands are along the shaft, in sixteenths of a block of the arm's own scale. */
    public static final double WANTED_GAP = 8;

    /** The most the torso turns with a sweep, in degrees. Any more of the sweep is done by the arm alone. */
    public static final double TWIST_LIMIT_DEGREES = 80;

    private ScytheArms() {
    }

    // ----------------------------------------------------------------------------------------------- rotations

    private static Vec rotX(Vec v, double a) {
        double c = Math.cos(a);
        double s = Math.sin(a);
        return new Vec(v.x(), v.y() * c - v.z() * s, v.y() * s + v.z() * c);
    }

    private static Vec rotY(Vec v, double a) {
        double c = Math.cos(a);
        double s = Math.sin(a);
        return new Vec(v.x() * c + v.z() * s, v.y(), -v.x() * s + v.z() * c);
    }

    private static Vec rotZ(Vec v, double a) {
        double c = Math.cos(a);
        double s = Math.sin(a);
        return new Vec(v.x() * c - v.y() * s, v.x() * s + v.y() * c, v.z());
    }

    /** The turn of a model part: about x first, then y, then z. */
    public static Vec rotate(Vec v, Angles a) {
        return rotZ(rotY(rotX(v, a.xRot()), a.yRot()), a.zRot());
    }

    /** The angles (with no twist) that turn an arm hanging straight down to point along this direction, forward when it can. */
    public static Angles aim(Vec direction) {
        Vec d = direction.unit();
        double x = -Math.acos(Math.max(-1, Math.min(1, d.y())));
        double sin = Math.sin(x);
        if (Math.abs(sin) < 1e-9) {
            return new Angles(d.y() > 0 ? 0 : -Math.PI, 0, 0);
        }
        return new Angles(x, Math.atan2(d.x() / sin, d.z() / sin), 0);
    }

    // --------------------------------------------------------------------------------------------- the pose

    /**
     * Which way the shaft points from the pommel toward the blade in the right arm's own frame. The item's own up is the shaft;
     * the hand layer turns it by minus 90 degrees about x and 180 about y, and the item model turns it by the display rotation.
     */
    private static Vec shaftInArm() {
        double[] r = RIGHT_HAND_DISPLAY_ROTATION;
        Vec inItem = rotX(rotY(rotZ(new Vec(0, 1, 0), Math.toRadians(r[2])), Math.toRadians(r[1])), Math.toRadians(r[0]));
        return rotX(rotY(inItem, Math.PI), -Math.PI / 2);
    }

    /**
     * The pose for these swing numbers. The torso takes the sweep, as far as it can turn, and carries both shoulders and both
     * arms with it, so the hands stay on the same part of the shaft however far it sweeps; the arm does the rest, and the
     * pitch and the roll. The left arm is then aimed at the shaft.
     */
    public static Pose pose(ScytheSwing.Params swing) {
        double twistDegrees = -Math.max(-TWIST_LIMIT_DEGREES, Math.min(TWIST_LIMIT_DEGREES, swing.yawDegrees()));
        double armSweepDegrees = swing.yawDegrees() + twistDegrees;
        double twist = Math.toRadians(twistDegrees);

        Angles right = new Angles(
                IDLE_RIGHT.xRot() + Math.toRadians(swing.pitchDegrees()),
                IDLE_RIGHT.yRot() - Math.toRadians(armSweepDegrees) + twist,
                IDLE_RIGHT.zRot() + Math.toRadians(swing.rollDegrees()));
        Vec rightShoulder = rotY(RIGHT_SHOULDER, twist);
        Vec leftShoulder = rotY(LEFT_SHOULDER, twist);
        Vec target = supportTarget(rightShoulder, right, leftShoulder);
        return new Pose(twist, rightShoulder, right, leftShoulder, aim(target.minus(leftShoulder)));
    }

    /** The ready stance. */
    public static Pose idle() {
        return pose(ScytheSwing.REST);
    }

    /** Where the right hand grips, in body space. */
    public static Vec mainGrip(Pose pose) {
        return pose.rightShoulder().plus(rotate(MAIN_GRIP, pose.right()));
    }

    /** Which way the shaft points from the pommel toward the blade, in body space. */
    public static Vec shaftDirection(Pose pose) {
        return rotate(shaftInArm(), pose.right());
    }

    /** The point of the shaft, below the right hand, that is exactly one reach from the left shoulder. */
    private static Vec supportTarget(Vec rightShoulder, Angles right, Vec leftShoulder) {
        Vec grip = rightShoulder.plus(rotate(MAIN_GRIP, right));
        Vec shaft = rotate(shaftInArm(), right);
        Vec w = grip.minus(leftShoulder);
        double b = w.dot(shaft);
        double discriminant = b * b - w.dot(w) + REACH * REACH;
        double t;
        if (discriminant >= 0) {
            double root = Math.sqrt(discriminant);
            double near = b - root;
            double far = b + root;
            t = Math.abs(near - WANTED_GAP) <= Math.abs(far - WANTED_GAP) ? near : far;
        } else {
            // The shaft is out of reach: take the closest point and let the hand fall short of it.
            t = b;
        }
        return grip.minus(shaft.times(t));
    }

    /** Where the left hand is, in body space. */
    public static Vec supportHand(Pose pose) {
        return pose.leftShoulder().plus(rotate(new Vec(0, REACH, 0), pose.left()));
    }

    /** How far the left hand is from the shaft line, in sixteenths of a block. */
    public static double supportMiss(Pose pose) {
        Vec fromGrip = supportHand(pose).minus(mainGrip(pose));
        Vec shaft = shaftDirection(pose);
        return fromGrip.minus(shaft.times(fromGrip.dot(shaft))).length();
    }

    /** How far below the right hand along the shaft the left hand grips, in sixteenths of a block. */
    public static double supportGap(Pose pose) {
        return -supportHand(pose).minus(mainGrip(pose)).dot(shaftDirection(pose));
    }
}
