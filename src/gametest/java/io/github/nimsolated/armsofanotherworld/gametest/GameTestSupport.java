package io.github.nimsolated.armsofanotherworld.gametest;

import com.mojang.authlib.GameProfile;
import io.github.nimsolated.armsofanotherworld.classes.ClassSwitching;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.classes.ModItems;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Timings;
import java.lang.reflect.Field;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

final class GameTestSupport {

    private static final String TEST_PLAYER_NAME = "arms-test-player";

    private GameTestSupport() {
    }

    /**
     * A server player that swallows every packet. The player from {@code makeMockServerPlayerInLevel} never negotiated
     * channels with a client, so NeoForge refuses to send it an attachment sync ("may not be sent to the client") and
     * any test that changes synced data would fail for a reason that has nothing to do with the code under test. Each
     * call makes a new player, because the factory caches by profile.
     */
    static ServerPlayer fakePlayer(GameTestHelper helper) {
        return FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), TEST_PLAYER_NAME));
    }

    /** Gives the player this mastery level of the Crimson Reaper, so that the abilities that unlock at it can be cast. Returns the player. */
    static ServerPlayer withMastery(ServerPlayer player, int level) {
        if (player instanceof FakePlayer) {
            MasteryService.setXp(player, ModClasses.CRIMSON_REAPER, ServerConfig.masteryCurve().totalXpForLevel(level));
        } else {
            // A mock player cannot take the sync of its mastery, so the level is only pretended for the unlock check.
            ReaperAbilities.pretendMasteryLevelForTests(player, level);
        }
        return player;
    }

    /** A fake player holding the scythe whose class is already active, made so with made-up times. */
    static ServerPlayer activeReaper(GameTestHelper helper) {
        Timings timings = new Timings(60);
        ServerPlayer player = fakePlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CRIMSON_REAPER_SCYTHE.get()));
        ClassSwitching.update(player, 0, timings);
        ClassSwitching.update(player, timings.attunementTicks(), timings);
        helper.assertTrue(ModClasses.CRIMSON_REAPER.equals(ClassSwitching.activeClass(player)), "the player should be active");
        return player;
    }

    /**
     * A player that can be hurt, which a fake player cannot (it is invulnerable to everything). Its connection never
     * negotiated channels, so use it only where no synced data changes on it. The method is marked for removal; this
     * is the one place that suppresses the warning.
     */
    @SuppressWarnings("removal")
    static ServerPlayer hurtablePlayer(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        endSpawnProtection(player);
        return player;
    }

    /** A player who just joined shrugs off all damage that is not a kill command, which would hide what a test checks. */
    private static void endSpawnProtection(ServerPlayer player) {
        try {
            Field protection = ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
            protection.setAccessible(true);
            protection.setInt(player, 0);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("the spawn protection field of ServerPlayer is gone", e);
        }
    }

    /** An active Reaper that can be hurt. See {@link #hurtablePlayer} for what it cannot be used for. */
    static ServerPlayer activeHurtableReaper(GameTestHelper helper) {
        Timings timings = new Timings(60);
        ServerPlayer player = hurtablePlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CRIMSON_REAPER_SCYTHE.get()));
        ClassSwitching.update(player, 0, timings);
        ClassSwitching.update(player, timings.attunementTicks(), timings);
        helper.assertTrue(ModClasses.CRIMSON_REAPER.equals(ClassSwitching.activeClass(player)), "the player should be active");
        player.invulnerableTime = 0;
        return player;
    }

    /**
     * Fails unless the entity stands within the test template's footprint, at any height. A test only waits for the template's own chunks, so the
     * next chunk over can still be hidden from entity searches and lookups by id when it starts, and an entity standing there is then not found
     * (#119). A chunk is a whole column, so the height does not matter.
     */
    static void assertInsideTheTestArea(GameTestHelper helper, Entity entity) {
        AABB area = helper.getBounds();
        boolean inside = entity.getX() >= area.minX && entity.getX() < area.maxX && entity.getZ() >= area.minZ && entity.getZ() < area.maxZ;
        helper.assertTrue(inside, "the test must place its " + entity.getType().getDescription().getString() + " inside its template, not at "
                + helper.relativeVec(entity.position()));
    }
}
