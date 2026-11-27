package io.github.nimsolated.armsofanotherworld.gametest;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModItems;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperInput;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScytheAnimations;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScytheSwing;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScytheSwingSync;
import io.github.nimsolated.armsofanotherworld.hud.Connections;
import io.github.nimsolated.armsofanotherworld.network.AttackInputPayload.Action;
import io.github.nimsolated.armsofanotherworld.network.ScytheSwingPayload;
import io.netty.buffer.Unpooled;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.loading.FileLoader;
import software.bernie.geckolib.loading.json.raw.Model;
import software.bernie.geckolib.loading.object.BakedModelFactory;
import software.bernie.geckolib.loading.object.GeometryTree;

/** The scythe's swings reach only players who can take them, the charge is as fast as asked, and the model loads as GeckoLib reads it. */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ScytheSwingGameTests {

    private static final String TEMPLATE = "empty";

    private ScytheSwingGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void theSwingMessageSurvivesItsCodec(GameTestHelper helper) {
        for (ScytheSwingPayload payload : new ScytheSwingPayload[] {
                new ScytheSwingPayload(0, 0),
                new ScytheSwingPayload(123_456, ScytheAnimations.ALL.size() - 1),
                new ScytheSwingPayload(77, ScytheSwingPayload.STOP)}) {
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            ScytheSwingPayload.CODEC.encode(buffer, payload);
            helper.assertValueEqual(ScytheSwingPayload.CODEC.decode(buffer), payload, "the decoded message");
            helper.assertTrue(buffer.readableBytes() == 0, "the whole message is read");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aPlayerWhoCannotTakeTheMessageIsSkippedAndNothingFailsForThem(GameTestHelper helper) {
        // A fake player is in the level and near, so the message would go to it if it were not skipped.
        ServerPlayer swinger = GameTestSupport.activeReaper(helper);
        helper.assertTrue(!Connections.canReceive(swinger, ScytheSwingPayload.TYPE), "a fake player cannot take the message");

        // A mock player, whose connection never agreed to any message, is in the level too.
        ServerPlayer unagreed = GameTestSupport.hurtablePlayer(helper);
        helper.assertTrue(!Connections.canReceive(unagreed, ScytheSwingPayload.TYPE), "a mock player cannot take it either");

        for (String animation : ScytheAnimations.ALL) {
            ScytheSwingSync.play(swinger, animation);
        }
        ScytheSwingSync.stop(swinger);
        ScytheSwingSync.play(swinger, "not_an_animation");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theChargeIsReadyInHalfASecondAndTheRaisedPoseIsReachedByThen(GameTestHelper helper) {
        helper.assertValueEqual(ServerConfig.reaperHoldTimings().chargeTicks(), 10L, "the default charge time, in ticks");
        // The pose starts once a hold is longer than a tap, so it must fit in what is left of the charge time after that.
        helper.assertTrue(ScytheSwing.lengthSeconds(ScytheAnimations.CHARGE) * 20 + ServerConfig.reaperHoldTimings().tapTicks()
                <= ServerConfig.reaperHoldTimings().chargeTicks(), "the charge pose is complete before the charge is ready");
        helper.succeed();
    }

    /**
     * Loads the scythe's model the way the game does, with GeckoLib's own loader, so a file that GeckoLib would reject or read
     * differently from how it was written fails here and not as a missing model in a client.
     */
    @GameTest(template = TEMPLATE)
    public static void theScytheIsAGeckoLibItemWhoseModelLoadsThroughGeckoLibsOwnLoader(GameTestHelper helper) throws Exception {
        helper.assertTrue(ModItems.CRIMSON_REAPER_SCYTHE.get() instanceof GeoItem, "the scythe is not a GeckoLib item");

        String model = "geo/item/crimson_reaper_scythe.geo.json";
        Path file = Path.of(ScytheSwingGameTests.class.getResource("/assets/" + ModIdentity.MOD_ID + "/" + model).toURI());
        // The pack root is the folder that holds assets/, five levels above the file.
        Path root = file.getParent().getParent().getParent().getParent().getParent();
        PackLocationInfo info = new PackLocationInfo("scythe_test", Component.literal("scythe test"), PackSource.BUILT_IN, Optional.empty());

        try (MultiPackResourceManager resources = new MultiPackResourceManager(PackType.CLIENT_RESOURCES, List.of(new PathPackResources(info, root)))) {
            Model raw = FileLoader.loadModelFile(ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, model), resources);
            BakedGeoModel baked = BakedModelFactory.getForNamespace(ModIdentity.MOD_ID).constructGeoModel(GeometryTree.fromModel(raw));

            GeoBone scythe = baked.getBone("scythe").orElse(null);
            helper.assertTrue(scythe != null, "the model has no scythe bone");
            // The cubes are in the bones under the scythe bone (the shaft, the blade and so on), so all of them are counted.
            List<GeoCube> cubes = new ArrayList<>();
            collectCubes(scythe, cubes);
            helper.assertTrue(cubes.size() >= 150, "the scythe has only " + cubes.size() + " cubes");
            for (GeoCube cube : cubes) {
                helper.assertTrue(cube.quads().length == 6, "a cube is missing a face");
            }
        }
        helper.succeed();
    }

    private static void collectCubes(GeoBone bone, List<GeoCube> into) {
        into.addAll(bone.getCubes());
        for (GeoBone child : bone.getChildBones()) {
            collectCubes(child, into);
        }
    }

    private static final int CHARGE = ScytheAnimations.ALL.indexOf(ScytheAnimations.CHARGE);

    @GameTest(template = TEMPLATE)
    public static void aPressShowsNothingAndTheChargeStartsOnceAHoldIsLongerThanATap(GameTestHelper helper) {
        ServerPlayer player = GameTestSupport.activeReaper(helper);
        List<Integer> sent = new ArrayList<>();
        ScytheSwingSync.observe((who, animation) -> sent.add(animation));
        try {
            ReaperInput.onAction(player, Action.PRESS, 100);
            ReaperInput.tickHold(player, 100);
            ReaperInput.tickHold(player, 105);
            helper.assertTrue(sent.isEmpty(), "nothing is shown by a press or while the hold could still be a tap: " + sent);

            ReaperInput.tickHold(player, 106);
            ReaperInput.tickHold(player, 107);
            helper.assertValueEqual(sent, List.of(CHARGE), "the charge pose starts once, as soon as it is longer than a tap");

            ReaperInput.onAction(player, Action.RELEASE, 108);
            helper.assertValueEqual(sent, List.of(CHARGE, ScytheSwingPayload.STOP), "a release that does nothing lowers it again");
        } finally {
            ScytheSwingSync.stopObserving();
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void clickingDuringAComboNeverDisturbsItsAnimation(GameTestHelper helper) {
        ServerPlayer player = GameTestSupport.activeReaper(helper);
        List<Integer> sent = new ArrayList<>();
        ScytheSwingSync.observe((who, animation) -> sent.add(animation));
        long interval = ServerConfig.reaperComboTimings().intervalTicks();
        try {
            ReaperInput.onAction(player, Action.PRESS, 0);
            ReaperInput.tickHold(player, 0);
            ReaperInput.onAction(player, Action.RELEASE, 1);
            helper.assertValueEqual(sent, List.of(ScytheAnimations.ALL.indexOf(ScytheAnimations.COMBO_1)), "the first hit plays its own animation");

            // Clicks while the hit is still going: too early to count, so they show nothing at all.
            for (long click = 2; click < interval; click += 2) {
                ReaperInput.onAction(player, Action.PRESS, click);
                ReaperInput.tickHold(player, click);
                ReaperInput.onAction(player, Action.RELEASE, click + 1);
            }
            helper.assertValueEqual(sent, List.of(ScytheAnimations.ALL.indexOf(ScytheAnimations.COMBO_1)), "spamming the button leaves the running animation alone");

            ReaperInput.onAction(player, Action.PRESS, interval + 2);
            ReaperInput.onAction(player, Action.RELEASE, interval + 3);
            helper.assertValueEqual(sent, List.of(ScytheAnimations.ALL.indexOf(ScytheAnimations.COMBO_1), ScytheAnimations.ALL.indexOf(ScytheAnimations.COMBO_2)),
                    "the next hit plays its own");
            helper.assertTrue(!sent.contains(CHARGE), "and the charge pose never showed");
        } finally {
            ScytheSwingSync.stopObserving();
        }
        helper.succeed();
    }
}
