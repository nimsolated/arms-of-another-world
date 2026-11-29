package io.github.nimsolated.armsofanotherworld.gametest;

import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.HEALTH;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.attackerFacingSouth;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.lost;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.spawnAt;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.BloodSiphon;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.BloodSiphonCast;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.BloodSiphonSync;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CrimsonFlowerEntity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.DeepWounds;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.DeepWoundsPower;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAttachments;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperPicks;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.VerdictScytheEntity;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.hud.HudState;
import io.github.nimsolated.armsofanotherworld.hud.HudStateBuilder;
import io.github.nimsolated.armsofanotherworld.mastery.ClassPicks;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryPickService;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import io.github.nimsolated.armsofanotherworld.mastery.PickData;
import io.github.nimsolated.armsofanotherworld.stats.ModAttributes;
import io.github.nimsolated.armsofanotherworld.stats.PowerMultipliers;
import io.github.nimsolated.armsofanotherworld.stats.PowerSources;
import io.github.nimsolated.armsofanotherworld.stats.TimedAttributeBoosts;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The level 10 enhancements, with made-up game ticks (20 are one second). A player below level 10 is the control of each. */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CapstoneGameTests {

    private static final String TEMPLATE = "empty";
    private static final ResourceLocation REAPER = ModClasses.CRIMSON_REAPER;
    private static final double TOLERANCE = 1e-3;

    private CapstoneGameTests() {
    }

    private static ServerPlayer reaperAt(GameTestHelper helper, int level) {
        return GameTestSupport.withMastery(attackerFacingSouth(helper), level);
    }

    /** A fake player cannot be hurt, so the checks of health use one that can. */
    private static ServerPlayer hurtableReaperAt(GameTestHelper helper, int level) {
        return GameTestSupport.withMastery(GameTestSupport.activeHurtableReaper(helper), level);
    }

    private static void near(GameTestHelper helper, double actual, double expected, String what) {
        helper.assertTrue(Math.abs(actual - expected) < TOLERANCE, what + ": expected " + expected + " but was " + actual);
    }

    private static Function<UUID, ServerPlayer> lookupOf(ServerPlayer reaper) {
        Map<UUID, ServerPlayer> online = Map.of(reaper.getUUID(), reaper);
        return online::get;
    }

    /** Leftover scythes and flowers would be found by the tests of the structures next to this one, so each test takes its own away. */
    private static void cleanUp(GameTestHelper helper) {
        helper.getLevel().getEntitiesOfClass(VerdictScytheEntity.class, helper.getBounds().inflate(0, 10, 0)).forEach(Entity::discard);
        helper.getLevel().getEntitiesOfClass(CrimsonFlowerEntity.class, helper.getBounds()).forEach(Entity::discard);
    }

    private static double wp(ServerPlayer reaper) {
        return PowerSources.weaponPower(reaper, REAPER);
    }

    private static double op(ServerPlayer reaper) {
        return PowerSources.of(reaper, REAPER);
    }

    // ------------------------------------------------------------------ Deep Wounds

    @GameTest(template = TEMPLATE)
    public static void deepWoundsLastTwiceAsLongAtLevelTenAndAnotherHitRefreshesThem(GameTestHelper helper) {
        ServerPlayer reaper = reaperAt(helper, 10);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);
        DeepWounds.apply(reaper, target, 1, 100, 10);
        helper.assertValueEqual(target.getData(ReaperAttachments.DEEP_WOUNDS).owners().get(reaper.getUUID()).expiresAt(), 340L, "12 seconds, not 6");
        DeepWounds.apply(reaper, target, 1, 150, 10);
        helper.assertValueEqual(target.getData(ReaperAttachments.DEEP_WOUNDS).owners().get(reaper.getUUID()).expiresAt(), 390L, "refreshed to 12 seconds from the hit");

        ServerPlayer nine = reaperAt(helper, 9);
        Mob other = spawnAt(helper, EntityType.CREEPER, 1, 2);
        DeepWounds.apply(nine, other, 1, 100, 10);
        helper.assertValueEqual(other.getData(ReaperAttachments.DEEP_WOUNDS).owners().get(nine.getUUID()).expiresAt(), 220L, "level 9: 6 seconds");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void thePowerIsThirtyPercentHigherWhileAnyTargetHasTheMaximumStacksAndNotBefore(GameTestHelper helper) {
        ServerPlayer reaper = reaperAt(helper, 10);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);
        near(helper, wp(reaper), 10, "the Weapon Power before");
        near(helper, op(reaper), 10, "the Otherworldly Power before");

        DeepWounds.apply(reaper, target, 5, 0, 10);
        near(helper, wp(reaper), 10, "five stacks are not the maximum");
        DeepWounds.apply(reaper, target, 1, 1, 10);
        near(helper, wp(reaper), 13, "six are: +30% Weapon Power");
        near(helper, op(reaper), 13, "and +30% Otherworldly Power");
        helper.assertTrue(PowerMultipliers.has(reaper, ReaperPicks.DEEP_WOUNDS_POWER_ID), "the boost is a named factor");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theBoostStaysWhileAnyOfTwoTargetsHasTheMaximumAndGoesWhenTheLastLosesIt(GameTestHelper helper) {
        ServerPlayer reaper = reaperAt(helper, 10);
        Mob first = spawnAt(helper, EntityType.CREEPER, 0, 2);
        Mob second = spawnAt(helper, EntityType.CREEPER, 1, 2);
        DeepWounds.apply(reaper, first, 6, 0, 10);
        DeepWounds.apply(reaper, second, 6, 100, 10);
        near(helper, wp(reaper), 13, "both at the maximum");

        first.discard();
        DeepWoundsPower.check(reaper, 110);
        near(helper, wp(reaper), 13, "the first is gone, the second still has it");

        second.kill();
        DeepWoundsPower.check(reaper, 120);
        near(helper, wp(reaper), 10, "the second died, so the boost is off");
        helper.assertTrue(!PowerMultipliers.has(reaper, ReaperPicks.DEEP_WOUNDS_POWER_ID), "and the factor is gone");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theBoostEndsWhenTheStacksExpireOrFallBelowTheMaximum(GameTestHelper helper) {
        ServerPlayer reaper = reaperAt(helper, 10);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);
        DeepWounds.apply(reaper, target, 6, 0, 10);

        DeepWoundsPower.check(reaper, 240);
        near(helper, wp(reaper), 13, "the stacks last until tick 240, so at 240 the boost is still on");
        DeepWoundsPower.check(reaper, 241);
        near(helper, wp(reaper), 10, "a tick later they have run out");

        DeepWounds.apply(reaper, target, 6, 300, 10);
        near(helper, wp(reaper), 13, "applied again, it is back");
        MasteryPickService.pick(reaper, REAPER, ReaperPicks.DEEP_WOUNDS_LEVEL, PickOption.B);
        DeepWoundsPower.check(reaper, 301);
        near(helper, wp(reaper), 10, "with Deeper Wounds picked now the maximum is 12, so six stacks are not it");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void withDeeperWoundsTheBoostNeedsTwelveStacks(GameTestHelper helper) {
        ServerPlayer reaper = reaperAt(helper, 10);
        MasteryPickService.pick(reaper, REAPER, ReaperPicks.DEEP_WOUNDS_LEVEL, PickOption.B);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);

        DeepWounds.apply(reaper, target, 6, 0, 10);
        near(helper, wp(reaper), 10, "six stacks are not the maximum of twelve");
        DeepWounds.apply(reaper, target, 6, 1, 10);
        near(helper, wp(reaper), 13, "twelve are");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void belowLevelTenTheMaximumStacksGiveNoBoost(GameTestHelper helper) {
        ServerPlayer reaper = reaperAt(helper, 9);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);
        DeepWounds.apply(reaper, target, 6, 0, 10);
        near(helper, wp(reaper), 10, "level 9");
        helper.assertValueEqual(reaper.getData(ReaperAttachments.CAPPED_TARGETS).size(), 0, "no target is kept");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theBoostMultipliesAPactsBonusToo(GameTestHelper helper) {
        ServerPlayer reaper = reaperAt(helper, 10);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);
        ReaperAbilities.cast(reaper, 2, 0);
        near(helper, op(reaper), 16, "the 10 base and the 6 of the Pact");

        DeepWounds.apply(reaper, target, 6, 0, 10);
        near(helper, op(reaper), 16 * 1.3, "all of it is multiplied");
        cleanUp(helper);
        helper.succeed();
    }

    // ------------------------------------------------------------------ Blood Siphon

    private static boolean linked(ServerPlayer reaper) {
        return reaper.getExistingDataOrNull(ReaperAttachments.SIPHON_LINK) != null;
    }

    @GameTest(template = TEMPLATE)
    public static void theLinkOfLevelTenRunsForThirtySecondsAndTellsTheClientsAnEndAfterEveryDrain(GameTestHelper helper) {
        ServerPlayer reaper = reaperAt(helper, 10);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 4);
        List<Long> ends = new ArrayList<>();
        BloodSiphonSync.observe(new BloodSiphonSync.Observer() {
            @Override
            public void extended(ServerPlayer who, LivingEntity at, long endsAt) {
                ends.add(endsAt);
            }
        });
        try {
            ReaperAbilities.cast(reaper, 1, 0);
            for (int second = 1; second <= 30; second++) {
                BloodSiphonCast.tick(reaper, second * 20L);
            }
        } finally {
            BloodSiphonSync.stopObserving();
        }
        helper.assertTrue(linked(reaper), "still linked after 30 seconds, where the usual link ended after 6");
        near(helper, lost(target), BloodSiphon.healthPerInstance(10) * 30, "thirty drains");
        helper.assertValueEqual(ends.size(), 30, "an end was told after each drain");
        helper.assertTrue(ends.get(29) > 30 * 20L + 20, "and each is a little past the next drain: " + ends.get(29));
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theLinkOfLevelTenBreaksPastTwentyFourBlocksAndNotAtTwentyThree(GameTestHelper helper) {
        ServerPlayer reaper = reaperAt(helper, 10);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 4);
        ReaperAbilities.cast(reaper, 1, 0);

        target.moveTo(target.getX(), reaper.getY() + 23, target.getZ());
        GameTestSupport.assertInsideTheTestArea(helper, target);
        BloodSiphonCast.tick(reaper, 20);
        helper.assertTrue(linked(reaper), "23 blocks away it holds (18 blocks broke the usual link)");
        target.moveTo(target.getX(), reaper.getY() + 25, target.getZ());
        GameTestSupport.assertInsideTheTestArea(helper, target);
        BloodSiphonCast.tick(reaper, 40);
        helper.assertTrue(!linked(reaper), "25 blocks away it breaks");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theLinkOfLevelTenEndsWhenItsTargetDiesAndBelowLevelTenItStillEndsAfterSixDrains(GameTestHelper helper) {
        ServerPlayer reaper = reaperAt(helper, 10);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 4);
        ReaperAbilities.cast(reaper, 1, 0);
        BloodSiphonCast.tick(reaper, 20);
        target.kill();
        BloodSiphonCast.tick(reaper, 40);
        helper.assertTrue(!linked(reaper), "the target died, so the link ended");

        ServerPlayer nine = reaperAt(helper, 9);
        Mob other = spawnAt(helper, EntityType.CREEPER, 0, 4);
        ReaperAbilities.cast(nine, 1, 0);
        for (int second = 1; second <= 6; second++) {
            BloodSiphonCast.tick(nine, second * 20L);
        }
        helper.assertTrue(!linked(nine), "level 9: six drains and it ends");
        near(helper, lost(other), BloodSiphon.healthPerInstance(9) * 6, "six drains");
        cleanUp(helper);
        helper.succeed();
    }

    // ------------------------------------------------------------------ Crimson Pact

    @GameTest(template = TEMPLATE)
    public static void theCrimsonPactOfLevelTenCostsNoHealthAndGivesTheFullBonusEvenAtLowHealth(GameTestHelper helper) {
        ServerPlayer reaper = hurtableReaperAt(helper, 10);
        ReaperAbilities.cast(reaper, 2, 0);
        near(helper, reaper.getHealth(), 20, "no health was paid");
        near(helper, PowerSources.of(reaper, REAPER), 16, "and the bonus is 150% of the 4 it would have cost");

        ServerPlayer low = hurtableReaperAt(helper, 10);
        low.setHealth(5f);
        ReaperAbilities.cast(low, 2, 0);
        near(helper, low.getHealth(), 5, "at 5 health nothing is paid either");
        near(helper, PowerSources.of(low, REAPER), 16, "and the bonus is the same 6");

        ServerPlayer nine = hurtableReaperAt(helper, 9);
        ReaperAbilities.cast(nine, 2, 0);
        near(helper, nine.getHealth(), 16, "level 9 still pays 4");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aLowHealthPactBelowLevelTenGivesLessWhereLevelTenGivesTheFullBonus(GameTestHelper helper) {
        ServerPlayer nine = hurtableReaperAt(helper, 9);
        nine.setHealth(2f);
        ReaperAbilities.cast(nine, 2, 0);
        near(helper, PowerSources.of(nine, REAPER), 10 + 1.5 * 1, "level 9 at 2 health can only pay 1");

        ServerPlayer ten = hurtableReaperAt(helper, 10);
        ten.setHealth(2f);
        ReaperAbilities.cast(ten, 2, 0);
        near(helper, PowerSources.of(ten, REAPER), 16, "level 10 gives the full 6");
        cleanUp(helper);
        helper.succeed();
    }

    // ------------------------------------------------------------------ Crimson Flower

    private static CrimsonFlowerEntity plantOne(GameTestHelper helper, ServerPlayer reaper) {
        for (int y = 1; y <= 3; y++) {
            helper.setBlock(new BlockPos(2, y, 8), Blocks.STONE);
        }
        ReaperAbilities.cast(reaper, 3, 0);
        List<CrimsonFlowerEntity> planted = helper.getLevel().getEntitiesOfClass(CrimsonFlowerEntity.class, helper.getBounds());
        helper.assertValueEqual(planted.size(), 1, "one flower was planted");
        return planted.get(0);
    }

    private static double resistance(ServerPlayer player) {
        return player.getAttributeValue(ModAttributes.WEAPON_RESISTANCE);
    }

    private static double otherworldlyResistance(ServerPlayer player) {
        return player.getAttributeValue(ModAttributes.OTHERWORLDLY_RESISTANCE);
    }

    @GameTest(template = TEMPLATE)
    public static void theOwnerInsideTheBurstOfLevelTenTakesNothingAndGetsThirtyResistanceForTwelveSeconds(GameTestHelper helper) {
        ServerPlayer reaper = reaperAt(helper, 10);
        reaper.setHealth(reaper.getMaxHealth());
        CrimsonFlowerEntity flower = plantOne(helper, reaper);
        helper.assertTrue(flower.grantsGuard(), "the flower carries it");

        long now = helper.getLevel().getGameTime();
        flower.burst(helper.getLevel(), lookupOf(reaper));

        near(helper, reaper.getHealth(), 20, "the burst did not hurt its owner");
        near(helper, resistance(reaper), 30, "Weapon Resistance");
        near(helper, otherworldlyResistance(reaper), 30, "Otherworldly Resistance");
        HudState hud = HudStateBuilder.of(reaper, now);
        helper.assertValueEqual(hud.guardEndsAt(), now + 240, "the HUD is told when it ends");
        helper.assertValueEqual(hud.guardResistance(), 30, "and how much it gives");
        TimedAttributeBoosts.tick(reaper, now + 239);
        near(helper, resistance(reaper), 30, "still there at 11.95 seconds");
        TimedAttributeBoosts.tick(reaper, now + 240);
        near(helper, resistance(reaper), 0, "gone at 12 seconds");
        helper.assertValueEqual(HudStateBuilder.of(reaper, now + 240).guardEndsAt(), 0L, "and the HUD shows it no more");
        near(helper, otherworldlyResistance(reaper), 0, "both");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aSecondBurstRefreshesTheGuardAndAnOwnerOutsideAwayOrBelowLevelTenGetsNone(GameTestHelper helper) {
        ServerPlayer reaper = reaperAt(helper, 10);
        CrimsonFlowerEntity first = plantOne(helper, reaper);
        long now = helper.getLevel().getGameTime();
        first.burst(helper.getLevel(), lookupOf(reaper));
        near(helper, resistance(reaper), 30, "after the first burst");
        first.discard();

        reaper.setData(ReaperAttachments.ABILITY_COOLDOWNS, reaper.getData(ReaperAttachments.ABILITY_COOLDOWNS).cleared(ReaperAbilities.CRIMSON_FLOWER));
        CrimsonFlowerEntity second = plantOne(helper, reaper);
        second.burst(helper.getLevel(), lookupOf(reaper));
        near(helper, resistance(reaper), 30, "a second burst refreshes it, the two do not add up");
        TimedAttributeBoosts.tick(reaper, now + 240);
        near(helper, resistance(reaper), 0, "and one expiry takes it all off");
        second.discard();

        ServerPlayer outside = reaperAt(helper, 10);
        CrimsonFlowerEntity far = plantOne(helper, outside);
        outside.setPos(outside.getX(), outside.getY() + 30, outside.getZ());
        far.burst(helper.getLevel(), lookupOf(outside));
        near(helper, resistance(outside), 0, "an owner far from the burst gets nothing");
        far.discard();

        ServerPlayer away = reaperAt(helper, 10);
        CrimsonFlowerEntity awayFlower = plantOne(helper, away);
        awayFlower.burst(helper.getLevel(), id -> null);
        near(helper, resistance(away), 0, "an owner who is not around gets nothing");
        awayFlower.discard();

        ServerPlayer nine = reaperAt(helper, 9);
        CrimsonFlowerEntity usual = plantOne(helper, nine);
        helper.assertTrue(!usual.grantsGuard(), "level 9: no guard");
        usual.burst(helper.getLevel(), lookupOf(nine));
        near(helper, resistance(nine), 0, "and none is given");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theGuardFlagSurvivesASaveAndTheBurstStillHurtsOthers(GameTestHelper helper) {
        ServerPlayer reaper = reaperAt(helper, 10);
        CrimsonFlowerEntity flower = plantOne(helper, reaper);
        CompoundTag saved = new CompoundTag();
        flower.save(saved);
        CrimsonFlowerEntity again = (CrimsonFlowerEntity) EntityType.create(saved, helper.getLevel()).orElseThrow();
        helper.assertTrue(again.grantsGuard(), "saved with the flower");

        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 4);
        target.setPos(flower.getX() + 1, flower.getY(), flower.getZ());
        GameTestSupport.assertInsideTheTestArea(helper, target);
        flower.burst(helper.getLevel(), lookupOf(reaper));
        helper.assertTrue(lost(target) > 0, "others are hurt as before");
        cleanUp(helper);
        helper.succeed();
    }

    // ------------------------------------------------------------------ Verdict of the Blood God

    private static List<VerdictScytheEntity> scythes(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(VerdictScytheEntity.class, helper.getBounds().inflate(0, 10, 0));
    }

    private static void land(GameTestHelper helper, VerdictScytheEntity scythe, Function<UUID, ServerPlayer> online) {
        for (int tick = 0; tick < 60 && !scythe.isRemoved(); tick++) {
            scythe.step(helper.getLevel(), online);
        }
    }

    private static int kills(ServerPlayer reaper) {
        return MasteryPickService.counter(reaper, REAPER, ReaperPicks.COUNTER_VERDICT_KILLS);
    }

    private static void freeTheCooldown(ServerPlayer reaper) {
        reaper.setData(ReaperAttachments.ABILITY_COOLDOWNS, reaper.getData(ReaperAttachments.ABILITY_COOLDOWNS).cleared(ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD));
    }

    @GameTest(template = TEMPLATE)
    public static void aKillByTheLandingCountsAndTheNextLandingAddsThirteenThousandthsMoreOfTheMissingHealth(GameTestHelper helper) {
        ServerPlayer reaper = reaperAt(helper, 10);
        Mob dying = spawnAt(helper, EntityType.CREEPER, 0, 4);
        dying.setHealth(5f);

        ReaperAbilities.cast(reaper, 4, 0);
        land(helper, scythes(helper).get(0), lookupOf(reaper));
        helper.assertTrue(!dying.isAlive(), "the landing killed it");
        helper.assertValueEqual(kills(reaper), 1, "and it counts");

        scythes(helper).forEach(Entity::discard);
        dying.discard();
        freeTheCooldown(reaper);
        Mob next = spawnAt(helper, EntityType.CREEPER, 0, 4);
        next.setHealth(170f);
        ReaperAbilities.cast(reaper, 4, 0);
        helper.assertValueEqual(scythes(helper).get(0).countsKills(), true, "the scythe counts kills");
        near(helper, scythes(helper).get(0).missingShare(), 0.3 * 1.013, "its share is 30% grown by one kill");
        land(helper, scythes(helper).get(0), lookupOf(reaper));
        near(helper, lost(next), 30 + 10 + 0.3 * 1.013 * 30, "the 30 it was missing, 10 power and 30.39% of those 30");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aTargetThatDiesBeforeTheScytheLandsAddsNothingAndGivesTheCooldownBack(GameTestHelper helper) {
        ServerPlayer reaper = reaperAt(helper, 10);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 4);

        ReaperAbilities.cast(reaper, 4, 0);
        helper.assertTrue(reaper.getData(ReaperAttachments.ABILITY_COOLDOWNS).remainingTicks(ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD, 0) > 0, "the cooldown started");
        VerdictScytheEntity scythe = scythes(helper).get(0);
        for (int tick = 0; tick < 20; tick++) {
            scythe.step(helper.getLevel(), lookupOf(reaper));
        }
        target.kill();
        land(helper, scythe, lookupOf(reaper));

        helper.assertTrue(scythe.isRemoved(), "the scythe vanished without landing");
        helper.assertValueEqual(kills(reaper), 0, "so it counts no kill: the bonus cannot be farmed that way");
        helper.assertValueEqual(reaper.getData(ReaperAttachments.ABILITY_COOLDOWNS).remainingTicks(ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD, 0), 0L, "and the cooldown is back");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aTargetThatSurvivesOrIsKilledByAnythingElseAfterwardsCountsNoKill(GameTestHelper helper) {
        ServerPlayer reaper = reaperAt(helper, 10);
        Mob survivor = spawnAt(helper, EntityType.CREEPER, 0, 4);

        ReaperAbilities.cast(reaper, 4, 0);
        land(helper, scythes(helper).get(0), lookupOf(reaper));
        helper.assertTrue(survivor.isAlive(), "it survived the landing");
        survivor.kill();
        helper.assertValueEqual(kills(reaper), 0, "killing it afterwards by anything else adds nothing");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void noOwnerOrALevelBelowTenCountsNoKill(GameTestHelper helper) {
        ServerPlayer reaper = reaperAt(helper, 10);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 4);
        target.setHealth(5f);
        ReaperAbilities.cast(reaper, 4, 0);
        land(helper, scythes(helper).get(0), id -> null);
        helper.assertTrue(!target.isAlive(), "it killed the target");
        helper.assertValueEqual(kills(reaper), 0, "with no owner around there is nobody to count it for");

        ServerPlayer nine = reaperAt(helper, 9);
        Mob other = spawnAt(helper, EntityType.CREEPER, 0, 4);
        other.setHealth(5f);
        scythes(helper).forEach(Entity::discard);
        ReaperAbilities.cast(nine, 4, 0);
        helper.assertTrue(!scythes(helper).get(0).countsKills(), "level 9: the scythe does not count");
        land(helper, scythes(helper).get(0), lookupOf(nine));
        helper.assertTrue(!other.isAlive(), "it killed the target");
        helper.assertValueEqual(kills(nine), 0, "and counted nothing");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theKillCountSurvivesEveryResetDeathAndBothCodecs(GameTestHelper helper) {
        ServerPlayer before = reaperAt(helper, 10);
        ServerPlayer after = GameTestSupport.fakePlayer(helper);
        MasteryPickService.pick(before, REAPER, 1, PickOption.A);
        MasteryPickService.addCounter(before, REAPER, ReaperPicks.COUNTER_VERDICT_KILLS, 4);

        MasteryPickService.respec(before, REAPER, 100);
        helper.assertValueEqual(kills(before), 4, "a player's reset keeps it");
        MasteryPickService.pick(before, REAPER, 1, PickOption.B);
        MasteryPickService.forceRespec(before, REAPER);
        helper.assertValueEqual(kills(before), 4, "an operator's reset keeps it");
        MasteryPickService.pick(before, REAPER, 1, PickOption.B);
        MasteryPickService.respec(before, REAPER, 100);
        MasteryPickService.clearRespecCooldowns(before);
        helper.assertValueEqual(kills(before), 4, "and so does clearing the wait");

        after.restoreFrom(before, false);
        helper.assertValueEqual(kills(after), 4, "death keeps it");

        PickData data = PickData.EMPTY.with(REAPER, MasteryPickService.picksOf(before, REAPER));
        Tag stored = PickData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
        helper.assertValueEqual(PickData.CODEC.parse(NbtOps.INSTANCE, stored).getOrThrow(), data, "the saved form");
        ByteBuf buffer = Unpooled.buffer();
        PickData.STREAM_CODEC.encode(buffer, data);
        helper.assertValueEqual(PickData.STREAM_CODEC.decode(buffer), data, "the network form");

        CompoundTag counters = new CompoundTag();
        counters.putInt("verdict_kills", 2);
        counters.putInt("", 9);
        counters.putInt("negative", -4);
        CompoundTag classTag = new CompoundTag();
        classTag.put("counters", counters);
        CompoundTag root = new CompoundTag();
        root.put(REAPER.toString(), classTag);
        ClassPicks loaded = PickData.CODEC.parse(NbtOps.INSTANCE, root).getOrThrow().of(REAPER);
        helper.assertValueEqual(loaded.counters(), Map.of("verdict_kills", 2), "a counter with no name or a negative value is dropped");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theScytheKeepsItsShareAndKillCountingThroughASave(GameTestHelper helper) {
        ServerPlayer reaper = reaperAt(helper, 10);
        MasteryPickService.addCounter(reaper, REAPER, ReaperPicks.COUNTER_VERDICT_KILLS, 3);
        spawnAt(helper, EntityType.CREEPER, 0, 4);
        ReaperAbilities.cast(reaper, 4, 0);
        VerdictScytheEntity scythe = scythes(helper).get(0);

        CompoundTag saved = new CompoundTag();
        scythe.save(saved);
        VerdictScytheEntity again = (VerdictScytheEntity) EntityType.create(saved, helper.getLevel()).orElseThrow();
        helper.assertTrue(again.countsKills(), "it still counts kills");
        near(helper, again.missingShare(), 0.3 * Math.pow(1.013, 3), "and its share is 30% grown by the 3 kills of the cast");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theKillCountIsOnTheMenuAsALineWithATranslation(GameTestHelper helper) throws java.io.IOException {
        helper.assertValueEqual(ReaperPicks.BOOK.counters(), List.of(ReaperPicks.COUNTER_VERDICT_KILLS), "the Reaper's book lists the counter");
        String key = ReaperPicks.BOOK.counterKey(ReaperPicks.COUNTER_VERDICT_KILLS);
        helper.assertValueEqual(key, "pick.armsofanotherworld.crimson_reaper.counter.verdict_kills", "by the convention");
        try (java.io.InputStream stream = CapstoneGameTests.class.getResourceAsStream("/assets/" + ModIdentity.MOD_ID + "/lang/en_us.json")) {
            String lang = new String(stream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            helper.assertTrue(lang.contains("\"" + key + "\""), "missing " + key);
        }
        cleanUp(helper);
        helper.succeed();
    }

    // ------------------------------------------------------------------ the helpers that a class can reuse

    @GameTest(template = TEMPLATE)
    public static void powerFactorsMultiplyEachOtherAndCanBeTakenOffOneByOne(GameTestHelper helper) {
        ServerPlayer player = GameTestSupport.fakePlayer(helper);
        ResourceLocation first = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "test_first");
        ResourceLocation second = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "test_second");
        near(helper, PowerMultipliers.factor(player), 1.0, "none");

        PowerMultipliers.set(player, first, 1.5);
        PowerMultipliers.set(player, second, 2.0);
        near(helper, PowerMultipliers.factor(player), 3.0, "the product");
        PowerMultipliers.set(player, first, 1.1);
        near(helper, PowerMultipliers.factor(player), 2.2, "a source's own factor is replaced");
        PowerMultipliers.remove(player, second);
        near(helper, PowerMultipliers.factor(player), 1.1, "one taken off");
        PowerMultipliers.remove(player, first);
        near(helper, PowerMultipliers.factor(player), 1.0, "and the other");
        helper.assertTrue(!player.hasData(io.github.nimsolated.armsofanotherworld.stats.StatAttachments.POWER_MULTIPLIERS), "nothing is kept");

        for (double bad : new double[] {0, -1, Double.NaN, Double.POSITIVE_INFINITY}) {
            try {
                PowerMultipliers.set(player, first, bad);
                helper.fail("a factor of " + bad + " should be refused");
            } catch (IllegalArgumentException expected) {
                // Refused, as wanted.
            }
        }
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aTimedBoostAddsItsAmountsRefreshesEndsAndIsTakenOffWhenThePlayerDies(GameTestHelper helper) {
        ServerPlayer player = GameTestSupport.fakePlayer(helper);
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "test_boost");

        TimedAttributeBoosts.grant(player, id, Map.of(ModAttributes.WEAPON_RESISTANCE, 10.0, ModAttributes.OTHERWORLDLY_RESISTANCE, 20.0), 100, 0);
        near(helper, resistance(player), 10, "Weapon Resistance");
        near(helper, otherworldlyResistance(player), 20, "Otherworldly Resistance");
        helper.assertTrue(TimedAttributeBoosts.isActive(player, id), "active");

        TimedAttributeBoosts.grant(player, id, Map.of(ModAttributes.WEAPON_RESISTANCE, 10.0, ModAttributes.OTHERWORLDLY_RESISTANCE, 20.0), 100, 80);
        near(helper, resistance(player), 10, "granted again it is refreshed and not added twice");
        TimedAttributeBoosts.tick(player, 179);
        near(helper, resistance(player), 10, "the refreshed boost lasts until 180");
        TimedAttributeBoosts.tick(player, 180);
        near(helper, resistance(player), 0, "and ends then");
        helper.assertTrue(!TimedAttributeBoosts.isActive(player, id), "nothing is kept");

        TimedAttributeBoosts.grant(player, id, Map.of(ModAttributes.WEAPON_RESISTANCE, 10.0), 1000, 200);
        player.setHealth(0f);
        TimedAttributeBoosts.tick(player, 201);
        near(helper, resistance(player), 0, "a player who died loses it at once");
        cleanUp(helper);
        helper.succeed();
    }
}
