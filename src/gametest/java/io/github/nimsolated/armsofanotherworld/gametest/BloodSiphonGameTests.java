package io.github.nimsolated.armsofanotherworld.gametest;

import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.HEALTH;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.attackerFacingSouth;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.lost;
import static io.github.nimsolated.armsofanotherworld.gametest.ReaperCombatGameTests.spawnAt;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ClassSwitching;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.classes.ModItems;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAttachments;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.BloodSiphonCast;
import io.github.nimsolated.armsofanotherworld.framework.ability.CooldownTracker;
import io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Timings;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import io.github.nimsolated.armsofanotherworld.network.AbilityCastPayload;
import io.github.nimsolated.armsofanotherworld.stats.ModAttributes;
import io.netty.buffer.Unpooled;
import java.util.Map;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Blood Siphon with made-up game ticks (20 are one second), against creepers with 200 health and no AI. The default
 * cooldown is 320 ticks, a drain lands every 20 ticks, and the link breaks past 18 blocks.
 */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BloodSiphonGameTests {

    private static final String TEMPLATE = "empty";
    private static final ResourceLocation REAPER = ModClasses.CRIMSON_REAPER;
    private static final double LEVEL_0_DRAIN = 1.1875;
    private static final double TOLERANCE = 1e-3;

    private BloodSiphonGameTests() {
    }

    private static boolean linked(ServerPlayer reaper) {
        return reaper.getExistingDataOrNull(ReaperAttachments.SIPHON_LINK) != null;
    }

    private static long cooldownLeft(ServerPlayer reaper, long now) {
        return reaper.getData(ReaperAttachments.ABILITY_COOLDOWNS).remainingTicks(ReaperAbilities.BLOOD_SIPHON, now);
    }

    private static void near(GameTestHelper helper, double actual, double expected, String what) {
        helper.assertTrue(Math.abs(actual - expected) < TOLERANCE, what + ": expected " + expected + " but was " + actual);
    }

    /** Casts at tick 0 and ticks the link once a second until {@code lastSecond}. */
    private static void castAndRun(ServerPlayer reaper, Mob target, int lastSecond) {
        ReaperAbilities.cast(reaper, 1, 0);
        for (int second = 1; second <= lastSecond; second++) {
            BloodSiphonCast.tick(reaper, second * 20L);
        }
    }

    @GameTest(template = TEMPLATE)
    public static void aCastStartsTheCooldownAtOnceAndSixDrainsFollowOneASecondThatHealTheReaper(GameTestHelper helper) {
        ServerPlayer reaper = attackerFacingSouth(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 4);
        reaper.setHealth(10f);

        ReaperAbilities.cast(reaper, 1, 0);
        helper.assertTrue(linked(reaper), "the link has started");
        helper.assertValueEqual(cooldownLeft(reaper, 0), 320L, "the 16 s cooldown starts at the cast");
        near(helper, lost(target), 0, "nothing is drained at the moment of the cast");

        BloodSiphonCast.tick(reaper, 19);
        near(helper, lost(target), 0, "the first drain is a second after the cast");
        for (int second = 1; second <= 6; second++) {
            BloodSiphonCast.tick(reaper, second * 20L);
            near(helper, lost(target), LEVEL_0_DRAIN * second, "the target after drain " + second);
            near(helper, reaper.getHealth(), 10 + LEVEL_0_DRAIN * second, "the Reaper after drain " + second);
        }
        helper.assertTrue(!linked(reaper), "the link ends after six drains");
        BloodSiphonCast.tick(reaper, 140);
        near(helper, lost(target), LEVEL_0_DRAIN * 6, "there is no seventh drain");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void atTheTopLevelTheLinkDrainsNineteenAndTheDrainsGiveMasteryXp(GameTestHelper helper) {
        ServerPlayer reaper = attackerFacingSouth(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 4);
        MasteryService.setXp(reaper, REAPER, 1_000_000);
        double xpBefore = MasteryService.xpOf(reaper, REAPER);

        castAndRun(reaper, target, 6);

        near(helper, lost(target), 19, "six drains at level 10");
        helper.assertTrue(MasteryService.xpOf(reaper, REAPER) > xpBefore, "the damage earned mastery XP");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void otherworldlyResistanceHalvesBothTheDamageAndTheHealing(GameTestHelper helper) {
        ServerPlayer reaper = attackerFacingSouth(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 4);
        target.getAttribute(ModAttributes.OTHERWORLDLY_RESISTANCE).setBaseValue(100);
        reaper.setHealth(10f);

        castAndRun(reaper, target, 1);

        near(helper, lost(target), LEVEL_0_DRAIN / 2, "the target takes half at 100 resistance");
        near(helper, reaper.getHealth(), 10 + LEVEL_0_DRAIN / 2, "and the Reaper heals what was dealt");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void healingNeverGoesAboveMaximumHealthAndIsNotCappedByTheTargetsHealth(GameTestHelper helper) {
        ServerPlayer reaper = attackerFacingSouth(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 4);
        reaper.setHealth(reaper.getMaxHealth() - 0.5f);

        castAndRun(reaper, target, 1);
        near(helper, reaper.getHealth(), reaper.getMaxHealth(), "healing stops at the maximum");

        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aDrainIsNotCappedByTheTargetsRemainingHealth(GameTestHelper helper) {
        ServerPlayer reaper = attackerFacingSouth(helper);
        Mob nearlyDead = spawnAt(helper, EntityType.CREEPER, 0, 4);
        nearlyDead.setHealth(0.25f);
        reaper.setHealth(5f);

        ReaperAbilities.cast(reaper, 1, 0);
        BloodSiphonCast.tick(reaper, 20);

        helper.assertTrue(!nearlyDead.isAlive(), "the drain kills a target that had less than a drain left");
        near(helper, reaper.getHealth(), 5 + LEVEL_0_DRAIN, "and still heals the full drain, it is uncapped");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theLinkBreaksPastEighteenBlocksButNotAtSeventeenAndWallsDoNotMatter(GameTestHelper helper) {
        ServerPlayer reaper = attackerFacingSouth(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 0, 4);
        ReaperAbilities.cast(reaper, 1, 0);

        // A wall between the two after the cast, which must not break the link.
        for (int x = 1; x <= 3; x++) {
            for (int y = 1; y <= 3; y++) {
                helper.setBlock(new BlockPos(x, y, 4), Blocks.STONE);
            }
        }
        target.moveTo(target.getX(), reaper.getY() + 17, target.getZ());
        GameTestSupport.assertInsideTheTestArea(helper, target);
        BloodSiphonCast.tick(reaper, 20);
        helper.assertTrue(linked(reaper) || lost(target) > 0, "17 blocks away, behind a wall, the drain still lands");
        near(helper, lost(target), LEVEL_0_DRAIN, "one drain landed");

        target.moveTo(target.getX(), reaper.getY() + 19, target.getZ());
        GameTestSupport.assertInsideTheTestArea(helper, target);
        BloodSiphonCast.tick(reaper, 40);
        helper.assertTrue(!linked(reaper), "19 blocks away the link is gone");
        near(helper, lost(target), LEVEL_0_DRAIN, "and no second drain landed");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aDeadTargetAPutAwayWeaponAndADeadReaperEachEndTheLink(GameTestHelper helper) {
        ServerPlayer first = attackerFacingSouth(helper);
        Mob dying = spawnAt(helper, EntityType.CREEPER, 0, 4);
        first.setHealth(10f);
        ReaperAbilities.cast(first, 1, 0);
        dying.kill();
        BloodSiphonCast.tick(first, 20);
        helper.assertTrue(!linked(first), "the target died");
        near(helper, first.getHealth(), 10, "a dead target gives no healing");

        ServerPlayer second = attackerFacingSouth(helper);
        Mob target = spawnAt(helper, EntityType.CREEPER, 1, 4);
        ReaperAbilities.cast(second, 1, 0);
        second.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        BloodSiphonCast.tick(second, 20);
        helper.assertTrue(!linked(second), "the weapon was put away");
        near(helper, lost(target), 0, "and nothing was drained");

        ServerPlayer third = attackerFacingSouth(helper);
        Mob other = spawnAt(helper, EntityType.CREEPER, -1, 4);
        ReaperAbilities.cast(third, 1, 0);
        third.setHealth(0f);
        BloodSiphonCast.tick(third, 20);
        helper.assertTrue(!linked(third), "the Reaper died");
        near(helper, lost(other), 0, "and nothing was drained");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aCastThatFailsStartsNoCooldown(GameTestHelper helper) {
        ServerPlayer reaper = attackerFacingSouth(helper);
        ReaperAbilities.cast(reaper, 1, 0);
        helper.assertTrue(!linked(reaper) && cooldownLeft(reaper, 0) == 0, "no target at all");

        ServerPlayer teammate = attackerFacingSouth(helper);
        Mob ally = spawnAt(helper, EntityType.CREEPER, 1, 4);
        PlayerTeam team = helper.getLevel().getScoreboard().addPlayerTeam("siphon_" + UUID.randomUUID().toString().substring(0, 8));
        try {
            helper.getLevel().getScoreboard().addPlayerToTeam(teammate.getScoreboardName(), team);
            helper.getLevel().getScoreboard().addPlayerToTeam(ally.getScoreboardName(), team);
            ReaperAbilities.cast(teammate, 1, 0);
            helper.assertTrue(!linked(teammate) && cooldownLeft(teammate, 0) == 0, "a teammate is not a target");
        } finally {
            helper.getLevel().getScoreboard().removePlayerTeam(team);
        }

        ServerPlayer attuning = GameTestSupport.fakePlayer(helper);
        attuning.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CRIMSON_REAPER_SCYTHE.get()));
        ClassSwitching.update(attuning, 0, new Timings(60));
        spawnAt(helper, EntityType.CREEPER, -1, 4);
        ReaperAbilities.cast(attuning, 1, 0);
        helper.assertTrue(!linked(attuning) && cooldownLeft(attuning, 0) == 0, "a class that is still attuning");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aTargetPastTheCastRangeIsNotPicked(GameTestHelper helper) {
        // From the back of the arena the creeper at the far side is 9.6 blocks away, past the 9 block range.
        ServerPlayer reaper = attackerFacingSouth(helper);
        Vec3 back = helper.absoluteVec(new Vec3(2.5, 1, 0.2));
        reaper.moveTo(back.x, back.y, back.z, 0f, 0f);
        Mob far = spawnAt(helper, EntityType.CREEPER, 0, 7.3);

        ReaperAbilities.cast(reaper, 1, 0);

        helper.assertTrue(!linked(reaper) && cooldownLeft(reaper, 0) == 0, "a target past the cast range");

        Vec3 closer = helper.absoluteVec(new Vec3(2.5, 1, 1.0));
        reaper.moveTo(closer.x, closer.y, closer.z, 0f, 0f);
        ReaperAbilities.cast(reaper, 1, 0);
        helper.assertTrue(linked(reaper), "the same creeper from 8.8 blocks away is picked");
        helper.assertTrue(far.isAlive(), "and is unharmed so far");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aCastInsideTheCooldownFailsAndOtherSlotsDoNothing(GameTestHelper helper) {
        ServerPlayer reaper = attackerFacingSouth(helper);
        spawnAt(helper, EntityType.CREEPER, 0, 4);

        for (int slot : new int[] {0, 2, 3, 4}) {
            ReaperAbilities.cast(reaper, slot, 0);
        }
        helper.assertTrue(!linked(reaper) && cooldownLeft(reaper, 0) == 0, "slots without an ability do nothing");

        ReaperAbilities.cast(reaper, 1, 0);
        for (int second = 1; second <= 6; second++) {
            BloodSiphonCast.tick(reaper, second * 20L);
        }
        ReaperAbilities.cast(reaper, 1, 130);
        helper.assertTrue(!linked(reaper), "a cast with 190 ticks of cooldown left fails");
        helper.assertValueEqual(cooldownLeft(reaper, 130), 190L, "and does not restart the cooldown");

        ReaperAbilities.cast(reaper, 1, 320);
        helper.assertTrue(linked(reaper), "it works again when the cooldown is over");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aCooldownKeepsCountingWhileTheWeaponIsPutAwayAndIsSavedWithoutFinishedEntries(GameTestHelper helper) {
        ServerPlayer reaper = attackerFacingSouth(helper);
        spawnAt(helper, EntityType.CREEPER, 0, 4);
        ReaperAbilities.cast(reaper, 1, 0);

        reaper.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertValueEqual(cooldownLeft(reaper, 100), 220L, "the cooldown counts down with the weapon away");

        ResourceLocation finished = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "finished");
        CooldownTracker<ResourceLocation> original = reaper.getData(ReaperAttachments.ABILITY_COOLDOWNS).started(finished, 0, 10);
        var encoded = ReaperAttachments.COOLDOWNS_CODEC.encodeStart(NbtOps.INSTANCE, original.pruned(50)).getOrThrow();
        CooldownTracker<ResourceLocation> loaded = ReaperAttachments.COOLDOWNS_CODEC.parse(NbtOps.INSTANCE, encoded).getOrThrow();

        helper.assertValueEqual(loaded.entries(), Map.of(ReaperAbilities.BLOOD_SIPHON, 320L), "only the running cooldown survives");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theCastMessageSurvivesItsCodecAndAnUnknownSlotBecomesNothing(GameTestHelper helper) {
        for (int slot = 1; slot <= 4; slot++) {
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            AbilityCastPayload.CODEC.encode(buffer, new AbilityCastPayload(slot));
            helper.assertValueEqual(AbilityCastPayload.CODEC.decode(buffer).slot(), slot, "slot " + slot);
        }
        for (int bad : new int[] {-1, 0, 5, 7, 1_000_000}) {
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            buffer.writeVarInt(bad);
            helper.assertValueEqual(AbilityCastPayload.CODEC.decode(buffer).slot(), 0, "unknown slot " + bad);
        }
        helper.succeed();
    }
}
