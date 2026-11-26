package io.github.nimsolated.armsofanotherworld.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.client.renderer.LightTexture;

/** A crimson crescent that plays its frames once over a few ticks, like the sweep it replaces: fixed in the air, always lit. */
public final class BloodSweepParticle extends TextureSheetParticle {

    private static final int LIFETIME_TICKS = 6;
    private static final float QUAD_SIZE_BLOCKS = 1.3f;

    private final SpriteSet frames;

    private BloodSweepParticle(ClientLevel level, double x, double y, double z, SpriteSet frames) {
        super(level, x, y, z, 0.0, 0.0, 0.0);
        this.frames = frames;
        this.lifetime = LIFETIME_TICKS;
        this.quadSize = QUAD_SIZE_BLOCKS;
        setSpriteFromAge(frames);
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (age++ >= lifetime) {
            remove();
        } else {
            setSpriteFromAge(frames);
        }
    }

    @Override
    public int getLightColor(float partialTick) {
        return LightTexture.FULL_BRIGHT;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_LIT;
    }

    public static final class Provider implements ParticleProvider<SimpleParticleType> {

        private final SpriteSet frames;

        public Provider(SpriteSet frames) {
            this.frames = frames;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed,
                double zSpeed) {
            return new BloodSweepParticle(level, x, y, z, frames);
        }
    }
}
