package io.github.nimsolated.armsofanotherworld.gametest;

import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.attackerFacingSouth;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.expectLost;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.lost;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.spawnAt;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CrimsonFlowerCast;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CrimsonFlowerEntity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CrimsonPactCast;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAttachments;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import io.github.nimsolated.armsofanotherworld.stats.ModAttributes;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Crimson Flower against creepers with 200 health and no AI. The reaper stands at the middle of the test area looking
 * along +z, and a stone column 5.5 blocks ahead gives the cast something to hit. The default fuse is 60 ticks, the
 * cooldown 660 ticks and the burst radius 6 blocks.
 */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CrimsonFlowerGameTests {

    private static final String TEMPLATE = "empty";
    private static final ResourceLocation REAPER = ModClasses.CRIMSON_REAPER;
    private static final double TOLERANCE = 1e-3;

    private CrimsonFlowerGameTests() {
    }

    private static void near(GameTestHelper helper, double actual, double expected, String what) {
        helper.assertTrue(Math.abs(actual - expected) < TOLERANCE, what + ": expected " + expected + " but was " + actual);
    }

    private static long cooldownLeft(ServerPlayer reaper, long now) {
        return reaper.getData(ReaperAttachments.ABILITY_COOLDOWNS).remainingTicks(ReaperAbilities.CRIMSON_FLOWER, now);
    }

    private static List<CrimsonFlowerEntity> flowers(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(CrimsonFlowerEntity.class, helper.getBounds());
    }

    /** A column of stone at the far side of the area, 5.5 blocks ahead of the reaper, for the cast to hit. */
    private static void placeWall(GameTestHelper helper) {
        for (int y = 1; y <= 3; y++) {
            helper.setBlock(new BlockPos(2, y, 8), Blocks.STONE);
        }
    }

    private static void faceSouthAtTheMiddle(GameTestHelper helper, ServerPlayer player) {
        Vec3 at = helper.absoluteVec(new Vec3(2.5, 1, 2.5));
        player.moveTo(at.x, at.y, at.z, 0f, 0f);
        player.setYHeadRot(0f);
    }

    private static CrimsonFlowerEntity plantOne(GameTestHelper helper, ServerPlayer reaper) {
        placeWall(helper);
        ReaperAbilities.cast(reaper, 3, 0);
        List<CrimsonFlowerEntity> planted = flowers(helper);
        helper.assertValueEqual(planted.size(), 1, "one flower was planted");
        return planted.get(0);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void aCastPlantsOneFlowerAndItBurstsAfterThreeSecondsForTwentySixWithoutChangingBlocks(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 3);
        Mob near = spawnAt(helper, EntityType.CREEPER, 0, 4);
        Mob behindWall = spawnAt(helper, EntityType.CREEPER, -3, 6);
        Mob far = spawnAt(helper, EntityType.CREEPER, 0, -1.5);
        for (int y = 1; y <= 3; y++) {
            helper.setBlock(new BlockPos(4, y, 8), Blocks.STONE);
        }

        CrimsonFlowerEntity flower = plantOne(helper, reaper);

        helper.assertValueEqual(cooldownLeft(reaper, 0), 660L, "the 33 s cooldown starts at the cast");
        near(helper, flower.opAtPlanting(), 10, "the power at planting");
        helper.assertValueEqual(flower.fuseTicks(), 60, "the 3 s fuse");
        helper.assertTrue(Math.abs(flower.getZ() - helper.absoluteVec(new Vec3(0, 0, 8)).z) < 0.01, "planted where the wall was aimed at");
        expectLost(helper, near, 0, "nothing happens at the moment of planting");

        helper.runAfterDelay(75, () -> {
            helper.assertValueEqual(flowers(helper).size(), 0, "the flower is gone after the burst");
            expectLost(helper, near, 26, "a creeper close to the flower");
            expectLost(helper, behindWall, 26, "a creeper with a wall between it and the flower");
            expectLost(helper, far, 0, "a creeper more than 6 blocks from the flower");
            helper.assertTrue(helper.getBlockState(new BlockPos(2, 2, 8)).is(Blocks.STONE), "the wall is still there");
            helper.assertTrue(helper.getBlockState(new BlockPos(2, 4, 8)).isAir(), "and nothing was added or removed above it");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void aBlockOutOfRangeIsNotAimedAtAndACastInsideTheCooldownPlantsNothingNew(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 3);
        placeWall(helper);
        helper.assertTrue(CrimsonFlowerCast.aimedPoint(reaper, 2.0) == null, "the wall is 5.5 blocks away, past a range of 2");
        helper.assertTrue(CrimsonFlowerCast.aimedPoint(reaper, 10.0) != null, "and within a range of 10");

        ReaperAbilities.cast(reaper, 3, 0);
        ReaperAbilities.cast(reaper, 3, 100);
        helper.assertValueEqual(flowers(helper).size(), 1, "the second cast inside the cooldown planted nothing");
        helper.assertValueEqual(cooldownLeft(reaper, 100), 560L, "and did not restart the cooldown");

        ReaperAbilities.cast(reaper, 3, 660);
        helper.assertValueEqual(flowers(helper).size(), 2, "it works again when the cooldown is over");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theBurstSparesTheOwnerTheirTeamAndTheirTamedPets(GameTestHelper helper) {
        ServerPlayer owner = GameTestSupport.withMastery(GameTestSupport.activeHurtableReaper(helper), 3);
        faceSouthAtTheMiddle(helper, owner);
        Mob teammate = spawnAt(helper, EntityType.CREEPER, 0, 4);
        Wolf pet = (Wolf) spawnAt(helper, EntityType.WOLF, 1, 4);
        Wolf wildWolf = (Wolf) spawnAt(helper, EntityType.WOLF, -1, 4);
        pet.tame(owner);
        float petHealthBefore = pet.getHealth();

        PlayerTeam team = helper.getLevel().getScoreboard().addPlayerTeam("flower_" + UUID.randomUUID().toString().substring(0, 8));
        try {
            helper.getLevel().getScoreboard().addPlayerToTeam(owner.getScoreboardName(), team);
            helper.getLevel().getScoreboard().addPlayerToTeam(teammate.getScoreboardName(), team);
            float ownerHealthBefore = owner.getHealth();
            float wildHealthBefore = wildWolf.getHealth();

            CrimsonFlowerEntity flower = plantOne(helper, owner);
            flower.burst(helper.getLevel());

            helper.assertTrue(owner.getHealth() == ownerHealthBefore, "the owner is not hurt");
            expectLost(helper, teammate, 0, "a creature on the owner's team");
            helper.assertTrue(pet.getHealth() == petHealthBefore, "the owner's tamed wolf");
            helper.assertTrue(wildWolf.getHealth() < wildHealthBefore, "a wild wolf is hit");
        } finally {
            helper.getLevel().getScoreboard().removePlayerTeam(team);
        }
        helper.succeed();
    }

    /**
     * The burst credits its owner wherever they are on the server, as Verdict does. A fake player is not in the level's player list, like an owner
     * who went through a portal, so only the server-wide lookup finds them.
     */
    @GameTest(template = TEMPLATE)
    public static void theBurstCreditsItsOwnerFoundAnywhereOnTheServer(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 3);
        Mob near = spawnAt(helper, EntityType.CREEPER, 0, 4);
        CrimsonFlowerEntity flower = plantOne(helper, reaper);

        flower.burst(helper.getLevel(), id -> id.equals(reaper.getUUID()) ? reaper : null);

        DamageSource source = near.getLastDamageSource();
        helper.assertTrue(source != null && source.getEntity() == reaper, "the burst is credited to its owner");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void thePowerIsStoredAtPlantingSoAPactThatEndsBeforeTheBurstStillCountsAndResistanceApplies(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 3);
        Mob plain = spawnAt(helper, EntityType.CREEPER, 0, 4);
        Mob resistant = spawnAt(helper, EntityType.CREEPER, -2, 4);
        resistant.getAttribute(ModAttributes.OTHERWORLDLY_RESISTANCE).setBaseValue(50);

        ReaperAbilities.cast(reaper, 2, 0);
        CrimsonFlowerEntity flower = plantOne(helper, reaper);
        CrimsonPactCast.tick(reaper, 180);
        near(helper, reaper.getAttributeValue(ModAttributes.OTHERWORLDLY_POWER), 0, "the pact is over before the burst");
        flower.burst(helper.getLevel());

        near(helper, flower.opAtPlanting(), 16, "10 base power and 6 from the pact");
        expectLost(helper, plain, 41.6, "2.6 times the 16 stored at planting");
        near(helper, lost(resistant), 41.6 * 100.0 / 150.0, "resistance 50 leaves two thirds");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aFlowerCannotBeHurtAndKeepsItsFuseAndPowerThroughASave(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 3);
        CrimsonFlowerEntity flower = plantOne(helper, reaper);

        helper.assertTrue(!flower.hurt(helper.getLevel().damageSources().generic(), 100f), "damage does nothing");
        helper.assertTrue(flower.isInvulnerableTo(helper.getLevel().damageSources().genericKill()), "even a kill command's damage type");

        CompoundTag saved = new CompoundTag();
        flower.save(saved);
        Entity loaded = EntityType.create(saved, helper.getLevel()).orElseThrow();
        helper.assertTrue(loaded instanceof CrimsonFlowerEntity, "it loads back as a flower");
        CrimsonFlowerEntity again = (CrimsonFlowerEntity) loaded;
        helper.assertValueEqual(again.fuseTicks(), flower.fuseTicks(), "the fuse");
        near(helper, again.opAtPlanting(), flower.opAtPlanting(), "the power");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aBurstWhoseOwnerIsNotAroundStillHurtsButCreditsNobody(GameTestHelper helper) {
        ServerPlayer away = GameTestSupport.withMastery(attackerFacingSouth(helper), 3);
        Mob first = spawnAt(helper, EntityType.CREEPER, 0, 4);
        CrimsonFlowerEntity flower = plantOne(helper, away);
        flower.burst(helper.getLevel());
        expectLost(helper, first, 26, "the burst still hurts when the owner is not in the world");
        near(helper, MasteryService.xpOf(away, REAPER), ServerConfig.masteryCurve().totalXpForLevel(3), "and credits nobody, so the XP is only what the test gave");
        flower.discard();

        helper.succeed();
    }
}
