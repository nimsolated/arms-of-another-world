package io.github.nimsolated.armsofanotherworld.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/**
 * A mote of blood in the stream of a Blood Siphon. It flies to the Reaper's chest, where the Reaper is at every moment, so the stream
 * follows both of them as they move: it starts slowly, speeds up and sways a little to the side, and goes when it arrives. The
 * Reaper's entity id is given as the particle's x speed.
 */
public final class BloodDrainParticle extends TextureSheetParticle {

    /**
     * Only a cap, since a mote goes when it arrives: long enough to fly about 45 blocks, more than the 24 a level 10 link holds at (40 ticks carried a
     * mote only about 15 blocks, so a farther Reaper never saw the stream reach them).
     */
    private static final int LIFETIME_TICKS = 100;
    private static final double ARRIVED_BLOCKS = 0.8;
    private static final double START_SPEED = 0.16;
    private static final double SPEED_GAIN_PER_TICK = 0.012;
    private static final double MAX_SPEED = 0.5;
    /** The height of the Reaper's chest as a share of their height, where the stream ends. */
    private static final double CHEST_SHARE = 0.65;

    private final int reaperId;
    private final SpriteSet frames;
    private final double swayPhase;

    private BloodDrainParticle(ClientLevel level, double x, double y, double z, int reaperId, SpriteSet frames) {
        super(level, x, y, z);
        this.reaperId = reaperId;
        this.frames = frames;
        this.swayPhase = random.nextDouble() * Math.PI * 2;
        this.quadSize = 0.1f + random.nextFloat() * 0.04f;
        this.lifetime = LIFETIME_TICKS;
        this.hasPhysics = false;
        this.gravity = 0.0f;
        setSprite(frames.get(0, 2));
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        Entity reaper = level.getEntity(reaperId);
        if (age++ >= lifetime || reaper == null) {
            remove();
            return;
        }
        double toX = reaper.getX() - x;
        double toY = reaper.getY(CHEST_SHARE) - y;
        double toZ = reaper.getZ() - z;
        double distance = Math.sqrt(toX * toX + toY * toY + toZ * toZ);
        if (distance < ARRIVED_BLOCKS) {
            remove();
            return;
        }
        double speed = Math.min(START_SPEED + SPEED_GAIN_PER_TICK * age, MAX_SPEED);
        double step = Math.min(speed, distance) / distance;
        // Sideways to the way it goes, so the stream curls instead of being a straight line.
        double sway = Math.sin(age * 0.55 + swayPhase) * 0.05;
        double sideX = -toZ / distance;
        double sideZ = toX / distance;
        setPos(x + toX * step + sideX * sway, y + toY * step, z + toZ * step + sideZ * sway);
        setSprite(frames.get(Mth.clamp(age / 6, 0, 2), 2));
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public int getLightColor(float partialTick) {
        return 15728880;
    }

    public static final class Provider implements ParticleProvider<SimpleParticleType> {

        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public BloodDrainParticle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double reaperId, double unused1,
                double unused2) {
            return new BloodDrainParticle(level, x, y, z, (int) reaperId, sprites);
        }
    }
}
