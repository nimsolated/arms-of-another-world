package io.github.nimsolated.armsofanotherworld.stats;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * What the players near an attacker see when Life Steal or Otherworldly Vamp heals them: a burst of dust around their body in the
 * color of the damage it healed from, bigger for a bigger heal. One burst a tick for each stat, so a sweep that heals from five
 * targets at once does not show five.
 */
public final class HealEffects {

    public enum Kind {
        LIFE_STEAL(DamageNumberKind.WEAPON), OTHERWORLDLY_VAMP(DamageNumberKind.OTHERWORLDLY);

        private final DustParticleOptions dust;

        Kind(DamageNumberKind color) {
            this.dust = new DustParticleOptions(Vec3.fromRGB24(color.rgb()).toVector3f(), DUST_SCALE);
        }
    }

    /** Hears what is shown, before it is sent. For tests, which have no client to receive it. */
    public interface Observer {
        void shown(LivingEntity healed, Kind kind, int particles);
    }

    private static final float DUST_SCALE = 1.0f;
    private static final double PARTICLES_PER_HEALTH = 2.0;
    private static final int MIN_PARTICLES = 2;
    private static final int MAX_PARTICLES = 12;
    /** Around the body, from the waist to the shoulders. */
    private static final double HEIGHT_SHARE = 0.5;
    private static final double SPREAD_SIDEWAYS = 0.35;
    private static final double SPREAD_UPWARDS = 0.3;

    private static final Observer SILENT = (healed, kind, particles) -> {
    };
    private static volatile Observer observer = SILENT;
    /** The game tick each entity last showed each kind on. Weak, so an entity that is gone takes its entry with it. Server thread only. */
    private static final Map<LivingEntity, long[]> LAST_SHOWN = new WeakHashMap<>();

    private HealEffects() {
    }

    /** For tests only: listens to what is shown. Always put it back with {@link #stopObserving()}. */
    public static void observe(Observer replacement) {
        observer = replacement;
    }

    public static void stopObserving() {
        observer = SILENT;
    }

    /** {@code entity} healed {@code amount} through {@code kind}. Nothing is shown for no heal, on a client, or twice in a tick. */
    public static void healed(LivingEntity entity, Kind kind, double amount) {
        if (!(entity.level() instanceof ServerLevel level) || !(amount > 0)) {
            return;
        }
        long now = level.getGameTime();
        long[] lastShown = LAST_SHOWN.computeIfAbsent(entity, key -> new long[] {Long.MIN_VALUE, Long.MIN_VALUE});
        if (lastShown[kind.ordinal()] == now) {
            return;
        }
        lastShown[kind.ordinal()] = now;
        int particles = particles(amount);
        observer.shown(entity, kind, particles);
        level.sendParticles(kind.dust, entity.getX(), entity.getY(HEIGHT_SHARE), entity.getZ(), particles, SPREAD_SIDEWAYS, SPREAD_UPWARDS,
                SPREAD_SIDEWAYS, 0.0);
    }

    /** Two particles for each health healed, at least 2 so a small heal still shows and at most 12 so a big one does not hide the player. */
    static int particles(double amount) {
        return (int) Math.min(MAX_PARTICLES, Math.max(MIN_PARTICLES, Math.ceil(amount * PARTICLES_PER_HEALTH)));
    }
}
