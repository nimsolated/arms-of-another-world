package io.github.nimsolated.armsofanotherworld.config;

import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import com.mojang.logging.LogUtils;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReapDash;
import io.github.nimsolated.armsofanotherworld.framework.combat.AttackHold;
import io.github.nimsolated.armsofanotherworld.framework.combat.ComboTracker;
import io.github.nimsolated.armsofanotherworld.framework.mastery.MasteryCurve;
import io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Timings;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryCurves;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.slf4j.Logger;

/**
 * The server settings, in one file per world. The ranges keep a bad edit from breaking the game (a mastery curve that
 * overflows, say), so the server can always load them. The values can only be read once the server config is loaded,
 * so nothing here may run from a static initializer.
 */
public final class ServerConfig {

    public static final ModConfigSpec SPEC;

    private static final Logger LOGGER = LogUtils.getLogger();

    private static final int TICKS_PER_SECOND = 20;

    private static final ModConfigSpec.DoubleValue BASE_XP;
    private static final ModConfigSpec.DoubleValue EXPONENT;
    private static final ModConfigSpec.DoubleValue XP_MULTIPLIER;
    private static final ModConfigSpec.DoubleValue RESPEC_COOLDOWN_SECONDS;
    private static final ModConfigSpec.IntValue ATTUNEMENT_SECONDS;
    private static final ModConfigSpec.DoubleValue[] REAPER_HIT_WEAPON_POWER_SHARE = new ModConfigSpec.DoubleValue[3];
    private static final ModConfigSpec.DoubleValue REAPER_HIT_INTERVAL_SECONDS;
    private static final ModConfigSpec.DoubleValue REAPER_COMBO_WINDOW_SECONDS;
    private static final ModConfigSpec.DoubleValue REAPER_ARC_DEGREES;
    private static final ModConfigSpec.DoubleValue REAPER_REACH_BLOCKS;
    private static final ModConfigSpec.DoubleValue REAPER_TAP_THRESHOLD_SECONDS;
    private static final ModConfigSpec.DoubleValue REAPER_CHARGE_SECONDS;
    private static final ModConfigSpec.DoubleValue REAPER_CHARGED_WEAPON_POWER_SHARE;
    private static final ModConfigSpec.DoubleValue REAPER_CHARGED_RADIUS_BLOCKS;
    private static final ModConfigSpec.DoubleValue REAPER_CHARGED_COOLDOWN_SECONDS;
    private static final ModConfigSpec.DoubleValue REAPER_CHARGED_DASH_BLOCKS;
    private static final ModConfigSpec.DoubleValue REAPER_CHARGED_DASH_SECONDS;
    private static final ModConfigSpec.DoubleValue REAPER_CHARGED_SWEEP_WAIT_SECONDS;
    private static final ModConfigSpec.DoubleValue SIPHON_CAST_RANGE_BLOCKS;
    private static final ModConfigSpec.DoubleValue SIPHON_BREAK_DISTANCE_BLOCKS;
    private static final ModConfigSpec.DoubleValue SIPHON_COOLDOWN_SECONDS;
    private static final ModConfigSpec.DoubleValue PACT_HEALTH_SHARE;
    private static final ModConfigSpec.DoubleValue PACT_POWER_PER_HEALTH_LOST;
    private static final ModConfigSpec.DoubleValue PACT_DURATION_SECONDS;
    private static final ModConfigSpec.DoubleValue PACT_COOLDOWN_SECONDS;
    private static final ModConfigSpec.DoubleValue FLOWER_CAST_RANGE_BLOCKS;
    private static final ModConfigSpec.DoubleValue FLOWER_FUSE_SECONDS;
    private static final ModConfigSpec.DoubleValue FLOWER_BURST_RADIUS_BLOCKS;
    private static final ModConfigSpec.DoubleValue FLOWER_DAMAGE_SHARE;
    private static final ModConfigSpec.DoubleValue FLOWER_COOLDOWN_SECONDS;
    private static final ModConfigSpec.IntValue SIPHON_UNLOCK_LEVEL;
    private static final ModConfigSpec.IntValue PACT_UNLOCK_LEVEL;
    private static final ModConfigSpec.IntValue FLOWER_UNLOCK_LEVEL;
    private static final ModConfigSpec.IntValue VERDICT_UNLOCK_LEVEL;
    private static final ModConfigSpec.DoubleValue VERDICT_CAST_RANGE_BLOCKS;
    private static final ModConfigSpec.DoubleValue VERDICT_DELAY_SECONDS;
    private static final ModConfigSpec.DoubleValue VERDICT_OP_SHARE;
    private static final ModConfigSpec.DoubleValue VERDICT_MISSING_HEALTH_SHARE;
    private static final ModConfigSpec.DoubleValue VERDICT_COOLDOWN_SECONDS;
    private static final ModConfigSpec.DoubleValue REAPER_BASE_POWER;
    private static final ModConfigSpec.DoubleValue REAPER_BASE_WEAPON_POWER;

