package io.github.nimsolated.armsofanotherworld.client;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ModParticles;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

@EventBusSubscriber(modid = ModIdentity.MOD_ID, value = Dist.CLIENT)
public final class ModParticleProviders {

    private ModParticleProviders() {
    }

    @SubscribeEvent
    public static void onRegisterParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.BLOOD_SWEEP.get(), BloodSweepParticle.Provider::new);
        event.registerSpriteSet(ModParticles.BLOOD_DRIP.get(), BloodDripParticle.Provider::new);
        event.registerSpriteSet(ModParticles.BLOOD_DRAIN.get(), BloodDrainParticle.Provider::new);
        event.registerSpriteSet(ModParticles.SIPHON_HEAL.get(), sprites -> new FramePlayParticle.Provider(sprites, 4, 8, 0.6f, true));
        event.registerSpriteSet(ModParticles.PACT_DROPLET.get(), PactDropletParticle.Provider::new);
        event.registerSpriteSet(ModParticles.PACT_BURST.get(), sprites -> new FramePlayParticle.Provider(sprites, 4, 8, 0.6f, true));
        event.registerSpriteSet(ModParticles.FLOWER_EMBER.get(), sprites -> new FramePlayParticle.Provider(sprites, 3, 16, 0.12f, true));
        event.registerSpriteSet(ModParticles.FLOWER_SPLASH.get(), sprites -> new FramePlayParticle.Provider(sprites, 5, 12, 0.9f, false));
        event.registerSpriteSet(ModParticles.VERDICT_SHOCKWAVE.get(), sprites -> new FramePlayParticle.Provider(sprites, 5, 10, 2.2f, true));
        event.registerSpriteSet(ModParticles.DARK_MIST.get(), sprites -> new FramePlayParticle.Provider(sprites, 3, 20, 0.3f, false));
        event.registerSpriteSet(ModParticles.CRITICAL_BURST.get(), sprites -> new FramePlayParticle.Provider(sprites, 5, 10, 0.9f, true));
        event.registerSpriteSet(ModParticles.FLOWER_PETAL.get(), FlowerPetalParticle.Provider::new);
        event.registerSpriteSet(ModParticles.OTHERWORLD_SPARK.get(), sprites -> new FramePlayParticle.Provider(sprites, 4, 10, 0.16f, true));
    }
}
