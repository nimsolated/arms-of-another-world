package io.github.nimsolated.armsofanotherworld.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * A petal thrown out by a Crimson Flower's burst: it flies out with the speed it was given, tumbles, falls, and fades at the end. Each
 * petal is one of the sprite's pictures, picked when it is made.
 */
public final class FlowerPetalParticle extends TextureSheetParticle {

    private static final int MIN_LIFETIME_TICKS = 24;
    private static final int LIFETIME_SPREAD_TICKS = 14;
    private static final int FADE_TICKS = 8;
    private static final float GRAVITY = 0.07f;
    private static final float FRICTION = 0.93f;
    private static final float MAX_SPIN_RADIANS_PER_TICK = 0.45f;

    private final float spin;

    private FlowerPetalParticle(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, SpriteSet sprites) {
        super(level, x, y, z);
        this.xd = xSpeed;
        this.yd = ySpeed;
        this.zd = zSpeed;
        this.gravity = GRAVITY;
        this.friction = FRICTION;
        this.hasPhysics = true;
        this.quadSize = 0.11f + random.nextFloat() * 0.05f;
        this.lifetime = MIN_LIFETIME_TICKS + random.nextInt(LIFETIME_SPREAD_TICKS);
        this.roll = random.nextFloat() * (float) Math.PI * 2;
        this.spin = (random.nextFloat() - 0.5f) * 2 * MAX_SPIN_RADIANS_PER_TICK;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        oRoll = roll;
        roll += spin;
        super.tick();
        alpha = Math.min(1.0f, (lifetime - age) / (float) FADE_TICKS);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static final class Provider implements ParticleProvider<SimpleParticleType> {

        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public FlowerPetalParticle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed,
                double zSpeed) {
            return new FlowerPetalParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, sprites);
        }
    }
}
