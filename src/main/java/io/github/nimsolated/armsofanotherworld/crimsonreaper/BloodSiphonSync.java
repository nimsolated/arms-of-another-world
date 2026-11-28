package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.hud.Connections;
import io.github.nimsolated.armsofanotherworld.network.Nearby;
import io.github.nimsolated.armsofanotherworld.network.SiphonLinkPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * What the players near a Blood Siphon see and hear: that a link has started (the stream of blood and the cast pose), each drain (a
 * burst of teal sparks on the target, a heal pulse on the Reaper, and their sounds) and that the link is over (the snap, the pose put
 * away). The link itself is run by {@link BloodSiphonCast}.
 */
public final class BloodSiphonSync {

    /** Farther than this the stream is not worth drawing. */
    private static final double RANGE_BLOCKS = 64;
    /** How long past its last drain a client keeps drawing a link, in case the message that ends it is lost. */
    private static final long CLIENT_MARGIN_TICKS = 5;

    /** Hears what is announced, before it is sent. For tests, which have no client to receive it. */
    public interface Observer {
        default void started(ServerPlayer reaper, LivingEntity target, long endsAt) {
        }

        /** An endless link has a new end, a little past its next drain. */
        default void extended(ServerPlayer reaper, LivingEntity target, long endsAt) {
        }

        default void drained(ServerPlayer reaper, LivingEntity target, double healed) {
        }

        default void ended(ServerPlayer reaper) {
        }
    }

    private static final Observer SILENT = new Observer() {
    };
    private static volatile Observer observer = SILENT;

    private BloodSiphonSync() {
    }

    /** For tests only: listens to what is announced. Always put it back with {@link #stopObserving()}. */
    public static void observe(Observer replacement) {
        observer = replacement;
    }

    public static void stopObserving() {
        observer = SILENT;
    }

    /** A link has just started on {@code target} and its last drain lands at {@code lastDrainAt}. */
    public static void started(ServerPlayer reaper, LivingEntity target, long lastDrainAt) {
        long endsAt = lastDrainAt + CLIENT_MARGIN_TICKS;
        observer.started(reaper, target, endsAt);
        ScytheSwingSync.play(reaper, ScytheAnimations.SIPHON);
        sound(reaper.serverLevel(), reaper, ModSounds.BLOOD_SIPHON_CAST.get(), 1.0f);
        tell(reaper, new SiphonLinkPayload(reaper.getId(), target.getId(), endsAt));
    }

    /** An endless link (the level 10 enhancement) tells the clients its next end after each drain, so they keep drawing it for as long as it runs. */
    public static void extended(ServerPlayer reaper, LivingEntity target, long nextDrainAt) {
        long endsAt = nextDrainAt + CLIENT_MARGIN_TICKS;
        observer.extended(reaper, target, endsAt);
        tell(reaper, new SiphonLinkPayload(reaper.getId(), target.getId(), endsAt));
    }

    /** One drain has landed and the Reaper healed {@code healed} from it. */
    public static void drained(ServerPlayer reaper, LivingEntity target, double healed) {
        observer.drained(reaper, target, healed);
        ServerLevel level = reaper.serverLevel();
        sound(level, target, ModSounds.BLOOD_SIPHON_DRAIN.get(), 0.7f);
        sound(level, reaper, ModSounds.BLOOD_SIPHON_HEAL.get(), 0.8f);
        level.sendParticles(ModParticles.OTHERWORLD_SPARK.get(), target.getX(), target.getY(0.6), target.getZ(), 6,
                target.getBbWidth() * 0.3, target.getBbHeight() * 0.25, target.getBbWidth() * 0.3, 0.03);
        level.sendParticles(ModParticles.SIPHON_HEAL.get(), reaper.getX(), reaper.getY(0.55), reaper.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
    }

    /** The link is over, whether it ran out or broke. */
    public static void ended(ServerPlayer reaper) {
        observer.ended(reaper);
        ScytheSwingSync.stop(reaper);
        sound(reaper.serverLevel(), reaper, ModSounds.BLOOD_SIPHON_END.get(), 0.9f);
        tell(reaper, new SiphonLinkPayload(reaper.getId(), 0, 0));
    }

    /** A player who comes into view of a Reaper with a running link is told about it, because nothing else would change to tell them. */
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (!(event.getTarget() instanceof ServerPlayer reaper) || !(event.getEntity() instanceof ServerPlayer viewer)) {
            return;
        }
        SiphonLink link = reaper.getExistingDataOrNull(ReaperAttachments.SIPHON_LINK);
        if (link == null || !Connections.canReceive(viewer, SiphonLinkPayload.TYPE)) {
            return;
        }
        Entity target = reaper.serverLevel().getEntity(link.target());
        if (target != null) {
            long lastDrainAt = link.endless() ? link.nextDrainAt() : link.nextDrainAt() + (link.instancesLeft() - 1) * BloodSiphonCast.DRAIN_INTERVAL_TICKS;
            PacketDistributor.sendToPlayer(viewer, new SiphonLinkPayload(reaper.getId(), target.getId(), lastDrainAt + CLIENT_MARGIN_TICKS));
        }
    }

    private static void tell(ServerPlayer reaper, SiphonLinkPayload payload) {
        Nearby.send(reaper.serverLevel(), reaper.getX(), reaper.getY(), reaper.getZ(), RANGE_BLOCKS, payload);
    }

    private static void sound(ServerLevel level, Entity at, SoundEvent sound, float volume) {
        level.playSound(null, at.getX(), at.getY(0.5), at.getZ(), sound, SoundSource.PLAYERS, volume, 0.95f + level.random.nextFloat() * 0.1f);
    }
}
