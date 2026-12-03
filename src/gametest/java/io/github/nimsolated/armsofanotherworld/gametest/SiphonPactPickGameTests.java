package io.github.nimsolated.armsofanotherworld.gametest;

import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.attackerFacingSouth;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.lost;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.spawnAt;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.BloodSiphon;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.BloodSiphonCast;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CrimsonPactCast;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.DeepWoundsStacks;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAttachments;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperCombat;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperPicks;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.hud.HudState;
import io.github.nimsolated.armsofanotherworld.hud.HudStateBuilder;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryPickService;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import io.github.nimsolated.armsofanotherworld.stats.ModAttributes;
import io.github.nimsolated.armsofanotherworld.stats.PowerSources;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The picks of mastery level 1 (Blood Siphon) and level 5 (Crimson Pact), with made-up game ticks (20 are one second). */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SiphonPactPickGameTests {

    private static final String TEMPLATE = "empty";
    private static final ResourceLocation REAPER = ModClasses.CRIMSON_REAPER;
    private static final double TOLERANCE = 1e-3;

    private SiphonPactPickGameTests() {
    }

    /** A Reaper at this mastery level who has picked this option at this pick level. */
    private static ServerPlayer reaperWith(GameTestHelper helper, int masteryLevel, int pickLevel, PickOption option) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), masteryLevel);
        helper.assertValueEqual(MasteryPickService.pick(reaper, REAPER, pickLevel, option), MasteryPickService.PickOutcome.PICKED, "the pick");
        return reaper;
    }

    private static void near(GameTestHelper helper, double actual, double expected, String what) {
        helper.assertTrue(Math.abs(actual - expected) < TOLERANCE, what + ": expected " + expected + " but was " + actual);
    }

    private static boolean linked(ServerPlayer reaper) {
        return reaper.getExistingDataOrNull(ReaperAttachments.SIPHON_LINK) != null;
    }

    private static int stacks(Mob target, ServerPlayer reaper) {
        DeepWoundsStacks state = target.getExistingDataOrNull(ReaperAttachments.DEEP_WOUNDS);
        return state == null ? 0 : state.stacks(reaper.getUUID());
    }

    /** Casts Blood Siphon at tick 0 and ticks the link once a second for this many seconds. */
    private static void castAndRun(ServerPlayer reaper, int seconds) {
        ReaperAbilities.cast(reaper, 1, 0);
        for (int second = 1; second <= seconds; second++) {
            BloodSiphonCast.tick(reaper, second * 20L);
        }
    }

    // ------------------------------------------------------------------ level 1: Blood Siphon

    @GameTest(template = TEMPLATE)
    public static void theLongerSiphonDrainsNineTimesAtTheSameSizeAndHealsHalfAgainAsMuch(GameTestHelper helper) {
        ServerPlayer reaper = reaperWith(helper, 1, ReaperPicks.SIPHON_LEVEL, PickOption.A);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 4);
        double perDrain = BloodSiphon.healthPerInstance(1);
        reaper.setHealth(5f);

        ReaperAbilities.cast(reaper, 1, 0);
        for (int second = 1; second <= 6; second++) {
            BloodSiphonCast.tick(reaper, second * 20L);
        }
        helper.assertTrue(linked(reaper), "after the six seconds of the usual link it is still running");
        near(helper, lost(target), perDrain * 6, "six drains so far");
        for (int second = 7; second <= 9; second++) {
            BloodSiphonCast.tick(reaper, second * 20L);
            near(helper, lost(target), perDrain * second, "drain " + second);
        }
        helper.assertTrue(!linked(reaper), "the link ends after nine drains");
        BloodSiphonCast.tick(reaper, 220);
        near(helper, lost(target), perDrain * 9, "there is no tenth drain");
        near(helper, reaper.getHealth(), 5 + perDrain * 9, "and the Reaper was healed for all nine");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void withoutThePickOrWithTheOtherOptionTheLinkDrainsSixTimes(GameTestHelper helper) {
        ServerPlayer none = GameTestSupport.withMastery(attackerFacingSouth(helper), 1);
        Mob first = spawnAt(helper, EntityType.CREEPER, 0, 4);
        castAndRun(none, 7);
        near(helper, lost(first), BloodSiphon.healthPerInstance(1) * 6, "no pick");
        first.discard();

        ServerPlayer other = reaperWith(helper, 1, ReaperPicks.SIPHON_LEVEL, PickOption.B);
        Mob second = spawnAt(helper, EntityType.CREEPER, 0, 4);
        castAndRun(other, 7);
        near(helper, lost(second), BloodSiphon.healthPerInstance(1) * 6, "the other option");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aPickBelowTheLevelDoesNothingAndAResetDuringALinkDoesNotChangeIt(GameTestHelper helper) {
        ServerPlayer reaper = reaperWith(helper, 1, ReaperPicks.SIPHON_LEVEL, PickOption.A);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 4);
        ReaperAbilities.cast(reaper, 1, 0);
        MasteryPickService.forceRespec(reaper, REAPER);
        for (int second = 1; second <= 9; second++) {
            BloodSiphonCast.tick(reaper, second * 20L);
        }
        near(helper, lost(target), BloodSiphon.healthPerInstance(1) * 9, "the link that began with the pick kept all nine drains after a reset");
        target.discard();

        // A new cast reads the picks again: none now.
        ServerPlayer lowered = reaperWith(helper, 1, ReaperPicks.SIPHON_LEVEL, PickOption.A);
        GameTestSupport.withMastery(lowered, 0);
        helper.assertTrue(!ReaperPicks.isPicked(lowered, ReaperPicks.SIPHON_LEVEL, PickOption.A), "the pick does not count below its level");
        Mob other = spawnAt(helper, EntityType.CREEPER, 0, 4);
        castAndRun(lowered, 9);
        near(helper, lost(other), BloodSiphon.healthPerInstance(0) * 6, "so the link is the usual six drains");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theDeeperSiphonPutsOneDeepWoundsStackOnTheTargetForEveryDrainWithTheWeaponPowerOfThatMoment(GameTestHelper helper) {
        ServerPlayer reaper = reaperWith(helper, 1, ReaperPicks.SIPHON_LEVEL, PickOption.B);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 4);

        ReaperAbilities.cast(reaper, 1, 0);
        helper.assertValueEqual(stacks(target, reaper), 0, "nothing at the moment of the cast");
        BloodSiphonCast.tick(reaper, 20);
        helper.assertValueEqual(stacks(target, reaper), 1, "one stack with the first drain");
        helper.assertValueEqual(target.getData(ReaperAttachments.DEEP_WOUNDS).owners().get(reaper.getUUID()).powerSnapshots().get(0), 10.0, "storing the Weapon Power of 10");

        reaper.getAttribute(ModAttributes.WEAPON_POWER).setBaseValue(10);
        for (int second = 2; second <= 6; second++) {
            BloodSiphonCast.tick(reaper, second * 20L);
            helper.assertValueEqual(stacks(target, reaper), second, "after drain " + second);
        }
        helper.assertValueEqual(target.getData(ReaperAttachments.DEEP_WOUNDS).owners().get(reaper.getUUID()).powerSnapshots().get(5), 20.0, "a later stack stores the Weapon Power it was made with");
        helper.assertTrue(!linked(reaper), "six drains and the link is over");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theDeeperSiphonLeavesABloodlessTargetAndTheOtherOptionsWithoutStacks(GameTestHelper helper) {
        ServerPlayer deeper = reaperWith(helper, 1, ReaperPicks.SIPHON_LEVEL, PickOption.B);
        Mob golem = spawnAt(helper, EntityType.IRON_GOLEM, 0, 4);
        castAndRun(deeper, 2);
        helper.assertTrue(lost(golem) > 0, "a bloodless target can still be drained");
        helper.assertValueEqual(stacks(golem, deeper), 0, "but does not bleed");
        golem.discard();

        ServerPlayer longer = reaperWith(helper, 1, ReaperPicks.SIPHON_LEVEL, PickOption.A);
        Mob creeper = spawnAt(helper, EntityType.CREEPER, 0, 4);
        castAndRun(longer, 3);
        helper.assertTrue(lost(creeper) > 0, "the link ran");
        helper.assertValueEqual(stacks(creeper, longer), 0, "the Longer Siphon puts no stacks");
        creeper.discard();

        ServerPlayer none = GameTestSupport.withMastery(attackerFacingSouth(helper), 1);
        Mob other = spawnAt(helper, EntityType.CREEPER, 0, 4);
        castAndRun(none, 3);
        helper.assertTrue(lost(other) > 0, "the link ran");
        helper.assertValueEqual(stacks(other, none), 0, "and neither does a Siphon with no pick");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aDeeperSiphonThatIsResetWhileItRunsKeepsPuttingStacks(GameTestHelper helper) {
        ServerPlayer reaper = reaperWith(helper, 1, ReaperPicks.SIPHON_LEVEL, PickOption.B);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 4);

        ReaperAbilities.cast(reaper, 1, 0);
        MasteryPickService.forceRespec(reaper, REAPER);
        castTicks(reaper, 3);
        helper.assertValueEqual(stacks(target, reaper), 3, "the link began with the pick, so it keeps it");
        helper.succeed();
    }

    private static void castTicks(ServerPlayer reaper, int seconds) {
        for (int second = 1; second <= seconds; second++) {
            BloodSiphonCast.tick(reaper, second * 20L);
        }
    }

    // ------------------------------------------------------------------ level 5: Crimson Pact

    private static long cooldownLeft(ServerPlayer reaper, long now) {
        return reaper.getData(ReaperAttachments.ABILITY_COOLDOWNS).remainingTicks(ReaperAbilities.CRIMSON_PACT, now);
    }

    @GameTest(template = TEMPLATE)
    public static void theStabilizedPactCoolsDownTenPercentFasterAndLastsTwelveAndTheHudKnows(GameTestHelper helper) {
        ServerPlayer reaper = reaperWith(helper, 5, ReaperPicks.PACT_LEVEL, PickOption.A);

        ReaperAbilities.cast(reaper, 2, 0);
        helper.assertValueEqual(cooldownLeft(reaper, 0), 468L, "23.4 s, not 26 s");
        HudState hud = HudStateBuilder.of(reaper, 100);
        helper.assertValueEqual(hud.pactEndsAt(), 240L, "it ends at 12 s");
        helper.assertValueEqual(hud.pactTotalTicks(), 240L, "and the HUD is told it lasts 240 ticks");
        helper.assertValueEqual(hud.cooldowns().get(ReaperAbilities.CRIMSON_PACT).totalTicks(), 468L, "and that the cooldown is 468");
        helper.assertValueEqual(hud.pactPower(), 6, "it gives the same 6 power");

        CrimsonPactCast.tick(reaper, 239);
        helper.assertTrue(reaper.hasData(ReaperAttachments.PACT_BUFF), "still on at the last tick");
        CrimsonPactCast.tick(reaper, 240);
        helper.assertTrue(!reaper.hasData(ReaperAttachments.PACT_BUFF), "over at 12 s");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void withoutThePickOrWithTheOtherOneThePactIsTheUsualTwentySixAndNine(GameTestHelper helper) {
        for (PickOption option : new PickOption[] {null, PickOption.B}) {
            ServerPlayer reaper = option == null ? GameTestSupport.withMastery(attackerFacingSouth(helper), 5) : reaperWith(helper, 5, ReaperPicks.PACT_LEVEL, option);
            ReaperAbilities.cast(reaper, 2, 0);
            helper.assertValueEqual(cooldownLeft(reaper, 0), 520L, "26 s, pick " + option);
            helper.assertValueEqual(HudStateBuilder.of(reaper, 0).pactTotalTicks(), 180L, "9 s, pick " + option);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void thePactOfTheBladeGivesWeaponPowerAndLeavesOtherworldlyPowerAlone(GameTestHelper helper) {
        ServerPlayer reaper = reaperWith(helper, 5, ReaperPicks.PACT_LEVEL, PickOption.B);

        ReaperAbilities.cast(reaper, 2, 0);
        near(helper, PowerSources.weaponPower(reaper, REAPER), 16, "10 and 150% of the 4 sacrificed");
        near(helper, PowerSources.of(reaper, REAPER), 10, "the Otherworldly Power is not raised");
        AttributeModifier modifier = reaper.getAttribute(ModAttributes.WEAPON_POWER).getModifier(CrimsonPactCast.MODIFIER_ID);
        helper.assertTrue(modifier != null && modifier.amount() == 6.0, "the modifier is on Weapon Power");
        helper.assertTrue(reaper.getAttribute(ModAttributes.OTHERWORLDLY_POWER).getModifier(CrimsonPactCast.MODIFIER_ID) == null, "and not on Otherworldly Power");

        HudState hud = HudStateBuilder.of(reaper, 10);
        helper.assertTrue(hud.pactWeaponPower() && hud.pactPower() == 6, "the HUD says +6 Weapon Power: " + hud);

        CrimsonPactCast.tick(reaper, 180);
        near(helper, PowerSources.weaponPower(reaper, REAPER), 10, "gone when it ends");
        helper.assertTrue(!HudStateBuilder.of(reaper, 180).pactWeaponPower(), "and so is the flag");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void thePactOfTheBladeMakesTheAttackButtonAndNewStacksStrongerAndAStabilizedOneDoesNot(GameTestHelper helper) {
        ServerPlayer blade = reaperWith(helper, 5, ReaperPicks.PACT_LEVEL, PickOption.B);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);
        ReaperAbilities.cast(blade, 2, 0);
        ReaperCombat.comboHit(blade, target, 0);
        near(helper, lost(target), 9.6, "the first hit is 60% of the 16 Weapon Power");
        helper.assertValueEqual(target.getData(ReaperAttachments.DEEP_WOUNDS).owners().get(blade.getUUID()).powerSnapshots().get(0), 16.0, "and the stack stored 16");

        ServerPlayer stabilized = reaperWith(helper, 5, ReaperPicks.PACT_LEVEL, PickOption.A);
        Mob other = spawnAt(helper, EntityType.CREEPER, 1, 2);
        ReaperAbilities.cast(stabilized, 2, 0);
        ReaperCombat.comboHit(stabilized, other, 0);
        near(helper, lost(other), 6, "the Stabilized Pact gives Otherworldly Power, so the hit is the usual 6");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aResetWhileThePactRunsChangesNothingAndItsPowerIsStillTakenAwayFromTheRightAttribute(GameTestHelper helper) {
        ServerPlayer reaper = reaperWith(helper, 5, ReaperPicks.PACT_LEVEL, PickOption.B);
        ReaperAbilities.cast(reaper, 2, 0);
        MasteryPickService.forceRespec(reaper, REAPER);

        near(helper, PowerSources.weaponPower(reaper, REAPER), 16, "the Pact keeps what it gave");
        CrimsonPactCast.tick(reaper, 180);
        near(helper, PowerSources.weaponPower(reaper, REAPER), 10, "and ends on time");
        helper.assertTrue(reaper.getAttribute(ModAttributes.WEAPON_POWER).getModifier(CrimsonPactCast.MODIFIER_ID) == null, "with nothing left on the attribute");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aPactCastAgainAfterAResetPutsItsPowerOnTheNewAttributeAndNeverBothAtOnce(GameTestHelper helper) {
        ServerPlayer reaper = reaperWith(helper, 5, ReaperPicks.PACT_LEVEL, PickOption.B);
        ReaperAbilities.cast(reaper, 2, 0);
        MasteryService.setXp(reaper, REAPER, 1_000_000);
        MasteryPickService.forceRespec(reaper, REAPER);
        MasteryPickService.pick(reaper, REAPER, ReaperPicks.PACT_LEVEL, PickOption.A);

        reaper.setData(ReaperAttachments.ABILITY_COOLDOWNS, io.github.nimsolated.armsofanotherworld.framework.ability.CooldownTracker.<ResourceLocation>empty());
        reaper.setHealth(reaper.getMaxHealth());
        ReaperAbilities.cast(reaper, 2, 1_000);

        helper.assertTrue(reaper.getAttribute(ModAttributes.WEAPON_POWER).getModifier(CrimsonPactCast.MODIFIER_ID) == null, "no longer on Weapon Power");
        helper.assertTrue(reaper.getAttribute(ModAttributes.OTHERWORLDLY_POWER).getModifier(CrimsonPactCast.MODIFIER_ID) != null, "now on Otherworldly Power");
        helper.succeed();
    }
}
