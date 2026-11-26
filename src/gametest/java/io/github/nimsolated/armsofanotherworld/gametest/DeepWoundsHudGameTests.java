package io.github.nimsolated.armsofanotherworld.gametest;

import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.attackerFacingSouth;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.spawnAt;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.DeepWounds;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.DeepWoundsStacks;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAttachments;
import io.github.nimsolated.armsofanotherworld.network.DeepWoundsStacksPayload;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Deep Wounds count that the HUD's passive slot shows, and how it reaches the client. */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DeepWoundsHudGameTests {

    private static final String TEMPLATE = "empty";

    private DeepWoundsHudGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void theMessageSurvivesItsCodec(GameTestHelper helper) {
        for (DeepWoundsStacksPayload payload : new DeepWoundsStacksPayload[] {
                new DeepWoundsStacksPayload(42, 4, 6, 1_200),
                new DeepWoundsStacksPayload(0, 0, 6, 0),
                new DeepWoundsStacksPayload(1_000_000, 6, 6, 2_600_000_000L)}) {
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            DeepWoundsStacksPayload.CODEC.encode(buffer, payload);
            helper.assertValueEqual(DeepWoundsStacksPayload.CODEC.decode(buffer), payload, "the decoded message");
            helper.assertTrue(buffer.readableBytes() == 0, "the whole message is read");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aHitStillAddsItsStackForAnOwnerWhoseConnectionCannotTakeTheMessage(GameTestHelper helper) {
        ServerPlayer fake = attackerFacingSouth(helper);
        Mob first = spawnAt(helper, EntityType.CREEPER, 0, 3);
        DeepWounds.apply(fake, first, 1, 0, 10);
        helper.assertValueEqual(first.getData(ReaperAttachments.DEEP_WOUNDS).stacks(fake.getUUID()), 1, "a fake player's stack");

        ServerPlayer mock = GameTestSupport.activeHurtableReaper(helper);
        Mob second = spawnAt(helper, EntityType.CREEPER, 1, 3);
        DeepWounds.apply(mock, second, 2, 0, 10);
        DeepWounds.apply(mock, second, 1, 5, 10);
        helper.assertValueEqual(second.getData(ReaperAttachments.DEEP_WOUNDS).stacks(mock.getUUID()), 3, "a mock player's stacks");
        helper.assertValueEqual(second.getData(ReaperAttachments.DEEP_WOUNDS).owners().get(mock.getUUID()).expiresAt(),
                5 + DeepWoundsStacks.DURATION_TICKS, "the second hit refreshed the expiry, which is what the message would carry");
        helper.succeed();
    }
}
