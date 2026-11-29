package io.github.nimsolated.armsofanotherworld.gametest;

import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.attackerFacingSouth;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.expectLost;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.spawnAt;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ClassSwitching;
import io.github.nimsolated.armsofanotherworld.classes.ModItems;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAttachments;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReapDash;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReapDashRun;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperInput;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.framework.combat.AttackHold;
import io.github.nimsolated.armsofanotherworld.framework.combat.ComboTracker;
import io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Timings;
import io.github.nimsolated.armsofanotherworld.network.AttackInputPayload;
import io.github.nimsolated.armsofanotherworld.network.AttackInputPayload.Action;
import io.github.nimsolated.armsofanotherworld.network.ReapDashDonePayload;
import io.github.nimsolated.armsofanotherworld.network.ReapDashPayload;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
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

    /**
     * Runs the ticks of the dash that a release at {@code releaseAt} began, up to and including the tick its sweep is due on, with the player's
     * client saying on that tick that its dash is over, as it does when it has not stuttered.
     */
    private static void finishDash(ServerPlayer player, long releaseAt) {
        long sweepTick = releaseAt + ServerConfig.reaperChargedDashTicks();
        for (long tick = releaseAt + 1; tick < sweepTick; tick++) {
            ReaperInput.tickDash(player, tick);
        }
        ReaperInput.onDashDone(player, sweepTick);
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

    /** Releases a hold the way the client's two messages would arrive, and returns the dashes the server told the client to run. */
    private static List<ReapDashPayload> holdAndCollectTheDashes(ServerPlayer player, long pressAt, long releaseAt) {
        List<ReapDashPayload> sent = new ArrayList<>();
        ReaperInput.observeDashes((target, payload) -> sent.add(payload));
        try {
            hold(player, pressAt, releaseAt);
        } finally {
            ReaperInput.stopObservingDashes();
        }
        return sent;
    }

    @GameTest(template = TEMPLATE)
    public static void theReleaseTellsTheClientToRunTheDashAndTheSweepWaitsForItsEnd(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob ahead = spawnAt(helper, EntityType.CREEPER, 0, 2);
        int ticks = ServerConfig.reaperChargedDashTicks();

        List<ReapDashPayload> sent = holdAndCollectTheDashes(attacker, 0, 20);
        helper.assertTrue(ReaperInput.isDashing(attacker), "a full charge starts the dash");
        helper.assertValueEqual(sent.size(), 1, "and tells the client once");
        helper.assertValueEqual(sent.get(0).ticks(), ticks, "to dash for the configured ticks");
        helper.assertTrue(sent.get(0).blocks() == ServerConfig.reaperChargedDashBlocks(), "for the configured distance");
        helper.assertTrue(sent.get(0).yawDegrees() == attacker.getYRot(), "the way the player faces");
        helper.assertTrue(attacker.getDeltaMovement().horizontalDistanceSqr() < 1e-12, "the server does not push the player itself: their client moves them");
        for (long tick = 21; tick < 20 + ticks; tick++) {
            ReaperInput.tickDash(attacker, tick);
            helper.assertTrue(attacker.getDeltaMovement().horizontalDistanceSqr() < 1e-12, "still no push from the server, tick " + tick);
            expectLost(helper, ahead, 0, "nothing is hit while the dash runs, tick " + tick);
        }
        ReaperInput.tickDash(attacker, 20 + ticks);
        expectLost(helper, ahead, 0, "the server's own time for the sweep is not enough: it waits for the client");
        ReaperInput.onDashDone(attacker, 20 + ticks);
        expectLost(helper, ahead, 12, "the sweep comes when the client says the dash is over");
        helper.assertTrue(!ReaperInput.isDashing(attacker), "and the dash is done");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theSweepIsCenteredWhereTheClientsDashEndsAndNotWhereItBegan(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob far = spawnAt(helper, EntityType.CREEPER, 0, 6);
        int ticks = ServerConfig.reaperChargedDashTicks();

        List<ReapDashPayload> sent = holdAndCollectTheDashes(attacker, 0, 20);
        // The game moves the player from their client, so the test plays the client: it runs the dash the message describes, a step a tick.
        ReapDashRun run = new ReapDashRun(sent.get(0).ticks(), sent.get(0).blocks(), sent.get(0).yawDegrees());
        movedByTheClient(attacker, run);
        for (long tick = 21; tick < 20 + ticks; tick++) {
            ReaperInput.tickDash(attacker, tick);
            movedByTheClient(attacker, run);
            expectLost(helper, far, 0, "6 blocks away is out of the 3.5 block circle while the dash runs, tick " + tick);
        }
        ReaperInput.tickDash(attacker, 20 + ticks);
        ReaperInput.onDashDone(attacker, 20 + ticks);
        expectLost(helper, far, 12, "after the dash it is 3 blocks away, inside the circle");
        helper.succeed();
    }

    private static void movedByTheClient(ServerPlayer player, ReapDashRun run) {
        ReapDash.Step step = run.next();
        player.setPos(player.getX() + step.velocityX(), player.getY(), player.getZ() + step.velocityZ());
    }

    @GameTest(template = TEMPLATE)
    public static void theSweepIsCenteredWhereAStutteringClientsDashEndedBecauseItWaitsForTheReport(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob witness = spawnAt(helper, EntityType.CREEPER, 0, 6.3);
        int ticks = ServerConfig.reaperChargedDashTicks();

        List<ReapDashPayload> sent = holdAndCollectTheDashes(attacker, 0, 20);
        ReapDashRun run = new ReapDashRun(sent.get(0).ticks(), sent.get(0).blocks(), sent.get(0).yawDegrees());
        // The client stutters: the server's own time for the sweep passes while the player has not moved at all.
        for (long tick = 21; tick <= 20 + ticks + 4; tick++) {
            ReaperInput.tickDash(attacker, tick);
        }
        expectLost(helper, witness, 0, "no sweep yet, from the place where the player started");
        helper.assertTrue(ReaperInput.isDashing(attacker), "the dash is still waiting for the client");

        // The client catches up: it runs all its pushes, and then reports.
        for (int push = 0; push < ticks; push++) {
            movedByTheClient(attacker, run);
        }
        ReaperInput.onDashDone(attacker, 20 + ticks + 5);
        expectLost(helper, witness, 12, "the sweep came from where the dash ended, 3.3 blocks from the witness");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aClientThatNeverReportsGetsTheSweepFromTheServersPositionAfterTheWait(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob ahead = spawnAt(helper, EntityType.CREEPER, 0, 2);
        int ticks = ServerConfig.reaperChargedDashTicks();

        hold(attacker, 0, 20);
        long sweepTick = 20 + ticks;
        for (long tick = 21; tick < sweepTick + ServerConfig.reaperChargedSweepWaitTicks(); tick++) {
            ReaperInput.tickDash(attacker, tick);
        }
        expectLost(helper, ahead, 0, "still waiting one tick before the cap");
        helper.assertTrue(ReaperInput.isDashing(attacker), "the dash is still there");
        ReaperInput.tickDash(attacker, sweepTick + ServerConfig.reaperChargedSweepWaitTicks());
        expectLost(helper, ahead, 12, "the cap passed, so the sweep comes without the client");
        helper.assertTrue(!ReaperInput.isDashing(attacker), "and the dash is done");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theDashCarriesTheConfiguredWaitForTheClient(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        hold(attacker, 0, 20);
        helper.assertValueEqual(attacker.getData(ReaperAttachments.REAP_DASH).maxWaitTicks(), ServerConfig.reaperChargedSweepWaitTicks(), "the wait the setting gives");
        helper.assertValueEqual(ServerConfig.reaperChargedSweepWaitTicks(), 10, "which is half a second by default");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aReportWithNoDashAndAnEarlyReportChangeNothing(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob ahead = spawnAt(helper, EntityType.CREEPER, 0, 2);

        ReaperInput.onDashDone(attacker, 5);
        helper.assertTrue(!ReaperInput.isDashing(attacker), "a report with no dash starts nothing");
        expectLost(helper, ahead, 0, "and sweeps nothing");

        hold(attacker, 100, 120);
        ReaperInput.onDashDone(attacker, 121);
        helper.assertTrue(ReaperInput.isDashing(attacker), "a report one tick after the release does not bring the sweep forward");
        expectLost(helper, ahead, 0, "nothing is hit early");
        long sweepTick = 120 + ServerConfig.reaperChargedDashTicks();
        for (long tick = 122; tick < sweepTick; tick++) {
            ReaperInput.tickDash(attacker, tick);
        }
        expectLost(helper, ahead, 0, "nothing is hit before the server's own time either");
        ReaperInput.tickDash(attacker, sweepTick);
        expectLost(helper, ahead, 12, "and the sweep comes on its own time, as the report is already there");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void puttingTheScytheAwayDuringTheWaitCancelsTheSweepAndALateReportDoesNothing(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob ahead = spawnAt(helper, EntityType.CREEPER, 0, 2);
        int ticks = ServerConfig.reaperChargedDashTicks();

        hold(attacker, 0, 20);
        ReaperInput.tickDash(attacker, 20 + ticks);
        attacker.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        ReaperInput.tickDash(attacker, 21 + ticks);
        helper.assertTrue(!ReaperInput.isDashing(attacker), "the dash is cancelled");
        ReaperInput.onDashDone(attacker, 22 + ticks);
        expectLost(helper, ahead, 0, "and a report that comes late does not bring the sweep back");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theDashDoneMessageSurvivesItsCodec(GameTestHelper helper) {
        ByteBuf buffer = Unpooled.buffer();
        ReapDashDonePayload.CODEC.encode(buffer, new ReapDashDonePayload());
        helper.assertValueEqual(buffer.readableBytes(), 0, "it carries nothing, so the server can never take a position from it");
        helper.assertValueEqual(ReapDashDonePayload.CODEC.decode(buffer), new ReapDashDonePayload(), "and reads back");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aTapACancelledHoldAndAChargeInsideTheCooldownTellTheClientNothing(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        helper.assertTrue(holdAndCollectTheDashes(attacker, 0, 3).isEmpty(), "a tap does not dash");

        helper.assertValueEqual(holdAndCollectTheDashes(attacker, 100, 120).size(), 1, "a full charge does");
        ReaperInput.tickDash(attacker, 120 + ServerConfig.reaperChargedDashTicks());
        helper.assertTrue(holdAndCollectTheDashes(attacker, 125, 145).isEmpty(), "a charge inside the cooldown does not");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theDashMessageSurvivesItsCodec(GameTestHelper helper) {
        ByteBuf buffer = Unpooled.buffer();
        ReapDashPayload.CODEC.encode(buffer, new ReapDashPayload(7, 3.0, -123.5f));
        helper.assertValueEqual(ReapDashPayload.CODEC.decode(buffer), new ReapDashPayload(7, 3.0, -123.5f), "the message read back");
        helper.assertValueEqual(buffer.readableBytes(), 0, "nothing left over");
        helper.succeed();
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

    /**
     * The design document: the combo resets when the class is switched away or the weapon is dropped. With a short attunement the class can be
     * back before the combo window is over, so the string must be forgotten when the class is left, and a hold with it.
     */
    @GameTest(template = TEMPLATE)
    public static void leavingTheClassForgetsTheComboStringAndTheHold(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.activeReaper(helper);
        long base = helper.getLevel().getGameTime();
        ComboTracker.Timings combo = ServerConfig.reaperComboTimings();
        ComboTracker string = reaper.getData(ReaperAttachments.COMBO);
        string.registerHit(base, combo);
        string.registerHit(base + combo.intervalTicks(), combo);
        AttackHold hold = reaper.getData(ReaperAttachments.ATTACK_HOLD);
        hold.press(base + combo.intervalTicks());

        reaper.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(reaper));
        reaper.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CRIMSON_REAPER_SCYTHE.get()));

        helper.assertValueEqual(string.registerHit(base + 2 * combo.intervalTicks(), combo), 0, "the next hit starts the string again instead of being the third");
        AttackHold.Timings holdTimings = ServerConfig.reaperHoldTimings();
        helper.assertValueEqual(hold.release(base + combo.intervalTicks() + holdTimings.chargeTicks() + 1, holdTimings), AttackHold.Result.NONE,
                "a hold carried through the swap is not a charged attack");
        helper.succeed();
    }

    /** Asked for every tick for every Reaper, so settings that need the fallback must not build it again, and warn again, on each call. */
    @GameTest(template = TEMPLATE)
    public static void holdSettingsThatNeedTheFallbackGiveTheSameTimingsEveryCall(GameTestHelper helper) {
        AttackHold.Timings first = ServerConfig.holdTimings(12, 10, 20);
        helper.assertValueEqual(first, new AttackHold.Timings(5, 10, 20), "a tap not shorter than the charge falls back to 0.25 s and 0.5 s");
        helper.assertTrue(ServerConfig.holdTimings(12, 10, 20) == first, "the same settings give the same object, with no new warning");

        AttackHold.Timings good = ServerConfig.holdTimings(4, 12, 20);
        helper.assertValueEqual(good, new AttackHold.Timings(4, 12, 20), "good settings are used as they are");
        helper.assertTrue(ServerConfig.holdTimings(4, 12, 20) == good, "and kept");
        helper.succeed();
    }
}
