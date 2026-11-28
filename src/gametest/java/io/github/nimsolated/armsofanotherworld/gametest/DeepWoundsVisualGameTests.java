package io.github.nimsolated.armsofanotherworld.gametest;

import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.spawnAt;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.DeepWounds;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.DeepWoundsStacks;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.DeepWoundsVisualSync;
import io.github.nimsolated.armsofanotherworld.network.DeepWoundsVisualPayload;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * What the players near a bleeding entity are told. The test has no client, so it listens to what the server announces before it
 * sends it.
 */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DeepWoundsVisualGameTests {

    private static final String TEMPLATE = "empty";

    private record Announcement(int stacks, long expiresAt) {
    }

    private DeepWoundsVisualGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void everyChangeOfTheStacksIsAnnouncedWithTheTotalAndTheLastExpiry(GameTestHelper helper) {
        ServerPlayer first = GameTestSupport.fakePlayer(helper);
        ServerPlayer second = GameTestSupport.fakePlayer(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);
        List<Announcement> heard = new ArrayList<>();
        DeepWoundsVisualSync.observe((entity, stacks, expiresAt) -> {
            if (entity == target) {
                heard.add(new Announcement(stacks, expiresAt));
            }
        });
        try {
            DeepWounds.apply(first, target, 2, 100, 10.0);
            DeepWounds.apply(second, target, 3, 110, 10.0);
            DeepWounds.apply(first, target, 4, 120, 10.0);
        } finally {
            DeepWoundsVisualSync.stopObserving();
        }

        helper.assertValueEqual(heard.size(), 3, "one announcement for each hit");
        helper.assertValueEqual(heard.get(0), new Announcement(2, 100 + DeepWoundsStacks.DURATION_TICKS), "the first hit");
        helper.assertValueEqual(heard.get(1), new Announcement(5, 110 + DeepWoundsStacks.DURATION_TICKS), "two Reapers' stacks are added up");
        helper.assertValueEqual(heard.get(2), new Announcement(9, 120 + DeepWoundsStacks.DURATION_TICKS),
                "the first Reaper's stacks stop at six and the second's three are added: nine, with the latest expiry");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void anEntityWhoseStacksRanOutIsAnnouncedAsNoLongerBleeding(GameTestHelper helper) {
        ServerPlayer owner = GameTestSupport.fakePlayer(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);
        DeepWounds.apply(owner, target, 2, 100, 10.0);
        List<Announcement> heard = new ArrayList<>();
        DeepWoundsVisualSync.observe((entity, stacks, expiresAt) -> {
            if (entity == target) {
                heard.add(new Announcement(stacks, expiresAt));
            }
        });
        try {
            long wellAfter = 100 + DeepWoundsStacks.DURATION_TICKS + 40;
            DeepWounds.tick(target, wellAfter, uuid -> owner);
        } finally {
            DeepWoundsVisualSync.stopObserving();
        }

        helper.assertTrue(!heard.isEmpty(), "something was announced when the stacks ran out");
        helper.assertValueEqual(heard.get(heard.size() - 1).stacks(), 0, "the last word is that it stopped bleeding");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theVisualMessageSurvivesItsCodec(GameTestHelper helper) {
        ByteBuf buffer = Unpooled.buffer();
        DeepWoundsVisualPayload.CODEC.encode(buffer, new DeepWoundsVisualPayload(4321, 5, 987654321L));
        helper.assertValueEqual(DeepWoundsVisualPayload.CODEC.decode(buffer), new DeepWoundsVisualPayload(4321, 5, 987654321L), "the message read back");
        helper.assertValueEqual(buffer.readableBytes(), 0, "nothing left over");
        helper.succeed();
    }
}
