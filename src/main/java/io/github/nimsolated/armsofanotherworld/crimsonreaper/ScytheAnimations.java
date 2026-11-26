package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import java.util.List;

/**
 * The names of the scythe's animations and which one a swing plays. A trigger is the short name the code uses, and the
 * animation file names each animation {@code animation.crimson_reaper_scythe.<trigger>}. Nothing here touches the game, so it
 * can be tested on its own.
 */
public final class ScytheAnimations {

    /** The one animation controller of the scythe, which every trigger belongs to. */
    public static final String CONTROLLER = "attack";

    /** The horizontal sweep, the reverse sweep and the overhead slam, in the order of the combo. */
    public static final String COMBO_1 = "combo_1";
    public static final String COMBO_2 = "combo_2";
    public static final String COMBO_3 = "combo_3";
    /** The wind-up while the attack button is held, which stays raised until the hold ends. */
    public static final String CHARGE = "charge";
    /** The spin of the charged attack. */
    public static final String REAP = "reap";

    public static final List<String> COMBO = List.of(COMBO_1, COMBO_2, COMBO_3);
    public static final List<String> ALL = List.of(COMBO_1, COMBO_2, COMBO_3, CHARGE, REAP);

    private static final String PREFIX = "animation.crimson_reaper_scythe.";

    private ScytheAnimations() {
    }

    /** The name the animation file gives a trigger. */
    public static String animationName(String trigger) {
        return PREFIX + trigger;
    }

    /** Which animation the hit of the combo plays, counting from 0, and starting over after the last one. */
    public static String forComboHit(int hitIndex) {
        return COMBO.get(Math.floorMod(hitIndex, COMBO.size()));
    }

    /** Whether the animation stays on its last pose until another one starts, instead of ending. */
    public static boolean holdsLastPose(String trigger) {
        return CHARGE.equals(trigger);
    }
}
