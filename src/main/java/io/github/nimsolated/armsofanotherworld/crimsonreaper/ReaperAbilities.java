package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** The Crimson Reaper's ability keys. The client only says which key was pressed, and the server decides what it does. */
public final class ReaperAbilities {

    public static final ResourceLocation BLOOD_SIPHON = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "blood_siphon");

    private ReaperAbilities() {
    }

    /** Does nothing for a slot that has no ability yet, and for a player who is not the active Reaper. */
    public static void cast(ServerPlayer player, int slot, long now) {
        if (!ReaperInput.isActiveReaper(player)) {
            return;
        }
        if (slot == 1) {
            BloodSiphonCast.cast(player, now);
        }
    }
}
