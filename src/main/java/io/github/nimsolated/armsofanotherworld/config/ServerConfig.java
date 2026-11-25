package io.github.nimsolated.armsofanotherworld.config;

import io.github.nimsolated.armsofanotherworld.framework.mastery.MasteryCurve;
import io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Timings;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryCurves;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The server settings, in one file per world. The ranges keep a bad edit from breaking the game (a mastery curve that
 * overflows, say), so the server can always load them. The values can only be read once the server config is loaded,
 * so nothing here may run from a static initializer.
 */
public final class ServerConfig {

    public static final ModConfigSpec SPEC;

    private static final int TICKS_PER_SECOND = 20;

    private static final ModConfigSpec.DoubleValue BASE_XP;
    private static final ModConfigSpec.DoubleValue EXPONENT;
    private static final ModConfigSpec.DoubleValue XP_MULTIPLIER;
    private static final ModConfigSpec.IntValue ATTUNEMENT_SECONDS;
    private static final ModConfigSpec.IntValue SWAP_LOCK_SECONDS;

    /** Asked for every tick for every player, so the same settings return the same object instead of a new one. */
    private static volatile Timings cachedTimings;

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

        builder.push("classes");
        ATTUNEMENT_SECONDS = builder.comment("Seconds after selecting a class weapon before its abilities work. 0 turns the delay off.")
                .defineInRange("attunementSeconds", 5, 0, 60);
        SWAP_LOCK_SECONDS = builder.comment("Seconds after entering or leaving a class during which no other class weapon can be used. 0 turns the lock off.")
                .defineInRange("swapLockSeconds", 5, 0, 60);
        builder.pop();

        SPEC = builder.build();
    }

    private ServerConfig() {
    }

    public static MasteryCurve masteryCurve() {
        return MasteryCurves.forSettings(BASE_XP.get(), EXPONENT.get());
    }

    public static double xpMultiplier() {
        return XP_MULTIPLIER.get();
    }

    public static Timings classSwitchTimings() {
        long attunementTicks = ATTUNEMENT_SECONDS.get() * (long) TICKS_PER_SECOND;
        long swapLockTicks = SWAP_LOCK_SECONDS.get() * (long) TICKS_PER_SECOND;
        Timings snapshot = cachedTimings;
        if (snapshot == null || snapshot.attunementTicks() != attunementTicks || snapshot.swapLockTicks() != swapLockTicks) {
            snapshot = new Timings(attunementTicks, swapLockTicks);
            cachedTimings = snapshot;
        }
        return snapshot;
    }
}
