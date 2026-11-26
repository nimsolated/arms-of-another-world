package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.stats.ModDamageTypes;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.scores.PlayerTeam;

/**
 * A flower planted by Crimson Flower. It waits out its fuse and then bursts for Otherworldly Damage around itself. It
 * keeps going when its owner logs out, dies or changes dimension, and it is saved with the world.
 */
public class CrimsonFlowerEntity extends Entity {

    private static final int TICKS_PER_SECOND = 20;
    private static final int RING_PARTICLES = 24;
    private static final String OWNER_ID_KEY = "owner_id";
    private static final String OWNER_NAME_KEY = "owner_name";
    private static final String OP_KEY = "op_at_planting";
    private static final String FUSE_KEY = "fuse_ticks";

    @Nullable
    private UUID ownerId;
    private String ownerName = "";
    private double opAtPlanting;
    private int fuseTicks;

    public CrimsonFlowerEntity(EntityType<? extends CrimsonFlowerEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** {@code opAtPlanting} is stored now and used at the burst, so what happens to the owner's power in between does not matter. */
    public void plant(Player owner, double opAtPlanting, int fuseTicks) {
        this.ownerId = owner.getUUID();
        this.ownerName = owner.getScoreboardName();
        this.opAtPlanting = opAtPlanting;
        this.fuseTicks = fuseTicks;
    }

    public int fuseTicks() {
        return fuseTicks;
    }

    public double opAtPlanting() {
        return opAtPlanting;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (fuseTicks > 0) {
            fuseTicks--;
        }
        if (fuseTicks <= 0) {
            burst(serverLevel);
            discard();
        } else if (fuseTicks % TICKS_PER_SECOND == 0) {
            drawRing(serverLevel);
        }
    }

    /** Hits everything alive in range with no regard for walls. Public so the burst can be tested without waiting out the fuse. */
    public void burst(ServerLevel serverLevel) {
        double radius = ServerConfig.crimsonFlowerBurstRadiusBlocks();
        float damage = (float) CrimsonFlowerMath.burstDamage(opAtPlanting, ServerConfig.crimsonFlowerDamageShare());
        // The owner is the cause only when they are around, so a burst that outlives them still hurts but credits nobody.
        Player owner = ownerId == null ? null : serverLevel.getPlayerByUUID(ownerId);
        DamageSource source = owner == null
                ? ModDamageTypes.source(serverLevel, ModDamageTypes.OTHERWORLDLY_DAMAGE)
                : ModDamageTypes.source(serverLevel, ModDamageTypes.OTHERWORLDLY_DAMAGE, owner);

        for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius),
                entity -> canBeHit(entity) && entity.getBoundingBox().distanceToSqr(position()) <= radius * radius)) {
            target.hurt(source, damage);
        }
        serverLevel.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0f, 1.2f);
        serverLevel.sendParticles(ParticleTypes.CRIMSON_SPORE, getX(), getY() + 0.5, getZ(), 60, radius / 3, 0.5, radius / 3, 0.0);
    }

    /** Never the owner, their team, their tamed pets or a spectator. */
    private boolean canBeHit(LivingEntity entity) {
        if (!entity.isAlive() || entity.isSpectator()) {
            return false;
        }
        if (ownerId != null && (ownerId.equals(entity.getUUID())
                || entity instanceof TamableAnimal pet && ownerId.equals(pet.getOwnerUUID()))) {
            return false;
        }
        PlayerTeam ownerTeam = ownerName.isEmpty() ? null : level().getScoreboard().getPlayersTeam(ownerName);
        return ownerTeam == null || ownerTeam != entity.getTeam();
    }

    private void drawRing(ServerLevel serverLevel) {
        double radius = ServerConfig.crimsonFlowerBurstRadiusBlocks();
        for (int index = 0; index < RING_PARTICLES; index++) {
            double angle = index * (2 * Math.PI / RING_PARTICLES);
            serverLevel.sendParticles(ParticleTypes.CRIMSON_SPORE, getX() + Math.cos(angle) * radius, getY() + 0.2,
                    getZ() + Math.sin(angle) * radius, 1, 0.0, 0.1, 0.0, 0.0);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        ownerId = tag.hasUUID(OWNER_ID_KEY) ? tag.getUUID(OWNER_ID_KEY) : null;
        ownerName = tag.getString(OWNER_NAME_KEY);
        opAtPlanting = tag.getDouble(OP_KEY);
        fuseTicks = tag.getInt(FUSE_KEY);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerId != null) {
            tag.putUUID(OWNER_ID_KEY, ownerId);
        }
        tag.putString(OWNER_NAME_KEY, ownerName);
        tag.putDouble(OP_KEY, opAtPlanting);
        tag.putInt(FUSE_KEY, fuseTicks);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return true;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }
}
