package io.github.nimsolated.armsofanotherworld.gametest;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.ModTags;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.BloodSiphonCast;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CriticalHitSync;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.DeepWounds;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.DeepWoundsStacks;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAttachments;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperCombat;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperPicks;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryPickService;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import io.github.nimsolated.armsofanotherworld.stats.ModAttributes;
import io.github.nimsolated.armsofanotherworld.stats.PowerSources;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The attacker stands at the middle of the test area looking along +z (yaw 0). Victims are creepers with 200 health and
 * no AI, so no number of hits kills one. Times are passed in as made-up game ticks (20 are one second), and the default
 * combo is a 16 tick interval and a 16 tick window.
 */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ReaperCombatGameTests {

    private static final String TEMPLATE = "empty";
    private static final ResourceLocation REAPER = ModClasses.CRIMSON_REAPER;
    static final float HEALTH = 200f;
    static final double TOLERANCE = 1e-4;
    private static final Vec3 ATTACKER_AT = new Vec3(2.5, 1, 2.5);

    private ReaperCombatGameTests() {
    }

    static ServerPlayer attackerFacingSouth(GameTestHelper helper) {
        ServerPlayer attacker = GameTestSupport.activeReaper(helper);
        Vec3 at = helper.absoluteVec(ATTACKER_AT);
        attacker.moveTo(at.x, at.y, at.z, 0f, 0f);
        // The view direction comes from the head, which moveTo does not set, so it would be left at a random angle.
        attacker.setYHeadRot(0f);
        return attacker;
    }

    /** A target {@code ahead} blocks in front of the attacker (along +z) and {@code right} blocks to the side (along -x). */
    static Mob spawnAt(GameTestHelper helper, EntityType<? extends Mob> type, double right, double ahead) {
        // spawnWithNoFreeWill takes coordinates relative to the test area and makes them absolute itself.
        Vec3 at = ATTACKER_AT.add(-right, 0, ahead);
        Mob mob = helper.spawnWithNoFreeWill(type, (float) at.x, (float) at.y, (float) at.z);
        GameTestSupport.assertInsideTheTestArea(helper, mob);
        mob.setNoGravity(true);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
        mob.setHealth(HEALTH);
        return mob;
    }

    static double lost(LivingEntity entity) {
        return HEALTH - entity.getHealth();
    }

    static void expectLost(GameTestHelper helper, LivingEntity entity, double expected, String what) {
        helper.assertTrue(Math.abs(lost(entity) - expected) < TOLERANCE, what + ": expected to lose " + expected + " but lost " + lost(entity));
    }

    @GameTest(template = TEMPLATE)
    public static void theThreeHitsDealTheirDamageAndTheFourthStartsTheStringAgain(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);

        ReaperCombat.comboHit(attacker, target, 0);
        expectLost(helper, target, 6, "the first hit");
        ReaperCombat.comboHit(attacker, target, 16);
        expectLost(helper, target, 12, "the second hit");
        ReaperCombat.comboHit(attacker, target, 32);
        expectLost(helper, target, 21, "the third hit, the overhead slam");
        ReaperCombat.comboHit(attacker, target, 48);
        expectLost(helper, target, 27, "the fourth press starts the string again");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aPressInsideTheIntervalIsIgnoredAndOneAfterTheWindowStartsAgain(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);

        ReaperCombat.comboHit(attacker, target, 0);
        ReaperCombat.comboHit(attacker, target, 5);
        expectLost(helper, target, 6, "a press 5 ticks after the first hit does nothing");
        ReaperCombat.comboHit(attacker, target, 16);
        expectLost(helper, target, 12, "the second hit still comes at its time");

        // A third hit at 200 is long past the window, so the string has started again with a 6 damage hit, not 9.
        ReaperCombat.comboHit(attacker, target, 200);
        expectLost(helper, target, 18, "a press long after the window");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void onlyTargetsInFrontAndInReachAreHitAndTheClickedOneAlwaysIs(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob ahead = spawnAt(helper, EntityType.CREEPER, 0, 2);
        Mob diagonal = spawnAt(helper, EntityType.CREEPER, 1.5, 1.5);
        Mob side = spawnAt(helper, EntityType.CREEPER, 2, 0);
        Mob behind = spawnAt(helper, EntityType.CREEPER, 0, -2);
        Mob tooFar = spawnAt(helper, EntityType.CREEPER, 0, 5);

        ReaperCombat.comboHit(attacker, ahead, 0);
        expectLost(helper, ahead, 6, "straight ahead");
        expectLost(helper, diagonal, 6, "45 degrees to the side, inside the 120 degree arc");
        expectLost(helper, side, 0, "90 degrees to the side, outside the arc");
        expectLost(helper, behind, 0, "behind");
        expectLost(helper, tooFar, 0, "in front but out of reach");

        ReaperCombat.comboHit(attacker, behind, 16);
        expectLost(helper, behind, 6, "the clicked target is hit even when it is outside the arc");
        expectLost(helper, side, 0, "the others stay outside");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void teammatesOwnPetsAndTheAttackerAreNotHit(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob teammate = spawnAt(helper, EntityType.CREEPER, 0, 2);
        Wolf pet = (Wolf) spawnAt(helper, EntityType.WOLF, 1, 2);
        Wolf strayWolf = (Wolf) spawnAt(helper, EntityType.WOLF, -1, 2);
        pet.tame(attacker);
        // Taming resets a wolf's health to 40, so what must not change is measured from there.
        float petHealthBefore = pet.getHealth();

        PlayerTeam team = helper.getLevel().getScoreboard().addPlayerTeam("reapers_" + UUID.randomUUID().toString().substring(0, 8));
        try {
            helper.getLevel().getScoreboard().addPlayerToTeam(attacker.getScoreboardName(), team);
            helper.getLevel().getScoreboard().addPlayerToTeam(teammate.getScoreboardName(), team);

            ReaperCombat.comboHit(attacker, teammate, 0);

            expectLost(helper, teammate, 0, "a player on the same team, even when clicked");
            helper.assertTrue(pet.getHealth() == petHealthBefore, "the attacker's own tamed wolf must not be hit");
            expectLost(helper, strayWolf, 6, "a wild wolf is hit");
            helper.assertTrue(attacker.getHealth() == attacker.getMaxHealth(), "the attacker must not hit themselves");
        } finally {
            helper.getLevel().getScoreboard().removePlayerTeam(team);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theVanillaAttackIsCancelledForAClassWeaponAndDealsNothingByItself(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);

        AttackEntityEvent event = new AttackEntityEvent(attacker, target);
        NeoForge.EVENT_BUS.post(event);

        helper.assertTrue(event.isCanceled(), "the vanilla attack must be cancelled");
        expectLost(helper, target, 0, "the swing comes from the attack input, not from the vanilla event");

        ServerPlayer emptyHanded = GameTestSupport.fakePlayer(helper);
        AttackEntityEvent punch = new AttackEntityEvent(emptyHanded, target);
        NeoForge.EVENT_BUS.post(punch);
        helper.assertTrue(!punch.isCanceled(), "a punch with nothing in the hand is left alone");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aClassWeaponThatIsNotYetActiveCancelsTheAttackAndDoesNothing(GameTestHelper helper) {
        ServerPlayer attuning = GameTestSupport.fakePlayer(helper);
        attuning.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.item.ItemStack(io.github.nimsolated.armsofanotherworld.classes.ModItems.CRIMSON_REAPER_SCYTHE.get()));
        io.github.nimsolated.armsofanotherworld.classes.ClassSwitching.update(attuning, 0,
                new io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Timings(60));
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);

        AttackEntityEvent event = new AttackEntityEvent(attuning, target);
        NeoForge.EVENT_BUS.post(event);

        helper.assertTrue(event.isCanceled(), "not even a punch");
        expectLost(helper, target, 0, "a player who is still attuning");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void eachHitAddsOneStackUpToSixAndAHitAtTheCapRefreshesThem(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);

        for (int hit = 0; hit < 7; hit++) {
            ReaperCombat.comboHit(attacker, target, hit * 16L);
            int expected = Math.min(hit + 1, DeepWoundsStacks.MAX_STACKS);
            helper.assertValueEqual(target.getData(ReaperAttachments.DEEP_WOUNDS).stacks(attacker.getUUID()), expected, "stacks after hit " + (hit + 1));
        }
        DeepWoundsStacks state = target.getData(ReaperAttachments.DEEP_WOUNDS);
        // The seventh hit at tick 96 added nothing but refreshed every stack until 96 + 120.
        helper.assertValueEqual(state.pruned(216).stacks(attacker.getUUID()), 6, "stacks at the refreshed expiry");
        helper.assertValueEqual(state.pruned(217).stacks(attacker.getUUID()), 0, "stacks one tick later");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theBleedTickIsWeaponDamageSoOnlyWeaponResistanceReducesItAndItNeverPushes(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Map<UUID, ServerPlayer> online = Map.of(attacker.getUUID(), attacker);
        Mob weaponResistant = spawnAt(helper, EntityType.CREEPER, 0, 2);
        weaponResistant.getAttribute(ModAttributes.WEAPON_RESISTANCE).setBaseValue(100);
        Mob otherworldlyResistant = spawnAt(helper, EntityType.CREEPER, 1, 2);
        otherworldlyResistant.getAttribute(ModAttributes.OTHERWORLDLY_RESISTANCE).setBaseValue(100);
        for (Mob target : new Mob[] {weaponResistant, otherworldlyResistant}) {
            // One stack of 10 power bleeds for 15% of it, 1.5, once a second.
            DeepWounds.apply(attacker, target, 1, 0, 10.0);
            DeepWounds.tick(target, 20, online::get);
        }
        expectLost(helper, weaponResistant, 0.75, "100 Weapon Resistance halves a bleed tick of 1.5");
        expectLost(helper, otherworldlyResistant, 1.5, "Otherworldly Resistance does not touch it");
        helper.assertTrue(weaponResistant.getDeltaMovement().horizontalDistanceSqr() < 1e-9, "and a bleed tick does not push its target");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theBleedHurtsOnceASecondForSixSecondsAtTheWeaponPowerFromTheApplication(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);
        Map<UUID, ServerPlayer> online = Map.of(attacker.getUUID(), attacker);

        ReaperCombat.comboHit(attacker, target, 0);
        expectLost(helper, target, 6, "the hit");
        // More power after the stack was applied must not change a stack that is already bleeding.
        attacker.getAttribute(ModAttributes.WEAPON_POWER).setBaseValue(30);
        attacker.getAttribute(ModAttributes.OTHERWORLDLY_POWER).setBaseValue(30);

        DeepWounds.tick(target, 19, online::get);
        expectLost(helper, target, 6, "nothing is due before a second has passed");
        for (int second = 1; second <= 6; second++) {
            DeepWounds.tick(target, second * 20L, online::get);
            expectLost(helper, target, 6 + 1.5 * second, "after bleed tick " + second);
        }
        DeepWounds.tick(target, 140, online::get);
        expectLost(helper, target, 6 + 1.5 * 6, "no seventh tick");
        helper.assertTrue(!target.hasData(ReaperAttachments.DEEP_WOUNDS), "the state is removed once the stacks are gone");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aReaperWhoIsOfflineOrDeadLosesTheirStacks(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob goneTarget = spawnAt(helper, EntityType.CREEPER, 0, 2);
        ReaperCombat.comboHit(attacker, goneTarget, 0);
        DeepWounds.tick(goneTarget, 20, uuid -> null);
        expectLost(helper, goneTarget, 6, "an offline Reaper's bleed does not tick");
        helper.assertTrue(!goneTarget.hasData(ReaperAttachments.DEEP_WOUNDS), "and is removed");

        ServerPlayer dying = attackerFacingSouth(helper);
        Mob deadTarget = spawnAt(helper, EntityType.CREEPER, 0, 2);
        ReaperCombat.comboHit(dying, deadTarget, 0);
        dying.setHealth(0f);
        DeepWounds.tick(deadTarget, 20, uuid -> dying);
        expectLost(helper, deadTarget, 6, "a dead Reaper's bleed does not tick");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aBloodlessMobTakesTheHitButNeverBleeds(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob blaze = spawnAt(helper, EntityType.BLAZE, 0, 2);

        ReaperCombat.comboHit(attacker, blaze, 0);

        expectLost(helper, blaze, 6, "the hit lands");
        helper.assertTrue(blaze.getExistingDataOrNull(ReaperAttachments.DEEP_WOUNDS) == null, "but it does not bleed");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theBloodlessTagListsExactlyTheDesignedMobs(GameTestHelper helper) {
        List<EntityType<?>> bloodless = List.of(EntityType.SKELETON, EntityType.STRAY, EntityType.BOGGED, EntityType.WITHER_SKELETON,
                EntityType.IRON_GOLEM, EntityType.SNOW_GOLEM, EntityType.BLAZE, EntityType.BREEZE, EntityType.SHULKER,
                EntityType.VEX, EntityType.WITHER);
        for (EntityType<?> type : bloodless) {
            helper.assertTrue(type.is(ModTags.BLOODLESS), type + " should be bloodless");
        }
        for (EntityType<?> type : List.of(EntityType.ZOMBIE, EntityType.CREEPER, EntityType.PIG, EntityType.ENDER_DRAGON, EntityType.PLAYER)) {
            helper.assertTrue(!type.is(ModTags.BLOODLESS), type + " should bleed");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theComboAndTheBleedGiveDamageXpThroughTheMasteryEvents(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);
        Map<UUID, ServerPlayer> online = Map.of(attacker.getUUID(), attacker);

        ReaperCombat.comboHit(attacker, target, 0);
        helper.assertTrue(Math.abs(MasteryService.xpOf(attacker, REAPER) - 6 / 4.0) < TOLERANCE, "6 damage is 1.5 XP");

        DeepWounds.tick(target, 20, online::get);
        helper.assertTrue(Math.abs(MasteryService.xpOf(attacker, REAPER) - (6 + 1.5) / 4.0) < TOLERANCE, "1.5 bleed damage is a bit more XP");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void weaponPowerAddsTheAttributeAndTheClassBaseAndNothingElseGivesIt(GameTestHelper helper) {
        ServerPlayer player = GameTestSupport.fakePlayer(helper);
        helper.assertTrue(Math.abs(PowerSources.weaponPower(player, REAPER) - 10.0) < TOLERANCE, "the base Weapon Power of 10");

        MasteryService.setXp(player, REAPER, 2853);
        player.getAttribute(ModAttributes.OTHERWORLDLY_POWER).setBaseValue(7);
        helper.assertTrue(Math.abs(PowerSources.weaponPower(player, REAPER) - 10.0) < TOLERANCE, "neither a mastery level nor Otherworldly Power adds any");

        player.getAttribute(ModAttributes.WEAPON_POWER).setBaseValue(5);
        helper.assertTrue(Math.abs(PowerSources.weaponPower(player, REAPER) - 15.0) < TOLERANCE, "gear and effects add on top");

        ResourceLocation other = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "no_such_class");
        helper.assertTrue(Math.abs(PowerSources.weaponPower(player, other) - 5.0) < TOLERANCE, "another class adds nothing of its own");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void everyAttackButtonHitIsAShareOfTheWeaponPowerAndOtherworldlyPowerDoesNothingToIt(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        attacker.getAttribute(ModAttributes.WEAPON_POWER).setBaseValue(10);
        attacker.getAttribute(ModAttributes.OTHERWORLDLY_POWER).setBaseValue(50);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);

        ReaperCombat.comboHit(attacker, target, 0);
        expectLost(helper, target, 12, "hit 1 is 60% of the 20 Weapon Power");
        ReaperCombat.comboHit(attacker, target, 16);
        expectLost(helper, target, 24, "hit 2 is 60% too");
        ReaperCombat.comboHit(attacker, target, 32);
        expectLost(helper, target, 24 + 18, "hit 3 is 90%");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theChargedAttackIsOneAndAHalfTimesTheWeaponPowerAndItsStacksStoreIt(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        attacker.getAttribute(ModAttributes.WEAPON_POWER).setBaseValue(10);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);

        ReaperCombat.reap(attacker, 0);
        expectLost(helper, target, 24, "120% of the 20 Weapon Power");
        helper.assertValueEqual(target.getData(ReaperAttachments.DEEP_WOUNDS).owners().get(attacker.getUUID()).powerSnapshots().get(0), 20.0,
                "and the stacks stored the Weapon Power, not the Otherworldly Power");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void atAHundredPercentCriticalChanceEveryComboHitDealsTheCriticalDamage(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        attacker.getAttribute(ModAttributes.CRITICAL_CHANCE).setBaseValue(100);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);

        ReaperCombat.comboHit(attacker, target, 0);
        expectLost(helper, target, 12, "hit 1 doubled by the default 200% Critical Damage");
        ReaperCombat.comboHit(attacker, target, 16);
        expectLost(helper, target, 24, "hit 2 too");
        attacker.getAttribute(ModAttributes.CRITICAL_DAMAGE).setBaseValue(300);
        ReaperCombat.comboHit(attacker, target, 32);
        expectLost(helper, target, 24 + 27, "hit 3 at 300% Critical Damage");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void atAHundredPercentCriticalChanceTheChargedAttackCritsToo(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        attacker.getAttribute(ModAttributes.CRITICAL_CHANCE).setBaseValue(100);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);

        ReaperCombat.reap(attacker, 0);
        expectLost(helper, target, 24, "120% of the 10 Weapon Power, doubled");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void atZeroCriticalChanceNothingCritsWhateverTheCriticalDamage(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        attacker.getAttribute(ModAttributes.CRITICAL_DAMAGE).setBaseValue(1000);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);

        ReaperCombat.comboHit(attacker, target, 0);
        ReaperCombat.reap(attacker, 1);
        expectLost(helper, target, 6 + 12, "a combo hit and a reap at their usual damage");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theInfusedBonusIsHalfOfTheCriticalHitWithNoRollOfItsOwn(GameTestHelper helper) {
        ServerPlayer attacker = GameTestSupport.withMastery(attackerFacingSouth(helper), 9);
        helper.assertValueEqual(MasteryPickService.pick(attacker, REAPER, ReaperPicks.ATTACKS_LEVEL, PickOption.A),
                MasteryPickService.PickOutcome.PICKED, "the Infused Blade");
        attacker.getAttribute(ModAttributes.CRITICAL_CHANCE).setBaseValue(100);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);

        ReaperCombat.comboHit(attacker, target, 0);
        expectLost(helper, target, 12 + 6, "a 12 crit and half of it as Otherworldly Damage, not crit again");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aSwingThatCritsTwoTargetsBurstsOnEachButPlaysTheSoundOnceAndOneWithNoCritShowsNothing(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        attacker.getAttribute(ModAttributes.CRITICAL_CHANCE).setBaseValue(100);
        Mob ahead = spawnAt(helper, EntityType.CREEPER, 0, 2);
        Mob diagonal = spawnAt(helper, EntityType.CREEPER, 1.5, 1.5);
        Set<LivingEntity> burstOn = new HashSet<>();
        int[] sounds = {0};
        CriticalHitSync.observe((who, target, withSound) -> {
            burstOn.add(target);
            sounds[0] += withSound ? 1 : 0;
        });
        try {
            ReaperCombat.comboHit(attacker, ahead, 0);
            helper.assertValueEqual(burstOn, Set.of(ahead, diagonal), "a burst on each target the crit landed on");
            helper.assertValueEqual(sounds[0], 1, "one sound for the swing");

            attacker.getAttribute(ModAttributes.CRITICAL_CHANCE).setBaseValue(0);
            burstOn.clear();
            ReaperCombat.comboHit(attacker, ahead, 16);
            helper.assertValueEqual(burstOn, Set.of(), "no burst without a crit");
            helper.assertValueEqual(sounds[0], 1, "and no sound");
        } finally {
            CriticalHitSync.stopObserving();
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void bleedsAndAbilitiesNeverCrit(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);
        Map<UUID, ServerPlayer> online = Map.of(attacker.getUUID(), attacker);
        ReaperCombat.comboHit(attacker, target, 0);
        attacker.getAttribute(ModAttributes.CRITICAL_CHANCE).setBaseValue(100);

        DeepWounds.tick(target, 20, online::get);
        expectLost(helper, target, 6 + 1.5, "the bleed tick of a stack from a hit that did not crit stays 1.5");

        ReaperAbilities.cast(attacker, 1, 100);
        BloodSiphonCast.tick(attacker, 120);
        expectLost(helper, target, 6 + 1.5 + 1.1875, "and a Blood Siphon drain lands at its usual size");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void otherworldlyPowerAddsTheAttributeAndTheClassBaseButMasteryLevelsGiveNone(GameTestHelper helper) {
        ServerPlayer player = GameTestSupport.fakePlayer(helper);
        helper.assertTrue(Math.abs(PowerSources.of(player, REAPER) - 10.0) < TOLERANCE, "level 0 gives the base power of 10");

        MasteryService.setXp(player, REAPER, 2853);
        helper.assertTrue(Math.abs(PowerSources.of(player, REAPER) - 10.0) < TOLERANCE, "level 4 adds nothing, mastery levels give no power");

        player.getAttribute(ModAttributes.OTHERWORLDLY_POWER).setBaseValue(5);
        helper.assertTrue(Math.abs(PowerSources.of(player, REAPER) - 15.0) < TOLERANCE, "gear and effects add on top");

        ResourceLocation other = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "no_such_class");
        helper.assertTrue(Math.abs(PowerSources.of(player, other) - 5.0) < TOLERANCE, "another class adds nothing of its own");
        helper.succeed();
    }

    /** The tick listener looks the Reaper up in the server's player list, so this uses the helper's mock player. */
    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void theTickListenerMakesAWoundedMobBleedInRealTime(GameTestHelper helper) {
        ServerPlayer owner = GameTestSupport.hurtablePlayer(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);
        DeepWounds.apply(owner, target, 1, helper.getLevel().getGameTime(), 10);

        helper.succeedWhen(() -> {
            NeoForge.EVENT_BUS.post(new EntityTickEvent.Post(target));
            helper.assertTrue(lost(target) >= 1.5 - TOLERANCE, "the target should have bled, but lost " + lost(target));
        });
    }
}
