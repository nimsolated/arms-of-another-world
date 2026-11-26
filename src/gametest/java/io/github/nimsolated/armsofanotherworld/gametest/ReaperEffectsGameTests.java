package io.github.nimsolated.armsofanotherworld.gametest;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.BloodSweepOptions;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ModParticles;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ModSounds;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperCombat;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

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

    @GameTest(template = TEMPLATE)
    public static void theSweepOptionsSurviveTheirCodecAndAreLimitedWhenRead(GameTestHelper helper) {
        for (BloodSweepOptions options : new BloodSweepOptions[] {
                new BloodSweepOptions(0f, 3.5f, 120f),
                new BloodSweepOptions(-137.5f, 8f, 360f),
                new BloodSweepOptions(90f, 0.5f, 1f)}) {
            helper.assertValueEqual(roundTrip(options), options, "the decoded options");
        }
        BloodSweepOptions absurd = new BloodSweepOptions(Float.NaN, Float.POSITIVE_INFINITY, -50f);
        helper.assertValueEqual(absurd.yawDegrees(), 0f, "a yaw that is not a number is 0");
        helper.assertValueEqual(absurd.radius(), BloodSweepOptions.MIN_RADIUS, "a radius that is not finite is the smallest");
        helper.assertValueEqual(absurd.arcDegrees(), BloodSweepOptions.MIN_ARC_DEGREES, "a negative arc is the smallest");
        helper.assertValueEqual(new BloodSweepOptions(0f, 1000f, 1000f).radius(), BloodSweepOptions.MAX_RADIUS, "a huge radius is limited");
        helper.assertValueEqual(new BloodSweepOptions(0f, 1000f, 1000f).arcDegrees(), BloodSweepOptions.FULL_CIRCLE_DEGREES, "a huge arc is a full circle");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theSlashIsTheArcAndReachOfTheHitInTheDirectionThePlayerFaces(GameTestHelper helper) {
        ServerPlayer attacker = GameTestSupport.fakePlayer(helper);
        attacker.setYRot(90f);

        BloodSweepOptions combo = ReaperCombat.comboSweep(attacker);
        helper.assertValueEqual(combo.yawDegrees(), 90f, "the combo slash faces the way the player does");
        helper.assertValueEqual(combo.radius(), (float) ServerConfig.reaperReachBlocks(), "and reaches as far as the hit does");
        helper.assertValueEqual(combo.arcDegrees(), (float) ServerConfig.reaperArcDegrees(), "and is as wide as the hit");

        BloodSweepOptions reap = ReaperCombat.reapSweep(attacker);
        helper.assertValueEqual(reap.radius(), (float) ServerConfig.reaperChargedRadiusBlocks(), "the reap reaches the charged radius");
        helper.assertValueEqual(reap.arcDegrees(), 360f, "all the way around");
        helper.succeed();
    }

    private static BloodSweepOptions roundTrip(BloodSweepOptions options) {
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY, ConnectionType.OTHER);
        BloodSweepOptions.STREAM_CODEC.encode(buffer, options);
        BloodSweepOptions decoded = BloodSweepOptions.STREAM_CODEC.decode(buffer);
        if (buffer.readableBytes() != 0) {
            throw new IllegalStateException("the options were not read to the end");
        }
        return decoded;
    }
}
