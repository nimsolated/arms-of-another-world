package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** The Crimson Reaper's ability keys. The client only says which key was pressed, and the server decides what it does. */
public final class ReaperAbilities {

    public static final ResourceLocation BLOOD_SIPHON = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "blood_siphon");

    public static final ResourceLocation CRIMSON_PACT = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "crimson_pact");

    public static final ResourceLocation CRIMSON_FLOWER = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "crimson_flower");

    public static final ResourceLocation VERDICT_OF_THE_BLOOD_GOD = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "verdict_of_the_blood_god");

    private ReaperAbilities() {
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
