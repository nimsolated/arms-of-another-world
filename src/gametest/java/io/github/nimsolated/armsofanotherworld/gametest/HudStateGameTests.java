package io.github.nimsolated.armsofanotherworld.gametest;

import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.attackerFacingSouth;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.spawnAt;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ClassAttachments;
import io.github.nimsolated.armsofanotherworld.classes.ClassSwitching;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.classes.ModItems;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAttachments;
import io.github.nimsolated.armsofanotherworld.framework.ability.CooldownTracker;
import io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Phase;
import io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Timings;
import io.github.nimsolated.armsofanotherworld.hud.HudAttachments;
import io.github.nimsolated.armsofanotherworld.hud.HudState;
import io.github.nimsolated.armsofanotherworld.hud.HudStateBuilder;
import io.github.nimsolated.armsofanotherworld.hud.HudSync;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import io.github.nimsolated.armsofanotherworld.network.HudStatePayload;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What the HUD is told, built from the server's data, and how it travels. */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HudStateGameTests {

    private static final String TEMPLATE = "empty";
    private static final ResourceLocation REAPER = ModClasses.CRIMSON_REAPER;

    private HudStateGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void anActiveReapersStateListsRunningCooldownsWithTheirLengthAndTheUnlockLevel(GameTestHelper helper) {
        ServerPlayer reaper = attackerFacingSouth(helper);
        MasteryService.setXp(reaper, REAPER, 2853);
        spawnAt(helper, EntityType.CREEPER, 0, 3);
        ReaperAbilities.cast(reaper, 1, 0);

        HudState state = HudStateBuilder.of(reaper, 100);

        helper.assertValueEqual(state.phase(), Phase.ACTIVE, "the phase");
        helper.assertValueEqual(state.heldClass(), Optional.of(REAPER), "the held class");
        helper.assertValueEqual(state.phaseEndsAt(), 0L, "nothing counts down in the active phase");
        helper.assertValueEqual(state.cooldowns().get(ReaperAbilities.BLOOD_SIPHON), new HudState.AbilityCooldown(320, 320), "the cooldown of Blood Siphon");
        helper.assertValueEqual(state.cooldowns().size(), 1, "and only that one");
        helper.assertValueEqual(state.masteryLevel(), 4, "the mastery level");
        helper.assertValueEqual(state.unlockLevels(), List.of(0, 2, 3, 4), "the unlock level of each ability");
        helper.assertTrue(HudStateBuilder.of(reaper, 400).cooldowns().isEmpty(), "a cooldown that is over is no longer listed");
        helper.assertValueEqual(HudStateBuilder.of(reaper, 200), state, "and the state stays equal from tick to tick while nothing changes");
        helper.succeed();
    }

    /**
     * A cooldown that is now longer than the ability's own (a pick shortened it after the cast, or the setting was lowered) keeps the length it was
     * sent with, so the state does not change every tick and is not sent again every tick.
     */
    @GameTest(template = TEMPLATE)
    public static void aCooldownLongerThanItsAbilitysOwnKeepsTheLengthItWasSentWith(GameTestHelper helper) {
        ServerPlayer reaper = attackerFacingSouth(helper);
        long ownLength = ReaperAbilities.cooldownTicks(reaper, ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD);
        reaper.setData(ReaperAttachments.ABILITY_COOLDOWNS,
                CooldownTracker.<ResourceLocation>empty().started(ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD, 0, ownLength + 600));

        HudState sent = HudStateBuilder.of(reaper, 100);
        reaper.setData(HudAttachments.LAST_SENT, sent);

        helper.assertValueEqual(sent.cooldowns().get(ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD).totalTicks(), ownLength + 500,
                "never less than what is left, so the sweep does not start over full");
        helper.assertValueEqual(HudStateBuilder.of(reaper, 101), sent, "a tick later nothing changed, so nothing is sent");
        helper.assertValueEqual(HudStateBuilder.of(reaper, 300), sent, "nor later");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void anAttuningPlayersStateKeepsTheSameEndTickWhileItCountsDown(GameTestHelper helper) {
        ServerPlayer player = GameTestSupport.fakePlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CRIMSON_REAPER_SCYTHE.get()));
        ClassSwitching.update(player, 0, new Timings(60));

        HudState early = HudStateBuilder.of(player, 10);
        HudState late = HudStateBuilder.of(player, 40);

        helper.assertValueEqual(early.phase(), Phase.ATTUNING, "the phase");
        helper.assertValueEqual(early.phaseEndsAt(), 60L, "attunement ends at tick 60");
        helper.assertValueEqual(early.phaseTotalTicks(), ServerConfig.classSwitchTimings().attunementTicks(), "and lasts the configured time");
        helper.assertValueEqual(early, late, "the state does not change from tick to tick, so nothing is sent for it");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aPlayerWhoSwitchesClassAttunesAtOnceAndAPlayerWithNoClassHasNoState(GameTestHelper helper) {
        ServerPlayer player = GameTestSupport.activeReaper(helper);
        ResourceLocation other = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "another_class");
        Timings timings = new Timings(60);
        player.getData(ClassAttachments.CLASS_STATE).update(other, 61, timings);

        HudState switched = HudStateBuilder.of(player, 62);

        helper.assertValueEqual(switched.phase(), Phase.ATTUNING, "the new class attunes at once, with no lock before it");
        helper.assertValueEqual(switched.phaseEndsAt(), 121L, "attunement ends 60 ticks after the switch at tick 61");
        helper.assertValueEqual(switched.phaseTotalTicks(), ServerConfig.classSwitchTimings().attunementTicks(), "and lasts the configured time");

        ServerPlayer nobody = GameTestSupport.fakePlayer(helper);
        helper.assertTrue(HudStateBuilder.of(nobody, 0) == null, "a player who never held a class weapon has no state");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theMessageSurvivesItsCodecAndAHugeCooldownListIsRejected(GameTestHelper helper) {
        HudState full = new HudState(Phase.ATTUNING, Optional.of(REAPER), 1234, 60,
                Map.of(ReaperAbilities.BLOOD_SIPHON, new HudState.AbilityCooldown(320, 320),
                        ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD, new HudState.AbilityCooldown(2_600_000_000L, 2600)),
                7, List.of(0, 2, 3, 4), 1_000, 180, 15, true, 1_240, 30, 640);
        HudState empty = new HudState(Phase.NEUTRAL, Optional.empty(), 0, 0, Map.of(), 0, List.of(), 0, 0, 0, false, 0, 0, 0);
        for (HudState state : new HudState[] {full, empty}) {
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            HudStatePayload.CODEC.encode(buffer, new HudStatePayload(state));
            helper.assertValueEqual(HudStatePayload.CODEC.decode(buffer).state(), state, "the decoded state");
            helper.assertTrue(buffer.readableBytes() == 0, "the whole message is read");
        }

        FriendlyByteBuf broken = new FriendlyByteBuf(Unpooled.buffer());
        broken.writeEnum(Phase.ACTIVE);
        broken.writeOptional(Optional.<ResourceLocation>empty(), FriendlyByteBuf::writeResourceLocation);
        broken.writeVarLong(0);
        broken.writeVarLong(0);
        broken.writeVarInt(1_000_000);
        boolean rejected = false;
        try {
            HudStatePayload.CODEC.decode(broken);
        } catch (DecoderException expected) {
            rejected = true;
        }
        helper.assertTrue(rejected, "a message that asks for a million cooldowns is refused");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aPlayerWhoseConnectionCannotTakeTheMessageIsSkippedWithoutAnError(GameTestHelper helper) {
        ServerPlayer mock = GameTestSupport.activeHurtableReaper(helper);

        helper.assertTrue(!HudSync.sync(mock, 100), "nothing is sent to a connection that never agreed to the channel");
        helper.assertTrue(mock.getExistingDataOrNull(io.github.nimsolated.armsofanotherworld.hud.HudAttachments.LAST_SENT) == null,
                "and it is not remembered as sent, so it is tried again once the channel is there");

        ServerPlayer nobody = GameTestSupport.fakePlayer(helper);
        helper.assertTrue(!HudSync.sync(nobody, 100), "a player with no class state sends nothing either");
        helper.succeed();
    }
}
