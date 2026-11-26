package io.github.nimsolated.armsofanotherworld.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.BloodSweepOptions;
import io.github.nimsolated.armsofanotherworld.framework.combat.SweepBand;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A crimson crescent lying flat around the player, drawn as the arc that the sweep hits: its outer edge is at the sweep's reach
 * and its ends are the arc's two edges, so it opens toward the player. Its frame is a strip that is bent along the arc in
 * pieces, the top of the strip being the outer edge and the left of it the right-hand end of the arc, and the frames play
 * once over a few ticks so the slash sweeps across.
 */
public final class BloodSweepParticle extends TextureSheetParticle {

    private static final int LIFETIME_TICKS = 6;
    /** Above and below the slash, for the check that decides whether it is on screen at all. */
    private static final double VERTICAL_REACH_BLOCKS = 1.0;

    private final BloodSweepOptions options;
    private final SpriteSet frames;

    private BloodSweepParticle(ClientLevel level, double x, double y, double z, BloodSweepOptions options, SpriteSet frames) {
        super(level, x, y, z, 0.0, 0.0, 0.0);
        this.options = options;
        this.frames = frames;
        this.lifetime = LIFETIME_TICKS;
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
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        Vec3 eye = camera.getPosition();
        float centerX = (float) (x - eye.x());
        float centerY = (float) (y - eye.y());
        float centerZ = (float) (z - eye.z());
        float u0 = getU0();
        float u1 = getU1();
        float outerV = getV0();
        float innerV = getV1();
        int light = LightTexture.FULL_BRIGHT;

        double outerRadius = options.radius();
        double innerRadius = outerRadius - SweepBand.thickness(outerRadius);
        int segments = SweepBand.segments(options.arcDegrees());
        double[] edges = SweepBand.edgeAngles(options.arcDegrees(), segments);

        for (int segment = 0; segment < segments; segment++) {
            double[] outerStart = SweepBand.offset(options.yawDegrees(), edges[segment], outerRadius);
            double[] outerEnd = SweepBand.offset(options.yawDegrees(), edges[segment + 1], outerRadius);
            double[] innerStart = SweepBand.offset(options.yawDegrees(), edges[segment], innerRadius);
            double[] innerEnd = SweepBand.offset(options.yawDegrees(), edges[segment + 1], innerRadius);
            float uStart = Mth.lerp(segment / (float) segments, u0, u1);
            float uEnd = Mth.lerp((segment + 1) / (float) segments, u0, u1);

            // Both faces are emitted, since nothing here says a flat quad is drawn from below.
            for (int face = 0; face < 2; face++) {
                if (face == 0) {
                    vertex(buffer, centerX, centerY, centerZ, outerStart, uStart, outerV, light);
                    vertex(buffer, centerX, centerY, centerZ, outerEnd, uEnd, outerV, light);
                    vertex(buffer, centerX, centerY, centerZ, innerEnd, uEnd, innerV, light);
                    vertex(buffer, centerX, centerY, centerZ, innerStart, uStart, innerV, light);
                } else {
                    vertex(buffer, centerX, centerY, centerZ, innerStart, uStart, innerV, light);
                    vertex(buffer, centerX, centerY, centerZ, innerEnd, uEnd, innerV, light);
                    vertex(buffer, centerX, centerY, centerZ, outerEnd, uEnd, outerV, light);
                    vertex(buffer, centerX, centerY, centerZ, outerStart, uStart, outerV, light);
                }
            }
        }
    }

    private void vertex(VertexConsumer buffer, float centerX, float centerY, float centerZ, double[] offset, float u, float v, int light) {
        buffer.addVertex(centerX + (float) offset[0], centerY, centerZ + (float) offset[1])
                .setUv(u, v)
                .setColor(rCol, gCol, bCol, alpha)
                .setLight(light);
    }

    @Override
    public AABB getRenderBoundingBox(float partialTick) {
        double reach = options.radius();
        return new AABB(x - reach, y - VERTICAL_REACH_BLOCKS, z - reach, x + reach, y + VERTICAL_REACH_BLOCKS, z + reach);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_LIT;
    }

    public static final class Provider implements ParticleProvider<BloodSweepOptions> {

        private final SpriteSet frames;

        public Provider(SpriteSet frames) {
            this.frames = frames;
        }

        @Override
        public Particle createParticle(BloodSweepOptions options, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed,
                double zSpeed) {
            return new BloodSweepParticle(level, x, y, z, options, frames);
        }
    }
}
