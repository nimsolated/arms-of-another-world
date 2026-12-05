package io.github.nimsolated.armsofanotherworld.gametest;

import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.attackerFacingSouth;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.lost;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.spawnAt;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAttachments;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperCombat;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperPicks;
import io.github.nimsolated.armsofanotherworld.framework.combat.AttackHold;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.hud.HudState;
import io.github.nimsolated.armsofanotherworld.hud.HudStateBuilder;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryPickService;
import io.github.nimsolated.armsofanotherworld.stats.ModAttributes;
import io.github.nimsolated.armsofanotherworld.stats.StatSheets;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Attack Speed and Cooldown Reduction as gameplay uses them: the attributes, the Reaper's picks, and what they leave alone. */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AttackSpeedCooldownGameTests {

    private static final String TEMPLATE = "empty";
    private static final ResourceLocation REAPER = ModClasses.CRIMSON_REAPER;
    private static final double TOLERANCE = 1e-6;
    private static final List<ResourceLocation> ABILITIES = List.of(ReaperAbilities.BLOOD_SIPHON, ReaperAbilities.CRIMSON_PACT,
            ReaperAbilities.CRIMSON_FLOWER, ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD);

    private AttackSpeedCooldownGameTests() {
    }

    private static void near(GameTestHelper helper, double actual, double expected, String what) {
        helper.assertTrue(Math.abs(actual - expected) < TOLERANCE, what + ": expected " + expected + " but was " + actual);
    }

    private static void pick(GameTestHelper helper, ServerPlayer reaper, int level, PickOption option) {
        helper.assertValueEqual(MasteryPickService.pick(reaper, REAPER, level, option), MasteryPickService.PickOutcome.PICKED, "the pick at " + level);
    }

    /** The four ability cooldowns of this Reaper right now, in the order of their keys. */
    private static List<Long> cooldowns(ServerPlayer reaper) {
        return ABILITIES.stream().map(ability -> ReaperAbilities.cooldownTicks(reaper, ability)).toList();
    }

    /** A source of Cooldown Reduction as the attribute's doc says one is made: minus its share, multiplied on the total. */
    private static void addCooldownReduction(ServerPlayer reaper, double share) {
        reaper.getAttribute(ModAttributes.COOLDOWN_FACTOR).addTransientModifier(new AttributeModifier(
                ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "test_cooldown_reduction"), -share, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    @GameTest(template = TEMPLATE)
    public static void theAttackSpeedAttributeAloneGivesTheSameEightTicks(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 9);
        reaper.getAttribute(ModAttributes.ATTACK_SPEED).setBaseValue(100);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);

        ReaperCombat.comboHit(reaper, target, 0);
        ReaperCombat.comboHit(reaper, target, 7);
        near(helper, lost(target), 6, "7 ticks is too early");
        ReaperCombat.comboHit(reaper, target, 8);
        near(helper, lost(target), 12, "8 ticks counts as the second hit, as with the Agile Reaper pick");
        ReaperCombat.comboHit(reaper, target, 8 + 8 + 16);
        near(helper, lost(target), 12 + 9, "the window after the interval stays 16 ticks: 24 after the second is still the third");
        near(helper, StatSheets.of(reaper, REAPER).attacksPerSecond(), 2.5, "and the panel shows 2.5 attacks a second");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theFormerCooldownPicksLeaveTheCooldownsAsTheyAre(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 7);
        helper.assertValueEqual(cooldowns(reaper), List.of(320L, 520L, 660L, 2600L), "no pick: the usual cooldowns");

        pick(helper, reaper, ReaperPicks.PACT_LEVEL, PickOption.A);
        pick(helper, reaper, ReaperPicks.FLOWER_LEVEL, PickOption.A);
        pick(helper, reaper, ReaperPicks.VERDICT_LEVEL, PickOption.A);
        helper.assertValueEqual(cooldowns(reaper), List.of(320L, 520L, 660L, 2600L), "Stabilized Pact, Quicker Bloom and Reaching Verdict");
        near(helper, StatSheets.of(reaper, REAPER).cooldownReductionPercent(), 0, "the panel shows 0%");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void objectiveVerdictLeavesTheCooldownsAsTheyAre(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 7);
        pick(helper, reaper, ReaperPicks.VERDICT_LEVEL, PickOption.B);
        helper.assertValueEqual(cooldowns(reaper), List.of(320L, 520L, 660L, 2600L), "Objective Verdict");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theCooldownFactorAttributeShortensEveryAbility(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 7);
        addCooldownReduction(reaper, 0.2);
        helper.assertValueEqual(cooldowns(reaper), List.of(256L, 416L, 528L, 2080L), "20% from the attribute");
        near(helper, StatSheets.of(reaper, REAPER).cooldownReductionPercent(), 20, "the panel shows 20%");

        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 3);
        ReaperAbilities.cast(reaper, 1, 0);
        helper.assertValueEqual(reaper.getData(ReaperAttachments.ABILITY_COOLDOWNS).remainingTicks(ReaperAbilities.BLOOD_SIPHON, 0), 256L,
                "a cast Blood Siphon cools down for the shortened time");
        helper.assertValueEqual(HudStateBuilder.of(reaper, 0).cooldowns().get(ReaperAbilities.BLOOD_SIPHON), new HudState.AbilityCooldown(256, 256),
                "and the HUD's sweep starts full");
        target.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theChargedAttackAndTheRespecCooldownsAreNotReduced(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 7);
        addCooldownReduction(reaper, 0.5);
        pick(helper, reaper, ReaperPicks.PACT_LEVEL, PickOption.A);
        pick(helper, reaper, ReaperPicks.FLOWER_LEVEL, PickOption.A);
        pick(helper, reaper, ReaperPicks.VERDICT_LEVEL, PickOption.A);
        helper.assertValueEqual(ReaperAbilities.cooldownTicks(reaper, ReaperAbilities.CRIMSON_PACT), 260L, "the abilities are half as long");

        // The same timings ReaperInput releases the attack button with.
        AttackHold.Timings timings = ServerConfig.reaperHoldTimings();
        AttackHold hold = reaper.getData(ReaperAttachments.ATTACK_HOLD);
        hold.press(0);
        helper.assertValueEqual(hold.release(timings.chargeTicks(), timings), AttackHold.Result.CHARGED, "the first charge");
        long again = timings.chargeTicks() + timings.chargedCooldownTicks() - 1;
        hold.press(again - timings.chargeTicks());
        helper.assertValueEqual(hold.release(again, timings), AttackHold.Result.NONE, "a charge one tick before the full charged cooldown is held back");

        helper.assertValueEqual(MasteryPickService.respec(reaper, REAPER, 0), MasteryPickService.RespecOutcome.RESET, "the respec");
        helper.assertValueEqual(MasteryPickService.picksOf(reaper, REAPER).respecReadyAt(), ServerConfig.masteryRespecCooldownTicks(),
                "and its cooldown is the full one");
        helper.succeed();
    }
}
