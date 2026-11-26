package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.stats.ModDamageTypes;
import java.util.UUID;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/**
 * The giant scythe of Verdict of the Blood God. It hovers over its target and follows them for the whole delay, and then
 * lands. If the target dies or is gone before that, it vanishes with nothing dealt and gives the cooldown back. It is
 * saved with the world and keeps going when its owner logs out.
 */
public class VerdictScytheEntity extends Entity {

    private static final double HOVER_BLOCKS = 6.0;
    private static final double LANDED_HEIGHT = 0.2;
    private static final int RING_INTERVAL_TICKS = 5;
    private static final int RING_PARTICLES = 12;
    private static final String OWNER_ID_KEY = "owner_id";
    private static final String TARGET_ID_KEY = "target_id";
    private static final String OP_KEY = "op_at_cast";
    private static final String TICKS_LEFT_KEY = "ticks_left";
    private static final String TOTAL_TICKS_KEY = "total_ticks";

    @Nullable
    private UUID ownerId;
    @Nullable
    private UUID targetId;
    private double opAtCast;
    private int ticksLeft;
    private int totalTicks = 1;

    public VerdictScytheEntity(EntityType<? extends VerdictScytheEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** {@code opAtCast} is stored now, so what happens to the owner's power during the delay does not matter. */
    public void start(ServerPlayer owner, LivingEntity target, double opAtCast, int delayTicks) {
        this.ownerId = owner.getUUID();
        this.targetId = target.getUUID();
        this.opAtCast = opAtCast;
        this.ticksLeft = delayTicks;
        this.totalTicks = Math.max(1, delayTicks);
        followTarget(target);
    }

    public int ticksLeft() {
        return ticksLeft;
    }

    public double opAtCast() {
        return opAtCast;
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel serverLevel && serverLevel.getServer() != null) {
            step(serverLevel, serverLevel.getServer().getPlayerList()::getPlayer);
        }
    }

    /**
     * One tick of the delay. {@code online} finds a player by id anywhere on the server, and is a parameter so tests can
     * use players that the server's list does not hold.
     */
    public void step(ServerLevel serverLevel, Function<UUID, ServerPlayer> online) {
        Entity found = targetId == null ? null : serverLevel.getEntity(targetId);
        if (!(found instanceof LivingEntity target) || !target.isAlive()) {
            // Dead, gone, in another dimension or disconnected: no damage, and the cooldown comes back.
            refundCooldown(online);
            discard();
            return;
        }
        ticksLeft--;
        followTarget(target);
        if (ticksLeft <= 0) {
            land(serverLevel, target, online);
            discard();
        } else if (ticksLeft % RING_INTERVAL_TICKS == 0) {
            drawRing(serverLevel, target);
        }
    }

    private void followTarget(LivingEntity target) {
        double height = LANDED_HEIGHT + HOVER_BLOCKS * Math.max(0, ticksLeft) / totalTicks;
        setPos(target.getX(), target.getY() + height, target.getZ());
    }

    private void land(ServerLevel serverLevel, LivingEntity target, Function<UUID, ServerPlayer> online) {
        // The missing health is read now, so a target that was hurt during the delay takes more.
        float damage = (float) VerdictMath.damage(opAtCast, ServerConfig.verdictOpShare(), target.getMaxHealth(), target.getHealth(),
                ServerConfig.verdictMissingHealthShare());
        // The owner is the cause only when they are around, so a landing that outlives them still hurts but credits nobody.
        ServerPlayer owner = ownerId == null ? null : online.apply(ownerId);
        DamageSource source = owner == null
                ? ModDamageTypes.source(serverLevel, ModDamageTypes.OTHERWORLDLY_DAMAGE)
                : ModDamageTypes.source(serverLevel, ModDamageTypes.OTHERWORLDLY_DAMAGE, owner);
        target.hurt(source, damage);
        serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0f, 0.8f);
        serverLevel.sendParticles(ParticleTypes.CRIMSON_SPORE, target.getX(), target.getY(0.5), target.getZ(), 40, 0.6, 0.6, 0.6, 0.0);
    }

    /** Only possible while the owner is around, because the cooldown is kept on the owner. */
    private void refundCooldown(Function<UUID, ServerPlayer> online) {
        ServerPlayer owner = ownerId == null ? null : online.apply(ownerId);
        if (owner != null) {
            owner.setData(ReaperAttachments.ABILITY_COOLDOWNS,
                    owner.getData(ReaperAttachments.ABILITY_COOLDOWNS).cleared(ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD));
        }
    }

    private void drawRing(ServerLevel serverLevel, LivingEntity target) {
        for (int index = 0; index < RING_PARTICLES; index++) {
            double angle = index * (2 * Math.PI / RING_PARTICLES);
            serverLevel.sendParticles(ParticleTypes.CRIMSON_SPORE, target.getX() + Math.cos(angle), target.getY() + 0.1,
                    target.getZ() + Math.sin(angle), 1, 0.0, 0.05, 0.0, 0.0);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        ownerId = tag.hasUUID(OWNER_ID_KEY) ? tag.getUUID(OWNER_ID_KEY) : null;
        targetId = tag.hasUUID(TARGET_ID_KEY) ? tag.getUUID(TARGET_ID_KEY) : null;
        opAtCast = tag.getDouble(OP_KEY);
        ticksLeft = tag.getInt(TICKS_LEFT_KEY);
        totalTicks = Math.max(1, tag.getInt(TOTAL_TICKS_KEY));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerId != null) {
            tag.putUUID(OWNER_ID_KEY, ownerId);
        }
        if (targetId != null) {
            tag.putUUID(TARGET_ID_KEY, targetId);
        }
        tag.putDouble(OP_KEY, opAtCast);
        tag.putInt(TICKS_LEFT_KEY, ticksLeft);
        tag.putInt(TOTAL_TICKS_KEY, totalTicks);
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
