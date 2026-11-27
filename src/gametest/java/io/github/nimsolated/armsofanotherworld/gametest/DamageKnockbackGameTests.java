package io.github.nimsolated.armsofanotherworld.gametest;

import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.attackerFacingSouth;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.lost;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.spawnAt;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.BloodSiphonCast;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CrimsonFlowerEntity;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.DeepWounds;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperCombat;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.VerdictScytheEntity;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import io.github.nimsolated.armsofanotherworld.stats.ModDamageTypes;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The knockback rule: Weapon Damage always pushes its target away from the attacker, and Otherworldly Damage never does.
 * The targets are creepers with no AI that stand still, so any velocity right after a hit is the hit's knockback.
 */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DamageKnockbackGameTests {

    private static final String TEMPLATE = "empty";
    private static final double PUSHED = 0.1;

    private DamageKnockbackGameTests() {
    }

    private static void assertNotMoved(GameTestHelper helper, Mob target, String what) {
        helper.assertTrue(target.getDeltaMovement().equals(Vec3.ZERO), what + ": the target was pushed by " + target.getDeltaMovement());
        helper.assertTrue(lost(target) > 0, what + ": the damage must have landed, or this proves nothing");
    }

    @GameTest(template = TEMPLATE)
    public static void aComboHitAndAChargedReapPushTheirTargetsAwayFromTheAttacker(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob ahead = spawnAt(helper, EntityType.CREEPER, 0, 2);
        Mob behind = spawnAt(helper, EntityType.CREEPER, 0, -2);

        ReaperCombat.comboHit(attacker, ahead, 0);
        helper.assertTrue(ahead.getDeltaMovement().z > PUSHED, "a combo hit pushes the target away, which is further south: " + ahead.getDeltaMovement());
        helper.assertTrue(behind.getDeltaMovement().equals(Vec3.ZERO), "and only the target it hit");

        ahead.setDeltaMovement(Vec3.ZERO);
        ReaperCombat.reap(attacker, 100);
        helper.assertTrue(ahead.getDeltaMovement().z > PUSHED, "the reap pushes a target in front of the attacker forward: " + ahead.getDeltaMovement());
        helper.assertTrue(behind.getDeltaMovement().z < -PUSHED, "and a target behind it backward, so outward from the attacker: " + behind.getDeltaMovement());
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void otherworldlyDamageWithACauseNeverPushes(GameTestHelper helper) {
        ServerPlayer attacker = attackerFacingSouth(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 2);

        target.hurt(ModDamageTypes.source(helper.getLevel(), ModDamageTypes.OTHERWORLDLY_DAMAGE, attacker), 5f);

        assertNotMoved(helper, target, "a direct Otherworldly hit");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aBloodSiphonDrainDoesNotPush(GameTestHelper helper) {
        ServerPlayer reaper = attackerFacingSouth(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 3);

        ReaperAbilities.cast(reaper, 1, 0);
        BloodSiphonCast.tick(reaper, 20);

        assertNotMoved(helper, target, "a Blood Siphon drain");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aDeepWoundsTickDoesNotPush(GameTestHelper helper) {
        ServerPlayer reaper = attackerFacingSouth(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 3);
        Map<UUID, ServerPlayer> online = Map.of(reaper.getUUID(), reaper);

        DeepWounds.apply(reaper, target, 1, 0, 10);
        DeepWounds.tick(target, 20, online::get);

        assertNotMoved(helper, target, "a Deep Wounds tick");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aCrimsonFlowerBurstDoesNotPush(GameTestHelper helper) {
        ServerPlayer reaper = GameTestSupport.withMastery(attackerFacingSouth(helper), 3);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 3);
        for (int y = 1; y <= 3; y++) {
            helper.setBlock(new BlockPos(2, y, 8), Blocks.STONE);
        }

        ReaperAbilities.cast(reaper, 3, 0);
        CrimsonFlowerEntity flower = helper.getLevel().getEntitiesOfClass(CrimsonFlowerEntity.class, helper.getBounds()).get(0);
        flower.burst(helper.getLevel());

        assertNotMoved(helper, target, "a Crimson Flower burst");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aVerdictLandingDoesNotPush(GameTestHelper helper) {
        ServerPlayer reaper = attackerFacingSouth(helper);
        MasteryService.setXp(reaper, ModClasses.CRIMSON_REAPER, 2853);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 3);
        Map<UUID, ServerPlayer> online = Map.of(reaper.getUUID(), reaper);

        ReaperAbilities.cast(reaper, 4, 0);
        VerdictScytheEntity scythe = helper.getLevel().getEntitiesOfClass(VerdictScytheEntity.class, helper.getBounds().inflate(0, 10, 0)).get(0);
        for (int tick = 0; tick < 60 && !scythe.isRemoved(); tick++) {
            scythe.step(helper.getLevel(), online::get);
        }

        assertNotMoved(helper, target, "a Verdict landing");
        helper.succeed();
    }
}
