package io.github.nimsolated.armsofanotherworld.mastery;

import io.github.nimsolated.armsofanotherworld.framework.mastery.MasteryCurve;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The server settings of mastery. The ranges keep the curve from overflowing, so a bad edit cannot stop the server from
 * loading it. The values can only be read once the server config is loaded, so nothing here may run from a static
 * initializer.
 */
public final class MasteryConfig {

    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.DoubleValue BASE_XP;
    private static final ModConfigSpec.DoubleValue EXPONENT;
    private static final ModConfigSpec.DoubleValue XP_MULTIPLIER;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("mastery");
        BASE_XP = builder.comment("Experience the first mastery level costs. Level n costs baseXp * n^exponent.")
                .defineInRange("baseXp", 150.0, 10.0, 10_000.0);
        EXPONENT = builder.comment("How quickly each level costs more than the one before.")
                .defineInRange("exponent", 1.6, 0.5, 3.0);
        XP_MULTIPLIER = builder.comment("Multiplies every experience award. 0 turns experience off.")
                .defineInRange("xpMultiplier", 1.0, 0.0, 10.0);
        builder.pop();
        SPEC = builder.build();
    }

    private MasteryConfig() {
    }

    public static MasteryCurve curve() {
        return MasteryCurves.forSettings(BASE_XP.get(), EXPONENT.get());
    }

    public static double xpMultiplier() {
        return XP_MULTIPLIER.get();
    }
}
