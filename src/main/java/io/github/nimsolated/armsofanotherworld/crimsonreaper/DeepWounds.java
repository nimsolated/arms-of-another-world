package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.hud.Connections;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import io.github.nimsolated.armsofanotherworld.network.DeepWoundsStacksPayload;
import io.github.nimsolated.armsofanotherworld.stats.ModDamageTypes;
import io.github.nimsolated.armsofanotherworld.stats.PowerSources;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The Crimson Reaper's passive: a bleed that deals Weapon Damage (with no knockback) to its target once a second. */
public final class DeepWounds {

    private DeepWounds() {
    }

    /** The most stacks this Reaper can put on one target: twelve with the Deeper Wounds pick, else six. It is also what an effect that fills a target applies. */
    public static int maxStacks(ServerPlayer owner) {
        return DeepWoundsMath.maxStacks(ReaperPicks.isPicked(owner, ReaperPicks.DEEP_WOUNDS_LEVEL, PickOption.B));
    }

    /** For tests and the like: the Otherworldly Power is the owner's as it is now. */
    public static void apply(ServerPlayer owner, LivingEntity target, int stacks, long now, double weaponPowerSnapshot) {
        apply(owner, target, stacks, now, weaponPowerSnapshot, PowerSources.of(owner, ModClasses.CRIMSON_REAPER));
    }

    /**
     * Adds stacks that store the Reaper's power as it is now, which is all those stacks will ever use: the Weapon Power, or with the Infected Wounds pick the
     * Otherworldly Power, and then they bleed Otherworldly Damage. The picks are read now, so stacks that exist are not changed by a later reset.
     */
    public static void apply(ServerPlayer owner, LivingEntity target, int stacks, long now, double weaponPowerSnapshot, double otherworldlyPowerSnapshot) {
        boolean infected = ReaperPicks.isPicked(owner, ReaperPicks.DEEP_WOUNDS_LEVEL, PickOption.A);
        int cap = maxStacks(owner);
        DeepWoundsStacks updated = target.getData(ReaperAttachments.DEEP_WOUNDS)
                .hit(owner.getUUID(), infected ? otherworldlyPowerSnapshot : weaponPowerSnapshot, infected, stacks, cap,
                        DeepWoundsMath.durationTicks(ReaperPicks.isCapstone(owner)), now);
        target.setData(ReaperAttachments.DEEP_WOUNDS, updated);
        tellOwner(owner, target, updated, cap);
        DeepWoundsPower.onApplied(owner, target, updated, cap);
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
    private static void tellOwner(ServerPlayer owner, LivingEntity target, DeepWoundsStacks state, int cap) {
        if (!Connections.canReceive(owner, DeepWoundsStacksPayload.TYPE)) {
            return;
        }
        DeepWoundsStacks.OwnerStacks own = state.owners().get(owner.getUUID());
        if (own != null) {
            // A cap that was lowered since (a reset) leaves more stacks than it, which the display then counts against what is there.
            PacketDistributor.sendToPlayer(owner, new DeepWoundsStacksPayload(target.getId(), own.stacks().size(), Math.max(cap, own.stacks().size()), own.expiresAt()));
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
     *
     * @return whether the target bled this tick, with its sound and splash
     */
    public static boolean tick(LivingEntity target, long now, Function<UUID, ServerPlayer> online) {
        DeepWoundsStacks state = target.getExistingDataOrNull(ReaperAttachments.DEEP_WOUNDS);
        if (state == null) {
            return false;
        }
        DeepWoundsStacks before = state;
        for (UUID owner : state.owners().keySet()) {
            ServerPlayer reaper = online.apply(owner);
            if (reaper == null || !reaper.isAlive()) {
                state = state.without(owner);
            }
        }
        if (!state.due(now)) {
            // Only a dropped owner changes anything between bleed ticks, and the players around are told only of changes.
            if (state != before) {
                store(target, state);
            }
            return false;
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
        // The stacks made with the Infected Wounds pick bleed Otherworldly Damage, which has no knockback and skips the hit cooldown as the bleed does.
        ticked.otherworldlyDamage().forEach((owner, damage) -> {
            ServerPlayer reaper = online.apply(owner);
            if (reaper != null && damage > 0 && target.isAlive()) {
                target.hurt(ModDamageTypes.source(level, ModDamageTypes.OTHERWORLDLY_DAMAGE, reaper), damage.floatValue());
            }
        });
        // The tick that only clears stacks that ran out deals nothing, so it does not sound like a bleed either.
        if (target.isAlive() && !ticked.state().isEmpty()) {
            spatter(target, ModSounds.DEEP_WOUNDS_TICK.get(), 4, 0.6f);
            return true;
        }
        return false;
    }

    /** The design document: the stacks vanish on a dimension change of the target. A player stays the same entity through a portal, so they are taken off here. */
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide() && player.hasData(ReaperAttachments.DEEP_WOUNDS)) {
            player.removeData(ReaperAttachments.DEEP_WOUNDS);
            DeepWoundsVisualSync.tell(player, DeepWoundsStacks.EMPTY);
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
