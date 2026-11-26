package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModParticles {

    public static final DeferredRegister<ParticleType<?>> REGISTER = DeferredRegister.create(Registries.PARTICLE_TYPE, ModIdentity.MOD_ID);

    /** The crimson crescent that the scythe's swings leave in the air. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLOOD_SWEEP =
            REGISTER.register("blood_sweep", () -> new SimpleParticleType(false));

    private ModParticles() {
    }
}
