package io.github.nimsolated.armsofanotherworld.gametest;

import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.attackerFacingSouth;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.spawnAt;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CrimsonFlowerEntity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAttachments;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.VerdictScytheEntity;
import io.github.nimsolated.armsofanotherworld.hud.HudStateBuilder;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The mastery level each ability unlocks at: Blood Siphon at 0, Crimson Pact at 2, Crimson Flower at 3 and Verdict of the Blood God
 * at 4. A cast of an ability that is still locked is refused and costs no cooldown, and nothing happens. The players are fake players,
 * whose mastery can be stored.
 */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AbilityUnlockGameTests {

    private static final String TEMPLATE = "empty";

    private AbilityUnlockGameTests() {
    }

    private static long cooldownLeft(ServerPlayer reaper, ResourceLocation ability) {
        return reaper.getData(ReaperAttachments.ABILITY_COOLDOWNS).remainingTicks(ability, 0);
    }

    /** A column of stone 5.5 blocks ahead of the reaper, for Crimson Flower's cast to hit. */
    private static void placeWall(GameTestHelper helper) {
        for (int y = 1; y <= 3; y++) {
            helper.setBlock(new BlockPos(2, y, 8), Blocks.STONE);
        }
    }

    @GameTest(template = TEMPLATE)
    public static void atLevelZeroBloodSiphonWorksAndTheOtherThreeAreLockedWithNoCooldown(GameTestHelper helper) {
        ServerPlayer reaper = attackerFacingSouth(helper);
        spawnAt(helper, EntityType.CREEPER, 0, 3);
        placeWall(helper);

        ReaperAbilities.cast(reaper, 2, 0);
        ReaperAbilities.cast(reaper, 3, 0);
        ReaperAbilities.cast(reaper, 4, 0);
        helper.assertValueEqual(cooldownLeft(reaper, ReaperAbilities.CRIMSON_PACT), 0L, "Crimson Pact is locked at level 0");
        helper.assertValueEqual(cooldownLeft(reaper, ReaperAbilities.CRIMSON_FLOWER), 0L, "Crimson Flower is locked at level 0");
        helper.assertValueEqual(cooldownLeft(reaper, ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD), 0L, "Verdict is locked at level 0");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(CrimsonFlowerEntity.class, helper.getBounds()).isEmpty(), "no flower was planted");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(VerdictScytheEntity.class, helper.getBounds()).isEmpty(), "and no scythe fell");

        ReaperAbilities.cast(reaper, 1, 0);
        helper.assertTrue(cooldownLeft(reaper, ReaperAbilities.BLOOD_SIPHON) > 0, "Blood Siphon needs no level");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void crimsonPactUnlocksAtLevelTwo(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 1);
        ReaperAbilities.cast(reaper, 2, 0);
        helper.assertValueEqual(cooldownLeft(reaper, ReaperAbilities.CRIMSON_PACT), 0L, "level 1 is not enough");

        GameTestSupport.withMastery(reaper, 2);
        ReaperAbilities.cast(reaper, 2, 0);
        helper.assertTrue(cooldownLeft(reaper, ReaperAbilities.CRIMSON_PACT) > 0, "level 2 unlocks Crimson Pact");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void crimsonFlowerUnlocksAtLevelThree(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 2);
        placeWall(helper);
        ReaperAbilities.cast(reaper, 3, 0);
        helper.assertValueEqual(cooldownLeft(reaper, ReaperAbilities.CRIMSON_FLOWER), 0L, "level 2 is not enough");
        List<CrimsonFlowerEntity> planted = helper.getLevel().getEntitiesOfClass(CrimsonFlowerEntity.class, helper.getBounds());
        helper.assertTrue(planted.isEmpty(), "and nothing is planted");

        GameTestSupport.withMastery(reaper, 3);
        ReaperAbilities.cast(reaper, 3, 0);
        helper.assertTrue(cooldownLeft(reaper, ReaperAbilities.CRIMSON_FLOWER) > 0, "level 3 unlocks Crimson Flower");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theHudIsToldTheUnlockLevelOfEveryAbility(GameTestHelper helper) {
        ServerPlayer reaper = attackerFacingSouth(helper);
        helper.assertValueEqual(HudStateBuilder.of(reaper, 0).unlockLevels(), List.of(0, 2, 3, 4), "the levels the four keys unlock at");
        helper.succeed();
    }
}
