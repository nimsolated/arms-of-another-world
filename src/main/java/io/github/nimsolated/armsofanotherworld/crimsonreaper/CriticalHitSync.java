package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/** What the players near a critical hit see and hear: a burst on every target it lands on, and one hard hit sound per swing. */
public final class CriticalHitSync {

    private static final int SPARKS = 14;
    private static final double SPARK_SPREAD_BLOCKS = 0.3;
    private static final double SPARK_SPEED = 0.5;
    /** Where on the target's height the burst is: the chest, so it is not hidden in the ground or above a small mob. */
    private static final double BURST_HEIGHT_SHARE = 0.6;

    /** Hears what is announced, before it is sent. For tests, which have no client to receive it. */
    public interface Observer {
        void landed(ServerPlayer attacker, LivingEntity target, boolean withSound);
    }

    private static final Observer SILENT = (attacker, target, withSound) -> {
    };
    private static volatile Observer observer = SILENT;

    private CriticalHitSync() {
    }

    /** For tests only: listens to what is announced. Always put it back with {@link #stopObserving()}. */
    public static void observe(Observer replacement) {
        observer = replacement;
    }

    public static void stopObserving() {
        observer = SILENT;
    }

    /**
     * A critical hit landed on {@code target}. Only the first crit of a swing plays the sound ({@code withSound}), since several at
     * once would only sound louder, not harder.
     */
    public static void landed(ServerPlayer attacker, LivingEntity target, boolean withSound) {
        observer.landed(attacker, target, withSound);
        ServerLevel level = attacker.serverLevel();
        double y = target.getY(BURST_HEIGHT_SHARE);
        level.sendParticles(ModParticles.CRITICAL_BURST.get(), target.getX(), y, target.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(ParticleTypes.CRIT, target.getX(), y, target.getZ(), SPARKS, SPARK_SPREAD_BLOCKS, SPARK_SPREAD_BLOCKS,
                SPARK_SPREAD_BLOCKS, SPARK_SPEED);
        if (withSound) {
            level.playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.CRITICAL_HIT.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
        }
    }
}
