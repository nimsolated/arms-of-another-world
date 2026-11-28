package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.ModTags;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryPickService;
import io.github.nimsolated.armsofanotherworld.stats.ModDamageTypes;
import java.util.UUID;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The giant scythe of Verdict of the Blood God. It hovers over its target and follows them for the whole delay, and then
 * lands. If the target dies or is gone before that, it fades with nothing dealt and gives the cooldown back. It is
 * saved with the world and keeps going when its owner logs out. After it lands it stays a moment, stuck in the ground.
 */
public final class VerdictScytheEntity extends Entity implements GeoEntity {

    private static final double TRAIL_MIN_BLOCKS = 4.2;
    private static final double TRAIL_MAX_BLOCKS = 5.9;
    private static final int TRAIL_STEPS_PER_TICK = 3;
    private static final int TRAIL_EMBERS_PER_STEP = 2;
    private static final double AURA_REACH_BLOCKS = 1.6;
    private static final double SIGIL_MAX_BLOCKS = 2.6;
    private static final double SIGIL_MIN_BLOCKS = 0.8;
    private static final int SIGIL_EMBERS_WHILE_HOVERING = 10;
    private static final int SIGIL_EMBERS_WHILE_FALLING = 14;
    private static final int SPARKS_ON_THE_TARGET = 14;
    private static final int SPARKS_WHEN_IT_FADES = 8;
    private static final int EMBERS_IN_AN_IMPACT = 30;
    private static final int SPLASHES_IN_AN_IMPACT = 3;
    private static final String OWNER_ID_KEY = "owner_id";
    private static final String TARGET_ID_KEY = "target_id";
    private static final String OP_KEY = "op_at_cast";
    private static final String POWER_KEY = "power_at_cast";
    private static final String POWER_SHARE_KEY = "power_share";
    private static final String WEAPON_DAMAGE_KEY = "weapon_damage";
    private static final String MAX_STACKS_KEY = "max_stacks";
    private static final String MISSING_SHARE_KEY = "missing_share";
    private static final String COUNTS_KILLS_KEY = "counts_kills";
    private static final String TICKS_LEFT_KEY = "ticks_left";
    private static final String TOTAL_TICKS_KEY = "total_ticks";
    private static final String LANDED_KEY = "landed";
    private static final String LINGER_KEY = "linger_ticks";

