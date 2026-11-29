package io.github.nimsolated.armsofanotherworld.gametest;

import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.HEALTH;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.attackerFacingSouth;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.spawnAt;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CrimsonPactCast;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAttachments;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.VerdictPhase;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.VerdictScytheEntity;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import io.github.nimsolated.armsofanotherworld.stats.ModAttributes;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Verdict of the Blood God against creepers with 200 health and no AI. The reaper is at mastery level 4 (power 10) unless
 * a test says otherwise. The default delay is 60 ticks and the cooldown 2,600 ticks, and the scythe is stepped by hand
 * so most tests do not have to wait.
 */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VerdictGameTests {

    private static final String TEMPLATE = "empty";
    private static final ResourceLocation REAPER = ModClasses.CRIMSON_REAPER;
    private static final long LEVEL_FOUR_XP = 2853;
    private static final double TOLERANCE = 1e-3;

    private VerdictGameTests() {
    }

    private static void near(GameTestHelper helper, double actual, double expected, String what) {
        helper.assertTrue(Math.abs(actual - expected) < TOLERANCE, what + ": expected " + expected + " but was " + actual);
    }

    private static ServerPlayer levelFourReaper(GameTestHelper helper) {
        ServerPlayer reaper = attackerFacingSouth(helper);
        MasteryService.setXp(reaper, REAPER, LEVEL_FOUR_XP);
        return reaper;
    }

    private static long cooldownLeft(ServerPlayer reaper, long now) {
        return reaper.getData(ReaperAttachments.ABILITY_COOLDOWNS).remainingTicks(ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD, now);
    }

    private static List<VerdictScytheEntity> scythes(GameTestHelper helper) {
        // The scythe hovers above the target, which is above the top of the test area.
        return helper.getLevel().getEntitiesOfClass(VerdictScytheEntity.class, helper.getBounds().inflate(0, 10, 0));
    }

    private static Function<UUID, ServerPlayer> lookupOf(ServerPlayer reaper) {
        Map<UUID, ServerPlayer> online = Map.of(reaper.getUUID(), reaper);
        return online::get;
    }

    /** Steps the scythe through its whole delay, as the server would over three seconds. */
    private static void runDelay(GameTestHelper helper, VerdictScytheEntity scythe, Function<UUID, ServerPlayer> online) {
        for (int tick = 0; tick < 60 && !scythe.isRemoved(); tick++) {
            scythe.step(helper.getLevel(), online);
        }
    }

    @GameTest(template = TEMPLATE)
    public static void belowLevelFourTheUltimateIsLockedAndCostsNothing(GameTestHelper helper) {
        ServerPlayer reaper = attackerFacingSouth(helper);
        spawnAt(helper, EntityType.CREEPER, 0, 3);

        ReaperAbilities.cast(reaper, 4, 0);
        MasteryService.setXp(reaper, REAPER, LEVEL_FOUR_XP - 1);
        ReaperAbilities.cast(reaper, 4, 0);

        helper.assertValueEqual(MasteryService.levelOf(reaper, REAPER), 3, "one XP short of level 4");
        helper.assertTrue(scythes(helper).isEmpty() && cooldownLeft(reaper, 0) == 0, "no scythe and no cooldown while locked");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aCastAtLevelFourStartsTheCooldownAndTheScytheLandsForThePowerPlusAThirdOfTheMissingHealth(GameTestHelper helper) {
        ServerPlayer reaper = levelFourReaper(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 3);
        Mob neighbor = spawnAt(helper, EntityType.CREEPER, 1, 3);
        target.setHealth(170f);

        ReaperAbilities.cast(reaper, 4, 0);

        helper.assertValueEqual(scythes(helper).size(), 1, "one scythe");
        helper.assertValueEqual(cooldownLeft(reaper, 0), 2600L, "the 130 s cooldown starts at the cast");
        near(helper, target.getHealth(), 170, "nothing lands at the moment of the cast");

        runDelay(helper, scythes(helper).get(0), lookupOf(reaper));

        near(helper, target.getHealth(), 170 - (10 + 0.3 * 30), "10 power plus 30% of the 30 missing");
        near(helper, neighbor.getHealth(), HEALTH, "only the target is hit");
        helper.assertTrue(scythes(helper).get(0).isLanded(), "the scythe has landed and stays a moment, stuck in the ground");
        for (int tick = 0; tick < VerdictPhase.LINGER_TICKS; tick++) {
            scythes(helper).forEach(scythe -> scythe.step(helper.getLevel(), lookupOf(reaper)));
        }
        helper.assertTrue(scythes(helper).isEmpty(), "the scythe is gone after its linger");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theMissingHealthIsReadWhenTheScytheLandsNotWhenItWasCast(GameTestHelper helper) {
        ServerPlayer reaper = levelFourReaper(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 3);

        ReaperAbilities.cast(reaper, 4, 0);
        target.setHealth(100f);
        runDelay(helper, scythes(helper).get(0), lookupOf(reaper));

        near(helper, target.getHealth(), 100 - (10 + 0.3 * 100), "hurt during the delay, so the missing 100 counts");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void thePowerIsStoredAtTheCastSoAPactThatEndsBeforeTheLandingStillCounts(GameTestHelper helper) {
        ServerPlayer reaper = levelFourReaper(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 3);

        ReaperAbilities.cast(reaper, 2, 0);
        ReaperAbilities.cast(reaper, 4, 0);
        VerdictScytheEntity scythe = scythes(helper).get(0);
        CrimsonPactCast.tick(reaper, 180);
        near(helper, reaper.getAttributeValue(ModAttributes.OTHERWORLDLY_POWER), 0, "the pact is over before the landing");
        runDelay(helper, scythe, lookupOf(reaper));

        near(helper, scythe.powerAtCast(), 16, "10 power and 6 from the pact");
        near(helper, target.getHealth(), HEALTH - 16, "a full-health target takes only the power share");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void otherworldlyResistanceReducesTheLanding(GameTestHelper helper) {
        ServerPlayer reaper = levelFourReaper(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 3);
        target.getAttribute(ModAttributes.OTHERWORLDLY_RESISTANCE).setBaseValue(50);

        ReaperAbilities.cast(reaper, 4, 0);
        runDelay(helper, scythes(helper).get(0), lookupOf(reaper));

        near(helper, target.getHealth(), HEALTH - 10 * 100.0 / 150.0, "resistance 50 leaves two thirds of 10");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aTargetThatDiesOrIsGoneMakesTheScytheVanishAndGivesTheCooldownBack(GameTestHelper helper) {
        ServerPlayer reaper = levelFourReaper(helper);
        Mob first = spawnAt(helper, EntityType.CREEPER, 0, 3);
        Mob bystander = spawnAt(helper, EntityType.CREEPER, 1, 3);

        ReaperAbilities.cast(reaper, 4, 0);
        VerdictScytheEntity scythe = scythes(helper).get(0);
        first.kill();
        scythe.step(helper.getLevel(), lookupOf(reaper));

        helper.assertTrue(scythe.isRemoved(), "the scythe vanishes when the target dies");
        helper.assertValueEqual(cooldownLeft(reaper, 10), 0L, "and the cooldown is refunded");
        near(helper, bystander.getHealth(), HEALTH, "nobody else is hurt");

        Mob second = spawnAt(helper, EntityType.CREEPER, 0, 3);
        ReaperAbilities.cast(reaper, 4, 10);
        VerdictScytheEntity again = scythes(helper).get(0);
        second.discard();
        again.step(helper.getLevel(), lookupOf(reaper));
        helper.assertTrue(again.isRemoved(), "a target that is simply gone does the same");
        helper.assertValueEqual(cooldownLeft(reaper, 20), 0L, "and also refunds, so the ultimate could be cast again at once");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void anOwnerWhoIsNotAroundCannotBeRefundedAndStillLandsWithoutCredit(GameTestHelper helper) {
        ServerPlayer reaper = levelFourReaper(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 3);
        ReaperAbilities.cast(reaper, 4, 0);
        VerdictScytheEntity scythe = scythes(helper).get(0);

        runDelay(helper, scythe, id -> null);

        near(helper, target.getHealth(), HEALTH - 10, "the scythe still lands");
        near(helper, MasteryService.xpOf(reaper, REAPER), LEVEL_FOUR_XP, "and credits nobody, so the XP is unchanged");

        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aScytheWhoseOwnerIsAwayStillVanishesWithTheTargetButCannotGiveTheCooldownBack(GameTestHelper helper) {
        ServerPlayer reaper = levelFourReaper(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 3);
        ReaperAbilities.cast(reaper, 4, 0);
        VerdictScytheEntity scythe = scythes(helper).get(0);

        target.kill();
        scythe.step(helper.getLevel(), id -> null);

        helper.assertTrue(scythe.isRemoved(), "the scythe vanishes");
        helper.assertTrue(cooldownLeft(reaper, 10) > 0, "but with the owner away the cooldown cannot be given back");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aCastAtNothingPastTheRangeOrInsideTheCooldownPlantsNothing(GameTestHelper helper) {
        ServerPlayer reaper = levelFourReaper(helper);
        Vec3 back = helper.absoluteVec(new Vec3(2.5, 1, 0.2));
        reaper.moveTo(back.x, back.y, back.z, 0f, 0f);
        reaper.setYHeadRot(0f);
        spawnAt(helper, EntityType.CREEPER, 0, 7.3);

        ReaperAbilities.cast(reaper, 4, 0);
        helper.assertTrue(scythes(helper).isEmpty() && cooldownLeft(reaper, 0) == 0, "a target 9.6 blocks away is past the 6 block range");

        Vec3 closer = helper.absoluteVec(new Vec3(2.5, 1, 4.5));
        reaper.moveTo(closer.x, closer.y, closer.z, 0f, 0f);
        ReaperAbilities.cast(reaper, 4, 0);
        helper.assertValueEqual(scythes(helper).size(), 1, "from 5 blocks the same creeper is picked");
        ReaperAbilities.cast(reaper, 4, 100);
        helper.assertValueEqual(scythes(helper).size(), 1, "a second cast inside the cooldown does nothing");
        helper.assertValueEqual(cooldownLeft(reaper, 100), 2500L, "and does not restart it");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void theScytheFollowsAMovingTargetForTheWholeDelayAndLandsOnItsNewPosition(GameTestHelper helper) {
        ServerPlayer reaper = levelFourReaper(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 3);
        ReaperAbilities.cast(reaper, 4, 0);
        VerdictScytheEntity scythe = scythes(helper).get(0);

        helper.runAfterDelay(20, () -> {
            target.setPos(target.getX() + 4, target.getY(), target.getZ() + 1);
            GameTestSupport.assertInsideTheTestArea(helper, target);
        });
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(Math.abs(scythe.getX() - target.getX()) < 0.01 && Math.abs(scythe.getZ() - target.getZ()) < 0.01,
                    "the scythe is above the target's new place");
            helper.assertTrue(scythe.getY() > target.getY(), "and above it, not inside it");
        });
        helper.runAfterDelay(70, () -> {
            helper.assertTrue(scythe.isRemoved(), "the scythe is gone after its delay");
            near(helper, target.getHealth(), HEALTH - 10, "and landed on the target where it had moved to");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void aScytheCannotBeHurtAndKeepsItsDelayAndPowerThroughASave(GameTestHelper helper) {
        ServerPlayer reaper = levelFourReaper(helper);
        spawnAt(helper, EntityType.CREEPER, 0, 3);
        ReaperAbilities.cast(reaper, 4, 0);
        VerdictScytheEntity scythe = scythes(helper).get(0);

        helper.assertTrue(!scythe.hurt(helper.getLevel().damageSources().generic(), 100f), "damage does nothing");
        helper.assertTrue(scythe.isInvulnerableTo(helper.getLevel().damageSources().genericKill()), "even a kill command's damage type");

        CompoundTag saved = new CompoundTag();
        scythe.save(saved);
        Entity loaded = EntityType.create(saved, helper.getLevel()).orElseThrow();
        helper.assertTrue(loaded instanceof VerdictScytheEntity, "it loads back as a scythe");
        VerdictScytheEntity again = (VerdictScytheEntity) loaded;
        helper.assertValueEqual(again.ticksLeft(), scythe.ticksLeft(), "the delay");
        near(helper, again.powerAtCast(), scythe.powerAtCast(), "the power");
        helper.succeed();
    }
}
