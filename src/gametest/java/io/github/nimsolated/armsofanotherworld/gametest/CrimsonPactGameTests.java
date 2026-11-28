package io.github.nimsolated.armsofanotherworld.gametest;

import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.attackerFacingSouth;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.expectLost;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.spawnAt;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ClassSwitching;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.classes.ModItems;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CrimsonPactCast;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.DeepWounds;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAttachments;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperCombat;
import io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Timings;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import io.github.nimsolated.armsofanotherworld.stats.ModAttributes;
import io.github.nimsolated.armsofanotherworld.stats.PowerSources;
import java.util.Map;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Crimson Pact with made-up game ticks. The default cooldown is 520 ticks, and the power lasts 180 ticks. A fake player
 * cannot be hurt but still gets the power, so the tests that need health lost use a player who can be hurt.
 */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CrimsonPactGameTests {

    private static final String TEMPLATE = "empty";
    private static final ResourceLocation REAPER = ModClasses.CRIMSON_REAPER;
    private static final double TOLERANCE = 1e-3;

    private CrimsonPactGameTests() {
    }

    private static void near(GameTestHelper helper, double actual, double expected, String what) {
        helper.assertTrue(Math.abs(actual - expected) < TOLERANCE, what + ": expected " + expected + " but was " + actual);
    }

    private static long cooldownLeft(ServerPlayer reaper, long now) {
        return reaper.getData(ReaperAttachments.ABILITY_COOLDOWNS).remainingTicks(ReaperAbilities.CRIMSON_PACT, now);
    }

    @GameTest(template = TEMPLATE)
    public static void atTwentyHealthACastLeavesFifteenAndGivesFifteenPowerForNineSeconds(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(GameTestSupport.activeHurtableReaper(helper), 2);
        near(helper, PowerSources.of(reaper, REAPER), 10, "the power before");

        ReaperAbilities.cast(reaper, 2, 0);

        near(helper, reaper.getHealth(), 16, "a fifth of the 20 maximum health is lost");
        near(helper, PowerSources.of(reaper, REAPER), 16, "150% of the 4 lost is added to the 10");
        helper.assertValueEqual(cooldownLeft(reaper, 0), 520L, "the 26 s cooldown starts at the cast");
        near(helper, MasteryService.xpOf(reaper, REAPER), 0, "hurting yourself earns no mastery XP");

        CrimsonPactCast.tick(reaper, 179);
        near(helper, PowerSources.of(reaper, REAPER), 16, "still active on the last tick");
        CrimsonPactCast.tick(reaper, 180);
        near(helper, PowerSources.of(reaper, REAPER), 10, "gone after 9 seconds");
        helper.assertTrue(!reaper.hasData(ReaperAttachments.PACT_BUFF), "and the state is removed");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theCostIsAFifthOfMaximumHealthWhateverIsLeftAsLongAsOneHealthPointStays(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(GameTestSupport.activeHurtableReaper(helper), 2);
        reaper.setHealth(8f);
        ReaperAbilities.cast(reaper, 2, 0);
        near(helper, reaper.getHealth(), 4, "a fifth of the 20 maximum is 4, not a fifth of the 8 left");
        near(helper, PowerSources.of(reaper, REAPER), 16, "150% of 4 is 6");

        ServerPlayer big = GameTestSupport.withMastery(GameTestSupport.activeHurtableReaper(helper), 2);
        big.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40);
        big.setHealth(40f);
        ReaperAbilities.cast(big, 2, 0);
        near(helper, big.getHealth(), 32, "with 40 maximum health the cost is 8");
        near(helper, PowerSources.of(big, REAPER), 22, "and the power is 12");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aReaperWithLessThanTheCostPaysWhatIsLeftAndGainsOnThatAndNeverDies(GameTestHelper helper) {
        ServerPlayer low = GameTestSupport.withMastery(GameTestSupport.activeHurtableReaper(helper), 2);
        low.setHealth(3f);
        ReaperAbilities.cast(low, 2, 0);
        helper.assertTrue(low.isAlive(), "the cast cannot kill");
        near(helper, low.getHealth(), 1, "3 health with a cost of 4 pays 2 and keeps 1");
        near(helper, PowerSources.of(low, REAPER), 13, "and gains 150% of the 2 paid");

        ServerPlayer lowest = GameTestSupport.withMastery(GameTestSupport.activeHurtableReaper(helper), 2);
        lowest.setHealth(1f);
        ReaperAbilities.cast(lowest, 2, 0);
        helper.assertTrue(lowest.isAlive(), "a Reaper at the minimum cannot be killed either");
        near(helper, lowest.getHealth(), 1, "they pay nothing");
        near(helper, PowerSources.of(lowest, REAPER), 10, "gain nothing");
        helper.assertValueEqual(cooldownLeft(lowest, 0), 520L, "and the cast still starts its cooldown");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void atTheTopLevelThePowerStaysAtTheBaseAndThePactAddsSix(GameTestHelper helper) {
        ServerPlayer reaper = attackerFacingSouth(helper);
        MasteryService.setXp(reaper, REAPER, 1_000_000);
        near(helper, PowerSources.of(reaper, REAPER), 10, "the power at level 10 is still the base");

        ReaperAbilities.cast(reaper, 2, 0);

        near(helper, PowerSources.of(reaper, REAPER), 16, "plus 6 from the 4 sacrificed");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theLossIgnoresArmorResistanceAbsorptionAndTotems(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(GameTestSupport.activeHurtableReaper(helper), 2);
        reaper.getAttribute(Attributes.ARMOR).setBaseValue(20);
        reaper.getAttribute(Attributes.MAX_ABSORPTION).setBaseValue(20);
        reaper.setAbsorptionAmount(10f);
        reaper.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 1000, 4));
        reaper.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));

        ReaperAbilities.cast(reaper, 2, 0);

        near(helper, reaper.getHealth(), 16, "the full 4 is lost despite armor and a Resistance V effect");
        near(helper, reaper.getAbsorptionAmount(), 10, "the absorption hearts are untouched");
        helper.assertTrue(reaper.getOffhandItem().is(Items.TOTEM_OF_UNDYING), "the totem was not used");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aCastInsideTheCooldownChangesNothingAndOneAfterItWorks(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(GameTestSupport.activeHurtableReaper(helper), 2);
        ReaperAbilities.cast(reaper, 2, 0);
        reaper.invulnerableTime = 0;

        ReaperAbilities.cast(reaper, 2, 100);
        near(helper, reaper.getHealth(), 16, "no health lost inside the cooldown");
        near(helper, PowerSources.of(reaper, REAPER), 16, "and the power did not change");
        helper.assertValueEqual(cooldownLeft(reaper, 100), 420L, "and the cooldown was not restarted");

        CrimsonPactCast.tick(reaper, 180);
        ReaperAbilities.cast(reaper, 2, 520);
        near(helper, reaper.getHealth(), 12, "a fifth of the maximum, not of the 16 left, is lost at the next cast");
        near(helper, PowerSources.of(reaper, REAPER), 10 + 1.5 * 4, "and the power follows the new loss");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theCrimsonPactsOtherworldlyPowerDoesNotChangeWhatAStackStoresOrDeals(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 2);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);
        Map<UUID, ServerPlayer> online = Map.of(reaper.getUUID(), reaper);

        ReaperAbilities.cast(reaper, 2, 0);
        ReaperCombat.comboHit(reaper, target, 0);
        helper.assertValueEqual(target.getData(ReaperAttachments.DEEP_WOUNDS).owners().get(reaper.getUUID()).powerSnapshots().get(0), 10.0,
                "the stack stored the Weapon Power, which the pact does not raise");

        CrimsonPactCast.tick(reaper, 180);
        near(helper, PowerSources.of(reaper, REAPER), 10, "the pact is over");
        DeepWounds.tick(target, 20, online::get);
        expectLost(helper, target, 6 + 10 * 0.18, "the bleed deals 1.8 for one stack at level 2 (a share of 18% of 10)");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aDeadReaperLosesThePowerAndInactiveOrOtherSlotsDoNothing(GameTestHelper helper) {
        ServerPlayer dying = GameTestSupport.withMastery(attackerFacingSouth(helper), 2);
        ReaperAbilities.cast(dying, 2, 0);
        dying.setHealth(0f);
        CrimsonPactCast.tick(dying, 10);
        near(helper, dying.getAttributeValue(ModAttributes.OTHERWORLDLY_POWER), 0, "a dead Reaper has no pact power");

        ServerPlayer active = GameTestSupport.withMastery(attackerFacingSouth(helper), 2);
        for (int slot : new int[] {0, 3, 4}) {
            ReaperAbilities.cast(active, slot, 0);
        }
        helper.assertTrue(cooldownLeft(active, 0) == 0 && !active.hasData(ReaperAttachments.PACT_BUFF), "other slots do nothing");

        ServerPlayer attuning = GameTestSupport.fakePlayer(helper);
        attuning.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CRIMSON_REAPER_SCYTHE.get()));
        ClassSwitching.update(attuning, 0, new Timings(60));
        ReaperAbilities.cast(attuning, 2, 0);
        helper.assertTrue(cooldownLeft(attuning, 0) == 0 && !attuning.hasData(ReaperAttachments.PACT_BUFF), "a class that is still attuning");
        helper.succeed();
    }
}
