package io.github.nimsolated.armsofanotherworld.config;

import io.github.nimsolated.armsofanotherworld.framework.hud.HudCorner;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Settings that only one player's own game needs, because the server never sees what they are about. */
public final class ClientConfig {

    public static final ModConfigSpec SPEC;

    private static final int TICKS_PER_SECOND = 20;

    private static final ModConfigSpec.DoubleValue SHIFT_TAP_THRESHOLD_SECONDS;
    private static final ModConfigSpec.DoubleValue HUD_SCALE;
    private static final ModConfigSpec.BooleanValue DAMAGE_NUMBERS;
    private static final ModConfigSpec.BooleanValue STATS_PANEL;
    private static final ModConfigSpec.EnumValue<HudCorner> STATS_PANEL_CORNER;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("controls");
        SHIFT_TAP_THRESHOLD_SECONDS = builder
                .comment("While a class weapon is held, a press of the sneak key shorter than this casts ability 2 instead of sneaking.")
                .defineInRange("shiftTapThresholdSeconds", 0.25, 0.1, 1.0);
        builder.pop();

        builder.push("hud");
        HUD_SCALE = builder.comment("How big the class HUD is drawn, as a multiple of its normal size.")
                .defineInRange("scale", 1.0, 0.5, 2.0);
        DAMAGE_NUMBERS = builder.comment("Whether floating damage numbers show for the damage you deal.")
                .define("damageNumbers", true);
        STATS_PANEL = builder.comment("Whether the stats panel shows while a class weapon is held.")
                .define("statsPanel", true);
        STATS_PANEL_CORNER = builder.comment("Which corner the stats panel is drawn in. The bottom right one is the class HUD's.",
                        "At the top right it moves down below the potion effect icons; at the bottom left it shares the chat's corner.")
                .defineEnum("statsPanelCorner", HudCorner.TOP_LEFT);
        builder.pop();

        SPEC = builder.build();
    }

    private ClientConfig() {
    }

    public static boolean damageNumbersEnabled() {
        return DAMAGE_NUMBERS.get();
    }

    public static boolean statsPanelEnabled() {
        return STATS_PANEL.get();
    }

    public static HudCorner statsPanelCorner() {
        return STATS_PANEL_CORNER.get();
    }

    /** For the client test run, which moves the panel to each corner and puts it back in the top left one when it is done. */
    public static void setStatsPanelCornerForTest(HudCorner corner) {
        STATS_PANEL_CORNER.set(corner);
    }

    public static float hudScale() {
        return HUD_SCALE.get().floatValue();
    }

    /** At least one tick, so a tap can always be told from a hold. */
    public static int shiftTapThresholdTicks() {
        return Math.max(1, (int) Math.round(SHIFT_TAP_THRESHOLD_SECONDS.get() * TICKS_PER_SECOND));
    }
}
