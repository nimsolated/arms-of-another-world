package io.github.nimsolated.armsofanotherworld.gametest;

import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.attackerFacingSouth;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.expectLost;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.spawnAt;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ClassSwitching;
import io.github.nimsolated.armsofanotherworld.classes.ModItems;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAttachments;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperInput;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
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
import net.minecraft.world.phys.Vec3;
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

    /** Runs the ticks of the dash that a release at {@code releaseAt} began, up to and including the tick its sweep is due on. */
    private static void finishDash(ServerPlayer player, long releaseAt) {
        for (long tick = releaseAt + 1; tick <= releaseAt + ServerConfig.reaperChargedDashTicks(); tick++) {
            ReaperInput.tickDash(player, tick);
        }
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
        expectLost(helper, ahead, 0, "nothing is hit until the dash is over");
        finishDash(attacker, 20);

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
        finishDash(attacker, 40);
        expectLost(helper, target, 24, "the reap");
        hold(attacker, 48, 68);
        expectLost(helper, target, 24, "a second reap 28 ticks later is inside the cooldown");
        helper.assertTrue(!ReaperInput.isDashing(attacker), "and a charge inside the cooldown does not dash");

        hold(attacker, 70, 73);
        expectLost(helper, target, 30, "the next tap is the first hit again (6), not the third (9)");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theDashPushesTheChargerForwardOnEachTickAndTheSweepWaitsForItsEnd(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob ahead = spawnAt(helper, EntityType.CREEPER, 0, 2);
        int ticks = ServerConfig.reaperChargedDashTicks();
        double step = ServerConfig.reaperChargedDashBlocks() / ticks;

        hold(attacker, 0, 20);
        helper.assertTrue(ReaperInput.isDashing(attacker), "a full charge starts the dash");
        helper.assertTrue(Math.abs(attacker.getDeltaMovement().z - step) < 1e-6 && Math.abs(attacker.getDeltaMovement().x) < 1e-6,
                "the first push comes with the release, toward the south, the way the player faces: " + attacker.getDeltaMovement());
        for (long tick = 21; tick < 20 + ticks; tick++) {
            ReaperInput.tickDash(attacker, tick);
            Vec3 motion = attacker.getDeltaMovement();
            helper.assertTrue(Math.abs(motion.z - step) < 1e-6 && Math.abs(motion.x) < 1e-6, "pushed " + step + " forward on tick " + tick + ": " + motion);
            expectLost(helper, ahead, 0, "nothing is hit while the dash runs, tick " + tick);
        }
        ReaperInput.tickDash(attacker, 20 + ticks);
        expectLost(helper, ahead, 12, "the sweep comes when the dash is over");
        helper.assertTrue(attacker.getDeltaMovement().horizontalDistanceSqr() < 1e-12, "and the push stops");
        helper.assertTrue(!ReaperInput.isDashing(attacker), "and the dash is done");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theSweepIsCenteredWhereTheDashEndsAndNotWhereItBegan(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob far = spawnAt(helper, EntityType.CREEPER, 0, 6);
        int ticks = ServerConfig.reaperChargedDashTicks();

        hold(attacker, 0, 20);
        // The game moves the player itself on the server from the client's reports, so the test moves the fake player by the push.
        movedByThePush(attacker);
        for (long tick = 21; tick < 20 + ticks; tick++) {
            ReaperInput.tickDash(attacker, tick);
            movedByThePush(attacker);
            expectLost(helper, far, 0, "6 blocks away is out of the 3.5 block circle while the dash runs, tick " + tick);
        }
        ReaperInput.tickDash(attacker, 20 + ticks);
        expectLost(helper, far, 12, "after the dash it is 3 blocks away, inside the circle");
        helper.succeed();
    }

    private static void movedByThePush(ServerPlayer player) {
        Vec3 push = player.getDeltaMovement();
        player.setPos(player.getX() + push.x, player.getY(), player.getZ() + push.z);
    }

    @GameTest(template = TEMPLATE)
    public static void thePressesDuringTheDashAreIgnoredAndALaterOneWorksAgain(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob ahead = spawnAt(helper, EntityType.CREEPER, 0, 2);

        hold(attacker, 0, 20);
        hold(attacker, 22, 24);
        finishDash(attacker, 20);
        expectLost(helper, ahead, 12, "only the sweep, the tap during the dash did not hit");

        hold(attacker, 60, 63);
        expectLost(helper, ahead, 18, "a tap after the dash is a combo hit as usual");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void puttingTheScytheAwayDuringTheDashCancelsTheSweep(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob ahead = spawnAt(helper, EntityType.CREEPER, 0, 2);

        hold(attacker, 0, 20);
        attacker.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        ReaperInput.tickDash(attacker, 21);
        helper.assertTrue(!ReaperInput.isDashing(attacker), "the dash is gone");
        attacker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CRIMSON_REAPER_SCYTHE.get()));
        finishDash(attacker, 20);
        expectLost(helper, ahead, 0, "and there is no sweep, even with the scythe back");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aTapOrACancelledHoldDoesNotDash(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        hold(attacker, 0, 3);
        helper.assertTrue(!ReaperInput.isDashing(attacker) && attacker.getDeltaMovement().horizontalDistanceSqr() < 1e-12, "a tap does not dash");
        ReaperInput.onAction(attacker, Action.PRESS, 50);
        ReaperInput.onAction(attacker, Action.CANCEL, 70);
        ReaperInput.onAction(attacker, Action.RELEASE, 71);
        helper.assertTrue(!ReaperInput.isDashing(attacker), "a cancelled hold does not dash");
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
