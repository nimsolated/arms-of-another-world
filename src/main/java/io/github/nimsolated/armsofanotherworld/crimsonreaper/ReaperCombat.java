package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.ModTags;
import io.github.nimsolated.armsofanotherworld.classes.ClassSwitching;
import io.github.nimsolated.armsofanotherworld.classes.ClassWeaponItem;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.framework.combat.Arc;
import io.github.nimsolated.armsofanotherworld.stats.ModDamageTypes;
import io.github.nimsolated.armsofanotherworld.stats.PowerSources;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

/** The Crimson Reaper's three-hit combo on the attack button, and the Deep Wounds each hit applies. */
public final class ReaperCombat {

    public static final int HITS_IN_STRING = 3;

    private ReaperCombat() {
    }

    /**
     * A class weapon is not a fist, so the vanilla attack is cancelled on both sides, which also stops the client from
     * predicting a punch. On the server the combo hit takes its place while the Reaper is the active class.
     */
    public static void onAttackEntity(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (!(player.getMainHandItem().getItem() instanceof ClassWeaponItem)) {
            return;
        }
        event.setCanceled(true);
        if (player instanceof ServerPlayer attacker && !attacker.level().isClientSide()
                && ModClasses.CRIMSON_REAPER.equals(ClassSwitching.activeClass(attacker))) {
            comboHit(attacker, event.getTarget(), attacker.level().getGameTime());
        }
    }

    /** One press of the attack button: does the next hit of the string unless it came before the interval ended. */
    public static void comboHit(ServerPlayer attacker, Entity clicked, long now) {
        int hit = attacker.getData(ReaperAttachments.COMBO).registerHit(now, ServerConfig.reaperComboTimings());
        if (hit < 0) {
            return;
        }
        ServerLevel level = attacker.serverLevel();
        DamageSource source = ModDamageTypes.source(level, ModDamageTypes.WEAPON_DAMAGE, attacker);
        float damage = (float) ServerConfig.reaperHitDamage(hit);
        double opSnapshot = PowerSources.of(attacker, ModClasses.CRIMSON_REAPER);

        for (LivingEntity target : targets(attacker, clicked)) {
            boolean landed = target.hurt(source, damage);
            if (landed && target.isAlive() && !target.getType().is(ModTags.BLOODLESS)) {
                DeepWounds.apply(attacker, target, 1, now, opSnapshot);
            }
        }

        Vec3 forward = Vec3.directionFromRotation(0, attacker.getYRot());
        level.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0f, 1.0f);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, attacker.getX() + forward.x * 1.5, attacker.getY(0.5),
                attacker.getZ() + forward.z * 1.5, 1, 0.0, 0.0, 0.0, 0.0);
    }

    /** Everything alive in the arc, plus the one that was clicked. */
    private static Set<LivingEntity> targets(ServerPlayer attacker, Entity clicked) {
        double reach = ServerConfig.reaperReachBlocks();
        double arc = ServerConfig.reaperArcDegrees();
        Vec3 eye = attacker.getEyePosition();
        Vec3 forward = Vec3.directionFromRotation(0, attacker.getYRot());

        Set<LivingEntity> hit = new LinkedHashSet<>();
        for (LivingEntity candidate : attacker.level().getEntitiesOfClass(LivingEntity.class,
                attacker.getBoundingBox().inflate(reach + 1.0), entity -> canBeHit(attacker, entity))) {
            boolean inReach = candidate.getBoundingBox().distanceToSqr(eye) <= reach * reach;
            boolean inArc = Arc.contains(forward.x, forward.z, candidate.getX() - attacker.getX(), candidate.getZ() - attacker.getZ(), arc);
            if (inReach && inArc && attacker.hasLineOfSight(candidate)) {
                hit.add(candidate);
            }
        }
        if (clicked instanceof LivingEntity target && canBeHit(attacker, target)) {
            hit.add(target);
        }
        return hit;
    }

    /** Never the attacker, a spectator, someone on the attacker's team, or the attacker's own tamed pet (by owner id). */
    private static boolean canBeHit(ServerPlayer attacker, LivingEntity entity) {
        return entity != attacker
                && entity.isAlive()
                && !entity.isSpectator()
                && !attacker.isAlliedTo(entity)
                && !(entity instanceof TamableAnimal pet && attacker.getUUID().equals(pet.getOwnerUUID()));
    }
}
