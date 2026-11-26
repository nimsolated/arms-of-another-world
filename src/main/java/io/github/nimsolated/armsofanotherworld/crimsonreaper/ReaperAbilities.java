package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** The Crimson Reaper's ability keys. The client only says which key was pressed, and the server decides what it does. */
public final class ReaperAbilities {

    /** The id of the passive, which has no cooldown and is only used to name its icon. */
    public static final ResourceLocation DEEP_WOUNDS = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "deep_wounds");
    public static final ResourceLocation BLOOD_SIPHON = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "blood_siphon");

    public static final ResourceLocation CRIMSON_PACT = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "crimson_pact");

    public static final ResourceLocation CRIMSON_FLOWER = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "crimson_flower");

    public static final ResourceLocation VERDICT_OF_THE_BLOOD_GOD = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "verdict_of_the_blood_god");

    private ReaperAbilities() {
    }

    /** How long an ability's cooldown is in all, in ticks, or 0 for an id that is not one of the Reaper's abilities. */
    public static long cooldownTicks(ResourceLocation ability) {
        if (BLOOD_SIPHON.equals(ability)) {
            return ServerConfig.bloodSiphonCooldownTicks();
        }
        if (CRIMSON_PACT.equals(ability)) {
            return ServerConfig.crimsonPactCooldownTicks();
        }
        if (CRIMSON_FLOWER.equals(ability)) {
            return ServerConfig.crimsonFlowerCooldownTicks();
        }
        if (VERDICT_OF_THE_BLOOD_GOD.equals(ability)) {
            return ServerConfig.verdictCooldownTicks();
        }
        return 0;
    }

    /** Does nothing for a slot that has no ability yet, and for a player who is not the active Reaper. */
    public static void cast(ServerPlayer player, int slot, long now) {
        if (!ReaperInput.isActiveReaper(player)) {
            return;
        }
        switch (slot) {
            case 1 -> BloodSiphonCast.cast(player, now);
            case 2 -> CrimsonPactCast.cast(player, now);
            case 3 -> CrimsonFlowerCast.cast(player, now);
            case 4 -> VerdictCast.cast(player, now);
            default -> {
            }
        }
    }
}
