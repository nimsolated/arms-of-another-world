package io.github.nimsolated.armsofanotherworld.gametest;

import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.attackerFacingSouth;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.spawnAt;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.BloodSiphonCast;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.BloodSiphonSync;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.network.SiphonLinkPayload;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * What the players near a Blood Siphon are told: that a link started, each drain and that it ended. The test has no client, so it listens to
 * what the server announces before it sends it. A link lasts 6 drains, one a second, so the last lands at tick 120.
 */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BloodSiphonVisualGameTests {

    private static final String TEMPLATE = "empty";

    /** Everything one test hears, in order. */
    private static final class Heard implements BloodSiphonSync.Observer {
        final List<String> events = new ArrayList<>();
        long endsAt;

        @Override
        public void started(ServerPlayer reaper, LivingEntity target, long endsAt) {
            this.endsAt = endsAt;
            events.add("started");
        }

        @Override
        public void drained(ServerPlayer reaper, LivingEntity target, double healed) {
            events.add(healed > 0 ? "drained" : "drained with nothing healed");
        }

        @Override
        public void ended(ServerPlayer reaper) {
            events.add("ended");
        }

        long count(String event) {
            return events.stream().filter(event::equals).count();
        }
    }

    private BloodSiphonVisualGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void aLinkAnnouncesItsStartEachOfItsSixDrainsAndItsEnd(GameTestHelper helper) {
        ServerPlayer reaper = attackerFacingSouth(helper);
        spawnAt(helper, EntityType.CREEPER, 0, 3);
        Heard heard = new Heard();
        BloodSiphonSync.observe(heard);
        try {
            ReaperAbilities.cast(reaper, 1, 0);
            for (int second = 1; second <= 6; second++) {
                BloodSiphonCast.tick(reaper, second * 20L);
            }
        } finally {
            BloodSiphonSync.stopObserving();
        }
        helper.assertValueEqual(heard.events.get(0), "started", "the first thing said");
        helper.assertValueEqual(heard.endsAt, 125L, "the link ends at its last drain (tick 120) and a few ticks after, for a lost message");
        helper.assertValueEqual(heard.count("drained"), 6L, "one announcement for each of the six drains");
        helper.assertValueEqual(heard.events.get(heard.events.size() - 1), "ended", "and the last thing said is that it ended");
        helper.assertValueEqual(heard.count("ended"), 1L, "once");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aLinkThatBreaksBecauseTheTargetIsTooFarAnnouncesItsEndAndDrainsNothingMore(GameTestHelper helper) {
        ServerPlayer reaper = attackerFacingSouth(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 3);
        Heard heard = new Heard();
        BloodSiphonSync.observe(heard);
        try {
            ReaperAbilities.cast(reaper, 1, 0);
            BloodSiphonCast.tick(reaper, 20);
            // Straight up, so the link can only break because of the distance: 40 blocks to the side would leave the template, where the link's lookup
            // by id may not find the target at all.
            target.moveTo(target.getX(), reaper.getY() + 40, target.getZ());
            GameTestSupport.assertInsideTheTestArea(helper, target);
            BloodSiphonCast.tick(reaper, 40);
            BloodSiphonCast.tick(reaper, 60);
        } finally {
            BloodSiphonSync.stopObserving();
        }
        helper.assertValueEqual(heard.events, List.of("started", "drained", "ended"), "the link broke after the first drain and nothing came after");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aLinkWhoseTargetDiedAnnouncesItsEnd(GameTestHelper helper) {
        ServerPlayer reaper = attackerFacingSouth(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 3);
        Heard heard = new Heard();
        BloodSiphonSync.observe(heard);
        try {
            ReaperAbilities.cast(reaper, 1, 0);
            target.kill();
            BloodSiphonCast.tick(reaper, 20);
        } finally {
            BloodSiphonSync.stopObserving();
        }
        helper.assertValueEqual(heard.events, List.of("started", "ended"), "no drain on a dead target, and the end is announced");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aCastThatFailsOrIsInsideTheCooldownAnnouncesNothing(GameTestHelper helper) {
        ServerPlayer reaper = attackerFacingSouth(helper);
        Heard heard = new Heard();
        BloodSiphonSync.observe(heard);
        try {
            ReaperAbilities.cast(reaper, 1, 0);
            helper.assertTrue(heard.events.isEmpty(), "nothing in front, so no link and nothing announced");

            spawnAt(helper, EntityType.CREEPER, 0, 3);
            ReaperAbilities.cast(reaper, 1, 0);
            ReaperAbilities.cast(reaper, 1, 10);
        } finally {
            BloodSiphonSync.stopObserving();
        }
        helper.assertValueEqual(heard.count("started"), 1L, "a second cast inside the cooldown, and with a link running, starts nothing");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theSiphonMessageSurvivesItsCodec(GameTestHelper helper) {
        ByteBuf buffer = Unpooled.buffer();
        SiphonLinkPayload.CODEC.encode(buffer, new SiphonLinkPayload(77, 4321, 987654321L));
        helper.assertValueEqual(SiphonLinkPayload.CODEC.decode(buffer), new SiphonLinkPayload(77, 4321, 987654321L), "the message read back");
        helper.assertValueEqual(buffer.readableBytes(), 0, "nothing left over");
        helper.succeed();
    }
}
