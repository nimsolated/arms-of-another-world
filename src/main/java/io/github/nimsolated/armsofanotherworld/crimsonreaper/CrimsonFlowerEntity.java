package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.ModTags;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.stats.ModAttributes;
import io.github.nimsolated.armsofanotherworld.stats.TimedAttributeBoosts;
import io.github.nimsolated.armsofanotherworld.stats.ModDamageTypes;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.scores.PlayerTeam;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A flower planted by Crimson Flower. It waits out its fuse and then bursts for Otherworldly Damage around itself. It
 * keeps going when its owner logs out, dies or changes dimension, and it is saved with the world.
 */
public final class CrimsonFlowerEntity extends Entity implements GeoEntity {

    /** The most targets that get a burst of sparks, so a crowd does not flood the network with particles. */
    private static final int MOST_SPARKED_TARGETS = 20;
    private static final int SPARKS_PER_TARGET = 9;
    /** How far around a target the sparks spread, as a share of its width. */
    private static final double SPARK_SPREAD = 0.45;
    private static final int RING_EMBERS_WHILE_WAITING = 8;
    private static final int RING_EMBERS_WHILE_ARMING = 14;
    private static final int TICKS_BETWEEN_RINGS_WHILE_WAITING = 6;
    private static final int TICKS_BETWEEN_RINGS_WHILE_ARMING = 2;
    private static final int PETALS_IN_A_BURST = 36;

