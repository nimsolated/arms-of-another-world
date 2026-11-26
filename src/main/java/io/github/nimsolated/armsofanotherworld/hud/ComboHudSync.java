package io.github.nimsolated.armsofanotherworld.hud;

import io.github.nimsolated.armsofanotherworld.network.ComboStatePayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Tells a Reaper's client how far into the combo they are. */
public final class ComboHudSync {

    private ComboHudSync() {
    }

    /** @param hitNumber the hit just done, from 1, or 0 for a reset */
    public static void send(ServerPlayer player, int hitNumber, long endsAt) {
        if (Connections.canReceive(player, ComboStatePayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, new ComboStatePayload(hitNumber, endsAt));
        }
    }
}
