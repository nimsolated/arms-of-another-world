package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.hud.Connections;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import io.github.nimsolated.armsofanotherworld.network.DeepWoundsStacksPayload;
import io.github.nimsolated.armsofanotherworld.stats.ModDamageTypes;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The Crimson Reaper's passive: a bleed that deals Weapon Damage (with no knockback) to its target once a second. */
public final class DeepWounds {

    private DeepWounds() {
    }

    /** The most stacks this Reaper can put on one target, which is what an effect that fills a target to the cap applies. */
    public static int maxStacks(ServerPlayer owner) {
        return DeepWoundsStacks.MAX_STACKS;
    }

    /** Adds stacks with the Reaper's Weapon Power as it is now, which is all those stacks will ever use. */
    public static void apply(ServerPlayer owner, LivingEntity target, int stacks, long now, double weaponPowerSnapshot) {
        DeepWoundsStacks updated = target.getData(ReaperAttachments.DEEP_WOUNDS).hit(owner.getUUID(), weaponPowerSnapshot, stacks, now);
        target.setData(ReaperAttachments.DEEP_WOUNDS, updated);
        tellOwner(owner, target, updated);
        DeepWoundsVisualSync.tell(target, updated);
        spatter(target, ModSounds.DEEP_WOUNDS_APPLY.get(), 6, 0.9f);
    }

    /** The sound and the splash of blood of a wound opening or bleeding, at the middle of the target. */
    private static void spatter(LivingEntity target, SoundEvent sound, int drops, float volume) {
        if (target.level() instanceof ServerLevel level) {
            level.playSound(null, target.getX(), target.getY(0.5), target.getZ(), sound, SoundSource.PLAYERS, volume, 0.9f + level.random.nextFloat() * 0.2f);
            level.sendParticles(ModParticles.BLOOD_DRIP.get(), target.getX(), target.getY(0.6), target.getZ(), drops, target.getBbWidth() * 0.3, target.getBbHeight() * 0.2,
                    target.getBbWidth() * 0.3, 0.02);
        }
    }

    /** The HUD's passive slot shows the Reaper's own stacks, so the Reaper's client is told when they change. */
    private static void tellOwner(ServerPlayer owner, LivingEntity target, DeepWoundsStacks state) {
        if (!Connections.canReceive(owner, DeepWoundsStacksPayload.TYPE)) {
            return;
        }
        DeepWoundsStacks.OwnerStacks own = state.owners().get(owner.getUUID());
        if (own != null) {
            PacketDistributor.sendToPlayer(owner, new DeepWoundsStacksPayload(target.getId(), own.powerSnapshots().size(),
                    DeepWoundsStacks.MAX_STACKS, own.expiresAt()));
        }
    }

    /** Runs for every entity every tick, so an entity that is not bleeding must cost next to nothing. */
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity target) || target.level().isClientSide()
                || !target.hasData(ReaperAttachments.DEEP_WOUNDS)) {
            return;
        }
        MinecraftServer server = target.getServer();
        if (server != null) {
            tick(target, target.level().getGameTime(), server.getPlayerList()::getPlayer);
        }
    }

    /**
     * One bleed tick if one is due. {@code online} finds a Reaper by id and is a parameter so a test can supply players
     * that vanilla's player list does not hold. A Reaper who is offline or dead loses their stacks.
     */
    public static void tick(LivingEntity target, long now, Function<UUID, ServerPlayer> online) {
        DeepWoundsStacks state = target.getExistingDataOrNull(ReaperAttachments.DEEP_WOUNDS);
        if (state == null) {
            return;
        }
        for (UUID owner : state.owners().keySet()) {
            ServerPlayer reaper = online.apply(owner);
            if (reaper == null || !reaper.isAlive()) {
                state = state.without(owner);
            }
        }
        if (!state.due(now)) {
            store(target, state);
            return;
        }

        DeepWoundsStacks.Ticked ticked = state.tick(now, owner -> {
            ServerPlayer reaper = online.apply(owner);
            return reaper == null ? 0.0 : DeepWoundsMath.sharePerStack(MasteryService.levelOf(reaper, ModClasses.CRIMSON_REAPER));
        });
        store(target, ticked.state());

        ServerLevel level = (ServerLevel) target.level();
        ticked.damage().forEach((owner, damage) -> {
            ServerPlayer reaper = online.apply(owner);
            if (reaper != null && damage > 0) {
                target.hurt(ModDamageTypes.source(level, ModDamageTypes.BLEED_DAMAGE, reaper), damage.floatValue());
            }
        });
        if (target.isAlive()) {
            spatter(target, ModSounds.DEEP_WOUNDS_TICK.get(), 4, 0.6f);
        }
    }

    private static void store(LivingEntity target, DeepWoundsStacks state) {
        if (state.isEmpty()) {
            target.removeData(ReaperAttachments.DEEP_WOUNDS);
        } else {
            target.setData(ReaperAttachments.DEEP_WOUNDS, state);
        }
        DeepWoundsVisualSync.tell(target, state);
    }
}
