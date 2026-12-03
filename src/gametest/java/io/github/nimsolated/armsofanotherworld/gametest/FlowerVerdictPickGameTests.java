package io.github.nimsolated.armsofanotherworld.gametest;

import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.HEALTH;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.attackerFacingSouth;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.lost;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.spawnAt;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CrimsonFlowerEntity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CrimsonPactCast;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.DeepWoundsStacks;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAttachments;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperCombat;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperPicks;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.VerdictScytheEntity;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.hud.HudStateBuilder;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryPickService;
import io.github.nimsolated.armsofanotherworld.stats.ModAttributes;
import io.github.nimsolated.armsofanotherworld.stats.ModDamageTypes;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The picks of mastery level 6 (Crimson Flower) and level 7 (Verdict of the Blood God), with made-up game ticks (20 are one second). */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FlowerVerdictPickGameTests {

    private static final String TEMPLATE = "empty";
    private static final ResourceLocation REAPER = ModClasses.CRIMSON_REAPER;
    private static final double TOLERANCE = 1e-3;

    private FlowerVerdictPickGameTests() {
    }

    private static ServerPlayer reaperWith(GameTestHelper helper, int masteryLevel, int pickLevel, PickOption option) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), masteryLevel);
        helper.assertValueEqual(MasteryPickService.pick(reaper, REAPER, pickLevel, option), MasteryPickService.PickOutcome.PICKED, "the pick");
        return reaper;
    }

    private static void near(GameTestHelper helper, double actual, double expected, String what) {
        helper.assertTrue(Math.abs(actual - expected) < TOLERANCE, what + ": expected " + expected + " but was " + actual);
    }

    private static Function<UUID, ServerPlayer> lookupOf(ServerPlayer reaper) {
        Map<UUID, ServerPlayer> online = Map.of(reaper.getUUID(), reaper);
        return online::get;
    }

    private static int stacks(Mob target, ServerPlayer reaper) {
        DeepWoundsStacks state = target.getExistingDataOrNull(ReaperAttachments.DEEP_WOUNDS);
        return state == null ? 0 : state.stacks(reaper.getUUID());
    }

    // ------------------------------------------------------------------ level 6: Crimson Flower

    private static long flowerCooldownLeft(ServerPlayer reaper, long now) {
        return reaper.getData(ReaperAttachments.ABILITY_COOLDOWNS).remainingTicks(ReaperAbilities.CRIMSON_FLOWER, now);
    }

    private static CrimsonFlowerEntity plantOne(GameTestHelper helper, ServerPlayer reaper) {
        for (int y = 1; y <= 3; y++) {
            helper.setBlock(new BlockPos(2, y, 8), Blocks.STONE);
        }
        ReaperAbilities.cast(reaper, 3, 0);
        List<CrimsonFlowerEntity> planted = helper.getLevel().getEntitiesOfClass(CrimsonFlowerEntity.class, helper.getBounds());
        helper.assertValueEqual(planted.size(), 1, "one flower was planted");
        return planted.get(0);
    }

    /**
     * A creeper this many blocks from the flower's middle, at this angle around it. Creepers are 0.6 blocks wide, so along an axis (0, 90, 180 or 270
     * degrees) its nearest point is 0.3 closer, and at other angles its corner is a little closer than that. The flower is near the template's south-west
     * corner, so the far ones are placed between 270 and 360 degrees to stay inside it; mirrored angles keep the nearest point's distance.
     */
    private static Mob around(GameTestHelper helper, CrimsonFlowerEntity flower, double blocks, double degrees) {
        Mob mob = spawnAt(helper, EntityType.CREEPER, 0, 2);
        double radians = Math.toRadians(degrees);
        mob.setPos(flower.getX() + Math.cos(radians) * blocks, flower.getY(), flower.getZ() + Math.sin(radians) * blocks);
        GameTestSupport.assertInsideTheTestArea(helper, mob);
        return mob;
    }

    @GameTest(template = TEMPLATE)
    public static void theQuickerBloomBurstsAfterOneAndAHalfSecondsAndCoolsDownTenPercentFasterAndTheHudKnows(GameTestHelper helper) {
        ServerPlayer reaper = reaperWith(helper, 6, ReaperPicks.FLOWER_LEVEL, PickOption.A);

        CrimsonFlowerEntity flower = plantOne(helper, reaper);

        helper.assertValueEqual(flower.fuseTicks(), 30, "half of the 60 ticks");
        helper.assertValueEqual(flower.burstAtTick() - helper.getLevel().getGameTime(), 30L, "and the clients are told it bursts then");
        helper.assertValueEqual(flowerCooldownLeft(reaper, 0), 594L, "29.7 s, not 33 s");
        helper.assertValueEqual(HudStateBuilder.of(reaper, 100).cooldowns().get(ReaperAbilities.CRIMSON_FLOWER).totalTicks(), 594L, "and the HUD says so");
        near(helper, flower.radiusBlocks(), 6, "the radius is the usual 6");
        helper.assertTrue(!flower.stacksByDistance(), "and it puts no stacks");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void withoutThePickOrWithTheOtherOneTheFlowerHasTheUsualFuseCooldownAndRadius(GameTestHelper helper) {
        ServerPlayer none = GameTestSupport.withMastery(attackerFacingSouth(helper), 6);
        CrimsonFlowerEntity first = plantOne(helper, none);
        helper.assertValueEqual(first.fuseTicks(), 60, "no pick: the fuse");
        helper.assertValueEqual(flowerCooldownLeft(none, 0), 660L, "no pick: the cooldown");
        near(helper, first.radiusBlocks(), 6, "no pick: the radius");
        first.discard();

        ServerPlayer sharpened = reaperWith(helper, 6, ReaperPicks.FLOWER_LEVEL, PickOption.B);
        CrimsonFlowerEntity second = plantOne(helper, sharpened);
        helper.assertValueEqual(second.fuseTicks(), 60, "Sharpened Petals: the fuse is not shorter");
        helper.assertValueEqual(flowerCooldownLeft(sharpened, 0), 660L, "and the cooldown is not shorter");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theSharpenedPetalsReachNineBlocksAndGiveSixFourOrTwoStacksByDistanceStoringTheWeaponPowerFromPlanting(GameTestHelper helper) {
        ServerPlayer reaper = reaperWith(helper, 6, ReaperPicks.FLOWER_LEVEL, PickOption.B);
        reaper.getAttribute(ModAttributes.WEAPON_POWER).setBaseValue(10);
        CrimsonFlowerEntity flower = plantOne(helper, reaper);
        near(helper, flower.radiusBlocks(), 9, "the radius the clients are told");
        Mob core = around(helper, flower, 3.0, 0);
        Mob middleNear = around(helper, flower, 3.5, 300);
        Mob middleFar = around(helper, flower, 4.7, 330);
        Mob edgeNear = around(helper, flower, 4.9, 0);
        Mob edgeFar = around(helper, flower, 8.8, 300);
        Mob outside = around(helper, flower, 9.9, 315);
        reaper.getAttribute(ModAttributes.WEAPON_POWER).setBaseValue(0);

        flower.burst(helper.getLevel(), lookupOf(reaper));

        helper.assertValueEqual(stacks(core, reaper), 6, "within 3 blocks of the flower");
        helper.assertValueEqual(stacks(middleNear, reaper), 4, "just past 3 blocks");
        helper.assertValueEqual(stacks(middleFar, reaper), 4, "within half of the radius, at the nearest point 4.4");
        helper.assertValueEqual(stacks(edgeNear, reaper), 2, "just past half of the radius");
        helper.assertValueEqual(stacks(edgeFar, reaper), 2, "near the edge");
        for (Mob hit : new Mob[] {core, middleNear, middleFar, edgeNear, edgeFar}) {
            near(helper, lost(hit), 26, "the burst still deals 2.6 times the 10 power");
        }
        near(helper, lost(outside), 0, "past the 9 blocks nothing is hurt");
        helper.assertValueEqual(stacks(outside, reaper), 0, "and nothing bleeds");
        helper.assertValueEqual(core.getData(ReaperAttachments.DEEP_WOUNDS).owners().get(reaper.getUUID()).powerSnapshots().get(0), 20.0, "the stacks stored the 10 base and 10 attribute Weapon Power of planting, not the 10 of the burst");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aBloodlessTargetIsHurtWithoutBleedingAndAnOwnerWhoIsNotAroundGivesNoStacks(GameTestHelper helper) {
        ServerPlayer reaper = reaperWith(helper, 6, ReaperPicks.FLOWER_LEVEL, PickOption.B);
        CrimsonFlowerEntity flower = plantOne(helper, reaper);
        Mob golem = spawnAt(helper, EntityType.IRON_GOLEM, 0, 2);
        golem.setPos(flower.getX() + 2, flower.getY(), flower.getZ());
        GameTestSupport.assertInsideTheTestArea(helper, golem);
        Mob creeper = around(helper, flower, 2.0, 120);

        flower.burst(helper.getLevel(), lookupOf(reaper));
        helper.assertTrue(lost(golem) > 0, "a bloodless target is hurt");
        helper.assertValueEqual(stacks(golem, reaper), 0, "but does not bleed");
        helper.assertValueEqual(stacks(creeper, reaper), 6, "a target that bleeds does");
        flower.discard();

        ServerPlayer away = reaperWith(helper, 6, ReaperPicks.FLOWER_LEVEL, PickOption.B);
        CrimsonFlowerEntity second = plantOne(helper, away);
        Mob other = around(helper, second, 2.0, 0);
        second.burst(helper.getLevel(), id -> null);
        helper.assertTrue(lost(other) > 0, "the burst of a flower whose owner is away still hurts");
        helper.assertValueEqual(stacks(other, away), 0, "but puts no stacks");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void withoutThePickOrWithQuickerBloomABurstPutsNoStacksAndStopsAtSixBlocks(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 6);
        CrimsonFlowerEntity flower = plantOne(helper, reaper);
        Mob inside = around(helper, flower, 3.0, 0);
        Mob beyond = around(helper, flower, 7.0, 0);

        flower.burst(helper.getLevel(), lookupOf(reaper));

        near(helper, lost(inside), 26, "inside 6 blocks");
        near(helper, lost(beyond), 0, "7 blocks away is out of reach without the pick");
        helper.assertValueEqual(stacks(inside, reaper), 0, "and no stacks");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aResetOrALowerLevelAfterPlantingChangesNothingAndTheFlowerKeepsItsPicksThroughASave(GameTestHelper helper) {
        ServerPlayer reaper = reaperWith(helper, 6, ReaperPicks.FLOWER_LEVEL, PickOption.B);
        CrimsonFlowerEntity flower = plantOne(helper, reaper);
        MasteryPickService.forceRespec(reaper, REAPER);
        GameTestSupport.withMastery(reaper, 0);

        CompoundTag saved = new CompoundTag();
        flower.save(saved);
        CrimsonFlowerEntity again = (CrimsonFlowerEntity) net.minecraft.world.entity.EntityType.create(saved, helper.getLevel()).orElseThrow();
        near(helper, again.radiusBlocks(), 9, "the radius, saved with the flower");
        helper.assertTrue(again.stacksByDistance(), "the pick");
        near(helper, again.weaponPowerAtPlanting(), flower.weaponPowerAtPlanting(), "the Weapon Power");

        Mob far = around(helper, flower, 8.5, 315);
        flower.burst(helper.getLevel(), lookupOf(reaper));
        helper.assertValueEqual(stacks(far, reaper), 2, "the reset changed nothing: still 9 blocks and stacks");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aFlowerSavedBeforeThePicksExistedLoadsWithTheUsualRadius(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 6);
        CrimsonFlowerEntity flower = plantOne(helper, reaper);
        CompoundTag saved = new CompoundTag();
        flower.save(saved);
        saved.remove("radius_blocks");
        saved.remove("stacks_by_distance");
        saved.remove("wp_at_planting");

        CrimsonFlowerEntity old = (CrimsonFlowerEntity) net.minecraft.world.entity.EntityType.create(saved, helper.getLevel()).orElseThrow();
        near(helper, old.radiusBlocks(), 6, "the setting's radius");
        helper.assertTrue(!old.stacksByDistance(), "and no stacks");
        helper.succeed();
    }

    // ------------------------------------------------------------------ level 7: Verdict of the Blood God

    private static long verdictCooldownLeft(ServerPlayer reaper, long now) {
        return reaper.getData(ReaperAttachments.ABILITY_COOLDOWNS).remainingTicks(ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD, now);
    }

    private static List<VerdictScytheEntity> scythes(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(VerdictScytheEntity.class, helper.getBounds().inflate(0, 10, 0));
    }

    private static void runDelay(GameTestHelper helper, VerdictScytheEntity scythe, Function<UUID, ServerPlayer> online) {
        for (int tick = 0; tick < 60 && !scythe.isRemoved(); tick++) {
            scythe.step(helper.getLevel(), online);
        }
    }

    /** The Reaper a block further back, so that a target 7.5 blocks in front of them still stands inside the template. */
    private static ServerPlayer aBlockBack(ServerPlayer reaper) {
        reaper.moveTo(reaper.getX(), reaper.getY(), reaper.getZ() - 1, 0f, 0f);
        return reaper;
    }

    @GameTest(template = TEMPLATE)
    public static void theReachingVerdictReachesTwelveBlocksCoolsDownTenPercentFasterAndDealsTwiceThePower(GameTestHelper helper) {
        ServerPlayer reaper = aBlockBack(reaperWith(helper, 7, ReaperPicks.VERDICT_LEVEL, PickOption.A));
        Mob far = spawnAt(helper, EntityType.CREEPER, 0, 6.5);
        far.setHealth(170f);

        ReaperAbilities.cast(reaper, 4, 0);

        helper.assertValueEqual(scythes(helper).size(), 1, "a target 7.5 blocks away is picked");
        helper.assertValueEqual(verdictCooldownLeft(reaper, 0), 2340L, "117 s, not 130 s");
        helper.assertValueEqual(HudStateBuilder.of(reaper, 100).cooldowns().get(ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD).totalTicks(), 2340L, "and the HUD says so");
        runDelay(helper, scythes(helper).get(0), lookupOf(reaper));
        near(helper, far.getHealth(), 170 - (2 * 10 + 0.3 * 30), "200% of the 10 power plus 30% of the 30 missing");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theReachingVerdictIsOtherworldlyDamageAndStillDoesNotReach(GameTestHelper helper) {
        ServerPlayer reaper = reaperWith(helper, 7, ReaperPicks.VERDICT_LEVEL, PickOption.A);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 4);
        target.getAttribute(ModAttributes.OTHERWORLDLY_RESISTANCE).setBaseValue(100);
        target.getAttribute(ModAttributes.WEAPON_RESISTANCE).setBaseValue(100);

        ReaperAbilities.cast(reaper, 4, 0);
        runDelay(helper, scythes(helper).get(0), lookupOf(reaper));

        near(helper, lost(target), 20.0 / 2, "Otherworldly Resistance halves it and Weapon Resistance does not matter");
        helper.assertValueEqual(stacks(target, reaper), 0, "and it puts no stacks");

        scythes(helper).forEach(Entity::discard);
        target.discard();
        ServerPlayer none = aBlockBack(GameTestSupport.withMastery(attackerFacingSouth(helper), 7));
        spawnAt(helper, EntityType.CREEPER, 0, 6.5);
        ReaperAbilities.cast(none, 4, 0);
        helper.assertValueEqual(scythes(helper).size(), 0, "without the pick 7.5 blocks is out of the 6 block range");
        helper.assertValueEqual(verdictCooldownLeft(none, 0), 0L, "and the failed cast costs nothing");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theObjectiveVerdictIsWeaponDamageFromTheWeaponPowerWithATenPercentShorterCooldownAndTheUsualRange(GameTestHelper helper) {
        ServerPlayer reaper = reaperWith(helper, 7, ReaperPicks.VERDICT_LEVEL, PickOption.B);
        reaper.getAttribute(ModAttributes.WEAPON_POWER).setBaseValue(10);
        reaper.getAttribute(ModAttributes.OTHERWORLDLY_POWER).setBaseValue(50);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 4);
        target.setHealth(170f);
        target.getAttribute(ModAttributes.OTHERWORLDLY_RESISTANCE).setBaseValue(100);

        ReaperAbilities.cast(reaper, 4, 0);
        helper.assertValueEqual(verdictCooldownLeft(reaper, 0), 2340L, "117 s");
        helper.assertValueEqual(scythes(helper).get(0).isObjective(), true, "the scythe carries the pick");
        near(helper, scythes(helper).get(0).powerAtCast(), 20, "the 10 base and 10 extra Weapon Power, not the Otherworldly Power");
        runDelay(helper, scythes(helper).get(0), lookupOf(reaper));

        near(helper, target.getHealth(), 170 - (20 + 0.3 * 30), "100% of the 20 Weapon Power plus 30% of the 30 missing, and Otherworldly Resistance does nothing to it");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theObjectiveVerdictIsReducedByWeaponResistanceDoesNotKnockBackAndFillsTheTargetWithStacks(GameTestHelper helper) {
        ServerPlayer reaper = reaperWith(helper, 7, ReaperPicks.VERDICT_LEVEL, PickOption.B);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 4);
        target.getAttribute(ModAttributes.WEAPON_RESISTANCE).setBaseValue(100);
        Mob control = spawnAt(helper, EntityType.CREEPER, 1, 2);
        ReaperCombat.comboHit(reaper, control, 0);
        helper.assertTrue(control.getDeltaMovement().horizontalDistanceSqr() > 1e-6, "the attack button knocks back, so this check can see knockback");

        ReaperAbilities.cast(reaper, 4, 0);
        runDelay(helper, scythes(helper).get(0), lookupOf(reaper));

        near(helper, lost(target), 10.0 / 2, "Weapon Resistance 100 halves the 10 power");
        helper.assertTrue(target.getDeltaMovement().horizontalDistanceSqr() < 1e-6, "and the landing does not push the target");
        helper.assertValueEqual(stacks(target, reaper), 6, "the maximum Deep Wounds stacks after the delay");
        helper.assertValueEqual(target.getData(ReaperAttachments.DEEP_WOUNDS).owners().get(reaper.getUUID()).powerSnapshots().get(5), 10.0, "each storing the Weapon Power of the cast");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theObjectiveVerdictFillsNothingForATargetItKilledABloodlessOneOrAnOwnerWhoIsAway(GameTestHelper helper) {
        ServerPlayer reaper = reaperWith(helper, 7, ReaperPicks.VERDICT_LEVEL, PickOption.B);
        Mob dying = spawnAt(helper, EntityType.CREEPER, 0, 4);
        dying.setHealth(5f);
        ReaperAbilities.cast(reaper, 4, 0);
        runDelay(helper, scythes(helper).get(0), lookupOf(reaper));
        helper.assertTrue(!dying.isAlive(), "the landing killed it");
        helper.assertValueEqual(stacks(dying, reaper), 0, "so there is nothing to bleed");
        scythes(helper).forEach(Entity::discard);

        reaper.setData(ReaperAttachments.ABILITY_COOLDOWNS, reaper.getData(ReaperAttachments.ABILITY_COOLDOWNS).cleared(ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD));
        Mob golem = spawnAt(helper, EntityType.IRON_GOLEM, 0, 4);
        ReaperAbilities.cast(reaper, 4, 0);
        runDelay(helper, scythes(helper).get(0), lookupOf(reaper));
        helper.assertTrue(lost(golem) > 0, "a bloodless target is hurt");
        helper.assertValueEqual(stacks(golem, reaper), 0, "but does not bleed");
        golem.discard();
        scythes(helper).forEach(Entity::discard);

        reaper.setData(ReaperAttachments.ABILITY_COOLDOWNS, reaper.getData(ReaperAttachments.ABILITY_COOLDOWNS).cleared(ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD));
        Mob last = spawnAt(helper, EntityType.CREEPER, 0, 4);
        ReaperAbilities.cast(reaper, 4, 0);
        runDelay(helper, scythes(helper).get(0), id -> null);
        helper.assertTrue(lost(last) > 0, "a landing whose owner is away still hurts");
        helper.assertValueEqual(stacks(last, reaper), 0, "but puts no stacks");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theObjectiveVerdictStoresTheWeaponPowerAtTheCastAndAResetDuringTheDelayChangesNothing(GameTestHelper helper) {
        ServerPlayer reaper = reaperWith(helper, 7, ReaperPicks.VERDICT_LEVEL, PickOption.B);
        reaper.getAttribute(ModAttributes.WEAPON_POWER).setBaseValue(0);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 4);
        target.getAttribute(ModAttributes.WEAPON_RESISTANCE).setBaseValue(0);
        ReaperAbilities.cast(reaper, 4, 0);
        VerdictScytheEntity scythe = scythes(helper).get(0);

        reaper.getAttribute(ModAttributes.WEAPON_POWER).setBaseValue(-10);
        MasteryPickService.forceRespec(reaper, REAPER);

        CompoundTag saved = new CompoundTag();
        scythe.save(saved);
        VerdictScytheEntity again = (VerdictScytheEntity) net.minecraft.world.entity.EntityType.create(saved, helper.getLevel()).orElseThrow();
        helper.assertTrue(again.isObjective(), "the pick survives a save");
        near(helper, again.powerAtCast(), 10, "and so does the power");
        // A scythe saved by an older version has the pick as two flags.
        saved.remove("objective");
        saved.putBoolean("weapon_damage", true);
        saved.putBoolean("max_stacks", true);
        helper.assertTrue(((VerdictScytheEntity) net.minecraft.world.entity.EntityType.create(saved, helper.getLevel()).orElseThrow()).isObjective(),
                "and one saved with the two old flags loads with it");

        runDelay(helper, scythe, lookupOf(reaper));
        near(helper, lost(target), 10, "the landing used the 10 Weapon Power of the cast");
        helper.assertValueEqual(stacks(target, reaper), 6, "and still filled the target");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aPactOfTheBladeThatEndsBeforeTheLandingStillCountsForTheObjectiveVerdict(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 7);
        MasteryPickService.pick(reaper, REAPER, ReaperPicks.PACT_LEVEL, PickOption.B);
        MasteryPickService.pick(reaper, REAPER, ReaperPicks.VERDICT_LEVEL, PickOption.B);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 4);

        ReaperAbilities.cast(reaper, 2, 0);
        ReaperAbilities.cast(reaper, 4, 0);
        CrimsonPactCast.tick(reaper, 180);
        runDelay(helper, scythes(helper).get(0), lookupOf(reaper));

        near(helper, lost(target), 16, "the 10 base and the 6 the Pact of the Blade gave at the cast");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theVerdictDamageTypeIsWeaponDamageWithNoKnockbackAndTheWeaponDeathMessage(GameTestHelper helper) {
        DamageSource source = ModDamageTypes.source(helper.getLevel(), ModDamageTypes.VERDICT_DAMAGE);

        helper.assertTrue(source.is(ModDamageTypes.WEAPON_DAMAGE_TYPES), "it is Weapon Damage");
        helper.assertTrue(source.is(DamageTypeTags.NO_KNOCKBACK), "with no knockback");
        for (var tag : List.of(DamageTypeTags.BYPASSES_ARMOR, DamageTypeTags.BYPASSES_ENCHANTMENTS, DamageTypeTags.BYPASSES_RESISTANCE, DamageTypeTags.BYPASSES_COOLDOWN)) {
            helper.assertTrue(source.is(tag), "it skips vanilla defences: " + tag.location());
        }
        helper.assertValueEqual(source.type().msgId(), "armsofanotherworld.weapon_damage", "it reads as Weapon Damage in a death message");
        helper.assertTrue(!ModDamageTypes.source(helper.getLevel(), ModDamageTypes.WEAPON_DAMAGE).is(DamageTypeTags.NO_KNOCKBACK), "which the attack button's Weapon Damage does not have");
        helper.succeed();
    }
}
