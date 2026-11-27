package io.github.nimsolated.armsofanotherworld.gametest;

import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.attackerFacingSouth;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.expectLost;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.spawnAt;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CrimsonFlowerEntity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.FlowerPhase;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScytheAnimations;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScytheSwingSync;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * What a Crimson Flower tells the clients that see it: when it bursts, how far, and that it has. It shares nothing else with them, so
 * these read the entity's own synced numbers. The fuse is 60 ticks and a burst flower stays 8 ticks more.
 */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CrimsonFlowerVisualGameTests {

    private static final String TEMPLATE = "empty";

    private CrimsonFlowerVisualGameTests() {
    }

    private static void placeWall(GameTestHelper helper) {
        for (int y = 1; y <= 3; y++) {
            helper.setBlock(new BlockPos(2, y, 8), Blocks.STONE);
        }
    }

    private static CrimsonFlowerEntity plantOne(GameTestHelper helper, ServerPlayer reaper) {
        placeWall(helper);
        ReaperAbilities.cast(reaper, 3, 0);
        List<CrimsonFlowerEntity> flowers = helper.getLevel().getEntitiesOfClass(CrimsonFlowerEntity.class, helper.getBounds());
        helper.assertValueEqual(flowers.size(), 1, "one flower planted");
        return flowers.getFirst();
    }

    @GameTest(template = TEMPLATE)
    public static void aPlantedFlowerSharesItsBurstTickItsRadiusAndThatItIsNotBurstYet(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 3);
        CrimsonFlowerEntity flower = plantOne(helper, reaper);
        helper.assertValueEqual(flower.burstAtTick(), helper.getLevel().getGameTime() + 60, "the burst tick is 60 ticks away");
        helper.assertValueEqual(flower.radiusBlocks(), 6.0f, "the radius of the burst");
        helper.assertTrue(!flower.isBursting(), "not burst yet");
        helper.assertValueEqual(flower.phase(), FlowerPhase.SPROUT, "and it is sprouting");
        flower.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void aBurstFlowerStaysEightTicksThenGoesAndHurtsOnlyOnce(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 3);
        Mob near = spawnAt(helper, EntityType.CREEPER, 0, 4);
        CrimsonFlowerEntity flower = plantOne(helper, reaper);

        helper.runAfterDelay(63, () -> {
            helper.assertTrue(flower.isAlive(), "it is still there just after the burst");
            helper.assertTrue(flower.isBursting(), "and says so");
            helper.assertValueEqual(flower.phase(), FlowerPhase.BURST, "it is falling apart");
            expectLost(helper, near, 26, "hit once by the burst");
        });
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(flower.isRemoved(), "it is removed after the linger");
            expectLost(helper, near, 26, "and the linger did not hurt a second time");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void aSecondBurstOfTheSameFlowerDoesNothing(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 3);
        Mob near = spawnAt(helper, EntityType.CREEPER, 0, 4);
        CrimsonFlowerEntity flower = plantOne(helper, reaper);
        flower.burst(helper.getLevel());
        flower.burst(helper.getLevel());
        expectLost(helper, near, 26, "one burst, not two");
        helper.assertValueEqual(flower.lingerTicks(), FlowerPhase.LINGER_TICKS, "the linger was not restarted");
        flower.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aFlowerSavedWhileBurstingLoadsBackBurstAndDoesNotBurstAgain(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 3);
        CrimsonFlowerEntity flower = plantOne(helper, reaper);
        flower.burst(helper.getLevel());

        CompoundTag saved = new CompoundTag();
        flower.save(saved);
        Entity loaded = EntityType.create(saved, helper.getLevel()).orElseThrow();
        CrimsonFlowerEntity again = (CrimsonFlowerEntity) loaded;
        helper.assertTrue(again.isBursting(), "it loads back as burst");
        helper.assertValueEqual(again.lingerTicks(), FlowerPhase.LINGER_TICKS, "with its linger");
        flower.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aFlowerSavedWhileWaitingLoadsBackWaitingWithTheSameFuse(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 3);
        CrimsonFlowerEntity flower = plantOne(helper, reaper);
        CompoundTag saved = new CompoundTag();
        flower.save(saved);
        CrimsonFlowerEntity again = (CrimsonFlowerEntity) EntityType.create(saved, helper.getLevel()).orElseThrow();
        helper.assertTrue(!again.isBursting(), "not burst");
        helper.assertValueEqual(again.burstAtTick(), helper.getLevel().getGameTime() + again.fuseTicks(), "its burst tick follows the fuse it was saved with");
        helper.assertValueEqual(again.phase(), FlowerPhase.IDLE, "and it does not grow again");
        flower.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aCastAnnouncesTheFlowerPoseAndACastInsideTheCooldownAnnouncesNothing(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 3);
        List<Integer> announced = new ArrayList<>();
        ScytheSwingSync.observe((player, animation) -> announced.add(animation));
        try {
            CrimsonFlowerEntity flower = plantOne(helper, reaper);
            helper.assertValueEqual(announced, List.of(ScytheAnimations.ALL.indexOf(ScytheAnimations.FLOWER)), "the pose is announced with the planting");

            ReaperAbilities.cast(reaper, 3, 100);
            helper.assertValueEqual(announced.size(), 1, "a cast inside the cooldown announces nothing");
            flower.discard();
        } finally {
            ScytheSwingSync.stopObserving();
        }
        helper.succeed();
    }
}
