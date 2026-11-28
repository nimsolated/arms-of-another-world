package io.github.nimsolated.armsofanotherworld.gametest;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperPicks;
import io.github.nimsolated.armsofanotherworld.framework.mastery.MasteryPicks;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.mastery.ClassPickBook;
import io.github.nimsolated.armsofanotherworld.mastery.ClassPicks;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryPickService;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryPickService.PickOutcome;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryPickService.RespecOutcome;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import io.github.nimsolated.armsofanotherworld.mastery.PickBooks;
import io.github.nimsolated.armsofanotherworld.mastery.PickData;
import io.github.nimsolated.armsofanotherworld.network.MasteryPickPayload;
import io.github.nimsolated.armsofanotherworld.network.MasteryRespecPayload;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The mastery picks: what may be picked and when, the respec, what is stored, and the operator commands. */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MasteryPickGameTests {

    private static final String TEMPLATE = "empty";
    private static final ResourceLocation REAPER = ModClasses.CRIMSON_REAPER;
    private static final ResourceLocation UNKNOWN = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "no_such_class");
    private static final String PREFIX = "armsofanotherworld mastery @s " + REAPER + " ";

    private MasteryPickGameTests() {
    }

    private static ServerPlayer reaperAtLevel(GameTestHelper helper, int level) {
        return GameTestSupport.withMastery(GameTestSupport.fakePlayer(helper), level);
    }

    private static CommandSourceStack operator(ServerPlayer player) {
        return player.createCommandSourceStack().withPermission(2);
    }

    private static int run(GameTestHelper helper, CommandSourceStack source, String command) throws CommandSyntaxException {
        return helper.getLevel().getServer().getCommands().getDispatcher().execute(command, source);
    }

    @GameTest(template = TEMPLATE)
    public static void aPickAtAReachedLevelIsStoredAndOnlyThatOptionCounts(GameTestHelper helper) {
        ServerPlayer player = reaperAtLevel(helper, 5);

        helper.assertValueEqual(MasteryPickService.pick(player, REAPER, 5, PickOption.B), PickOutcome.PICKED, "the pick at level 5");
        helper.assertTrue(MasteryPickService.isPicked(player, REAPER, 5, PickOption.B), "B counts");
        helper.assertTrue(!MasteryPickService.isPicked(player, REAPER, 5, PickOption.A), "A does not");
        helper.assertTrue(!MasteryPickService.isPicked(player, REAPER, 1, PickOption.A), "another level has no pick");
        helper.assertTrue(!MasteryPickService.isPicked(GameTestSupport.fakePlayer(helper), REAPER, 5, PickOption.B), "another player has none");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aPickIsRefusedForALevelNotReachedAWrongLevelASecondPickAndAnUnknownClass(GameTestHelper helper) {
        ServerPlayer player = reaperAtLevel(helper, 5);

        helper.assertValueEqual(MasteryPickService.pick(player, REAPER, 6, PickOption.A), PickOutcome.LEVEL_NOT_REACHED, "level 6 is not reached");
        helper.assertValueEqual(MasteryPickService.pick(player, REAPER, 2, PickOption.A), PickOutcome.NOT_A_PICK_LEVEL, "level 2 has no pick");
        helper.assertValueEqual(MasteryPickService.pick(player, REAPER, 10, PickOption.A), PickOutcome.NOT_A_PICK_LEVEL, "level 10 is the capstone");
        helper.assertValueEqual(MasteryPickService.pick(player, UNKNOWN, 5, PickOption.A), PickOutcome.UNKNOWN_CLASS, "a class without a book");
        helper.assertValueEqual(MasteryPickService.picksOf(player, REAPER).picks(), MasteryPicks.EMPTY, "nothing was stored by the refusals");

        helper.assertValueEqual(MasteryPickService.pick(player, REAPER, 5, PickOption.A), PickOutcome.PICKED, "the first pick");
        helper.assertValueEqual(MasteryPickService.pick(player, REAPER, 5, PickOption.B), PickOutcome.ALREADY_PICKED, "the other option at the same level");
        helper.assertValueEqual(MasteryPickService.pick(player, REAPER, 5, PickOption.A), PickOutcome.ALREADY_PICKED, "the same option again");
        helper.assertTrue(MasteryPickService.isPicked(player, REAPER, 5, PickOption.A), "the first pick stays");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aPickStopsCountingWhenTheLevelIsLoweredAndCountsAgainWhenItIsBack(GameTestHelper helper) {
        ServerPlayer player = reaperAtLevel(helper, 5);
        MasteryPickService.pick(player, REAPER, 5, PickOption.B);

        GameTestSupport.withMastery(player, 4);
        helper.assertTrue(!MasteryPickService.isPicked(player, REAPER, 5, PickOption.B), "below its level it does nothing");
        helper.assertValueEqual(MasteryPickService.picksOf(player, REAPER).picks().get(5), Optional.of(PickOption.B), "but it is still stored");

        GameTestSupport.withMastery(player, 5);
        helper.assertTrue(MasteryPickService.isPicked(player, REAPER, 5, PickOption.B), "and counts again");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aRespecResetsEveryPickStartsTheCooldownAndAnotherOneWaits(GameTestHelper helper) {
        ServerPlayer player = reaperAtLevel(helper, 9);
        MasteryPickService.pick(player, REAPER, 1, PickOption.A);
        MasteryPickService.pick(player, REAPER, 9, PickOption.B);
        long cooldown = ServerConfig.masteryRespecCooldownTicks();
        helper.assertValueEqual(cooldown, 6_000L, "five minutes by default");

        helper.assertValueEqual(MasteryPickService.respec(player, REAPER, 1_000), RespecOutcome.RESET, "the respec");
        helper.assertValueEqual(MasteryPickService.picksOf(player, REAPER).picks(), MasteryPicks.EMPTY, "every pick is gone");
        helper.assertValueEqual(MasteryPickService.picksOf(player, REAPER).respecReadyAt(), 1_000 + cooldown, "the next respec is one cooldown later");

        helper.assertValueEqual(MasteryPickService.pick(player, REAPER, 1, PickOption.B), PickOutcome.PICKED, "picking again is free at once");
        helper.assertValueEqual(MasteryPickService.respec(player, REAPER, 1_000 + cooldown - 1), RespecOutcome.ON_COOLDOWN, "one tick too early");
        helper.assertTrue(MasteryPickService.isPicked(player, REAPER, 1, PickOption.B), "a refused respec changes nothing");
        helper.assertValueEqual(MasteryPickService.respec(player, REAPER, 1_000 + cooldown), RespecOutcome.RESET, "on the tick the cooldown ends");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void refreshingCooldownsClearsTheResetPicksWaitAndKeepsThePicks(GameTestHelper helper) throws CommandSyntaxException {
        ServerPlayer player = reaperAtLevel(helper, 9);
        MasteryPickService.pick(player, REAPER, 1, PickOption.A);
        MasteryPickService.respec(player, REAPER, 100);
        MasteryPickService.pick(player, REAPER, 9, PickOption.B);
        helper.assertValueEqual(MasteryPickService.respec(player, REAPER, 200), RespecOutcome.ON_COOLDOWN, "the wait is running before");

        run(helper, operator(player), "armsofanotherworld cooldowns refresh");

        helper.assertValueEqual(MasteryPickService.picksOf(player, REAPER).respecReadyAt(), 0L, "the wait is gone");
        helper.assertTrue(MasteryPickService.isPicked(player, REAPER, 9, PickOption.B), "and the picks are kept");
        helper.assertValueEqual(MasteryPickService.respec(player, REAPER, 200), RespecOutcome.RESET, "so a reset works at once");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void refreshingCooldownsForAPlayerWithNoPicksChangesNothing(GameTestHelper helper) throws CommandSyntaxException {
        ServerPlayer player = reaperAtLevel(helper, 1);
        run(helper, operator(player), "armsofanotherworld cooldowns refresh");
        helper.assertValueEqual(MasteryPickService.picksOf(player, REAPER), ClassPicks.EMPTY, "still nothing");
        helper.assertTrue(!player.hasData(io.github.nimsolated.armsofanotherworld.mastery.ModAttachments.MASTERY_PICKS), "and no picks data was made");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aRespecWithNothingPickedOrForAnUnknownClassDoesNothingAndStartsNoCooldown(GameTestHelper helper) {
        ServerPlayer player = reaperAtLevel(helper, 5);

        helper.assertValueEqual(MasteryPickService.respec(player, REAPER, 100), RespecOutcome.NOTHING_TO_RESET, "no picks");
        helper.assertValueEqual(MasteryPickService.respec(player, UNKNOWN, 100), RespecOutcome.UNKNOWN_CLASS, "no book");
        helper.assertValueEqual(MasteryPickService.picksOf(player, REAPER).respecReadyAt(), 0L, "no cooldown was started");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void picksAndTheRespecTimeSurviveDeath(GameTestHelper helper) {
        ServerPlayer before = reaperAtLevel(helper, 9);
        ServerPlayer after = GameTestSupport.fakePlayer(helper);
        MasteryPickService.pick(before, REAPER, 8, PickOption.A);
        MasteryPickService.pick(before, REAPER, 9, PickOption.B);
        MasteryPickService.respec(before, REAPER, 50);
        MasteryPickService.pick(before, REAPER, 9, PickOption.A);
        helper.assertValueEqual(MasteryPickService.picksOf(after, REAPER), ClassPicks.EMPTY, "the second player starts empty");

        after.restoreFrom(before, false);

        helper.assertValueEqual(MasteryPickService.picksOf(after, REAPER), MasteryPickService.picksOf(before, REAPER), "picks and respec time after respawning");
        helper.assertValueEqual(MasteryPickService.picksOf(after, REAPER).picks().get(9), Optional.of(PickOption.A), "the pick itself");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void thePicksSurviveBothCodecsAndBadStoredEntriesAreDropped(GameTestHelper helper) {
        PickData data = PickData.EMPTY.with(REAPER, new ClassPicks(MasteryPicks.EMPTY.with(1, PickOption.B).with(9, PickOption.A), 777));

        Tag stored = PickData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
        helper.assertValueEqual(PickData.CODEC.parse(NbtOps.INSTANCE, stored).getOrThrow(), data, "NBT round trip");

        ByteBuf buffer = Unpooled.buffer();
        PickData.STREAM_CODEC.encode(buffer, data);
        helper.assertValueEqual(PickData.STREAM_CODEC.decode(buffer), data, "network round trip");
        helper.assertTrue(buffer.readableBytes() == 0, "the network codec left bytes unread");

        CompoundTag picks = new CompoundTag();
        picks.put("5", StringTag.valueOf("B"));
        picks.put("0", StringTag.valueOf("A"));
        picks.put("-3", StringTag.valueOf("A"));
        picks.put("six", StringTag.valueOf("A"));
        picks.put("7", StringTag.valueOf("C"));
        CompoundTag classTag = new CompoundTag();
        classTag.put("picks", picks);
        classTag.putLong("respecReadyAt", -50);
        CompoundTag root = new CompoundTag();
        root.put(REAPER.toString(), classTag);
        ClassPicks loaded = PickData.CODEC.parse(NbtOps.INSTANCE, root).getOrThrow().of(REAPER);
        helper.assertValueEqual(loaded.picks(), MasteryPicks.EMPTY.with(5, PickOption.B), "only the valid entry loads");
        helper.assertValueEqual(loaded.respecReadyAt(), 0L, "a negative time loads as no wait");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aLevelUpMentionsOnlyTheReachedPickLevelsThatHaveNoPick(GameTestHelper helper) {
        ServerPlayer player = reaperAtLevel(helper, 10);
        MasteryPickService.pick(player, REAPER, 6, PickOption.A);

        helper.assertValueEqual(MasteryPickService.newlyAvailable(player, REAPER, 0, 1), List.of(1), "level 1");
        helper.assertValueEqual(MasteryPickService.newlyAvailable(player, REAPER, 0, 5), List.of(1, 5), "several levels at once");
        helper.assertValueEqual(MasteryPickService.newlyAvailable(player, REAPER, 4, 7), List.of(5, 7), "level 6 already has a pick");
        helper.assertValueEqual(MasteryPickService.newlyAvailable(player, REAPER, 1, 4), List.of(), "levels with no pick are not mentioned");
        helper.assertValueEqual(MasteryPickService.newlyAvailable(player, UNKNOWN, 0, 10), List.of(), "a class without a book");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aRequestFromTheClientIsCheckedByTheServerAndAnUnknownOptionIsIgnored(GameTestHelper helper) {
        ServerPlayer player = reaperAtLevel(helper, 5);

        helper.assertValueEqual(MasteryPickService.handlePick(player, REAPER, 5, PickOption.B.id()), Optional.of(PickOutcome.PICKED), "a good request");
        helper.assertValueEqual(MasteryPickService.handlePick(player, REAPER, 6, PickOption.A.id()), Optional.of(PickOutcome.LEVEL_NOT_REACHED), "a level not reached");
        helper.assertValueEqual(MasteryPickService.handlePick(player, REAPER, 1, 7), Optional.empty(), "an option this version does not have");
        helper.assertValueEqual(MasteryPickService.handlePick(player, REAPER, 1, -1), Optional.empty(), "a negative option");
        helper.assertTrue(MasteryPickService.picksOf(player, REAPER).picks().get(1).isEmpty(), "nothing was stored for it");

        helper.assertValueEqual(MasteryPickService.handleRespec(player, REAPER, 10), RespecOutcome.RESET, "a good respec");
        helper.assertValueEqual(MasteryPickService.handleRespec(player, REAPER, 11), RespecOutcome.NOTHING_TO_RESET, "and a second with nothing left");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theMessagesSurviveTheirCodecs(GameTestHelper helper) {
        ByteBuf buffer = Unpooled.buffer();
        MasteryPickPayload.CODEC.encode(buffer, new MasteryPickPayload(REAPER, 7, 1));
        helper.assertValueEqual(MasteryPickPayload.CODEC.decode(buffer), new MasteryPickPayload(REAPER, 7, 1), "the pick message");
        MasteryRespecPayload.CODEC.encode(buffer, new MasteryRespecPayload(REAPER));
        helper.assertValueEqual(MasteryRespecPayload.CODEC.decode(buffer), new MasteryRespecPayload(REAPER), "the respec message");
        helper.assertTrue(buffer.readableBytes() == 0, "nothing left over");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theCommandPicksAndRespecsWithTheSameRulesAndNoCooldown(GameTestHelper helper) throws CommandSyntaxException {
        ServerPlayer player = reaperAtLevel(helper, 6);

        helper.assertValueEqual(run(helper, operator(player), PREFIX + "pick 6 b"), 6, "the command returns the level");
        helper.assertTrue(MasteryPickService.isPicked(player, REAPER, 6, PickOption.B), "option B at level 6");
        helper.assertValueEqual(run(helper, operator(player), PREFIX + "respec"), 1, "the respec");
        helper.assertValueEqual(MasteryPickService.picksOf(player, REAPER), ClassPicks.EMPTY, "no picks and no cooldown after an operator's respec");
        helper.assertValueEqual(run(helper, operator(player), PREFIX + "pick 6 a"), 6, "picking again at once");

        MasteryPickService.respec(player, REAPER, 100);
        helper.assertTrue(MasteryPickService.picksOf(player, REAPER).respecReadyAt() > 0, "a player's respec started the cooldown");
        helper.assertValueEqual(run(helper, operator(player), PREFIX + "respec"), 1, "an operator's respec with no picks left still clears the cooldown");
        helper.assertValueEqual(MasteryPickService.picksOf(player, REAPER), ClassPicks.EMPTY, "no cooldown is left");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theCommandRejectsWhatThePlayerCouldNotPickAndNonOperators(GameTestHelper helper) {
        ServerPlayer player = reaperAtLevel(helper, 5);

        expectRejected(helper, operator(player), PREFIX + "pick 6 a", "a level not reached");
        expectRejected(helper, operator(player), PREFIX + "pick 2 a", "a level without a pick");
        expectRejected(helper, operator(player), PREFIX + "pick 5 c", "an option that does not exist");
        expectRejected(helper, operator(player), PREFIX + "respec", "a respec with nothing picked");
        expectRejected(helper, operator(player), "armsofanotherworld mastery @s " + UNKNOWN + " pick 5 a", "an unknown class");
        expectRejected(helper, player.createCommandSourceStack().withPermission(1), PREFIX + "pick 5 a", "a player below operator level");
        helper.assertValueEqual(MasteryPickService.picksOf(player, REAPER), ClassPicks.EMPTY, "nothing changed after the rejections");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theLevelCheckAlsoAppliesWhenTheLevelComesFromTheAttachmentsLikeInPlay(GameTestHelper helper) {
        ServerPlayer player = GameTestSupport.fakePlayer(helper);
        helper.assertValueEqual(MasteryPickService.pick(player, REAPER, 1, PickOption.A), PickOutcome.LEVEL_NOT_REACHED, "level 0 has no pick");
        MasteryService.setXp(player, REAPER, ServerConfig.masteryCurve().totalXpForLevel(1));
        helper.assertValueEqual(MasteryPickService.pick(player, REAPER, 1, PickOption.A), PickOutcome.PICKED, "level 1 reached by experience");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theTextsOfABookAreFoundByAConventionAndABadBookIsRefused(GameTestHelper helper) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "some_class");
        ClassPickBook book = new ClassPickBook(id, List.of(1, 5), 10);
        helper.assertValueEqual(book.targetKey(5), "pick.armsofanotherworld.some_class.5.target", "the target key");
        helper.assertValueEqual(book.nameKey(5, PickOption.A), "pick.armsofanotherworld.some_class.5.a.name", "a name key");
        helper.assertValueEqual(book.descriptionKey(1, PickOption.B), "pick.armsofanotherworld.some_class.1.b.description", "a description key");
        helper.assertValueEqual(book.capstoneKey(), "pick.armsofanotherworld.some_class.10.capstone", "the capstone key");

        expectBookRefused(helper, id, List.of(), 10, "no picks");
        expectBookRefused(helper, id, List.of(5, 1), 10, "levels not rising");
        expectBookRefused(helper, id, List.of(1, 1), 10, "the same level twice");
        expectBookRefused(helper, id, List.of(0, 1), 10, "level 0");
        expectBookRefused(helper, id, List.of(1, 9), 9, "a capstone that is not above the last pick");

        helper.assertTrue(PickBooks.of(REAPER).isPresent() && PickBooks.of(REAPER).get() == ReaperPicks.BOOK, "the Reaper's book is registered");
        try {
            PickBooks.register(ReaperPicks.BOOK);
            helper.fail("a class cannot be registered twice");
        } catch (IllegalStateException expected) {
            // Refused, as wanted.
        }
        helper.succeed();
    }

    private static void expectBookRefused(GameTestHelper helper, ResourceLocation id, List<Integer> levels, int capstone, String what) {
        try {
            new ClassPickBook(id, levels, capstone);
            helper.fail("The book should have been refused for " + what);
        } catch (IllegalArgumentException expected) {
            // Refused, as wanted.
        }
    }

    /** A key the menu asks for but the language file lacks reaches the player as raw text. */
    @GameTest(template = TEMPLATE)
    public static void everyTextOfTheReapersPicksAndTheMenuHasATranslation(GameTestHelper helper) throws IOException {
        String ns = ModIdentity.MOD_ID;
        List<String> keys = new ArrayList<>(List.of("key." + ns + ".mastery_menu", "message." + ns + ".pick_available",
                "message." + ns + ".pick_refused.unknown_class", "message." + ns + ".pick_refused.not_a_pick_level",
                "message." + ns + ".pick_refused.level_not_reached", "message." + ns + ".pick_refused.already_picked",
                "message." + ns + ".respec_done", "message." + ns + ".respec_refused.unknown_class",
                "message." + ns + ".respec_refused.nothing_to_reset", "message." + ns + ".respec_refused.on_cooldown",
                "commands." + ns + ".mastery.pick", "commands." + ns + ".mastery.respec", "screen." + ns + ".mastery.title",
                "screen." + ns + ".mastery.level", "screen." + ns + ".mastery.row", "screen." + ns + ".mastery.locked",
                "screen." + ns + ".mastery.option", "screen." + ns + ".mastery.respec", "screen." + ns + ".mastery.respec_wait",
                "screen." + ns + ".mastery.respec_hint", "screen." + ns + ".mastery.capstone"));
        for (int level : ReaperPicks.BOOK.pickLevels()) {
            keys.add(ReaperPicks.BOOK.targetKey(level));
            for (PickOption option : PickOption.values()) {
                keys.add(ReaperPicks.BOOK.nameKey(level, option));
                keys.add(ReaperPicks.BOOK.descriptionKey(level, option));
            }
        }
        keys.add(ReaperPicks.BOOK.capstoneKey());
        for (String counter : ReaperPicks.BOOK.counters()) {
            keys.add(ReaperPicks.BOOK.counterKey(counter));
        }

        try (InputStream stream = MasteryPickGameTests.class.getResourceAsStream("/assets/" + ns + "/lang/en_us.json")) {
            helper.assertTrue(stream != null, "en_us.json must be on the classpath");
            String lang = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            for (String key : keys) {
                helper.assertTrue(lang.contains("\"" + key + "\""), "missing " + key);
            }
        }
        helper.succeed();
    }

    private static void expectRejected(GameTestHelper helper, CommandSourceStack source, String command, String what) {
        try {
            run(helper, source, command);
            helper.fail("The command should have been rejected for " + what + ": " + command);
        } catch (CommandSyntaxException expected) {
            // Rejected, as wanted.
        }
    }
}