    /** Asked for every tick for every player, so the same settings return the same object instead of a new one. */
    private static volatile Timings cachedTimings;
    private static volatile ComboTracker.Timings cachedComboTimings;
    private static volatile HoldSettings cachedHoldTimings;

    /** The hold timings with the settings they were made from, which differ from the timings when the fallback was used. */
    private record HoldSettings(long tapTicks, long chargeTicks, long cooldownTicks, AttackHold.Timings timings) {
    }

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("mastery");
        BASE_XP = builder.comment("Experience the first mastery level costs. Level n costs baseXp * n^exponent.")
                .defineInRange("baseXp", 150.0, 10.0, 10_000.0);
        EXPONENT = builder.comment("How quickly each level costs more than the one before.")
                .defineInRange("exponent", 1.6, 0.5, 3.0);
        XP_MULTIPLIER = builder.comment("Multiplies every experience award. 0 turns experience off.")
                .defineInRange("xpMultiplier", 1.0, 0.0, 10.0);
        RESPEC_COOLDOWN_SECONDS = builder.comment("Seconds a player must wait after resetting the mastery picks of a class before they can do it again.")
                .defineInRange("respecCooldownSeconds", 300.0, 0.0, 3600.0);
        builder.pop();

        builder.push("classes");
        ATTUNEMENT_SECONDS = builder.comment("Seconds after selecting a class weapon before its abilities work. 0 turns the delay off.")
                .defineInRange("attunementSeconds", 2, 0, 60);
        builder.pop();

