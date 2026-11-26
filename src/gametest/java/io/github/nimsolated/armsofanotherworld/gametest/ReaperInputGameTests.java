package io.github.nimsolated.armsofanotherworld.gametest;

import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.attackerFacingSouth;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.expectLost;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.spawnAt;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ClassSwitching;
import io.github.nimsolated.armsofanotherworld.classes.ModItems;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAttachments;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperInput;
import io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Timings;
import io.github.nimsolated.armsofanotherworld.network.AttackInputPayload;
import io.github.nimsolated.armsofanotherworld.network.AttackInputPayload.Action;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The attack button as the server sees it, with made-up game ticks. With the default settings a tap is up to 5 ticks, a
 * charge is 20 ticks, a second charge needs 30 ticks after the first, and the combo needs 16 ticks between hits.
 */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ReaperInputGameTests {

    private static final String TEMPLATE = "empty";

    private ReaperInputGameTests() {
    }

    /** Presses at one tick and releases at another, as the client's two messages would arrive. */
    private static void hold(ServerPlayer player, long pressAt, long releaseAt) {
        ReaperInput.onAction(player, Action.PRESS, pressAt);
        ReaperInput.onAction(player, Action.RELEASE, releaseAt);
    }

    @GameTest(template = TEMPLATE)
    public static void aTapHitsWhatIsInFrontWithNothingClickedAndAnAirSwingCountsInTheCombo(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);

        // Two swings at nothing walk the string to its third hit, which is the 9 damage slam.
        hold(attacker, 0, 3);
        hold(attacker, 16, 19);
        Mob creeper = spawnAt(helper, EntityType.CREEPER, 0, 2);
        expectLost(helper, creeper, 0, "swings at empty air hit nothing");

        hold(attacker, 32, 35);
        expectLost(helper, creeper, 9, "the third tap hits what is in front, as the third hit");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aHeldChargeReapsEverythingAroundForTwelveWithTwoStacksAndSparesWhatIsOutOfRange(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob ahead = spawnAt(helper, EntityType.CREEPER, 0, 2);
        Mob behind = spawnAt(helper, EntityType.CREEPER, 0, -2);
        Mob side = spawnAt(helper, EntityType.CREEPER, -3, 0);
        Mob tooFar = spawnAt(helper, EntityType.CREEPER, 0, 6);
        Mob bloodless = spawnAt(helper, EntityType.BLAZE, -2, -2);

        hold(attacker, 0, 20);

        for (Mob target : new Mob[] {ahead, behind, side}) {
            expectLost(helper, target, 12, "a creeper inside the circle");
            helper.assertValueEqual(target.getData(ReaperAttachments.DEEP_WOUNDS).stacks(attacker.getUUID()), 2, "stacks from a reap");
        }
        expectLost(helper, tooFar, 0, "a creeper outside the circle");
        expectLost(helper, bloodless, 12, "a blaze takes the damage");
        helper.assertTrue(bloodless.getExistingDataOrNull(ReaperAttachments.DEEP_WOUNDS) == null, "but does not bleed");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aHoldBetweenATapAndAChargeAndACancelledHoldDoNothing(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);

        hold(attacker, 0, 7);
        expectLost(helper, target, 0, "released after 7 ticks, between a tap and a charge");

        ReaperInput.onAction(attacker, Action.PRESS, 100);
        ReaperInput.onAction(attacker, Action.CANCEL, 110);
        ReaperInput.onAction(attacker, Action.RELEASE, 130);
        expectLost(helper, target, 0, "a hold that was cancelled before the release");

        ReaperInput.onAction(attacker, Action.RELEASE, 200);
        expectLost(helper, target, 0, "a release with no press");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aSecondChargeInsideTheCooldownDoesNothingAndTheComboStartsAgainAfterAReap(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);

        hold(attacker, 0, 3);
        hold(attacker, 16, 19);
        expectLost(helper, target, 12, "two combo hits");

        hold(attacker, 20, 40);
        expectLost(helper, target, 24, "the reap");
        hold(attacker, 41, 61);
        expectLost(helper, target, 24, "a second reap 21 ticks later is inside the cooldown");

        hold(attacker, 62, 65);
        expectLost(helper, target, 30, "the next tap is the first hit again (6), not the third (9)");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void nothingHappensWhileAttuningOrWhenTheWeaponIsPutAwayDuringAHold(GameTestHelper helper) {
        ServerPlayer attuning = GameTestSupport.fakePlayer(helper);
        attuning.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CRIMSON_REAPER_SCYTHE.get()));
        ClassSwitching.update(attuning, 0, new Timings(60));
        Mob first = spawnAt(helper, EntityType.CREEPER, 0, 2);
        hold(attuning, 0, 3);
        hold(attuning, 100, 120);
        expectLost(helper, first, 0, "a player who is still attuning");

        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob second = spawnAt(helper, EntityType.CREEPER, 1, 2);
        ReaperInput.onAction(attacker, Action.PRESS, 0);
        attacker.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        ReaperInput.onAction(attacker, Action.RELEASE, 25);
        expectLost(helper, second, 0, "the weapon was put away during the charge");

        attacker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CRIMSON_REAPER_SCYTHE.get()));
        ReaperInput.onAction(attacker, Action.RELEASE, 26);
        expectLost(helper, second, 0, "taking it back does not bring the old press back");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theMessageSurvivesItsCodecAndAnUnknownActionBecomesACancel(GameTestHelper helper) {
        for (Action action : Action.values()) {
            ByteBuf buffer = Unpooled.buffer();
            AttackInputPayload.CODEC.encode(buffer, new AttackInputPayload(action));
            helper.assertValueEqual(AttackInputPayload.CODEC.decode(buffer).action(), action, "decoded " + action);
            helper.assertTrue(buffer.readableBytes() == 0, "the whole message is read");
        }

        ByteBuf unknown = Unpooled.buffer();
        unknown.writeByte(99);
        helper.assertValueEqual(AttackInputPayload.CODEC.decode(unknown).action(), Action.CANCEL, "an id this version does not know");
        helper.succeed();
    }
}