    // What the client needs to draw the flower: when it was planted and when it bursts (world ticks), how far the burst reaches, and
    // whether it has burst. The fuse itself stays on the server.
    private static final EntityDataAccessor<Long> PLANTED_AT = SynchedEntityData.defineId(CrimsonFlowerEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> BURST_AT = SynchedEntityData.defineId(CrimsonFlowerEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(CrimsonFlowerEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> BURSTING = SynchedEntityData.defineId(CrimsonFlowerEntity.class, EntityDataSerializers.BOOLEAN);

    private static final RawAnimation SPROUT_ANIMATION = RawAnimation.begin().thenPlay("sprout");
    private static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ARMING_ANIMATION = RawAnimation.begin().thenLoop("arming");
    private static final RawAnimation BURST_ANIMATION = RawAnimation.begin().thenPlayAndHold("burst");

    private static final String BURSTING_KEY = "bursting";
    private static final String LINGER_KEY = "linger_ticks";
    private static final String OWNER_ID_KEY = "owner_id";
    private static final String OWNER_NAME_KEY = "owner_name";
    private static final String OP_KEY = "op_at_planting";
    private static final String FUSE_KEY = "fuse_ticks";
    private static final String RADIUS_KEY = "radius_blocks";
    private static final String STACKS_BY_DISTANCE_KEY = "stacks_by_distance";
    private static final String WEAPON_POWER_KEY = "wp_at_planting";
    private static final String GRANTS_GUARD_KEY = "grants_guard";

    @Nullable
    private UUID ownerId;
    private String ownerName = "";
    private double opAtPlanting;
    private double weaponPowerAtPlanting;
    /** Set at planting or from the save, on the server: a client's copy never reads the server's settings, which it may not have. */
    private double radius;
    private boolean stacksByDistance;
    private boolean grantsGuard;
    private int fuseTicks;
    private int lingerTicks;
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

    public CrimsonFlowerEntity(EntityType<? extends CrimsonFlowerEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** A flower with no picks: the usual radius and no stacks. */
    public void plant(Player owner, double opAtPlanting, int fuseTicks) {
        plant(owner, opAtPlanting, 0.0, fuseTicks, ServerConfig.crimsonFlowerBurstRadiusBlocks(), false);
    }

    /**
     * The powers, the radius and the pick are stored now and used at the burst, so what happens to the owner's power or picks in between does
     * not matter. The Weapon Power is for the Deep Wounds stacks that the Sharpened Petals pick makes.
     */
    public void plant(Player owner, double opAtPlanting, double weaponPowerAtPlanting, int fuseTicks, double radiusBlocks, boolean stacksByDistance) {
        plant(owner, opAtPlanting, weaponPowerAtPlanting, fuseTicks, radiusBlocks, stacksByDistance, false);
    }

    /** {@code grantsGuard} is the level 10 enhancement: the owner inside the burst gets resistance for a while. */
    public void plant(Player owner, double opAtPlanting, double weaponPowerAtPlanting, int fuseTicks, double radiusBlocks, boolean stacksByDistance,
            boolean grantsGuard) {
        this.grantsGuard = grantsGuard;
        this.ownerId = owner.getUUID();
        this.ownerName = owner.getScoreboardName();
        this.opAtPlanting = opAtPlanting;
        this.weaponPowerAtPlanting = weaponPowerAtPlanting;
        this.fuseTicks = fuseTicks;
        this.radius = radiusBlocks;
        this.stacksByDistance = stacksByDistance;
        long now = level().getGameTime();
        entityData.set(PLANTED_AT, now);
        entityData.set(BURST_AT, now + fuseTicks);
        entityData.set(RADIUS, (float) radiusBlocks);
    }

    public boolean grantsGuard() {
        return grantsGuard;
    }

    public boolean stacksByDistance() {
        return stacksByDistance;
    }

    public double weaponPowerAtPlanting() {
        return weaponPowerAtPlanting;
    }

    /** The world tick the burst happens at, as the clients are told. */
    public long burstAtTick() {
        return entityData.get(BURST_AT);
    }

    public float radiusBlocks() {
        return entityData.get(RADIUS);
    }

    public boolean isBursting() {
        return entityData.get(BURSTING);
    }

    /** How many more ticks a burst flower stays before it is removed. */
    public int lingerTicks() {
        return lingerTicks;
    }

    public FlowerPhase phase() {
        return FlowerPhase.of(level().getGameTime(), entityData.get(PLANTED_AT), entityData.get(BURST_AT), entityData.get(BURSTING));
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
            drawTheRing();
            return;
        }
        if (isBursting()) {
            if (--lingerTicks <= 0) {
                discard();
            }
            return;
        }
        if (fuseTicks > 0) {
            fuseTicks--;
        }
        if (fuseTicks <= 0) {
            burst(serverLevel);
        } else if (fuseTicks == FlowerPhase.ARMING_TICKS) {
            serverLevel.playSound(null, getX(), getY(), getZ(), ModSounds.CRIMSON_FLOWER_ARM.get(), SoundSource.PLAYERS, 0.9f, 1.0f);
        }
    }

    /** The ring on the ground at the burst's reach, dim while the fuse runs and busy in the last second. Client side only. */
    private void drawTheRing() {
        FlowerPhase phase = phase();
        if (phase == FlowerPhase.BURST) {
            return;
        }
        boolean arming = phase == FlowerPhase.ARMING;
        if (level().getGameTime() % (arming ? TICKS_BETWEEN_RINGS_WHILE_ARMING : TICKS_BETWEEN_RINGS_WHILE_WAITING) != 0) {
            return;
        }
        double radius = radiusBlocks();
        for (int ember = 0; ember < (arming ? RING_EMBERS_WHILE_ARMING : RING_EMBERS_WHILE_WAITING); ember++) {
            double angle = random.nextDouble() * 2 * Math.PI;
            level().addParticle(ModParticles.FLOWER_EMBER.get(), getX() + Math.cos(angle) * radius, getY() + 0.1, getZ() + Math.sin(angle) * radius,
                    0.0, 0.03, 0.0);
        }
    }

    /** On the client, a burst shows as a shower of petals and a splash of blood the moment the server says the flower has burst. */
    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (BURSTING.equals(accessor) && level().isClientSide && isBursting()) {
            for (int petal = 0; petal < PETALS_IN_A_BURST; petal++) {
                double angle = random.nextDouble() * 2 * Math.PI;
                double outward = 0.12 + random.nextDouble() * 0.375;
                level().addParticle(ModParticles.FLOWER_PETAL.get(), getX(), getY() + 0.4, getZ(), Math.cos(angle) * outward,
                        0.15 + random.nextDouble() * 0.3, Math.sin(angle) * outward);
            }
            level().addParticle(ModParticles.FLOWER_SPLASH.get(), getX(), getY() + 0.9, getZ(), 0.0, 0.0, 0.0);
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "phase", 3, state -> state.setAndContinue(switch (phase()) {
            case SPROUT -> SPROUT_ANIMATION;
            case IDLE -> IDLE_ANIMATION;
            case ARMING -> ARMING_ANIMATION;
            case BURST -> BURST_ANIMATION;
        })));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    /** Hits everything alive in range with no regard for walls. Public so the burst can be tested without waiting out the fuse. */
    public void burst(ServerLevel serverLevel) {
        burst(serverLevel, id -> serverLevel.getServer().getPlayerList().getPlayer(id));
    }

    /** {@code online} finds the owner by id anywhere on the server, for the Deep Wounds stacks, and is a parameter so tests can use players the server's list does not hold. */
    public void burst(ServerLevel serverLevel, Function<UUID, ServerPlayer> online) {
        if (isBursting()) {
            return;
        }
        entityData.set(BURSTING, true);
        lingerTicks = FlowerPhase.LINGER_TICKS;
        float damage = (float) CrimsonFlowerMath.burstDamage(opAtPlanting, ServerConfig.crimsonFlowerDamageShare());
        // The owner is the cause only when they are around, so a burst that outlives them still hurts but credits nobody.
        Player owner = ownerId == null ? null : serverLevel.getPlayerByUUID(ownerId);
        DamageSource source = owner == null
                ? ModDamageTypes.source(serverLevel, ModDamageTypes.OTHERWORLDLY_DAMAGE)
                : ModDamageTypes.source(serverLevel, ModDamageTypes.OTHERWORLDLY_DAMAGE, owner);

        int sparked = 0;
        for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius),
                entity -> canBeHit(entity) && entity.getBoundingBox().distanceToSqr(position()) <= radius * radius)) {
            boolean landed = target.hurt(source, damage);
            // The same rule as the attack button: a bloodless target is hurt but does not bleed. An owner who is not around gives no stacks.
            ServerPlayer stackOwner = ownerId == null ? null : online.apply(ownerId);
            if (stacksByDistance && landed && stackOwner != null && target.isAlive() && !target.getType().is(ModTags.BLOODLESS)) {
                double distance = Math.sqrt(target.getBoundingBox().distanceToSqr(position()));
                DeepWounds.apply(stackOwner, target, CrimsonFlowerMath.stacksAt(distance, radius), serverLevel.getGameTime(), weaponPowerAtPlanting, opAtPlanting);
            }
            if (sparked++ < MOST_SPARKED_TARGETS) {
                serverLevel.sendParticles(ModParticles.OTHERWORLD_SPARK.get(), target.getX(), target.getY(0.6), target.getZ(), SPARKS_PER_TARGET,
                        target.getBbWidth() * SPARK_SPREAD, target.getBbHeight() * SPARK_SPREAD * 0.8, target.getBbWidth() * SPARK_SPREAD, 0.04);
            }
        }
        // The level 10 enhancement: the owner, if the burst reaches them, takes nothing (it never hurts them) and gets resistance for a while.
        if (grantsGuard && ownerId != null) {
            ServerPlayer guarded = online.apply(ownerId);
            if (guarded != null && guarded.isAlive() && !guarded.isSpectator() && guarded.level() == serverLevel
                    && guarded.getBoundingBox().distanceToSqr(position()) <= radius * radius) {
                TimedAttributeBoosts.grant(guarded, ReaperPicks.FLOWER_GUARD_ID, Map.of(ModAttributes.WEAPON_RESISTANCE, CrimsonFlowerMath.GUARD_RESISTANCE,
                        ModAttributes.OTHERWORLDLY_RESISTANCE, CrimsonFlowerMath.GUARD_RESISTANCE), CrimsonFlowerMath.GUARD_TICKS, serverLevel.getGameTime());
            }
        }
        serverLevel.playSound(null, getX(), getY(), getZ(), ModSounds.CRIMSON_FLOWER_BURST.get(), SoundSource.PLAYERS, 1.0f, 0.95f + random.nextFloat() * 0.1f);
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

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(PLANTED_AT, 0L);
        builder.define(BURST_AT, 0L);
        builder.define(RADIUS, 0.0f);
        builder.define(BURSTING, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        ownerId = tag.hasUUID(OWNER_ID_KEY) ? tag.getUUID(OWNER_ID_KEY) : null;
        ownerName = tag.getString(OWNER_NAME_KEY);
        opAtPlanting = tag.getDouble(OP_KEY);
        weaponPowerAtPlanting = tag.getDouble(WEAPON_POWER_KEY);
        // A flower saved before the picks existed has no radius of its own.
        radius = tag.contains(RADIUS_KEY) ? tag.getDouble(RADIUS_KEY) : ServerConfig.crimsonFlowerBurstRadiusBlocks();
        stacksByDistance = tag.getBoolean(STACKS_BY_DISTANCE_KEY);
        grantsGuard = tag.getBoolean(GRANTS_GUARD_KEY);
        fuseTicks = tag.getInt(FUSE_KEY);
        lingerTicks = tag.getInt(LINGER_KEY);
        // Not told to replay the sprout, so a flower that was saved while waiting is simply there when it loads.
        long now = level().getGameTime();
        entityData.set(PLANTED_AT, now - FlowerPhase.SPROUT_TICKS);
        entityData.set(BURST_AT, now + fuseTicks);
        entityData.set(RADIUS, (float) radius);
        entityData.set(BURSTING, tag.getBoolean(BURSTING_KEY));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerId != null) {
            tag.putUUID(OWNER_ID_KEY, ownerId);
        }
        tag.putString(OWNER_NAME_KEY, ownerName);
        tag.putDouble(OP_KEY, opAtPlanting);
        tag.putDouble(WEAPON_POWER_KEY, weaponPowerAtPlanting);
        tag.putDouble(RADIUS_KEY, radius);
        tag.putBoolean(STACKS_BY_DISTANCE_KEY, stacksByDistance);
        tag.putBoolean(GRANTS_GUARD_KEY, grantsGuard);
        tag.putInt(FUSE_KEY, fuseTicks);
        tag.putBoolean(BURSTING_KEY, isBursting());
        tag.putInt(LINGER_KEY, lingerTicks);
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
