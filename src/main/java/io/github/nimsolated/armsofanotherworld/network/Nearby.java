package io.github.nimsolated.armsofanotherworld.network;

import io.github.nimsolated.armsofanotherworld.hud.Connections;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Sends a message to the players of a level who are near a point. A player who cannot take it is skipped: a fake or test player
 * has no connection behind it, and sending to one fails.
 */
public final class Nearby {

    private Nearby() {
    }

    public static void send(ServerLevel level, double x, double y, double z, double rangeBlocks, CustomPacketPayload payload) {
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(x, y, z) <= rangeBlocks * rangeBlocks && Connections.canReceive(viewer, payload.type())) {
                PacketDistributor.sendToPlayer(viewer, payload);
            }
        }
    }
}
