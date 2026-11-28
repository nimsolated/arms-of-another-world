package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.framework.ability.CooldownTracker;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.stats.PowerSources;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;

/**
 * Ability 3: plants a flower where the Reaper is aiming. The Quicker Bloom pick shortens its cooldown and fuse, and the Sharpened Petals pick widens
 * the burst and makes it put Deep Wounds stacks on what it hits.
 */
public final class CrimsonFlowerCast {

    private static final long TICKS_PER_SECOND = 20;

    private CrimsonFlowerCast() {
    }

    /** The first block the reaper is looking at within {@code range} blocks, or null when there is none. */
    @Nullable
    public static Vec3 aimedPoint(ServerPlayer reaper, double range) {
        Vec3 eye = reaper.getEyePosition();
        Vec3 end = eye.add(reaper.getViewVector(1.0f).scale(range));
        BlockHitResult hit = reaper.serverLevel().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, reaper));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : null;
    }

    /** A cast with no block in range, or on cooldown, plants nothing and costs no cooldown. */
    public static void cast(ServerPlayer reaper, long now) {
        CooldownTracker<ResourceLocation> cooldowns = reaper.getData(ReaperAttachments.ABILITY_COOLDOWNS);
        long remaining = cooldowns.remainingTicks(ReaperAbilities.CRIMSON_FLOWER, now);
        if (remaining > 0) {
            long seconds = (remaining + TICKS_PER_SECOND - 1) / TICKS_PER_SECOND;
            reaper.displayClientMessage(Component.translatable("message.armsofanotherworld.ability_cooldown",
                    Component.translatable("ability.armsofanotherworld.crimson_flower"), seconds), true);
            return;
        }

        Vec3 at = aimedPoint(reaper, ServerConfig.crimsonFlowerCastRangeBlocks());
        if (at == null) {
            reaper.displayClientMessage(Component.translatable("message.armsofanotherworld.no_target"), true);
            return;
        }

        ServerLevel level = reaper.serverLevel();
        CrimsonFlowerEntity flower = new CrimsonFlowerEntity(ModEntities.CRIMSON_FLOWER.get(), level);
        flower.setPos(at.x, at.y, at.z);
        // The power and the picks are read now and kept in the flower: a Crimson Pact that is running when it is planted counts for its burst, and a reset
        // of the picks while it waits changes nothing.
        boolean quicker = ReaperPicks.isPicked(reaper, ReaperPicks.FLOWER_LEVEL, PickOption.A);
        boolean sharpened = ReaperPicks.isPicked(reaper, ReaperPicks.FLOWER_LEVEL, PickOption.B);
        flower.plant(reaper, PowerSources.of(reaper, ModClasses.CRIMSON_REAPER), PowerSources.weaponPower(reaper, ModClasses.CRIMSON_REAPER),
                CrimsonFlowerMath.fuseTicks(ServerConfig.crimsonFlowerFuseTicks(), quicker),
                CrimsonFlowerMath.radius(ServerConfig.crimsonFlowerBurstRadiusBlocks(), sharpened), sharpened, ReaperPicks.isCapstone(reaper));
        level.addFreshEntity(flower);
        ScytheSwingSync.play(reaper, ScytheAnimations.FLOWER);
        level.playSound(null, at.x, at.y, at.z, ModSounds.CRIMSON_FLOWER_PLANT.get(), SoundSource.PLAYERS, 1.0f, 0.95f + level.random.nextFloat() * 0.1f);

        reaper.setData(ReaperAttachments.ABILITY_COOLDOWNS,
                cooldowns.pruned(now).started(ReaperAbilities.CRIMSON_FLOWER, now, ReaperAbilities.cooldownTicks(reaper, ReaperAbilities.CRIMSON_FLOWER)));
    }
}
