package io.github.nimsolated.armsofanotherworld.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/**
 * A drop of blood in the aura of a Crimson Pact. It circles the Reaper at a fixed distance, rising a little, wherever the Reaper
 * goes, and fades out at the end of its life. The Reaper's entity id is given as the particle's x speed and the angle it starts at
 * as its y speed.
 */
public final class PactDropletParticle extends TextureSheetParticle {

    private static final int LIFETIME_TICKS = 24;
    private static final int FADE_TICKS = 4;
    private static final double RADIUS_BLOCKS = 1.15;
    private static final float OWN_FIRST_PERSON_ALPHA = 0.55f;
    private static final double RADIANS_PER_TICK = 0.14;
    private static final double RISE_BLOCKS_PER_TICK = 0.012;
    /** How high above the Reaper's feet the ring starts, as a share of their height. */
    private static final double START_HEIGHT_SHARE = 0.3;

    private final int reaperId;
    private final SpriteSet frames;
    private final double startAngle;

    private PactDropletParticle(ClientLevel level, double x, double y, double z, int reaperId, double startAngle, SpriteSet frames) {
        super(level, x, y, z);
        this.reaperId = reaperId;
        this.startAngle = startAngle;
        this.frames = frames;
        this.quadSize = 0.07f + random.nextFloat() * 0.02f;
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
        double angle = startAngle + age * RADIANS_PER_TICK;
        setPos(reaper.getX() + Math.cos(angle) * RADIUS_BLOCKS,
                reaper.getY(START_HEIGHT_SHARE) + age * RISE_BLOCKS_PER_TICK,
                reaper.getZ() + Math.sin(angle) * RADIUS_BLOCKS);
        setSprite(frames.get(Mth.clamp(age / 10, 0, 2), 2));
        // Seen from inside the ring, the drops in front of the camera would cover the screen, so the Reaper's own first person view sees them faintly.
        boolean ownFirstPerson = reaper == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson();
        alpha = Math.min(1.0f, (lifetime - age) / (float) FADE_TICKS) * (ownFirstPerson ? OWN_FIRST_PERSON_ALPHA : 1.0f);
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
        public PactDropletParticle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double reaperId,
                double startAngle, double unused) {
            return new PactDropletParticle(level, x, y, z, (int) reaperId, startAngle, sprites);
        }
    }
}
