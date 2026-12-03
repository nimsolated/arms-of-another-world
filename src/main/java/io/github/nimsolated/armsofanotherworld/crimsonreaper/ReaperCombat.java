package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.ModTags;
import io.github.nimsolated.armsofanotherworld.classes.ClassWeaponItem;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.framework.combat.Arc;
import io.github.nimsolated.armsofanotherworld.framework.combat.ComboTracker;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.framework.stats.AttackSpeed;
import io.github.nimsolated.armsofanotherworld.framework.stats.CriticalHit;
import io.github.nimsolated.armsofanotherworld.hud.ComboHudSync;
import io.github.nimsolated.armsofanotherworld.stats.ClassStats;
import io.github.nimsolated.armsofanotherworld.stats.ModAttributes;
import io.github.nimsolated.armsofanotherworld.stats.ModDamageTypes;
import io.github.nimsolated.armsofanotherworld.stats.PowerSources;
import java.util.LinkedHashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

/** The Crimson Reaper's three-hit combo and charged attack, and the Deep Wounds each hit applies. */
public final class ReaperCombat {

    public static final int HITS_IN_STRING = 3;
    /** A charged attack is a full circle and counts as two hits for Deep Wounds. */
    private static final double FULL_CIRCLE_DEGREES = 360.0;
    private static final int STACKS_PER_COMBO_HIT = 1;
    private static final int STACKS_PER_CHARGED_ATTACK = 2;

    private ReaperCombat() {
    }

    /**
     * A class weapon is not a fist, so the vanilla attack is cancelled on both sides. The swings themselves come from the
     * client's attack input ({@link ReaperInput}), which also covers swings at empty air that no event reports.
     */
    public static void onAttackEntity(AttackEntityEvent event) {
        if (event.getEntity().getMainHandItem().getItem() instanceof ClassWeaponItem) {
            event.setCanceled(true);
        }
    }

    /** What the player is looking at within reach, or null, found by the server and not taken from the client. */
    @Nullable
    public static LivingEntity pickTarget(ServerPlayer attacker) {
        return pickTarget(attacker, ServerConfig.reaperReachBlocks());
    }

    @Nullable
    public static LivingEntity pickTarget(ServerPlayer attacker, double reach) {
        Vec3 eye = attacker.getEyePosition();
        Vec3 end = eye.add(attacker.getViewVector(1.0f).scale(reach));
        AABB box = attacker.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(attacker, eye, end, box,
                entity -> entity instanceof LivingEntity living && canBeHit(attacker, living), reach * reach);
        return hit != null && hit.getEntity() instanceof LivingEntity living && attacker.hasLineOfSight(living) ? living : null;
    }

