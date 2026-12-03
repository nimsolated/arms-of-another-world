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

    /** A mote of blood in the stream of a Blood Siphon that flies to the Reaper (given as its x speed). Drawn by {@code BloodDrainParticle}. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLOOD_DRAIN =
            REGISTER.register("blood_drain", () -> new SimpleParticleType(false));
    /** The ring and plus that pulse on the Reaper when a drain heals them. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SIPHON_HEAL =
            REGISTER.register("siphon_heal", () -> new SimpleParticleType(false));
    /** A teal spark of Otherworldly energy, used wherever an ability's damage lands. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> OTHERWORLD_SPARK =
            REGISTER.register("otherworld_spark", () -> new SimpleParticleType(false));

    /** A drop of blood circling a Reaper in a Crimson Pact (given as its x speed, with its start angle as the y speed). */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PACT_DROPLET =
            REGISTER.register("pact_droplet", () -> new SimpleParticleType(false));
    /** The burst of drops when a Crimson Pact is cast. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PACT_BURST =
            REGISTER.register("pact_burst", () -> new SimpleParticleType(false));

    /** An ember rising off the ring that shows how far a Crimson Flower's burst reaches. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FLOWER_EMBER =
            REGISTER.register("flower_ember", () -> new SimpleParticleType(false));
    /** A petal thrown out by a Crimson Flower's burst. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FLOWER_PETAL =
            REGISTER.register("flower_petal", () -> new SimpleParticleType(false));

    /** The splash of blood at the middle of a Crimson Flower's burst. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FLOWER_SPLASH =
            REGISTER.register("flower_splash", () -> new SimpleParticleType(false));

    /** The ring that spreads over the ground where the giant scythe of Verdict of the Blood God lands. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> VERDICT_SHOCKWAVE =
            REGISTER.register("verdict_shockwave", () -> new SimpleParticleType(false));

    /** A puff of dark mist that gathers on the target of Verdict of the Blood God while its scythe comes. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> DARK_MIST =
            REGISTER.register("dark_mist", () -> new SimpleParticleType(false));

    /** The star that flashes on a target a critical hit lands on. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CRITICAL_BURST =
            REGISTER.register("critical_burst", () -> new SimpleParticleType(false));

    private ModParticles() {
    }
}
