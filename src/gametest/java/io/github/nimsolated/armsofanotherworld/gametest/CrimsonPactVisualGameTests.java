package io.github.nimsolated.armsofanotherworld.gametest;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CrimsonPactCast;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CrimsonPactSync;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.network.PactAuraPayload;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * What the players near a Crimson Pact are told: that it started and when it ends, and that it is over. The test has no client, so it
 * listens to what the server announces before it sends it. The power lasts 180 ticks.
 */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CrimsonPactVisualGameTests {

    private static final String TEMPLATE = "empty";

    /** Everything one test hears, in order. */
    private static final class Heard implements CrimsonPactSync.Observer {
        final List<String> events = new ArrayList<>();
        long expiresAt;

        @Override
        public void started(ServerPlayer reaper, long expiresAt) {
            this.expiresAt = expiresAt;
            events.add("started");
        }

        @Override
        public void ended(ServerPlayer reaper) {
            events.add("ended");
        }
    }

    private CrimsonPactVisualGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void aCastAnnouncesItsStartWithTheTickItEndsAtAndTheEndIsAnnouncedOnce(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(GameTestSupport.activeHurtableReaper(helper), 2);
        Heard heard = new Heard();
        CrimsonPactSync.observe(heard);
        try {
            ReaperAbilities.cast(reaper, 2, 100);
            helper.assertValueEqual(heard.events, List.of("started"), "the start is announced at the cast");
            helper.assertValueEqual(heard.expiresAt, 280L, "nine seconds (180 ticks) after the cast at tick 100");
            CrimsonPactCast.tick(reaper, 279);
            helper.assertValueEqual(heard.events, List.of("started"), "nothing is announced while it lasts");
            CrimsonPactCast.tick(reaper, 280);
            CrimsonPactCast.tick(reaper, 281);
        } finally {
            CrimsonPactSync.stopObserving();
        }
        helper.assertValueEqual(heard.events, List.of("started", "ended"), "the end is announced once, on the tick it runs out");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aCastInsideTheCooldownAnnouncesNothing(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(GameTestSupport.activeHurtableReaper(helper), 2);
        ReaperAbilities.cast(reaper, 2, 0);
        Heard heard = new Heard();
        CrimsonPactSync.observe(heard);
        try {
            ReaperAbilities.cast(reaper, 2, 50);
        } finally {
            CrimsonPactSync.stopObserving();
        }
        helper.assertTrue(heard.events.isEmpty(), "a cast that changes nothing says nothing: " + heard.events);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void endingABuffThatIsNotRunningAnnouncesNothingExtra(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(GameTestSupport.activeHurtableReaper(helper), 2);
        Heard heard = new Heard();
        CrimsonPactSync.observe(heard);
        try {
            CrimsonPactCast.tick(reaper, 1000);
        } finally {
            CrimsonPactSync.stopObserving();
        }
        helper.assertTrue(heard.events.isEmpty(), "a player with no Pact announces nothing when ticked: " + heard.events);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void thePactMessageSurvivesItsCodec(GameTestHelper helper) {
        ByteBuf buffer = Unpooled.buffer();
        PactAuraPayload.CODEC.encode(buffer, new PactAuraPayload(77, 987654321L));
        helper.assertValueEqual(PactAuraPayload.CODEC.decode(buffer), new PactAuraPayload(77, 987654321L), "the message read back");
        helper.assertValueEqual(buffer.readableBytes(), 0, "nothing left over");
        helper.succeed();
    }
}
