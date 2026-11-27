package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import com.mojang.serialization.MapCodec;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModParticles {

    public static final DeferredRegister<ParticleType<?>> REGISTER = DeferredRegister.create(Registries.PARTICLE_TYPE, ModIdentity.MOD_ID);

    /** The crimson crescent that the scythe's swings leave in the air, as wide and as far as the sweep that makes it. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<BloodSweepOptions>> BLOOD_SWEEP =
            REGISTER.register("blood_sweep", () -> new ParticleType<BloodSweepOptions>(false) {
                @Override
                public MapCodec<BloodSweepOptions> codec() {
                    return BloodSweepOptions.CODEC;
                }

                @Override
                public StreamCodec<? super RegistryFriendlyByteBuf, BloodSweepOptions> streamCodec() {
                    return BloodSweepOptions.STREAM_CODEC;
                }
            });

    /** A drop of blood that forms, falls and splats. Drawn by {@code BloodDripParticle}. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLOOD_DRIP =
            REGISTER.register("blood_drip", () -> new SimpleParticleType(false));

    private ModParticles() {
    }
}
