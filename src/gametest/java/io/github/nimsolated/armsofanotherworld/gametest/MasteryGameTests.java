package io.github.nimsolated.armsofanotherworld.gametest;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.DataResult;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryData;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import io.netty.buffer.Unpooled;

/** Mastery is stored on a real (mock) server player, and the operator command is run the way a player would run it. */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MasteryGameTests {

    private static final String TEMPLATE = "empty";
    private static final ResourceLocation REAPER = ModClasses.CRIMSON_REAPER;
    private static final ResourceLocation OTHER_CLASS = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "other_class");
    private static final String REAPER_ARGUMENT = REAPER.toString();
    private static final int OPERATOR = 2;

    private MasteryGameTests() {
    }

    private static CommandSourceStack operator(ServerPlayer player) {
        return player.createCommandSourceStack().withPermission(OPERATOR);
    }

    private static int run(GameTestHelper helper, CommandSourceStack source, String command) throws CommandSyntaxException {
        return helper.getLevel().getServer().getCommands().getDispatcher().execute(command, source);
    }

    @GameTest(template = TEMPLATE)
    public static void masteryDataSurvivesBothCodecsAndCannotBeChangedFromOutside(GameTestHelper helper) {
        MasteryData data = MasteryData.EMPTY.with(REAPER, 1234.5).with(OTHER_CLASS, 7);

        Tag stored = MasteryData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
        helper.assertValueEqual(MasteryData.CODEC.parse(NbtOps.INSTANCE, stored).getOrThrow(), data, "NBT round trip");

        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        MasteryData.STREAM_CODEC.encode(buffer, data);
        helper.assertValueEqual(MasteryData.STREAM_CODEC.decode(buffer), data, "network round trip");
        helper.assertTrue(buffer.readableBytes() == 0, "the network codec left bytes unread");

        MasteryData original = MasteryData.EMPTY.with(REAPER, 5);
        MasteryData changed = original.with(REAPER, 9);
        helper.assertValueEqual(original.xp(REAPER), 5.0, "with() must not change the original");
        helper.assertValueEqual(changed.xp(REAPER), 9.0, "with() result");
        try {
            original.totalXp().put(OTHER_CLASS, 1.0);
            helper.fail("the map inside mastery data must not be changeable");
        } catch (UnsupportedOperationException expected) {
            // The map is a copy that cannot be changed, which is what is wanted.
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void storedDamageIsRepairedToZeroInsteadOfBreakingTheLoad(GameTestHelper helper) {
        CompoundTag stored = new CompoundTag();
        stored.put(REAPER.toString(), DoubleTag.valueOf(-5));
        stored.put(OTHER_CLASS.toString(), DoubleTag.valueOf(Double.NaN));
        stored.put("armsofanotherworld:third", DoubleTag.valueOf(Double.POSITIVE_INFINITY));
        stored.put("armsofanotherworld:fourth", DoubleTag.valueOf(42));

        DataResult<MasteryData> parsed = MasteryData.CODEC.parse(NbtOps.INSTANCE, stored);
        MasteryData loaded = parsed.getOrThrow();

        helper.assertValueEqual(loaded.xp(REAPER), 0.0, "negative");
        helper.assertValueEqual(loaded.xp(OTHER_CLASS), 0.0, "not a number");
        helper.assertValueEqual(loaded.xp(ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "third")), 0.0, "infinite");
        helper.assertValueEqual(loaded.xp(ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "fourth")), 42.0, "good value kept");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void xpIsKeptPerClassAndTheLevelRisesAtTheCurveTotals(GameTestHelper helper) {
        ServerPlayer player = GameTestSupport.fakePlayer(helper);
        helper.assertValueEqual(MasteryService.levelOf(player, REAPER), 0, "a new player starts at level 0");

        MasteryService.LevelChange below = MasteryService.addXp(player, REAPER, 149);
        helper.assertTrue(below.before() == 0 && below.after() == 0 && !below.rose(), "149 XP is still level 0");

        MasteryService.LevelChange first = MasteryService.addXp(player, REAPER, 1);
        helper.assertTrue(first.before() == 0 && first.after() == 1 && first.rose(), "150 XP reaches level 1");

        MasteryService.LevelChange jump = MasteryService.addXp(player, REAPER, 2703);
        helper.assertTrue(jump.before() == 1 && jump.after() == 4 && jump.rose(), "2,853 XP reaches level 4, skipping levels");
        helper.assertValueEqual(MasteryService.xpOf(player, REAPER), 2853.0, "total XP");

        helper.assertValueEqual(MasteryService.xpOf(player, OTHER_CLASS), 0.0, "another class is untouched");

        MasteryService.LevelChange lowered = MasteryService.setXp(player, REAPER, 0);
        helper.assertTrue(lowered.before() == 4 && lowered.after() == 0 && !lowered.rose(), "setting XP lower drops the level");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void anAwardFromPlayUsesTheServersMultiplier(GameTestHelper helper) {
        ServerPlayer player = GameTestSupport.fakePlayer(helper);

        // The default multiplier is 1, so this proves the config is readable while a server runs and an award adds.
        MasteryService.award(player, REAPER, 10);
        helper.assertValueEqual(MasteryService.xpOf(player, REAPER), 10.0, "an award at multiplier 1");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void masterySurvivesDeath(GameTestHelper helper) {
        ServerPlayer before = GameTestSupport.fakePlayer(helper);
        ServerPlayer after = GameTestSupport.fakePlayer(helper);
        MasteryService.setXp(before, REAPER, 500);
        helper.assertValueEqual(MasteryService.xpOf(after, REAPER), 0.0, "the second player starts empty");

        after.restoreFrom(before, false);

        helper.assertValueEqual(MasteryService.xpOf(after, REAPER), 500.0, "XP after respawning");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theCommandGetsAddsAndSetsMastery(GameTestHelper helper) throws CommandSyntaxException {
        ServerPlayer player = GameTestSupport.fakePlayer(helper);
        String prefix = "armsofanotherworld mastery @s " + REAPER_ARGUMENT + " ";

        helper.assertValueEqual(run(helper, operator(player), prefix + "get"), 0, "get reports level 0");
        helper.assertValueEqual(run(helper, operator(player), prefix + "add 2853"), 4, "add returns the new level");
        helper.assertValueEqual(MasteryService.xpOf(player, REAPER), 2853.0, "XP after add");
        helper.assertValueEqual(run(helper, operator(player), prefix + "get"), 4, "get reports level 4");
        helper.assertValueEqual(run(helper, operator(player), prefix + "set 150.5"), 1, "set returns the new level");
        helper.assertValueEqual(MasteryService.xpOf(player, REAPER), 150.5, "XP after set");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theCommandRejectsAnUnknownClassBadAmountsAndNonOperators(GameTestHelper helper) {
        ServerPlayer player = GameTestSupport.fakePlayer(helper);
        String prefix = "armsofanotherworld mastery @s ";

        expectRejected(helper, operator(player), prefix + "armsofanotherworld:no_such_class add 100", "an unknown class");
        expectRejected(helper, operator(player), prefix + REAPER_ARGUMENT + " add -5", "a negative amount");
        expectRejected(helper, operator(player), prefix + REAPER_ARGUMENT + " add 1e999", "an infinite amount");
        expectRejected(helper, player.createCommandSourceStack().withPermission(1), prefix + REAPER_ARGUMENT + " add 100",
                "a player below operator level");

        helper.assertValueEqual(MasteryService.xpOf(player, REAPER), 0.0, "nothing may change after rejected commands");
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
