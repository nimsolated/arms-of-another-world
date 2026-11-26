package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/**
 * What one blood sweep looks like: a crimson crescent on the ground plane around the player, drawn as the arc that the sweep
 * hits. It is sent from the server, so the values are limited on every construction, including when a message is read.
 *
 * @param yawDegrees the way the player faces, which the arc is centered on
 * @param radius how far the arc reaches from the player, in blocks
 * @param arcDegrees how wide the arc is, up to the full 360
 */
public record BloodSweepOptions(float yawDegrees, float radius, float arcDegrees) implements ParticleOptions {

    public static final float MIN_RADIUS = 0.5f;
    public static final float MAX_RADIUS = 32.0f;
    public static final float MIN_ARC_DEGREES = 1.0f;
    public static final float FULL_CIRCLE_DEGREES = 360.0f;

    public static final MapCodec<BloodSweepOptions> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.FLOAT.fieldOf("yaw").forGetter(BloodSweepOptions::yawDegrees),
            Codec.FLOAT.fieldOf("radius").forGetter(BloodSweepOptions::radius),
            Codec.FLOAT.fieldOf("arc").forGetter(BloodSweepOptions::arcDegrees)).apply(instance, BloodSweepOptions::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, BloodSweepOptions> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, BloodSweepOptions::yawDegrees,
            ByteBufCodecs.FLOAT, BloodSweepOptions::radius,
            ByteBufCodecs.FLOAT, BloodSweepOptions::arcDegrees,
            BloodSweepOptions::new);

    public BloodSweepOptions {
        yawDegrees = Float.isFinite(yawDegrees) ? yawDegrees : 0.0f;
        radius = Float.isFinite(radius) ? Mth.clamp(radius, MIN_RADIUS, MAX_RADIUS) : MIN_RADIUS;
        arcDegrees = Float.isFinite(arcDegrees) ? Mth.clamp(arcDegrees, MIN_ARC_DEGREES, FULL_CIRCLE_DEGREES) : MIN_ARC_DEGREES;
    }

    @Override
    public ParticleType<?> getType() {
        return ModParticles.BLOOD_SWEEP.get();
    }
}
