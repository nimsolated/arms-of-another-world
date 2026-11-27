package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.classes.ClassWeaponItem;
import io.github.nimsolated.armsofanotherworld.hud.Connections;
import io.github.nimsolated.armsofanotherworld.network.ScytheSwingPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Tells the players near a swinging player which animation their scythe plays, and when a held one ends. Players who cannot take
 * the message are skipped: a fake or test player has no connection behind it, and sending to one fails.
 */
public final class ScytheSwingSync {

    /** Farther than this a swing is not worth drawing, and the player is not drawn in detail anyway. */
    private static final double RANGE_BLOCKS = 96;

    /** Hears every swing that is announced, before it is sent. For tests, which have no client to receive it. */
    @FunctionalInterface
    public interface Observer {
        void announced(ServerPlayer player, int animation);
    }

    private static volatile Observer observer = (player, animation) -> {
    };

    private ScytheSwingSync() {
    }

    /** For tests only: listens to what is announced. Always put it back with {@link #stopObserving()}. */
    public static void observe(Observer replacement) {
        observer = replacement;
    }

    public static void stopObserving() {
        observer = (player, animation) -> {
        };
    }

    /** Starts an animation. A name that is not one of the scythe's is ignored, and so is a player who holds no class weapon. */
    public static void play(ServerPlayer player, String animation) {
        int index = ScytheAnimations.ALL.indexOf(animation);
        if (index >= 0 && player.getMainHandItem().getItem() instanceof ClassWeaponItem) {
            send(player, index);
        }
    }

    /** Ends an animation that holds its last pose, such as the charge, when the hold ends without a swing. */
    public static void stop(ServerPlayer player) {
        send(player, ScytheSwingPayload.STOP);
    }

    private static void send(ServerPlayer player, int animation) {
        observer.announced(player, animation);
        ScytheSwingPayload payload = new ScytheSwingPayload(player.getId(), animation);
        for (ServerPlayer viewer : player.serverLevel().players()) {
            if (viewer.distanceToSqr(player) <= RANGE_BLOCKS * RANGE_BLOCKS && Connections.canReceive(viewer, ScytheSwingPayload.TYPE)) {
                PacketDistributor.sendToPlayer(viewer, payload);
            }
        }
    }
}
