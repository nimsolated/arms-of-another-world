package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import java.util.List;
import java.util.Map;

/**
 * How the scythe moves in each of its animations, as a few numbers that both the arms (third person) and the whole hold (first
 * person) are built from. Every animation starts and ends at the ready stance, which is all zeros, and is made of keyframes
 * eased in and out. Nothing here touches the game.
 *
 * <p>Yaw is a sweep toward the player's left when positive and toward the right when negative; pitch lowers the scythe in
 * front of the player when positive and raises it when negative; roll twists it; lunge pushes it forward, in blocks.
 */
public final class ScytheSwing {

    /** The numbers of one moment of one animation. Angles are in degrees. */
    public record Params(double yawDegrees, double pitchDegrees, double rollDegrees, double lungeBlocks) {
    }

    private record Key(double seconds, Params params) {
    }

    /** The ready stance: the scythe held across the body, not moving. */
    public static final Params REST = new Params(0, 0, 0, 0);

    private static Key key(double seconds, double yaw, double pitch, double roll, double lunge) {
        return new Key(seconds, new Params(yaw, pitch, roll, lunge));
    }

    private static final Key START = new Key(0, REST);

    // Hit 1 winds up to the right and sweeps across to the left. Hit 2 is its mirror. Hit 3 comes down from overhead.
    private static final Map<String, List<Key>> TRACKS = Map.of(
            ScytheAnimations.COMBO_1, List.of(START, key(0.10, -50, 6, -8, 0), key(0.24, 70, -4, 8, 0.12), key(0.50, 0, 0, 0, 0)),
            ScytheAnimations.COMBO_2, List.of(START, key(0.10, 50, 6, 8, 0), key(0.24, -70, -4, -8, 0.12), key(0.50, 0, 0, 0, 0)),
            ScytheAnimations.COMBO_3, List.of(START, key(0.18, 0, -55, 0, -0.04), key(0.30, 0, 30, 0, 0.20), key(0.60, 0, 0, 0, 0)),
            // The charge draws back to the right and up and then holds. It starts once a hold is longer than a tap (0.25 s), so a
            // quarter second later, when the charge is ready (0.5 s), it is fully there.
            ScytheAnimations.CHARGE, List.of(START, key(0.25, -35, -30, -12, -0.04)),
            ScytheAnimations.REAP, List.of(START, key(0.15, -70, -8, -15, 0), key(0.50, 110, 0, 15, 0.10), key(0.85, 0, 0, 0, 0)),
            // Blood Siphon draws the scythe back a little and thrusts it out toward the target, and keeps it there while the link runs.
            ScytheAnimations.SIPHON, List.of(START, key(0.10, 18, -6, 6, -0.06), key(0.28, 0, 8, 0, 0.30)),
            // Crimson Pact pulls the scythe in to the chest, holds it there for a heartbeat and lets it go.
            ScytheAnimations.PACT, List.of(START, key(0.15, 45, 14, 10, -0.10), key(0.40, 45, 14, 10, -0.10), key(0.65, 0, 0, 0, 0)),
            // Crimson Flower raises the scythe to the right and drives it down toward the ground ahead.
            ScytheAnimations.FLOWER, List.of(START, key(0.20, -45, -20, 0, 0), key(0.36, -20, 28, 0, 0.15), key(0.75, 0, 0, 0, 0)),
            // Verdict raises the scythe overhead and holds it there until the giant scythe lands.
            ScytheAnimations.VERDICT, List.of(START, key(0.25, 0, -35, -6, 0), key(0.50, 0, -55, 0, -0.04)));

    private ScytheSwing() {
    }

    /** How long an animation takes to reach its last pose, which for the charge is where it stays. 0 for a name that is unknown. */
    public static double lengthSeconds(String animation) {
        List<Key> keys = TRACKS.get(animation);
        return keys == null ? 0 : keys.get(keys.size() - 1).seconds();
    }

    /** Whether the animation is finished at this age: the ones that hold their last pose never are. */
    public static boolean finished(String animation, double ageSeconds) {
        return !ScytheAnimations.holdsLastPose(animation) && ageSeconds >= lengthSeconds(animation);
    }

    /** The numbers at this age. An unknown animation, a negative age or a finished animation gives the ready stance. */
    public static Params at(String animation, double ageSeconds) {
        List<Key> keys = TRACKS.get(animation);
        if (keys == null || !(ageSeconds > 0)) {
            return REST;
        }
        Key last = keys.get(keys.size() - 1);
        if (ageSeconds >= last.seconds()) {
            return last.params();
        }
        for (int index = 1; index < keys.size(); index++) {
            Key to = keys.get(index);
            if (ageSeconds <= to.seconds()) {
                Key from = keys.get(index - 1);
                double share = (ageSeconds - from.seconds()) / (to.seconds() - from.seconds());
                double eased = share * share * (3 - 2 * share);
                return new Params(
                        lerp(from.params().yawDegrees(), to.params().yawDegrees(), eased),
                        lerp(from.params().pitchDegrees(), to.params().pitchDegrees(), eased),
                        lerp(from.params().rollDegrees(), to.params().rollDegrees(), eased),
                        lerp(from.params().lungeBlocks(), to.params().lungeBlocks(), eased));
            }
        }
        return last.params();
    }

    private static double lerp(double from, double to, double share) {
        return from + (to - from) * share;
    }
}