        builder.push("crimsonReaper");
        REAPER_HIT_WEAPON_POWER_SHARE[0] = builder.comment("Weapon Damage of the first hit of the combo, as a multiple of the Weapon Power.")
                .defineInRange("hitWeaponPowerShare1", 0.6, 0.0, 100.0);
        REAPER_HIT_WEAPON_POWER_SHARE[1] = builder.comment("Weapon Damage of the second hit of the combo, as a multiple of the Weapon Power.")
                .defineInRange("hitWeaponPowerShare2", 0.6, 0.0, 100.0);
        REAPER_HIT_WEAPON_POWER_SHARE[2] = builder.comment("Weapon Damage of the third hit of the combo, the overhead slam, as a multiple of the Weapon Power.")
                .defineInRange("hitWeaponPowerShare3", 0.9, 0.0, 100.0);
        REAPER_HIT_INTERVAL_SECONDS = builder.comment("Seconds after a hit before the next attack button press counts.")
                .defineInRange("hitIntervalSeconds", 0.8, 0.2, 3.0);
        REAPER_COMBO_WINDOW_SECONDS = builder.comment("Seconds after the hit interval during which the combo still continues.")
                .defineInRange("comboWindowSeconds", 0.8, 0.2, 3.0);
        REAPER_ARC_DEGREES = builder.comment("Width of the frontal arc the combo hits, in degrees.")
                .defineInRange("arcDegrees", 120.0, 30.0, 360.0);
        REAPER_REACH_BLOCKS = builder.comment("How far in front of the player the combo reaches, in blocks.")
                .defineInRange("reachBlocks", 3.5, 1.0, 8.0);
        REAPER_TAP_THRESHOLD_SECONDS = builder.comment("Seconds the attack button can be held and still count as one swing of the combo.")
                .defineInRange("tapThresholdSeconds", 0.25, 0.1, 1.0);
        REAPER_CHARGE_SECONDS = builder.comment("Seconds the attack button must be held for the charged attack. Must be longer than the tap threshold.")
                .defineInRange("chargeSeconds", 0.5, 0.3, 5.0);
        REAPER_CHARGED_WEAPON_POWER_SHARE = builder.comment("Weapon Damage of the charged attack, as a multiple of the Weapon Power.")
                .defineInRange("chargedWeaponPowerShare", 1.2, 0.0, 100.0);
        REAPER_CHARGED_RADIUS_BLOCKS = builder.comment("How far around the player the charged attack reaches, in blocks.")
                .defineInRange("chargedRadiusBlocks", 3.5, 1.0, 8.0);
        REAPER_CHARGED_COOLDOWN_SECONDS = builder.comment("Seconds after a charged attack before the next one can be released.")
                .defineInRange("chargedCooldownSeconds", 1.5, 0.0, 10.0);
        REAPER_CHARGED_DASH_BLOCKS = builder.comment("How far the player dashes forward before the charged attack's sweep, in blocks. 0 means no dash.")
                .defineInRange("chargedDashBlocks", 3.0, 0.0, 10.0);
        REAPER_CHARGED_DASH_SECONDS = builder.comment("How long that dash lasts, in seconds, which is also how long the sweep waits after the release. "
                + "The server counts 20 ticks a second, so this is rounded to a whole number of ticks.")
                .defineInRange("chargedDashSeconds", 0.33, 0.05, 2.0);
        REAPER_CHARGED_SWEEP_WAIT_SECONDS = builder.comment("The charged attack's sweep waits for the player's client to say its dash is over, so that it is centered "
                + "where the dash ended, and at the latest this many seconds past its own time. A longer wait suits players with a high ping or a game that "
                + "stutters; 0 means the sweep never waits.")
                .defineInRange("chargedSweepWaitSeconds", 0.5, 0.0, 5.0);
        SIPHON_CAST_RANGE_BLOCKS = builder.comment("How far away Blood Siphon can pick its target, in blocks.")
                .defineInRange("bloodSiphonCastRangeBlocks", 9.0, 1.0, 64.0);
        SIPHON_BREAK_DISTANCE_BLOCKS = builder.comment("How far the target can get from the Reaper before Blood Siphon breaks, in blocks.")
                .defineInRange("bloodSiphonBreakDistanceBlocks", 18.0, 2.0, 128.0);
        SIPHON_COOLDOWN_SECONDS = builder.comment("Seconds before Blood Siphon can be cast again.")
                .defineInRange("bloodSiphonCooldownSeconds", 16.0, 1.0, 600.0);
        PACT_HEALTH_SHARE = builder.comment("The share of maximum health Crimson Pact takes as Pure Damage. It never takes the Reaper below half a heart.")
                .defineInRange("crimsonPactMaxHealthShare", 0.20, 0.01, 1.0);
        PACT_POWER_PER_HEALTH_LOST = builder.comment("Otherworldly Power Crimson Pact gives for each health point it took.")
                .defineInRange("crimsonPactPowerPerHealthSacrificed", 1.5, 0.0, 10.0);
        PACT_DURATION_SECONDS = builder.comment("Seconds the power from Crimson Pact lasts.")
                .defineInRange("crimsonPactDurationSeconds", 9.0, 1.0, 60.0);
        PACT_COOLDOWN_SECONDS = builder.comment("Seconds before Crimson Pact can be cast again.")
                .defineInRange("crimsonPactCooldownSeconds", 26.0, 1.0, 600.0);
        FLOWER_CAST_RANGE_BLOCKS = builder.comment("How far away Crimson Flower can be planted, in blocks.")
                .defineInRange("crimsonFlowerCastRangeBlocks", 21.0, 1.0, 64.0);
        FLOWER_FUSE_SECONDS = builder.comment("Seconds between planting a Crimson Flower and its burst.")
                .defineInRange("crimsonFlowerFuseSeconds", 3.0, 0.5, 30.0);
        FLOWER_BURST_RADIUS_BLOCKS = builder.comment("How far around the flower its burst reaches, in blocks.")
                .defineInRange("crimsonFlowerBurstRadiusBlocks", 6.0, 1.0, 32.0);
        FLOWER_DAMAGE_SHARE = builder.comment("The burst's Otherworldly Damage as a multiple of the Otherworldly Power stored when it was planted.")
                .defineInRange("crimsonFlowerDamageShare", 2.6, 0.0, 10.0);
        FLOWER_COOLDOWN_SECONDS = builder.comment("Seconds before Crimson Flower can be cast again.")
                .defineInRange("crimsonFlowerCooldownSeconds", 33.0, 1.0, 600.0);
        SIPHON_UNLOCK_LEVEL = builder.comment("The mastery level at which the Crimson Reaper's first ability, Blood Siphon, unlocks.")
                .defineInRange("bloodSiphonUnlockLevel", 0, 0, 10);
        PACT_UNLOCK_LEVEL = builder.comment("The mastery level at which the Crimson Reaper's second ability, Crimson Pact, unlocks.")
                .defineInRange("crimsonPactUnlockLevel", 2, 0, 10);
        FLOWER_UNLOCK_LEVEL = builder.comment("The mastery level at which the Crimson Reaper's third ability, Crimson Flower, unlocks.")
                .defineInRange("crimsonFlowerUnlockLevel", 3, 0, 10);
        VERDICT_UNLOCK_LEVEL = builder.comment("The mastery level at which the Crimson Reaper's ultimate unlocks.")
                .defineInRange("verdictUnlockLevel", 4, 0, 10);
        VERDICT_CAST_RANGE_BLOCKS = builder.comment("How far away Verdict of the Blood God can pick its target, in blocks.")
                .defineInRange("verdictCastRangeBlocks", 6.0, 1.0, 64.0);
        VERDICT_DELAY_SECONDS = builder.comment("Seconds between casting Verdict of the Blood God and the scythe landing.")
                .defineInRange("verdictDelaySeconds", 3.0, 0.5, 30.0);
        VERDICT_OP_SHARE = builder.comment("The part of the Otherworldly Power stored at the cast that Verdict deals, as a multiple.")
                .defineInRange("verdictOpShare", 1.0, 0.0, 10.0);
        VERDICT_MISSING_HEALTH_SHARE = builder.comment("The part of the target's missing health, read at landing, that Verdict adds.")
                .defineInRange("verdictMissingHealthShare", 0.3, 0.0, 1.0);
        VERDICT_COOLDOWN_SECONDS = builder.comment("Seconds before Verdict of the Blood God can be cast again.")
                .defineInRange("verdictCooldownSeconds", 130.0, 1.0, 3600.0);
        REAPER_BASE_POWER = builder.comment("Otherworldly Power the Crimson Reaper has while its class is active.")
                .defineInRange("basePower", 10.0, 0.0, 10_000.0);
        REAPER_BASE_WEAPON_POWER = builder.comment("Weapon Power the Crimson Reaper has while its class is active.")
                .defineInRange("baseWeaponPower", 10.0, 0.0, 10_000.0);
        builder.pop();

