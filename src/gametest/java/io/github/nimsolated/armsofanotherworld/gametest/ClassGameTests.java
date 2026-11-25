package io.github.nimsolated.armsofanotherworld.gametest;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ClassAttachments;
import io.github.nimsolated.armsofanotherworld.classes.ClassSwitching;
import io.github.nimsolated.armsofanotherworld.classes.ClassWeaponItem;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.classes.ModItems;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Phase;
import io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Timings;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * A fake player is not ticked by the server, so most state tests call {@link ClassSwitching#update} with made-up game
 * times (20 ticks are one second), and one posts the tick event itself to cover the listener.
 */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ClassGameTests {

    private static final String TEMPLATE = "empty";
    /** The server defaults: 3 s to attune and a 5 s swap lock. */
    private static final Timings DEFAULT_TIMINGS = new Timings(60, 100);
    private static final Timings FIVE_SECONDS = new Timings(100, 100);

    private ClassGameTests() {
    }

    private static ItemStack scythe() {
        return new ItemStack(ModItems.CRIMSON_REAPER_SCYTHE.get());
    }

    private static void hold(ServerPlayer player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
    }

    /** Null-safe: vanilla's assertValueEqual calls actual.equals(...), so a null class would crash the whole server. */
    private static void expectReaper(GameTestHelper helper, ResourceLocation actual, String what) {
        helper.assertTrue(ModClasses.CRIMSON_REAPER.equals(actual), what + ": expected the Crimson Reaper but was " + actual);
    }

    @GameTest(template = TEMPLATE)
    public static void theScytheIsAOneStackItemWithoutDurabilityForTheCrimsonReaper(GameTestHelper helper) {
        ItemStack stack = scythe();

        helper.assertTrue(stack.getItem() instanceof ClassWeaponItem, "the scythe is a class weapon");
        helper.assertValueEqual(((ClassWeaponItem) stack.getItem()).classId(), ModClasses.CRIMSON_REAPER, "its class");
        helper.assertValueEqual(stack.getMaxStackSize(), 1, "stack size");
        helper.assertTrue(!stack.isDamageableItem() && stack.getMaxDamage() == 0, "it has no durability");
        helper.assertTrue(!stack.isEnchantable(), "it cannot be enchanted");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aClassWeaponNeverBreaksABlockInAnyGameMode(GameTestHelper helper) {
        ServerPlayer player = GameTestSupport.fakePlayer(helper);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));

        for (GameType mode : new GameType[] {GameType.SURVIVAL, GameType.CREATIVE}) {
            player.setGameMode(mode);

            helper.getLevel().setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState());
            hold(player, scythe());
            helper.assertTrue(!player.gameMode.destroyBlock(pos), "the scythe must not break a block in " + mode);
            helper.assertTrue(helper.getLevel().getBlockState(pos).is(Blocks.DIRT), "the block must still be there in " + mode);

            // The control: the same player and block with an empty hand does break, so the test is able to fail.
            hold(player, ItemStack.EMPTY);
            helper.assertTrue(player.gameMode.destroyBlock(pos), "an empty hand should break the block in " + mode);
            helper.assertTrue(helper.getLevel().getBlockState(pos).isAir(), "the block should be gone in " + mode);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void onlyTheMainHandGivesAClass(GameTestHelper helper) {
        ServerPlayer player = GameTestSupport.fakePlayer(helper);
        helper.assertTrue(ClassSwitching.heldClass(player) == null, "empty hands give no class");

        hold(player, scythe());
        expectReaper(helper, ClassSwitching.heldClass(player), "the scythe in the main hand");

        hold(player, new ItemStack(Items.IRON_SWORD));
        helper.assertTrue(ClassSwitching.heldClass(player) == null, "another item gives no class");

        player.setItemInHand(InteractionHand.OFF_HAND, scythe());
        helper.assertTrue(ClassSwitching.heldClass(player) == null, "the off-hand never gives a class");
        helper.succeed();
    }

    /** The worked example of the design document, in ticks, on the real attachment. */
    @GameTest(template = TEMPLATE)
    public static void theClassStateWalksTheDesignDocumentExample(GameTestHelper helper) {
        ServerPlayer player = GameTestSupport.fakePlayer(helper);

        hold(player, scythe());
        helper.assertValueEqual(ClassSwitching.update(player, 0, DEFAULT_TIMINGS), Phase.ATTUNING, "0 s: selected");
        helper.assertTrue(ClassSwitching.activeClass(player) == null, "abilities are locked while attuning");

        hold(player, new ItemStack(Items.IRON_SWORD));
        helper.assertValueEqual(ClassSwitching.update(player, 40, DEFAULT_TIMINGS), Phase.NEUTRAL, "2 s: left, the lock restarts to 7 s");

        hold(player, scythe());
        helper.assertValueEqual(ClassSwitching.update(player, 60, DEFAULT_TIMINGS), Phase.INERT, "3 s: locked");
        helper.assertValueEqual(ClassSwitching.update(player, 139, DEFAULT_TIMINGS), Phase.INERT, "just before 7 s");
        helper.assertValueEqual(ClassSwitching.update(player, 140, DEFAULT_TIMINGS), Phase.ATTUNING, "7 s: lock ended");
        helper.assertValueEqual(ClassSwitching.update(player, 199, DEFAULT_TIMINGS), Phase.ATTUNING, "just before 10 s");
        helper.assertValueEqual(ClassSwitching.update(player, 200, DEFAULT_TIMINGS), Phase.ACTIVE, "10 s: ready");
        expectReaper(helper, ClassSwitching.activeClass(player), "the active class");
        helper.succeed();
    }

    /**
     * The only test that waits for real game time: it proves the tick listener is registered and drives the state, not
     * just the logic behind it. Vanilla ticks a server player through its network connection, which no test player
     * has, so each tick this posts the same event that {@code Player.tick} would.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public static void theTickListenerAttunesAPlayerUntilTheClassIsActive(GameTestHelper helper) {
        ServerPlayer player = GameTestSupport.fakePlayer(helper);
        hold(player, scythe());

        helper.succeedWhen(() -> {
            NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
            expectReaper(helper, ClassSwitching.activeClass(player), "the class after the attunement delay");
        });
    }

    @GameTest(template = TEMPLATE)
    public static void aPlayerWhoNeverHoldsAClassWeaponGetsNoStateObject(GameTestHelper helper) {
        ServerPlayer player = GameTestSupport.fakePlayer(helper);

        helper.assertValueEqual(ClassSwitching.update(player, 0, FIVE_SECONDS), Phase.NEUTRAL, "phase");
        helper.assertTrue(!player.hasData(ClassAttachments.CLASS_STATE), "no state should have been created");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aDeathClearsTheClassStateAndTheLock(GameTestHelper helper) {
        ServerPlayer before = GameTestSupport.fakePlayer(helper);
        ServerPlayer after = GameTestSupport.fakePlayer(helper);
        hold(before, scythe());
        ClassSwitching.update(before, 0, FIVE_SECONDS);
        ClassSwitching.update(before, 100, FIVE_SECONDS);
        expectReaper(helper, ClassSwitching.activeClass(before), "ready before dying");
        hold(before, ItemStack.EMPTY);
        ClassSwitching.update(before, 150, FIVE_SECONDS); // leaving starts a lock

        after.restoreFrom(before, false);

        helper.assertTrue(after.getExistingDataOrNull(ClassAttachments.CLASS_STATE) == null, "the state must not be copied");
        hold(after, scythe());
        helper.assertValueEqual(ClassSwitching.update(after, 151, FIVE_SECONDS), Phase.ATTUNING, "no lock after respawning");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theDefaultConfigGivesThreeAndFiveSecondTimingsAndReusesTheObject(GameTestHelper helper) {
        helper.assertValueEqual(ServerConfig.classSwitchTimings(), DEFAULT_TIMINGS, "default timings in ticks");
        helper.assertTrue(ServerConfig.classSwitchTimings() == ServerConfig.classSwitchTimings(), "the same object is reused");
        helper.succeed();
    }
}
