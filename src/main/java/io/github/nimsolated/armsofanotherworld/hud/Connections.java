package io.github.nimsolated.armsofanotherworld.hud;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Whether a player's connection can take a message at all. */
public final class Connections {

    private Connections() {
    }

    /** Whether anything is on the other end, which a fake player or a test's mock player has not. */
    public static boolean isConnected(ServerPlayer player) {
        return player.connection.getConnection().channel() != null;
    }

    /**
     * A fake player or a test's mock player has a connection with no network channel behind it, and asking such a
     * connection about channels fails, so it is skipped. So is a real connection that never agreed to the message.
     */
    public static boolean canReceive(ServerPlayer player, CustomPacketPayload.Type<?> type) {
        return isConnected(player) && player.connection.hasChannel(type);
    }
}
