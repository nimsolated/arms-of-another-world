package io.github.nimsolated.armsofanotherworld.gametest;

import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.attackerFacingSouth;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.spawnAt;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAttachments;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScytheAnimations;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ScytheSwingSync;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.VerdictPhase;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.VerdictScytheEntity;
import io.github.nimsolated.armsofanotherworld.network.ScytheSwingPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * What the giant scythe tells the clients that see it (when it lands, and that it has) and what the Reaper's scythe does while it is up.
 * The delay is 60 ticks and a landed scythe stays 10 ticks more. A test has no clock of its own for the entity, so it steps it.
 */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VerdictVisualGameTests {

    private static final String TEMPLATE = "empty";
    private static final int VERDICT_POSE = ScytheAnimations.ALL.indexOf(ScytheAnimations.VERDICT);

    private VerdictVisualGameTests() {
    }

    private static ServerPlayer levelFourReaper(GameTestHelper helper) {
        return GameTestSupport.withMastery(attackerFacingSouth(helper), 4);
    }

    private static List<VerdictScytheEntity> scythes(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(VerdictScytheEntity.class, helper.getBounds().inflate(0, 10, 0));
    }

    private static Function<UUID, ServerPlayer> lookupOf(ServerPlayer reaper) {
        Map<UUID, ServerPlayer> online = Map.of(reaper.getUUID(), reaper);
        return online::get;
    }

    private static void step(GameTestHelper helper, VerdictScytheEntity scythe, ServerPlayer reaper, int ticks) {
        for (int tick = 0; tick < ticks && !scythe.isRemoved(); tick++) {
            scythe.step(helper.getLevel(), lookupOf(reaper));
        }
    }

    @GameTest(template = TEMPLATE)
    public static void aCastRaisesTheScytheAndTheGiantScytheSharesWhenItLandsAndThatItIsNotLandedYet(GameTestHelper helper) {
        ServerPlayer reaper = levelFourReaper(helper);
        spawnAt(helper, EntityType.CREEPER, 0, 3);
        List<Integer> announced = new ArrayList<>();
        ScytheSwingSync.observe((player, animation) -> announced.add(animation));
        try {
            ReaperAbilities.cast(reaper, 4, 0);
        } finally {
            ScytheSwingSync.stopObserving();
        }
        helper.assertValueEqual(announced, List.of(VERDICT_POSE), "the raised pose is announced with the cast");
        VerdictScytheEntity scythe = scythes(helper).getFirst();
        helper.assertValueEqual(scythe.landsAtTick(), helper.getLevel().getGameTime() + 60, "it lands 60 ticks from now");
        helper.assertTrue(!scythe.isLanded(), "not landed yet");
        helper.assertValueEqual(scythe.phase(), VerdictPhase.APPEAR, "and it is appearing");
        scythe.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aLandingHurtsOnceStaysTenTicksReleasesThePoseAndThenTheScytheGoes(GameTestHelper helper) {
        ServerPlayer reaper = levelFourReaper(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 3);
        target.setHealth(170f);
        List<Integer> announced = new ArrayList<>();
        ReaperAbilities.cast(reaper, 4, 0);
        VerdictScytheEntity scythe = scythes(helper).getFirst();
        ScytheSwingSync.observe((player, animation) -> announced.add(animation));
        try {
            step(helper, scythe, reaper, 60);
            helper.assertTrue(scythe.isLanded() && !scythe.isRemoved(), "it has landed and is still there");
            helper.assertValueEqual(scythe.phase(), VerdictPhase.IMPACT, "in its impact");
            helper.assertValueEqual(scythe.lingerTicks(), VerdictPhase.LINGER_TICKS, "with the whole linger ahead");
            helper.assertValueEqual(announced, List.of(ScytheSwingPayload.STOP), "the raised pose is released at the landing");
            float healthAfterTheLanding = target.getHealth();
            helper.assertTrue(healthAfterTheLanding < 170f, "the landing hurt");

            step(helper, scythe, reaper, VerdictPhase.LINGER_TICKS);
            helper.assertTrue(scythe.isRemoved(), "it is removed after the linger");
            helper.assertTrue(target.getHealth() == healthAfterTheLanding, "and the linger did not hurt again");
            helper.assertValueEqual(announced.size(), 1, "the pose was released once");
        } finally {
            ScytheSwingSync.stopObserving();
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aScytheThatFadesBecauseItsTargetDiedReleasesThePoseAndDealsNothing(GameTestHelper helper) {
        ServerPlayer reaper = levelFourReaper(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 3);
        ReaperAbilities.cast(reaper, 4, 0);
        VerdictScytheEntity scythe = scythes(helper).getFirst();
        List<Integer> announced = new ArrayList<>();
        ScytheSwingSync.observe((player, animation) -> announced.add(animation));
        try {
            target.kill();
            step(helper, scythe, reaper, 1);
        } finally {
            ScytheSwingSync.stopObserving();
        }
        helper.assertTrue(scythe.isRemoved(), "it fades at once");
        helper.assertTrue(!scythe.isLanded(), "without landing");
        helper.assertValueEqual(announced, List.of(ScytheSwingPayload.STOP), "the raised pose is released");
        helper.assertValueEqual(reaper.getData(ReaperAttachments.ABILITY_COOLDOWNS).remainingTicks(ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD, 0), 0L, "and the cooldown comes back");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aScytheSavedWhileLandedLoadsBackLandedWithItsLingerAndAScytheSavedWhileHoveringDoesNotAppearAgain(GameTestHelper helper) {
        ServerPlayer reaper = levelFourReaper(helper);
        spawnAt(helper, EntityType.CREEPER, 0, 3);
        ReaperAbilities.cast(reaper, 4, 0);
        VerdictScytheEntity scythe = scythes(helper).getFirst();

        CompoundTag hovering = new CompoundTag();
        scythe.save(hovering);
        VerdictScytheEntity hoveringAgain = (VerdictScytheEntity) EntityType.create(hovering, helper.getLevel()).orElseThrow();
        helper.assertValueEqual(hoveringAgain.phase(), VerdictPhase.HOVER, "it does not appear again");
        helper.assertValueEqual(hoveringAgain.landsAtTick(), helper.getLevel().getGameTime() + scythe.ticksLeft(), "and lands when the saved delay says");

        step(helper, scythe, reaper, 60);
        CompoundTag landed = new CompoundTag();
        scythe.save(landed);
        VerdictScytheEntity landedAgain = (VerdictScytheEntity) EntityType.create(landed, helper.getLevel()).orElseThrow();
        helper.assertTrue(landedAgain.isLanded(), "a landed scythe loads back landed");
        helper.assertValueEqual(landedAgain.lingerTicks(), VerdictPhase.LINGER_TICKS, "with its linger");
        scythe.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aCastWithNoTargetRaisesNothingAndAnnouncesNothing(GameTestHelper helper) {
        ServerPlayer reaper = levelFourReaper(helper);
        List<Integer> announced = new ArrayList<>();
        ScytheSwingSync.observe((player, animation) -> announced.add(animation));
        try {
            ReaperAbilities.cast(reaper, 4, 0);
        } finally {
            ScytheSwingSync.stopObserving();
        }
        helper.assertTrue(announced.isEmpty(), "no target, so no pose: " + announced);
        helper.assertTrue(scythes(helper).isEmpty(), "and no scythe");
        helper.succeed();
    }
}
