package io.github.nimsolated.armsofanotherworld.gametest;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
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
}
