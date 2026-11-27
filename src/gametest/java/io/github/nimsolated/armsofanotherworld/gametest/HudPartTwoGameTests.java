package io.github.nimsolated.armsofanotherworld.gametest;

import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.attackerFacingSouth;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.expectLost;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.spawnAt;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CrimsonPactCast;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperCombat;
import io.github.nimsolated.armsofanotherworld.framework.mastery.MasteryCurve;
import io.github.nimsolated.armsofanotherworld.hud.ComboHudSync;
import io.github.nimsolated.armsofanotherworld.hud.HudState;
import io.github.nimsolated.armsofanotherworld.hud.HudStateBuilder;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import io.github.nimsolated.armsofanotherworld.network.ComboStatePayload;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What the HUD's combo counter, Crimson Pact timer and XP bar are told, and that the combat still works without a client. */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HudPartTwoGameTests {

    private static final String TEMPLATE = "empty";
    private static final ResourceLocation REAPER = ModClasses.CRIMSON_REAPER;

    private HudPartTwoGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void aRunningPactIsInTheStateWithItsEndItsLengthAndItsPowerAndGoneAfterwards(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 2);
        helper.assertValueEqual(HudStateBuilder.of(reaper, 0).pactEndsAt(), 0L, "no pact before the cast");

        ReaperAbilities.cast(reaper, 2, 0);
        HudState during = HudStateBuilder.of(reaper, 100);

        helper.assertValueEqual(during.pactEndsAt(), 180L, "the 9 s pact ends at tick 180");
        helper.assertValueEqual(during.pactTotalTicks(), 180L, "and lasts 180 ticks");
        helper.assertValueEqual(during.pactPower(), 6, "the 6 power from the 4 health sacrificed at 20 maximum");
        helper.assertValueEqual(HudStateBuilder.of(reaper, 179), during, "the state stays equal while the pact runs, so nothing is sent for it");

        CrimsonPactCast.tick(reaper, 180);
        HudState after = HudStateBuilder.of(reaper, 180);
        helper.assertTrue(after.pactEndsAt() == 0 && after.pactTotalTicks() == 0 && after.pactPower() == 0, "nothing of the pact is left: " + after);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theXpProgressFollowsTheMasteryCurveAndIsFullAtTheTop(GameTestHelper helper) {
        ServerPlayer reaper = attackerFacingSouth(helper);
        MasteryCurve curve = ServerConfig.masteryCurve();

        helper.assertValueEqual(HudStateBuilder.of(reaper, 0).xpPermille(), 0, "a new Reaper has an empty bar");

        MasteryService.setXp(reaper, REAPER, curve.totalXpForLevel(4));
        helper.assertValueEqual(HudStateBuilder.of(reaper, 0).xpPermille(), 0, "level 4 has just been reached");
        helper.assertValueEqual(HudStateBuilder.of(reaper, 0).masteryLevel(), 4, "the level");

        MasteryService.setXp(reaper, REAPER, curve.totalXpForLevel(4) + curve.xpForLevel(5) / 2.0);
        helper.assertTrue(Math.abs(HudStateBuilder.of(reaper, 0).xpPermille() - 500) <= 1, "half way through level 4");

        MasteryService.setXp(reaper, REAPER, 1_000_000);
        helper.assertValueEqual(HudStateBuilder.of(reaper, 0).xpPermille(), 1000, "a full bar at the top level");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theComboMessageSurvivesItsCodec(GameTestHelper helper) {
        for (ComboStatePayload payload : new ComboStatePayload[] {new ComboStatePayload(1, 36), new ComboStatePayload(3, 2_600_000_000L), new ComboStatePayload(0, 0)}) {
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            ComboStatePayload.CODEC.encode(buffer, payload);
            helper.assertValueEqual(ComboStatePayload.CODEC.decode(buffer), payload, "the decoded message");
            helper.assertTrue(buffer.readableBytes() == 0, "the whole message is read");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aComboHitAndAReapStillWorkForAReaperWhoseConnectionCannotTakeTheMessage(GameTestHelper helper) {
        // A fake player's connection has no network channel, like a real one that never agreed to the message.
        ServerPlayer fake = attackerFacingSouth(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 3);

        ReaperCombat.comboHit(fake, target, 0);
        expectLost(helper, target, 6, "the combo hit lands");
        ReaperCombat.reap(fake, 100);
        expectLost(helper, target, 18, "and the reap lands");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theComboMessageIsSkippedForAConnectionThatCannotTakeIt(GameTestHelper helper) {
        // A mock player's connection rejects any message it never agreed to, so this fails if the check is missing.
        ServerPlayer mock = GameTestSupport.activeHurtableReaper(helper);

        ComboHudSync.send(mock, 2, 100);
        ComboHudSync.send(mock, 0, 0);

        helper.succeed();
    }
}
