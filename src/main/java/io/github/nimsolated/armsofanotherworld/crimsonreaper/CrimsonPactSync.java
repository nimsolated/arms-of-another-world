package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.hud.Connections;
import io.github.nimsolated.armsofanotherworld.network.Nearby;
import io.github.nimsolated.armsofanotherworld.network.PactAuraPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * What the players near a Crimson Pact see and hear: that it started (the pose, the burst, the heartbeat and the aura) and that it is
 * over (the exhale). The Pact itself is run by {@link CrimsonPactCast}.
 */
public final class CrimsonPactSync {

    /** Farther than this the aura is not worth drawing. */
    private static final double RANGE_BLOCKS = 64;
    /** How long past its end a client keeps drawing the aura, in case the message that ends it is lost. */
    private static final long CLIENT_MARGIN_TICKS = 5;

    /** Hears what is announced, before it is sent. For tests, which have no client to receive it. */
    public interface Observer {
        default void started(ServerPlayer reaper, long expiresAt) {
        }

        default void ended(ServerPlayer reaper) {
        }
    }

    private static final Observer SILENT = new Observer() {
    };
    private static volatile Observer observer = SILENT;

    private CrimsonPactSync() {
    }

    /** For tests only: listens to what is announced. Always put it back with {@link #stopObserving()}. */
    public static void observe(Observer replacement) {
        observer = replacement;
    }

    public static void stopObserving() {
        observer = SILENT;
    }

    /** A Pact has just started on {@code reaper} and it ends at {@code expiresAt}. */
    public static void started(ServerPlayer reaper, long expiresAt) {
        observer.started(reaper, expiresAt);
        ScytheSwingSync.play(reaper, ScytheAnimations.PACT);
        ServerLevel level = reaper.serverLevel();
        sound(level, reaper, ModSounds.CRIMSON_PACT_CAST.get(), 1.0f);
        level.sendParticles(ModParticles.PACT_BURST.get(), reaper.getX(), reaper.getY(0.55), reaper.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        tell(reaper, new PactAuraPayload(reaper.getId(), expiresAt + CLIENT_MARGIN_TICKS));
    }

    /** The Pact is over, because it ran out. */
    public static void ended(ServerPlayer reaper) {
        observer.ended(reaper);
        sound(reaper.serverLevel(), reaper, ModSounds.CRIMSON_PACT_END.get(), 0.9f);
        tell(reaper, new PactAuraPayload(reaper.getId(), 0));
    }

    /** A player who comes into view of a Reaper with a running Pact is told about it, because nothing else would change to tell them. */
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (!(event.getTarget() instanceof ServerPlayer reaper) || !(event.getEntity() instanceof ServerPlayer viewer)) {
            return;
        }
        PactBuff buff = reaper.getExistingDataOrNull(ReaperAttachments.PACT_BUFF);
        if (buff != null && Connections.canReceive(viewer, PactAuraPayload.TYPE)) {
            PacketDistributor.sendToPlayer(viewer, new PactAuraPayload(reaper.getId(), buff.expiresAt() + CLIENT_MARGIN_TICKS));
        }
    }

    private static void tell(ServerPlayer reaper, PactAuraPayload payload) {
        Nearby.send(reaper.serverLevel(), reaper.getX(), reaper.getY(), reaper.getZ(), RANGE_BLOCKS, payload);
    }

    private static void sound(ServerLevel level, ServerPlayer at, SoundEvent sound, float volume) {
        level.playSound(null, at.getX(), at.getY(0.5), at.getZ(), sound, SoundSource.PLAYERS, volume, 0.95f + level.random.nextFloat() * 0.1f);
    }
}
