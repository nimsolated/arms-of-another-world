package io.github.nimsolated.armsofanotherworld.gametest;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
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

    /**
     * A player that can be hurt, which a fake player cannot (it is invulnerable to everything). Its connection never
     * negotiated channels, so use it only where no synced data changes on it. The method is marked for removal; this
     * is the one place that suppresses the warning.
     */
    @SuppressWarnings("removal")
    static ServerPlayer hurtablePlayer(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        return player;
    }}
