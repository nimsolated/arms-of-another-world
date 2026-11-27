package io.github.nimsolated.armsofanotherworld.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * A drop of blood: it forms, falls stretched, and splats where it lands. Its three pictures are the frames of the sprite set, in
 * that order. It is used for the dripping on a bleeding entity and for the spatter of each Deep Wounds hit.
 */
public final class BloodDripParticle extends TextureSheetParticle {

    private static final int FORMING_TICKS = 3;
    private static final int SPLAT_TICKS = 6;
    private static final double GRAVITY_PER_TICK = 0.045;

    private final SpriteSet frames;
    private boolean splatted;

    private BloodDripParticle(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, SpriteSet frames) {
        super(level, x, y, z, xSpeed, ySpeed, zSpeed);
        this.frames = frames;
        this.xd = xSpeed;
        this.yd = ySpeed;
        this.zd = zSpeed;
        this.quadSize = 0.1f + random.nextFloat() * 0.04f;
        this.lifetime = 40;
        this.hasPhysics = true;
        setSprite(frames.get(0, 2));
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
        if (splatted) {
            return;
        }
        yd -= GRAVITY_PER_TICK;
        move(xd, yd, zd);
        xd *= 0.9;
        zd *= 0.9;
        setSprite(frames.get(age < FORMING_TICKS ? 0 : 1, 2));
        if (onGround) {
            splatted = true;
            xd = 0;
            yd = 0;
            zd = 0;
            setSprite(frames.get(2, 2));
            quadSize *= 1.4f;
            lifetime = age + SPLAT_TICKS;
        }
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
        public BloodDripParticle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed,
                double zSpeed) {
            return new BloodDripParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, sprites);
        }
    }
}