        SPEC = builder.build();
    }

    private ServerConfig() {
    }

    public static MasteryCurve masteryCurve() {
        return MasteryCurves.forSettings(BASE_XP.get(), EXPONENT.get());
    }

    public static long masteryRespecCooldownTicks() {
        return Math.round(RESPEC_COOLDOWN_SECONDS.get() * TICKS_PER_SECOND);
    }

    public static double xpMultiplier() {
        return XP_MULTIPLIER.get();
    }

    /** The Weapon Damage of the Crimson Reaper's combo hit, counting from 0, as a multiple of its Weapon Power. */
    public static double reaperHitShare(int hitIndex) {
        return REAPER_HIT_WEAPON_POWER_SHARE[hitIndex].get();
    }

    public static ComboTracker.Timings reaperComboTimings() {
        long intervalTicks = Math.round(REAPER_HIT_INTERVAL_SECONDS.get() * TICKS_PER_SECOND);
        long windowTicks = Math.round(REAPER_COMBO_WINDOW_SECONDS.get() * TICKS_PER_SECOND);
        ComboTracker.Timings snapshot = cachedComboTimings;
        if (snapshot == null || snapshot.intervalTicks() != intervalTicks || snapshot.windowTicks() != windowTicks) {
            snapshot = new ComboTracker.Timings(intervalTicks, windowTicks);
            cachedComboTimings = snapshot;
        }
        return snapshot;
    }

    /** Falls back to the defaults, and says so, when the tap threshold is not shorter than the charge time. */
    public static AttackHold.Timings reaperHoldTimings() {
        return holdTimings(Math.round(REAPER_TAP_THRESHOLD_SECONDS.get() * TICKS_PER_SECOND), Math.round(REAPER_CHARGE_SECONDS.get() * TICKS_PER_SECOND),
                Math.round(REAPER_CHARGED_COOLDOWN_SECONDS.get() * TICKS_PER_SECOND));
    }

    /** The timings for these settings in ticks. Public apart from the config so a test can give it settings of its own. */
    public static AttackHold.Timings holdTimings(long tapTicks, long chargeTicks, long cooldownTicks) {
        HoldSettings snapshot = cachedHoldTimings;
        // Compared with the settings, not the timings: after a fallback those differ, and every call would warn again.
        if (snapshot == null || snapshot.tapTicks() != tapTicks || snapshot.chargeTicks() != chargeTicks || snapshot.cooldownTicks() != cooldownTicks) {
            AttackHold.Timings timings;
            if (tapTicks >= chargeTicks) {
                LOGGER.warn("crimsonReaper.tapThresholdSeconds must be shorter than chargeSeconds; using 0.25 and 0.5");
                timings = new AttackHold.Timings(5, 10, cooldownTicks);
            } else {
                timings = new AttackHold.Timings(tapTicks, chargeTicks, cooldownTicks);
            }
            snapshot = new HoldSettings(tapTicks, chargeTicks, cooldownTicks, timings);
            cachedHoldTimings = snapshot;
        }
        return snapshot.timings();
    }

    public static double bloodSiphonCastRangeBlocks() {
        return SIPHON_CAST_RANGE_BLOCKS.get();
    }

    /** Never shorter than the cast range, or a link would break the moment it started. */
    public static double bloodSiphonBreakDistanceBlocks() {
        return Math.max(SIPHON_BREAK_DISTANCE_BLOCKS.get(), SIPHON_CAST_RANGE_BLOCKS.get());
    }

    public static long bloodSiphonCooldownTicks() {
        return Math.round(SIPHON_COOLDOWN_SECONDS.get() * TICKS_PER_SECOND);
    }

    public static double crimsonPactHealthShare() {
        return PACT_HEALTH_SHARE.get();
    }

    public static double crimsonPactPowerPerHealthLost() {
        return PACT_POWER_PER_HEALTH_LOST.get();
    }

    public static long crimsonPactDurationTicks() {
        return Math.round(PACT_DURATION_SECONDS.get() * TICKS_PER_SECOND);
    }

    public static long crimsonPactCooldownTicks() {
        return Math.round(PACT_COOLDOWN_SECONDS.get() * TICKS_PER_SECOND);
    }

    public static double crimsonFlowerCastRangeBlocks() {
        return FLOWER_CAST_RANGE_BLOCKS.get();
    }

    public static int crimsonFlowerFuseTicks() {
        return (int) Math.round(FLOWER_FUSE_SECONDS.get() * TICKS_PER_SECOND);
    }

    public static double crimsonFlowerBurstRadiusBlocks() {
        return FLOWER_BURST_RADIUS_BLOCKS.get();
    }

    public static double crimsonFlowerDamageShare() {
        return FLOWER_DAMAGE_SHARE.get();
    }

    public static long crimsonFlowerCooldownTicks() {
        return Math.round(FLOWER_COOLDOWN_SECONDS.get() * TICKS_PER_SECOND);
    }

    public static int bloodSiphonUnlockLevel() {
        return SIPHON_UNLOCK_LEVEL.get();
    }

    public static int crimsonPactUnlockLevel() {
        return PACT_UNLOCK_LEVEL.get();
    }

    public static int crimsonFlowerUnlockLevel() {
        return FLOWER_UNLOCK_LEVEL.get();
    }

    public static int verdictUnlockLevel() {
        return VERDICT_UNLOCK_LEVEL.get();
    }

    public static double verdictCastRangeBlocks() {
        return VERDICT_CAST_RANGE_BLOCKS.get();
    }

    public static int verdictDelayTicks() {
        return (int) Math.round(VERDICT_DELAY_SECONDS.get() * TICKS_PER_SECOND);
    }

    public static double verdictOpShare() {
        return VERDICT_OP_SHARE.get();
    }

    public static double verdictMissingHealthShare() {
        return VERDICT_MISSING_HEALTH_SHARE.get();
    }

    public static long verdictCooldownTicks() {
        return Math.round(VERDICT_COOLDOWN_SECONDS.get() * TICKS_PER_SECOND);
    }

    /** The Weapon Damage of the charged attack, as a multiple of the Crimson Reaper's Weapon Power. */
    public static double reaperChargedShare() {
        return REAPER_CHARGED_WEAPON_POWER_SHARE.get();
    }

    public static double reaperChargedRadiusBlocks() {
        return REAPER_CHARGED_RADIUS_BLOCKS.get();
    }

    public static double reaperChargedDashBlocks() {
        return REAPER_CHARGED_DASH_BLOCKS.get();
    }

    /** How many ticks past its own time the charged sweep waits for the client at most, the nearest whole number to the configured seconds. */
    public static int reaperChargedSweepWaitTicks() {
        return (int) Math.round(REAPER_CHARGED_SWEEP_WAIT_SECONDS.get() * TICKS_PER_SECOND);
    }

    /** How many ticks the charged attack's dash lasts, the nearest whole number to the configured seconds. */
    public static int reaperChargedDashTicks() {
        return ReapDash.ticksFor(REAPER_CHARGED_DASH_SECONDS.get(), TICKS_PER_SECOND);
    }

    public static double reaperArcDegrees() {
        return REAPER_ARC_DEGREES.get();
    }

    public static double reaperReachBlocks() {
        return REAPER_REACH_BLOCKS.get();
    }

    /** Power a class gives while it is active. Only the Crimson Reaper exists, so any other class gives none. */
    public static double classBasePower(ResourceLocation classId) {
        return ModClasses.CRIMSON_REAPER.equals(classId) ? REAPER_BASE_POWER.get() : 0.0;
    }

    /** Weapon Power a class gives while it is active. Only the Crimson Reaper exists, so any other class gives none. */
    public static double classBaseWeaponPower(ResourceLocation classId) {
        return ModClasses.CRIMSON_REAPER.equals(classId) ? REAPER_BASE_WEAPON_POWER.get() : 0.0;
    }

    public static Timings classSwitchTimings() {
        long attunementTicks = ATTUNEMENT_SECONDS.get() * (long) TICKS_PER_SECOND;
        Timings snapshot = cachedTimings;
        if (snapshot == null || snapshot.attunementTicks() != attunementTicks) {
            snapshot = new Timings(attunementTicks);
            cachedTimings = snapshot;
        }
        return snapshot;
    }
}