    // What the client needs to draw the scythe: when it appeared and when it lands (world ticks), how long the delay is, and whether it
    // has landed. Where it is comes with the entity.
    private static final EntityDataAccessor<Long> STARTED_AT = SynchedEntityData.defineId(VerdictScytheEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> LANDS_AT = SynchedEntityData.defineId(VerdictScytheEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> TOTAL = SynchedEntityData.defineId(VerdictScytheEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> LANDED = SynchedEntityData.defineId(VerdictScytheEntity.class, EntityDataSerializers.BOOLEAN);

    private static final RawAnimation APPEAR_ANIMATION = RawAnimation.begin().thenPlay("appear");
    private static final RawAnimation HOVER_ANIMATION = RawAnimation.begin().thenLoop("hover");
    private static final RawAnimation FALL_ANIMATION = RawAnimation.begin().thenPlayAndHold("fall");
    private static final RawAnimation IMPACT_ANIMATION = RawAnimation.begin().thenPlayAndHold("impact");

    @Nullable
    private UUID ownerId;
    @Nullable
    private UUID targetId;
    private double powerAtCast;
    private double otherworldlyAtCast;
    private double powerShare;
    private boolean weaponDamage;
    private boolean maxStacks;
    /** The share of the target's missing health the landing adds, and whether a kill by the landing counts for the level 10 enhancement. Set on the server. */
    private double missingShare;
    private boolean countsKills;
    private int ticksLeft;
    private int totalTicks = 1;
    private int lingerTicks;
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

    public VerdictScytheEntity(EntityType<? extends VerdictScytheEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** A scythe with no picks: Otherworldly Damage from the Otherworldly Power, at the usual share. */
    public void start(ServerPlayer owner, LivingEntity target, double powerAtCast, int delayTicks) {
        start(owner, target, powerAtCast, powerAtCast, ServerConfig.verdictOpShare(), false, false, delayTicks);
    }

    /**
     * The power, the share and the picks are stored now, so what happens to the owner's power or picks during the delay does not matter.
     *
     * @param powerAtCast Otherworldly Power, or Weapon Power for a {@code weaponDamage} landing
     * @param otherworldlyAtCast the Otherworldly Power of the cast, which the Deep Wounds stacks store with the Infected Wounds pick
     * @param weaponDamage the landing is Weapon Damage with no knockback (the Objective Verdict pick)
     * @param maxStacks the landing fills the target with Deep Wounds stacks if it survives (the Objective Verdict pick)
     */
    public void start(ServerPlayer owner, LivingEntity target, double powerAtCast, double otherworldlyAtCast, double powerShare, boolean weaponDamage, boolean maxStacks,
            int delayTicks) {
        this.ownerId = owner.getUUID();
        this.targetId = target.getUUID();
        this.powerAtCast = powerAtCast;
        this.otherworldlyAtCast = otherworldlyAtCast;
        this.powerShare = powerShare;
        this.weaponDamage = weaponDamage;
        this.maxStacks = maxStacks;
        this.missingShare = ServerConfig.verdictMissingHealthShare();
        this.ticksLeft = delayTicks;
        this.totalTicks = Math.max(1, delayTicks);
        long now = level().getGameTime();
        entityData.set(STARTED_AT, now);
        entityData.set(LANDS_AT, now + delayTicks);
        entityData.set(TOTAL, totalTicks);
        faceTheOwner(owner, target);
        followTarget(target);
    }

    /** Turned so that the blade points toward the Reaper and the scythe winds up behind the target, on the far side from them. */
    private void faceTheOwner(ServerPlayer owner, LivingEntity target) {
        float yaw = (float) (Mth.atan2(-(owner.getX() - target.getX()), owner.getZ() - target.getZ()) * 180.0 / Math.PI);
        setYRot(yaw);
        yRotO = yaw;
    }

    /**
     * The level 10 enhancement, stored at the cast: the landing adds this share of the missing health (grown by the kills the Verdict has made), and
     * a target the landing itself kills adds to the count. A target that dies before the landing never gets this far.
     */
    public void rememberCapstone(double missingShare) {
        this.missingShare = missingShare;
        this.countsKills = true;
    }

    public double missingShare() {
        return missingShare;
    }

    public boolean countsKills() {
        return countsKills;
    }

    public int ticksLeft() {
        return ticksLeft;
    }

    public double powerAtCast() {
        return powerAtCast;
    }

    public boolean isWeaponDamage() {
        return weaponDamage;
    }

    public boolean fillsWithStacks() {
        return maxStacks;
    }

    /** The world tick the scythe lands on, as the clients are told. */
    public long landsAtTick() {
        return entityData.get(LANDS_AT);
    }

    public boolean isLanded() {
        return entityData.get(LANDED);
    }

    /** How many more ticks a landed scythe stays before it is removed. */
    public int lingerTicks() {
        return lingerTicks;
    }

    public VerdictPhase phase() {
        return VerdictPhase.of(level().getGameTime(), entityData.get(STARTED_AT), entityData.get(LANDS_AT), entityData.get(LANDED));
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel serverLevel && serverLevel.getServer() != null) {
            step(serverLevel, serverLevel.getServer().getPlayerList()::getPlayer);
        } else if (level().isClientSide) {
            drawTheSigil();
            drawTheSlash();
            drawTheAura();
        }
    }

    /**
     * One tick of the delay. {@code online} finds a player by id anywhere on the server, and is a parameter so tests can
     * use players that the server's list does not hold.
     */
    public void step(ServerLevel serverLevel, Function<UUID, ServerPlayer> online) {
        if (isLanded()) {
            if (--lingerTicks <= 0) {
                discard();
            }
            return;
        }
        Entity found = targetId == null ? null : serverLevel.getEntity(targetId);
        if (!(found instanceof LivingEntity target) || !target.isAlive()) {
            // Dead, gone, in another dimension or disconnected: no damage, and the cooldown comes back.
            refundCooldown(online);
            releaseThePose(online);
            fade(serverLevel);
            discard();
            return;
        }
        ticksLeft--;
        followTarget(target);
        if (ticksLeft <= 0) {
            land(serverLevel, target, online);
        } else if (ticksLeft == VerdictPhase.FALL_TICKS) {
            serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.VERDICT_FALL.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
        }
    }

    private void followTarget(LivingEntity target) {
        setPos(target.getX(), target.getY() + VerdictMath.LANDED_BLOCKS, target.getZ());
    }

    private void land(ServerLevel serverLevel, LivingEntity target, Function<UUID, ServerPlayer> online) {
        entityData.set(LANDED, true);
        lingerTicks = VerdictPhase.LINGER_TICKS;
        releaseThePose(online);
        // The missing health is read now, so a target that was hurt during the delay takes more.
        float damage = (float) VerdictMath.damage(powerAtCast, powerShare, target.getMaxHealth(), target.getHealth(), missingShare);
        // The owner is the cause only when they are around, so a landing that outlives them still hurts but credits nobody.
        ServerPlayer owner = ownerId == null ? null : online.apply(ownerId);
        var damageType = weaponDamage ? ModDamageTypes.VERDICT_DAMAGE : ModDamageTypes.OTHERWORLDLY_DAMAGE;
        DamageSource source = owner == null
                ? ModDamageTypes.source(serverLevel, damageType)
                : ModDamageTypes.source(serverLevel, damageType, owner);
        boolean landed = target.hurt(source, damage);
        // The same rule as the attack button: a bloodless target is hurt but does not bleed, and one that died has nothing to bleed. No owner, no stacks.
        if (maxStacks && landed && owner != null && target.isAlive() && !target.getType().is(ModTags.BLOODLESS)) {
            DeepWounds.apply(owner, target, DeepWounds.maxStacks(owner), serverLevel.getGameTime(), powerAtCast, otherworldlyAtCast);
        }
        // Only a kill by the landing counts: the scythe never lands on a target that died before it, so those cannot be farmed.
        if (countsKills && landed && owner != null && !target.isAlive()) {
            MasteryPickService.addCounter(owner, ModClasses.CRIMSON_REAPER, ReaperPicks.COUNTER_VERDICT_KILLS, 1);
        }
        serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.VERDICT_IMPACT.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
        serverLevel.sendParticles(ModParticles.OTHERWORLD_SPARK.get(), target.getX(), target.getY(0.6), target.getZ(), SPARKS_ON_THE_TARGET,
                target.getBbWidth() * 0.45, target.getBbHeight() * 0.4, target.getBbWidth() * 0.45, 0.05);
    }

    /** Only possible while the owner is around, because the cooldown is kept on the owner. */
    private void refundCooldown(Function<UUID, ServerPlayer> online) {
        ServerPlayer owner = ownerId == null ? null : online.apply(ownerId);
        if (owner != null) {
            owner.setData(ReaperAttachments.ABILITY_COOLDOWNS,
                    owner.getData(ReaperAttachments.ABILITY_COOLDOWNS).cleared(ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD));
        }
    }

    /** The owner's scythe was held up for the verdict, and is let down when the verdict is over. */
    private void releaseThePose(Function<UUID, ServerPlayer> online) {
        ServerPlayer owner = ownerId == null ? null : online.apply(ownerId);
        if (owner != null) {
            ScytheSwingSync.stop(owner);
        }
    }

    /** The scythe goes without landing: a soft exhale and a few sparks where it was. */
    private void fade(ServerLevel serverLevel) {
        serverLevel.playSound(null, getX(), getY(), getZ(), ModSounds.CRIMSON_PACT_END.get(), SoundSource.PLAYERS, 0.8f, 0.7f);
        serverLevel.sendParticles(ModParticles.OTHERWORLD_SPARK.get(), getX(), getY() + 1.0, getZ(), SPARKS_WHEN_IT_FADES, 1.0, 1.5, 1.0, 0.03);
    }

    /**
     * The sigil on the ground around the target, which tightens as the scythe comes down: crimson embers on a ring, and four teal motes
     * that turn around it. Client side only.
     */
    private void drawTheSigil() {
        VerdictPhase phase = phase();
        if (phase == VerdictPhase.IMPACT) {
            return;
        }
        long now = level().getGameTime();
        long left = Math.max(0, entityData.get(LANDS_AT) - now);
        int total = Math.max(1, entityData.get(TOTAL));
        double ground = getY() - VerdictMath.LANDED_BLOCKS;
        double radius = SIGIL_MIN_BLOCKS + (SIGIL_MAX_BLOCKS - SIGIL_MIN_BLOCKS) * Math.min(1.0, left / (double) total);
        boolean falling = phase == VerdictPhase.FALL;
        if (falling || now % 2 == 0) {
            for (int ember = 0; ember < (falling ? SIGIL_EMBERS_WHILE_FALLING : SIGIL_EMBERS_WHILE_HOVERING); ember++) {
                double angle = random.nextDouble() * 2 * Math.PI;
                level().addParticle(ModParticles.FLOWER_EMBER.get(), getX() + Math.cos(angle) * radius, ground + 0.1, getZ() + Math.sin(angle) * radius,
                        0.0, 0.03, 0.0);
            }
        }
        if (now % 10 == 0) {
            for (int point = 0; point < 4; point++) {
                double angle = point * Math.PI / 2 + left * 0.05;
                level().addParticle(ModParticles.OTHERWORLD_SPARK.get(), getX() + Math.cos(angle) * radius, ground + 0.2, getZ() + Math.sin(angle) * radius,
                        0.0, 0.05, 0.0);
            }
        }
    }

    /**
     * The trail of the slash: embers and a few teal motes laid along the arc the blade sweeps, between where it was a tick ago and where it
     * is now, so the cut is a crescent in the air. Client side only.
     */
    private void drawTheSlash() {
        if (phase() != VerdictPhase.FALL) {
            return;
        }
        double ticksLeft = Math.max(0, entityData.get(LANDS_AT) - level().getGameTime());
        double yaw = Math.toRadians(getYRot());
        // Behind the target is away from the way the entity faces, which is toward the Reaper.
        double backX = Math.sin(yaw);
        double backZ = -Math.cos(yaw);
        double pivotY = getY() - VerdictMath.LANDED_BLOCKS + VerdictMath.PIVOT_BLOCKS;
        for (int step = 0; step < TRAIL_STEPS_PER_TICK; step++) {
            double degrees = VerdictMath.swingDegrees(ticksLeft + 1.0 - (step + random.nextDouble()) / TRAIL_STEPS_PER_TICK);
            double radians = Math.toRadians(degrees);
            for (int ember = 0; ember < TRAIL_EMBERS_PER_STEP; ember++) {
                double reach = TRAIL_MIN_BLOCKS + random.nextDouble() * (TRAIL_MAX_BLOCKS - TRAIL_MIN_BLOCKS);
                double along = Math.sin(radians) * reach;
                level().addParticle(step == 0 && ember == 0 ? ModParticles.OTHERWORLD_SPARK.get() : ModParticles.FLOWER_EMBER.get(),
                        getX() + backX * along, pivotY - Math.cos(radians) * reach, getZ() + backZ * along, 0.0, 0.0, 0.0);
            }
        }
    }

    /** A dark mist that gathers on the target and thickens as the scythe comes, with a few teal glints in it. Client side only. */
    private void drawTheAura() {
        VerdictPhase phase = phase();
        if (phase == VerdictPhase.IMPACT) {
            return;
        }
        LivingEntity target = nearestLivingEntityOnTheSpot();
        if (target == null) {
            return;
        }
        long left = Math.max(0, entityData.get(LANDS_AT) - level().getGameTime());
        int total = Math.max(1, entityData.get(TOTAL));
        double progress = 1.0 - Math.min(1.0, left / (double) total);
        int puffs = 1 + (int) Math.round(progress * 3) + (phase == VerdictPhase.FALL ? 1 : 0);
        double width = Math.max(0.6, target.getBbWidth());
        for (int puff = 0; puff < puffs; puff++) {
            level().addParticle(ModParticles.DARK_MIST.get(), target.getX() + (random.nextDouble() - 0.5) * width * 1.4,
                    target.getY() + random.nextDouble() * target.getBbHeight(), target.getZ() + (random.nextDouble() - 0.5) * width * 1.4,
                    0.0, 0.02, 0.0);
        }
    }

    /** The living thing the scythe is over: the nearest one to it on the ground that is not the scythe. */
    @Nullable
    private LivingEntity nearestLivingEntityOnTheSpot() {
        AABB around = new AABB(getX(), getY() - 1.0, getZ(), getX(), getY() + 3.0, getZ()).inflate(AURA_REACH_BLOCKS, 0.0, AURA_REACH_BLOCKS);
        LivingEntity nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (LivingEntity candidate : level().getEntitiesOfClass(LivingEntity.class, around)) {
            double distance = candidate.distanceToSqr(getX(), candidate.getY(), getZ());
            if (distance < nearestDistance) {
                nearest = candidate;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    /** On the client, a landing shows as a shockwave over the ground, a splash of blood and a shower of embers the moment the server says it has landed. */
    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (LANDED.equals(accessor) && level().isClientSide && isLanded()) {
            double ground = getY() - VerdictMath.LANDED_BLOCKS;
            level().addParticle(ModParticles.VERDICT_SHOCKWAVE.get(), getX(), ground + 0.15, getZ(), 0.0, 0.0, 0.0);
            for (int splash = 0; splash < SPLASHES_IN_AN_IMPACT; splash++) {
                level().addParticle(ModParticles.FLOWER_SPLASH.get(), getX() + (random.nextDouble() - 0.5) * 2.0, ground + 0.8, getZ() + (random.nextDouble() - 0.5) * 2.0,
                        0.0, 0.0, 0.0);
            }
            for (int ember = 0; ember < EMBERS_IN_AN_IMPACT; ember++) {
                double angle = random.nextDouble() * 2 * Math.PI;
                double outward = 0.15 + random.nextDouble() * 0.2;
                level().addParticle(ModParticles.FLOWER_EMBER.get(), getX(), ground + 0.2, getZ(), Math.cos(angle) * outward, 0.1 + random.nextDouble() * 0.2,
                        Math.sin(angle) * outward);
            }
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "phase", 2, state -> state.setAndContinue(switch (phase()) {
            case APPEAR -> APPEAR_ANIMATION;
            case HOVER -> HOVER_ANIMATION;
            case FALL -> FALL_ANIMATION;
            case IMPACT -> IMPACT_ANIMATION;
        })));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    /** The scythe is about six blocks long and hangs above where the entity is, so it must not be dropped from view when only its tip is off the screen. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(4.0, 0.0, 4.0).expandTowards(0.0, 8.0, 0.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STARTED_AT, 0L);
        builder.define(LANDS_AT, 0L);
        builder.define(TOTAL, 1);
        builder.define(LANDED, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        ownerId = tag.hasUUID(OWNER_ID_KEY) ? tag.getUUID(OWNER_ID_KEY) : null;
        targetId = tag.hasUUID(TARGET_ID_KEY) ? tag.getUUID(TARGET_ID_KEY) : null;
        // A scythe saved before the picks existed stored its Otherworldly Power under the old key and used the usual share.
        powerAtCast = tag.contains(POWER_KEY) ? tag.getDouble(POWER_KEY) : tag.getDouble(OP_KEY);
        otherworldlyAtCast = tag.contains(OP_KEY) ? tag.getDouble(OP_KEY) : powerAtCast;
        powerShare = tag.contains(POWER_SHARE_KEY) ? tag.getDouble(POWER_SHARE_KEY) : ServerConfig.verdictOpShare();
        weaponDamage = tag.getBoolean(WEAPON_DAMAGE_KEY);
        maxStacks = tag.getBoolean(MAX_STACKS_KEY);
        missingShare = tag.contains(MISSING_SHARE_KEY) ? tag.getDouble(MISSING_SHARE_KEY) : ServerConfig.verdictMissingHealthShare();
        countsKills = tag.getBoolean(COUNTS_KILLS_KEY);
        ticksLeft = tag.getInt(TICKS_LEFT_KEY);
        totalTicks = Math.max(1, tag.getInt(TOTAL_TICKS_KEY));
        lingerTicks = tag.getInt(LINGER_KEY);
        // Not told to replay the appearing, so a scythe that was saved while hovering is simply there when it loads.
        long now = level().getGameTime();
        entityData.set(STARTED_AT, now - VerdictPhase.APPEAR_TICKS);
        entityData.set(LANDS_AT, now + ticksLeft);
        entityData.set(TOTAL, totalTicks);
        entityData.set(LANDED, tag.getBoolean(LANDED_KEY));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerId != null) {
            tag.putUUID(OWNER_ID_KEY, ownerId);
        }
        if (targetId != null) {
            tag.putUUID(TARGET_ID_KEY, targetId);
        }
        tag.putDouble(POWER_KEY, powerAtCast);
        tag.putDouble(OP_KEY, otherworldlyAtCast);
        tag.putDouble(POWER_SHARE_KEY, powerShare);
        tag.putDouble(MISSING_SHARE_KEY, missingShare);
        tag.putBoolean(COUNTS_KILLS_KEY, countsKills);
        tag.putBoolean(WEAPON_DAMAGE_KEY, weaponDamage);
        tag.putBoolean(MAX_STACKS_KEY, maxStacks);
        tag.putInt(TICKS_LEFT_KEY, ticksLeft);
        tag.putInt(TOTAL_TICKS_KEY, totalTicks);
        tag.putBoolean(LANDED_KEY, isLanded());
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