    /**
     * One swing of the combo: does the next hit of the string unless it came before the interval ended. {@code clicked}
     * is the entity under the crosshair and may be null for a swing at empty air.
     */
    public static void comboHit(ServerPlayer attacker, @Nullable Entity clicked, long now) {
        // Attack Speed (Agile Reaper's included) shortens only the time between the attacks, and the swings play faster so they fit.
        ComboTracker.Timings usual = ServerConfig.reaperComboTimings();
        long interval = ClassStats.attackIntervalTicks(attacker, ModClasses.CRIMSON_REAPER);
        ComboTracker.Timings timings = new ComboTracker.Timings(interval, usual.windowTicks());
        int hit = attacker.getData(ReaperAttachments.COMBO).registerHit(now, timings);
        if (hit < 0) {
            return;
        }
        ComboHudSync.send(attacker, hit + 1, now + timings.intervalTicks() + timings.windowTicks());
        strike(attacker, clicked, ServerConfig.reaperHitShare(hit), STACKS_PER_COMBO_HIT, ServerConfig.reaperReachBlocks(),
                ServerConfig.reaperArcDegrees(), now);
        ScytheSwingSync.play(attacker, ScytheAnimations.forComboHit(hit), AttackSpeed.swingSpeedPercent(usual.intervalTicks(), interval));
        ServerLevel level = attacker.serverLevel();
        level.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(), ModSounds.REAPER_SWING.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
        level.sendParticles(comboSweep(attacker), attacker.getX(), attacker.getY(0.5), attacker.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
    }

    /** The slash of a combo hit: the arc the hit covers, at the reach it has, so the picture is the hit area. */
    public static BloodSweepOptions comboSweep(ServerPlayer attacker) {
        return new BloodSweepOptions(attacker.getYRot(), (float) ServerConfig.reaperReachBlocks(), (float) ServerConfig.reaperArcDegrees());
    }

    /** The slash of the charged attack: a whole circle out to the charged radius. */
    public static BloodSweepOptions reapSweep(ServerPlayer attacker) {
        return new BloodSweepOptions(attacker.getYRot(), (float) ServerConfig.reaperChargedRadiusBlocks(), (float) FULL_CIRCLE_DEGREES);
    }

    /** The charged attack: a full circle around the player for more damage, with two stacks on everything it hits. */
    public static void reap(ServerPlayer attacker, long now) {
        double radius = ServerConfig.reaperChargedRadiusBlocks();
        // The string starts again after a reap, so the next tap is the first hit rather than a stale third one.
        attacker.getData(ReaperAttachments.COMBO).reset();
        ComboHudSync.send(attacker, 0, 0);
        strike(attacker, null, ServerConfig.reaperChargedShare(), STACKS_PER_CHARGED_ATTACK, radius, FULL_CIRCLE_DEGREES, now);

        ScytheSwingSync.play(attacker, ScytheAnimations.REAP);
        ServerLevel level = attacker.serverLevel();
        level.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(), ModSounds.REAPER_REAP.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
        level.sendParticles(reapSweep(attacker), attacker.getX(), attacker.getY(0.5), attacker.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
    }

    /** Does a hit of {@code weaponPowerShare} times the attacker's Weapon Power, and the Deep Wounds stacks, to everything it reaches. */
    private static void strike(ServerPlayer attacker, @Nullable Entity clicked, double weaponPowerShare, int stacks, double reach,
            double arcDegrees, long now) {
        ServerLevel level = attacker.serverLevel();
        double weaponPower = PowerSources.weaponPower(attacker, ModClasses.CRIMSON_REAPER);
        double otherworldlyPower = PowerSources.of(attacker, ModClasses.CRIMSON_REAPER);
        double damage = weaponPowerShare * weaponPower;
        double critChance = attacker.getAttributeValue(ModAttributes.CRITICAL_CHANCE);
        double critDamage = attacker.getAttributeValue(ModAttributes.CRITICAL_DAMAGE);
        // The Infused Blade pick adds a separate Otherworldly Damage hit of half the Weapon Damage to every target the Weapon Damage hit landed on.
        boolean infused = ReaperPicks.isPicked(attacker, ReaperPicks.ATTACKS_LEVEL, PickOption.A);
        DamageSource bonusSource = infused ? ModDamageTypes.source(level, ModDamageTypes.OTHERWORLDLY_DAMAGE, attacker) : null;
        boolean critLanded = false;

        for (LivingEntity target : targets(attacker, clicked, reach, arcDegrees)) {
            // Rolled per target, so one swing can crit some of what it hits and not the rest.
            boolean critical = CriticalHit.isCritical(attacker.getRandom().nextDouble(), critChance);
            double dealt = critical ? CriticalHit.damage(damage, critDamage) : damage;
            boolean landed = target.hurt(ModDamageTypes.hit(level, ModDamageTypes.WEAPON_DAMAGE, attacker, critical, 0.0), (float) dealt);
            if (landed && critical) {
                CriticalHitSync.landed(attacker, target, !critLanded);
                critLanded = true;
            }
            if (landed && target.isAlive() && !target.getType().is(ModTags.BLOODLESS)) {
                DeepWounds.apply(attacker, target, stacks, now, weaponPower, otherworldlyPower);
            }
            // The bonus has no roll of its own: it is half of whatever the Weapon Damage hit was, crit or not.
            if (landed && infused && target.isAlive()) {
                target.hurt(bonusSource, (float) AttackPickMath.bonusDamage(dealt));
            }
        }
    }

    /** Everything alive in the arc, plus the one that was clicked. */
    private static Set<LivingEntity> targets(ServerPlayer attacker, @Nullable Entity clicked, double reach, double arcDegrees) {
        Vec3 eye = attacker.getEyePosition();
        Vec3 forward = Vec3.directionFromRotation(0, attacker.getYRot());

        Set<LivingEntity> hit = new LinkedHashSet<>();
        for (LivingEntity candidate : attacker.level().getEntitiesOfClass(LivingEntity.class,
                attacker.getBoundingBox().inflate(reach + 1.0), entity -> canBeHit(attacker, entity))) {
            boolean inReach = candidate.getBoundingBox().distanceToSqr(eye) <= reach * reach;
            boolean inArc = Arc.contains(forward.x, forward.z, candidate.getX() - attacker.getX(), candidate.getZ() - attacker.getZ(), arcDegrees);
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
