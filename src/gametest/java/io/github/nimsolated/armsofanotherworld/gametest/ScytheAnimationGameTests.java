package io.github.nimsolated.armsofanotherworld.gametest;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ClassWeaponItem;
import io.github.nimsolated.armsofanotherworld.classes.ModItems;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScytheAnimationSync;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScytheAnimations;
import io.github.nimsolated.armsofanotherworld.hud.Connections;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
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
import software.bernie.geckolib.animation.Animation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.loading.FileLoader;
import software.bernie.geckolib.loading.json.raw.Model;
import software.bernie.geckolib.loading.object.BakedAnimations;
import software.bernie.geckolib.loading.object.BakedModelFactory;
import software.bernie.geckolib.loading.object.GeometryTree;
import software.bernie.geckolib.network.packet.SingletonAnimTriggerPacket;

/** The scythe is an animated item with every animation the code plays, and a player without a connection is never sent one. */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ScytheAnimationGameTests {

    private static final String TEMPLATE = "empty";

    private ScytheAnimationGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void theScytheIsAnAnimatedItemWithOneControllerForEveryAnimation(GameTestHelper helper) {
        ClassWeaponItem scythe = ModItems.CRIMSON_REAPER_SCYTHE.get();

        helper.assertTrue(scythe instanceof GeoItem, "the scythe is not a GeckoLib item");
        var controllers = scythe.getAnimatableInstanceCache().getManagerForId(0L).getAnimationControllers();
        helper.assertTrue(controllers.containsKey(ScytheAnimations.CONTROLLER), "the attack controller is not registered");
        for (String trigger : ScytheAnimations.ALL) {
            helper.assertTrue(controllers.get(ScytheAnimations.CONTROLLER).tryTriggerAnimation(trigger), trigger + " is not a triggerable animation");
        }
        helper.assertTrue(!controllers.get(ScytheAnimations.CONTROLLER).tryTriggerAnimation("not_an_animation"), "an unknown trigger starts nothing");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aPlayerWhoCannotTakeTheMessageIsSkippedAndNothingFailsForThem(GameTestHelper helper) {
        ServerPlayer player = GameTestSupport.activeReaper(helper);
        helper.assertTrue(!Connections.canReceive(player, SingletonAnimTriggerPacket.TYPE), "a fake player cannot take the message");

        for (String trigger : ScytheAnimations.ALL) {
            ScytheAnimationSync.play(player, trigger);
        }
        ScytheAnimationSync.stop(player, ScytheAnimations.CHARGE);

        // A player whose connection never agreed to any message, which is what a server sees until a client has joined fully.
        ServerPlayer unagreed = GameTestSupport.activeHurtableReaper(helper);
        helper.assertTrue(!Connections.canReceive(unagreed, SingletonAnimTriggerPacket.TYPE), "a mock player cannot take it either");
        for (String trigger : ScytheAnimations.ALL) {
            ScytheAnimationSync.play(unagreed, trigger);
        }
        ScytheAnimationSync.stop(unagreed, ScytheAnimations.CHARGE);
        helper.succeed();
    }

    /**
     * Loads the scythe's files the way the game does, with GeckoLib's own loader, so a file that GeckoLib would reject or read
     * differently from how it was written fails here and not as a missing model in a client.
     */
    @GameTest(template = TEMPLATE)
    public static void theModelAndAnimationFilesLoadThroughGeckoLibsOwnLoader(GameTestHelper helper) throws Exception {
        String model = "geo/item/crimson_reaper_scythe.geo.json";
        Path file = Path.of(ScytheAnimationGameTests.class.getResource("/assets/" + ModIdentity.MOD_ID + "/" + model).toURI());
        // The pack root is the folder that holds assets/, five levels above the file.
        Path root = file.getParent().getParent().getParent().getParent().getParent();
        PackLocationInfo info = new PackLocationInfo("scythe_test", Component.literal("scythe test"), PackSource.BUILT_IN, Optional.empty());

        try (MultiPackResourceManager resources = new MultiPackResourceManager(PackType.CLIENT_RESOURCES, List.of(new PathPackResources(info, root)))) {
            Model raw = FileLoader.loadModelFile(ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, model), resources);
            BakedGeoModel baked = BakedModelFactory.getForNamespace(ModIdentity.MOD_ID).constructGeoModel(GeometryTree.fromModel(raw));

            GeoBone scythe = baked.getBone("scythe").orElse(null);
            helper.assertTrue(scythe != null, "the model has no scythe bone for the animations to move");
            helper.assertTrue(scythe.getCubes().size() >= 50, "the scythe has only " + scythe.getCubes().size() + " cubes");
            for (GeoCube cube : scythe.getCubes()) {
                helper.assertTrue(cube.quads().length == 6, "a cube is missing a face");
            }

            BakedAnimations animations = FileLoader.loadAnimationsFile(
                    ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "animations/item/crimson_reaper_scythe.animation.json"), resources);
            for (String trigger : ScytheAnimations.ALL) {
                Animation animation = animations.getAnimation(ScytheAnimations.animationName(trigger));
                helper.assertTrue(animation != null && animation.length() > 0, trigger + " did not load as an animation with a length");
                helper.assertTrue(animation.boneAnimations().length == 1, trigger + " should move exactly the scythe bone");
            }
        }
        helper.succeed();
    }
}
