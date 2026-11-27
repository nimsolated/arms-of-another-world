package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.hud.Connections;
import io.github.nimsolated.armsofanotherworld.network.DeepWoundsVisualPayload;
import io.github.nimsolated.armsofanotherworld.network.Nearby;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Tells the players near a bleeding entity how many Deep Wounds stacks it carries in all, so every one of them sees the drops and the
 * dripping, not only the Reaper who made the wounds (who also gets their own count for the HUD).
 */
public final class DeepWoundsVisualSync {

    /** Farther than this the drops over a head are not worth drawing. */
    private static final double RANGE_BLOCKS = 64;

    /** Hears every count that is announced, before it is sent. For tests, which have no client to receive it. */
    @FunctionalInterface
    public interface Observer {
        void announced(LivingEntity target, int stacks, long expiresAt);
    }

    private static final Observer SILENT = (target, stacks, expiresAt) -> {
    };
    private static volatile Observer observer = SILENT;

    private DeepWoundsVisualSync() {
    }

    /** For tests only: listens to what is announced. Always put it back with {@link #stopObserving()}. */
    public static void observe(Observer replacement) {
        observer = replacement;
    }

    public static void stopObserving() {
        observer = SILENT;
    }

    /** Announces what the target carries now to the players near it. An empty state tells them it has stopped bleeding. */
    public static void tell(LivingEntity target, DeepWoundsStacks state) {
        int stacks = state.visibleStacks();
        long expiresAt = state.lastExpiry();
        observer.announced(target, stacks, expiresAt);
        if (target.level() instanceof ServerLevel level) {
            Nearby.send(level, target.getX(), target.getY(), target.getZ(), RANGE_BLOCKS, new DeepWoundsVisualPayload(target.getId(), stacks, expiresAt));
        }
    }

    /** A player who comes into view of a bleeding entity is told what it carries, because nothing else would change to tell them. */
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (!(event.getTarget() instanceof LivingEntity target) || !(event.getEntity() instanceof ServerPlayer viewer)) {
            return;
        }
        DeepWoundsStacks state = target.getExistingDataOrNull(ReaperAttachments.DEEP_WOUNDS);
        if (state != null && Connections.canReceive(viewer, DeepWoundsVisualPayload.TYPE)) {
            PacketDistributor.sendToPlayer(viewer, new DeepWoundsVisualPayload(target.getId(), state.visibleStacks(), state.lastExpiry()));
        }
    }
}
