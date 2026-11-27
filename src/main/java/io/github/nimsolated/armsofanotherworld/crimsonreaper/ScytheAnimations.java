package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import java.util.List;

/**
 * The names of the scythe's animations, the motions of a swing (see {@link ScytheSwing}), and which one each hit of the combo
 * plays. Nothing here touches the game, so it can be tested on its own.
 */
public final class ScytheAnimations {

    /** The horizontal sweep, the reverse sweep and the overhead slam, in the order of the combo. */
    public static final String COMBO_1 = "combo_1";
    public static final String COMBO_2 = "combo_2";
    public static final String COMBO_3 = "combo_3";
    /** The wind-up while the attack button is held, which stays raised until the hold ends. */
    public static final String CHARGE = "charge";
    /** The spin of the charged attack. */
    public static final String REAP = "reap";
    /** The scythe thrust out toward the target of a Blood Siphon, which stays out until the link ends. */
    public static final String SIPHON = "siphon";
    /** The scythe pulled in to the chest as the health is paid for a Crimson Pact. */
    public static final String PACT = "pact";
    /** The scythe raised and driven down toward the ground as a Crimson Flower is planted. */
    public static final String FLOWER = "flower";
    /** The scythe raised overhead for the verdict, which stays up until the giant scythe lands. */
    public static final String VERDICT = "verdict";

    public static final List<String> COMBO = List.of(COMBO_1, COMBO_2, COMBO_3);
    public static final List<String> ALL = List.of(COMBO_1, COMBO_2, COMBO_3, CHARGE, REAP, SIPHON, PACT, FLOWER, VERDICT);

    private ScytheAnimations() {
    }

    /** Which animation the hit of the combo plays, counting from 0, and starting over after the last one. */
    public static String forComboHit(int hitIndex) {
        return COMBO.get(Math.floorMod(hitIndex, COMBO.size()));
    }

    /** Whether the animation stays on its last pose until another one starts, instead of ending. */
    public static boolean holdsLastPose(String trigger) {
        return CHARGE.equals(trigger) || SIPHON.equals(trigger) || VERDICT.equals(trigger);
    }
}
