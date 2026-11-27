package io.github.nimsolated.armsofanotherworld.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * A particle that plays the frames of its sprite once over its life, drifting with the speed it was given, and fades out with the last
 * frame. It can be drawn at full light so that it glows. The heal pulse of Blood Siphon and the teal spark are both this, with their own
 * size, life and drift.
 */
public final class FramePlayParticle extends TextureSheetParticle {

    private final SpriteSet frames;
    private final int frameCount;
    private final boolean glow;

    private FramePlayParticle(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, SpriteSet frames,
            int frameCount, int lifetime, float size, boolean glow) {
        super(level, x, y, z);
        this.frames = frames;
        this.frameCount = frameCount;
        this.glow = glow;
        this.xd = xSpeed;
        this.yd = ySpeed;
        this.zd = zSpeed;
        this.lifetime = lifetime;
        this.quadSize = size * (0.8f + random.nextFloat() * 0.4f);
        this.hasPhysics = false;
        this.gravity = 0.0f;
        setSprite(frames.get(0, frameCount - 1));
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (age++ >= lifetime) {
            remove();
            return;
        }
        x += xd;
        y += yd;
        z += zd;
        xd *= 0.9;
        yd *= 0.9;
        zd *= 0.9;
        setSprite(frames.get(Math.min(frameCount - 1, age * frameCount / Math.max(1, lifetime)), frameCount - 1));
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public int getLightColor(float partialTick) {
        return glow ? 15728880 : super.getLightColor(partialTick);
    }

    /** Makes the particles of one type: how many frames its sprite has, how long it lives, how big it is and whether it glows. */
    public static final class Provider implements ParticleProvider<SimpleParticleType> {

        private final SpriteSet sprites;
        private final int frameCount;
        private final int lifetime;
        private final float size;
        private final boolean glow;

        public Provider(SpriteSet sprites, int frameCount, int lifetime, float size, boolean glow) {
            this.sprites = sprites;
            this.frameCount = frameCount;
            this.lifetime = lifetime;
            this.size = size;
            this.glow = glow;
        }

        @Override
        public FramePlayParticle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed,
                double zSpeed) {
            return new FramePlayParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, sprites, frameCount, lifetime, size, glow);
        }
    }
}
