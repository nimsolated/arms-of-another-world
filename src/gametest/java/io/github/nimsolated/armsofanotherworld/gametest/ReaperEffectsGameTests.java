package io.github.nimsolated.armsofanotherworld.gametest;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ModParticles;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ModSounds;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The scythe's own sounds and particle are registered, and every registered sound is described in sounds.json. */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ReaperEffectsGameTests {

    private static final String TEMPLATE = "empty";

    private ReaperEffectsGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void theBloodSweepParticleIsRegistered(GameTestHelper helper) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "blood_sweep");
        helper.assertTrue(BuiltInRegistries.PARTICLE_TYPE.containsKey(id), "blood_sweep is not in the particle registry");
        helper.assertTrue(BuiltInRegistries.PARTICLE_TYPE.get(id) == ModParticles.BLOOD_SWEEP.get(), "and is the one the combat code spawns");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void everyRegisteredScytheSoundHasAnEntryInSoundsJson(GameTestHelper helper) throws IOException {
        String soundsJson;
        try (InputStream stream = ReaperEffectsGameTests.class.getResourceAsStream("/assets/" + ModIdentity.MOD_ID + "/sounds.json")) {
            helper.assertTrue(stream != null, "sounds.json is missing");
            soundsJson = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        helper.assertTrue(ModSounds.REGISTER.getEntries().size() >= 2, "the swing and the reap are registered");
        for (var holder : ModSounds.REGISTER.getEntries()) {
            ResourceLocation id = holder.getId();
            helper.assertTrue(BuiltInRegistries.SOUND_EVENT.containsKey(id), id + " is not in the sound registry");
            helper.assertTrue(soundsJson.contains("\"" + id.getPath() + "\""), id + " has no entry in sounds.json, so it would be silent");
        }
        helper.succeed();
    }
}
