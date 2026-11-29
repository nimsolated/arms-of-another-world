package io.github.nimsolated.armsofanotherworld.gametest;

import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.attackerFacingSouth;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.lost;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.spawnAt;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CrimsonFlowerEntity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.DeepWounds;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.DeepWoundsStacks;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAttachments;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperCombat;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperInput;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperPicks;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScytheSwingSync;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.VerdictScytheEntity;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryPickService;
import io.github.nimsolated.armsofanotherworld.network.AttackInputPayload.Action;
import io.github.nimsolated.armsofanotherworld.network.ReapDashPayload;
import io.github.nimsolated.armsofanotherworld.stats.ModAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The picks of mastery level 8 (the attack button) and level 9 (Deep Wounds), with made-up game ticks (20 are one second). */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AttackDeepWoundsPickGameTests {

    private static final String TEMPLATE = "empty";
    private static final ResourceLocation REAPER = ModClasses.CRIMSON_REAPER;
    private static final double TOLERANCE = 1e-3;

    private AttackDeepWoundsPickGameTests() {
    }

    private static ServerPlayer reaperWith(GameTestHelper helper, int pickLevel, PickOption option) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 9);
        helper.assertValueEqual(MasteryPickService.pick(reaper, REAPER, pickLevel, option), MasteryPickService.PickOutcome.PICKED, "the pick");
        return reaper;
    }

    private static void near(GameTestHelper helper, double actual, double expected, String what) {
        helper.assertTrue(Math.abs(actual - expected) < TOLERANCE, what + ": expected " + expected + " but was " + actual);
    }

    private static int stacks(Mob target, ServerPlayer reaper) {
        DeepWoundsStacks state = target.getExistingDataOrNull(ReaperAttachments.DEEP_WOUNDS);
        return state == null ? 0 : state.stacks(reaper.getUUID());
    }

    private static Function<UUID, ServerPlayer> lookupOf(ServerPlayer reaper) {
        Map<UUID, ServerPlayer> online = Map.of(reaper.getUUID(), reaper);
        return online::get;
    }

    // ------------------------------------------------------------------ level 8 A: Infused Blade

    @GameTest(template = TEMPLATE)
    public static void theInfusedBladeAddsHalfOfEachComboHitsWeaponDamageAsOtherworldlyDamage(GameTestHelper helper) {
        ServerPlayer reaper = reaperWith(helper, ReaperPicks.ATTACKS_LEVEL, PickOption.A);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);

        ReaperCombat.comboHit(reaper, target, 0);
        near(helper, lost(target), 6 + 3, "hit 1: 6 Weapon Damage and 3 Otherworldly");
        ReaperCombat.comboHit(reaper, target, 16);
        near(helper, lost(target), 18, "hit 2 the same");
        ReaperCombat.comboHit(reaper, target, 32);
        near(helper, lost(target), 18 + 9 + 4.5, "hit 3: 9 and 4.5");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theInfusedBladeAddsHalfOfTheChargedAttacksWeaponDamageToo(GameTestHelper helper) {
        ServerPlayer reaper = reaperWith(helper, ReaperPicks.ATTACKS_LEVEL, PickOption.A);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);

        ReaperCombat.reap(reaper, 0);

        near(helper, lost(target), 12 + 6, "12 Weapon Damage and 6 Otherworldly");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theBonusIsOtherworldlyDamageSoOnlyOtherworldlyResistanceReducesItAndWeaponResistanceReducesTheWeaponPart(GameTestHelper helper) {
        ServerPlayer reaper = reaperWith(helper, ReaperPicks.ATTACKS_LEVEL, PickOption.A);
        Mob weaponResistant = spawnAt(helper, EntityType.CREEPER, 0, 2);
        weaponResistant.getAttribute(ModAttributes.WEAPON_RESISTANCE).setBaseValue(100);
        Mob otherworldlyResistant = spawnAt(helper, EntityType.CREEPER, 1, 2);
        otherworldlyResistant.getAttribute(ModAttributes.OTHERWORLDLY_RESISTANCE).setBaseValue(100);

        ReaperCombat.comboHit(reaper, weaponResistant, 0);

        near(helper, lost(weaponResistant), 6 / 2.0 + 3, "Weapon Resistance 100 halves the 6 and leaves the bonus 3");
        near(helper, lost(otherworldlyResistant), 6 + 3 / 2.0, "Otherworldly Resistance 100 halves the bonus and leaves the 6");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theBonusPutsNoExtraStacksAndNeedsTheWeaponHitToHaveLanded(GameTestHelper helper) {
        ServerPlayer reaper = reaperWith(helper, ReaperPicks.ATTACKS_LEVEL, PickOption.A);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);
        Mob protectedMob = spawnAt(helper, EntityType.CREEPER, 1, 2);
        protectedMob.setInvulnerable(true);

        ReaperCombat.comboHit(reaper, target, 0);

        helper.assertValueEqual(stacks(target, reaper), 1, "one stack from the Weapon Damage hit, none from the bonus");
        near(helper, lost(protectedMob), 0, "a target the Weapon Damage did not land on takes no bonus");
        helper.assertValueEqual(stacks(protectedMob, reaper), 0, "and gets no stack");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void withoutTheBladeOrWithTheOtherOptionAHitIsOnlyWeaponDamage(GameTestHelper helper) {
        ServerPlayer none = GameTestSupport.withMastery(attackerFacingSouth(helper), 9);
        Mob first = spawnAt(helper, EntityType.CREEPER, 0, 2);
        ReaperCombat.comboHit(none, first, 0);
        near(helper, lost(first), 6, "no pick");
        first.discard();

        ServerPlayer agile = reaperWith(helper, ReaperPicks.ATTACKS_LEVEL, PickOption.B);
        Mob second = spawnAt(helper, EntityType.CREEPER, 0, 2);
        ReaperCombat.comboHit(agile, second, 0);
        near(helper, lost(second), 6, "Agile Reaper");
        helper.succeed();
    }

    // ------------------------------------------------------------------ level 8 B: Agile Reaper

    @GameTest(template = TEMPLATE)
    public static void theAgileReaperAcceptsAPressEightTicksAfterAHitAndNotSevenAndTheWindowAfterItStays(GameTestHelper helper) {
        ServerPlayer reaper = reaperWith(helper, ReaperPicks.ATTACKS_LEVEL, PickOption.B);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);

        ReaperCombat.comboHit(reaper, target, 0);
        ReaperCombat.comboHit(reaper, target, 7);
        near(helper, lost(target), 6, "7 ticks is too early");
        ReaperCombat.comboHit(reaper, target, 8);
        near(helper, lost(target), 12, "8 ticks counts as the second hit");
        ReaperCombat.comboHit(reaper, target, 16);
        near(helper, lost(target), 21, "and 8 after that the third, the slam of 9");

        ReaperCombat.comboHit(reaper, target, 16 + 8 + 16);
        near(helper, lost(target), 27, "24 ticks after the third is inside the window: the string starts again with a 6");
        ReaperCombat.comboHit(reaper, target, 40 + 8);
        ReaperCombat.comboHit(reaper, target, 48 + 8 + 17);
        near(helper, lost(target), 27 + 6 + 6, "17 ticks after the interval is past the window, so it starts again with a first hit (6), not a third (9)");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void withoutThePickThePressMustWaitSixteenTicks(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 9);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);

        ReaperCombat.comboHit(reaper, target, 0);
        ReaperCombat.comboHit(reaper, target, 8);
        near(helper, lost(target), 6, "8 ticks is too early without the pick");
        ReaperCombat.comboHit(reaper, target, 16);
        near(helper, lost(target), 12, "16 counts");
        helper.succeed();
    }

    /** Hears the speed of every swing, which the observer interface hands to a method that has a default. */
    private static final class SpeedListener implements ScytheSwingSync.Observer {
        final List<Integer> speeds = new ArrayList<>();

        @Override
        public void announced(ServerPlayer player, int animation) {
        }

        @Override
        public void announced(ServerPlayer player, int animation, int speedPercent) {
            speeds.add(speedPercent);
        }
    }

    @GameTest(template = TEMPLATE)
    public static void theAgileReaperPlaysTheComboAtTwoHundredPercentAndOtherSwingsAtTheUsualSpeed(GameTestHelper helper) {
        ServerPlayer agile = reaperWith(helper, ReaperPicks.ATTACKS_LEVEL, PickOption.B);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);
        SpeedListener listener = new SpeedListener();
        ScytheSwingSync.observe(listener);
        try {
            ReaperCombat.comboHit(agile, target, 0);
            ReaperCombat.comboHit(agile, target, 8);
            ReaperCombat.reap(agile, 100);
        } finally {
            ScytheSwingSync.stopObserving();
        }
        helper.assertValueEqual(listener.speeds, List.of(200, 200, 100), "two combo hits at 200 and the reap at the usual speed");

        ServerPlayer none = GameTestSupport.withMastery(attackerFacingSouth(helper), 9);
        SpeedListener plain = new SpeedListener();
        ScytheSwingSync.observe(plain);
        try {
            ReaperCombat.comboHit(none, target, 200);
        } finally {
            ScytheSwingSync.stopObserving();
        }
        helper.assertValueEqual(plain.speeds, List.of(100), "no pick");
        helper.succeed();
    }

    private static List<ReapDashPayload> release(ServerPlayer player, long releaseAt) {
        List<ReapDashPayload> sent = new ArrayList<>();
        ReaperInput.observeDashes((target, payload) -> sent.add(payload));
        try {
            ReaperInput.onAction(player, Action.PRESS, releaseAt - 20);
            ReaperInput.onAction(player, Action.RELEASE, releaseAt);
        } finally {
            ReaperInput.stopObservingDashes();
        }
        return sent;
    }

    @GameTest(template = TEMPLATE)
    public static void theAgileReaperDashesSixBlocksInTheSameSevenTicksAndOtherwiseItIsThree(GameTestHelper helper) {
        ServerPlayer agile = reaperWith(helper, ReaperPicks.ATTACKS_LEVEL, PickOption.B);
        List<ReapDashPayload> sent = release(agile, 20);
        helper.assertValueEqual(sent.size(), 1, "the dash was told to the client");
        near(helper, sent.get(0).blocks(), 6, "6 blocks");
        helper.assertValueEqual(sent.get(0).ticks(), 7, "in the same 7 ticks");

        ServerPlayer none = GameTestSupport.withMastery(attackerFacingSouth(helper), 9);
        near(helper, release(none, 20).get(0).blocks(), 3, "without the pick 3 blocks");
        ServerPlayer infused = reaperWith(helper, ReaperPicks.ATTACKS_LEVEL, PickOption.A);
        near(helper, release(infused, 20).get(0).blocks(), 3, "with the Infused Blade 3 blocks");
        helper.succeed();
    }

    // ------------------------------------------------------------------ level 9 A: Infected Wounds

    private static void tickBleed(Mob target, ServerPlayer reaper, long second) {
        DeepWounds.tick(target, second * 20L, lookupOf(reaper));
    }

    @GameTest(template = TEMPLATE)
    public static void infectedWoundsStoreTheOtherworldlyPowerAndBleedOtherworldlyDamageByTheLevelShare(GameTestHelper helper) {
        ServerPlayer reaper = reaperWith(helper, ReaperPicks.DEEP_WOUNDS_LEVEL, PickOption.A);
        reaper.getAttribute(ModAttributes.OTHERWORLDLY_POWER).setBaseValue(20);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);
        target.getAttribute(ModAttributes.WEAPON_RESISTANCE).setBaseValue(100);
        target.getAttribute(ModAttributes.OTHERWORLDLY_RESISTANCE).setBaseValue(100);

        DeepWounds.apply(reaper, target, 1, 0, 10, 30);
        DeepWoundsStacks.Stack stack = target.getData(ReaperAttachments.DEEP_WOUNDS).owners().get(reaper.getUUID()).stacks().get(0);
        near(helper, stack.power(), 30, "the Otherworldly Power given, not the Weapon Power");
        helper.assertTrue(stack.otherworldly(), "and the stack is an otherworldly one");

        tickBleed(target, reaper, 1);
        // Level 9 is a share of 15% + 9 * 1.5% = 28.5% of 30, and Otherworldly Resistance 100 halves it, Weapon Resistance does nothing.
        near(helper, lost(target), 30 * 0.285 / 2, "one bleed tick");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void withoutTheInfectedWoundsTheStackIsWeaponPowerAndWeaponDamage(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 9);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);
        target.getAttribute(ModAttributes.WEAPON_RESISTANCE).setBaseValue(100);
        target.getAttribute(ModAttributes.OTHERWORLDLY_RESISTANCE).setBaseValue(100);

        DeepWounds.apply(reaper, target, 1, 0, 10, 30);
        DeepWoundsStacks.Stack stack = target.getData(ReaperAttachments.DEEP_WOUNDS).owners().get(reaper.getUUID()).stacks().get(0);
        near(helper, stack.power(), 10, "the Weapon Power");
        helper.assertTrue(!stack.otherworldly(), "a weapon stack");
        tickBleed(target, reaper, 1);
        near(helper, lost(target), 10 * 0.285 / 2, "halved by Weapon Resistance 100");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void stacksMadeWithAndWithoutThePickBleedTheirOwnWayAndAResetChangesNone(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 9);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);
        target.getAttribute(ModAttributes.WEAPON_RESISTANCE).setBaseValue(100);

        DeepWounds.apply(reaper, target, 1, 0, 10, 10);
        MasteryPickService.pick(reaper, REAPER, ReaperPicks.DEEP_WOUNDS_LEVEL, PickOption.A);
        DeepWounds.apply(reaper, target, 1, 0, 10, 10);
        MasteryPickService.forceRespec(reaper, REAPER);

        tickBleed(target, reaper, 1);
        near(helper, lost(target), 10 * 0.285 / 2 + 10 * 0.285, "the weapon stack halved by Weapon Resistance and the otherworldly one not, though the picks were reset");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theOtherStacksOfTheSiphonFlowerAndVerdictStoreTheOtherworldlyPowerWithInfectedWounds(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 9);
        MasteryPickService.pick(reaper, REAPER, ReaperPicks.DEEP_WOUNDS_LEVEL, PickOption.A);
        MasteryPickService.pick(reaper, REAPER, ReaperPicks.SIPHON_LEVEL, PickOption.B);
        MasteryPickService.pick(reaper, REAPER, ReaperPicks.FLOWER_LEVEL, PickOption.B);
        MasteryPickService.pick(reaper, REAPER, ReaperPicks.VERDICT_LEVEL, PickOption.B);
        reaper.getAttribute(ModAttributes.OTHERWORLDLY_POWER).setBaseValue(5);
        reaper.getAttribute(ModAttributes.WEAPON_POWER).setBaseValue(2);

        Mob siphoned = spawnAt(helper, EntityType.CREEPER, 0, 4);
        ReaperAbilities.cast(reaper, 1, 0);
        io.github.nimsolated.armsofanotherworld.crimsonreaper.BloodSiphonCast.tick(reaper, 20);
        DeepWoundsStacks.Stack siphonStack = siphoned.getData(ReaperAttachments.DEEP_WOUNDS).owners().get(reaper.getUUID()).stacks().get(0);
        near(helper, siphonStack.power(), 15, "the Siphon's stack stores the 10 base and 5 extra Otherworldly Power");
        helper.assertTrue(siphonStack.otherworldly(), "as an otherworldly stack");
        io.github.nimsolated.armsofanotherworld.crimsonreaper.BloodSiphonCast.endLink(reaper);
        siphoned.discard();

        Mob verdictTarget = spawnAt(helper, EntityType.CREEPER, 0, 4);
        ReaperAbilities.cast(reaper, 4, 0);
        VerdictScytheEntity scythe = helper.getLevel().getEntitiesOfClass(VerdictScytheEntity.class, helper.getBounds().inflate(0, 10, 0)).get(0);
        for (int tick = 0; tick < 60 && !scythe.isRemoved(); tick++) {
            scythe.step(helper.getLevel(), lookupOf(reaper));
        }
        DeepWoundsStacks.Stack verdictStack = verdictTarget.getData(ReaperAttachments.DEEP_WOUNDS).owners().get(reaper.getUUID()).stacks().get(0);
        near(helper, verdictStack.power(), 15, "the Verdict's stack stores the Otherworldly Power of the cast, not its 12 Weapon Power");
        helper.assertTrue(verdictStack.otherworldly(), "as an otherworldly stack");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aFlowersStacksStoreTheOtherworldlyPowerOfPlantingWithInfectedWounds(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 9);
        MasteryPickService.pick(reaper, REAPER, ReaperPicks.DEEP_WOUNDS_LEVEL, PickOption.A);
        MasteryPickService.pick(reaper, REAPER, ReaperPicks.FLOWER_LEVEL, PickOption.B);
        for (int y = 1; y <= 3; y++) {
            helper.setBlock(new BlockPos(2, y, 8), Blocks.STONE);
        }
        ReaperAbilities.cast(reaper, 3, 0);
        CrimsonFlowerEntity flower = helper.getLevel().getEntitiesOfClass(CrimsonFlowerEntity.class, helper.getBounds()).get(0);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);
        target.setPos(flower.getX() + 1, flower.getY(), flower.getZ());
        GameTestSupport.assertInsideTheTestArea(helper, target);

        flower.burst(helper.getLevel(), lookupOf(reaper));

        DeepWoundsStacks.Stack stack = target.getData(ReaperAttachments.DEEP_WOUNDS).owners().get(reaper.getUUID()).stacks().get(0);
        near(helper, stack.power(), 10, "the 10 Otherworldly Power of planting");
        helper.assertTrue(stack.otherworldly(), "as an otherworldly stack");
        helper.succeed();
    }

    // ------------------------------------------------------------------ level 9 B: Deeper Wounds

    @GameTest(template = TEMPLATE)
    public static void theDeeperWoundsTakeTwelveStacksAndWithoutThemOnlySix(GameTestHelper helper) {
        ServerPlayer deeper = reaperWith(helper, ReaperPicks.DEEP_WOUNDS_LEVEL, PickOption.B);
        helper.assertValueEqual(DeepWounds.maxStacks(deeper), 12, "the cap with the pick");
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);
        DeepWounds.apply(deeper, target, 6, 0, 10);
        DeepWounds.apply(deeper, target, 6, 1, 10);
        DeepWounds.apply(deeper, target, 6, 2, 10);
        helper.assertValueEqual(stacks(target, deeper), 12, "twelve and no more");

        ServerPlayer none = GameTestSupport.withMastery(attackerFacingSouth(helper), 9);
        helper.assertValueEqual(DeepWounds.maxStacks(none), 6, "the usual cap");
        Mob other = spawnAt(helper, EntityType.CREEPER, 1, 2);
        DeepWounds.apply(none, other, 6, 0, 10);
        DeepWounds.apply(none, other, 6, 1, 10);
        helper.assertValueEqual(stacks(other, none), 6, "six");

        ServerPlayer infected = reaperWith(helper, ReaperPicks.DEEP_WOUNDS_LEVEL, PickOption.A);
        helper.assertValueEqual(DeepWounds.maxStacks(infected), 6, "Infected Wounds does not raise it");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aResetKeepsTheTwelveStacksThatExistAndStopsMoreAndTheObjectiveVerdictFillsToTwelve(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 9);
        MasteryPickService.pick(reaper, REAPER, ReaperPicks.DEEP_WOUNDS_LEVEL, PickOption.B);
        MasteryPickService.pick(reaper, REAPER, ReaperPicks.VERDICT_LEVEL, PickOption.B);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 4);

        ReaperAbilities.cast(reaper, 4, 0);
        VerdictScytheEntity scythe = helper.getLevel().getEntitiesOfClass(VerdictScytheEntity.class, helper.getBounds().inflate(0, 10, 0)).get(0);
        for (int tick = 0; tick < 60 && !scythe.isRemoved(); tick++) {
            scythe.step(helper.getLevel(), lookupOf(reaper));
        }
        helper.assertValueEqual(stacks(target, reaper), 12, "the Objective Verdict fills the target to the cap of twelve");

        MasteryPickService.forceRespec(reaper, REAPER);
        DeepWounds.apply(reaper, target, 1, 100, 10);
        helper.assertValueEqual(stacks(target, reaper), 12, "after a reset the twelve stay and no more are added");
        helper.succeed();
    }
}
