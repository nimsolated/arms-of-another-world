package io.github.nimsolated.armsofanotherworld.gametest;

import com.mojang.serialization.DataResult;
import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ClassSwitching;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.classes.ModItems;
import io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Timings;
import io.github.nimsolated.armsofanotherworld.mastery.DamageLedger;
import io.github.nimsolated.armsofanotherworld.mastery.HitLedger;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import io.github.nimsolated.armsofanotherworld.mastery.PlayerKillLedger;
import io.github.nimsolated.armsofanotherworld.mastery.XpAttachments;
import io.github.nimsolated.armsofanotherworld.mastery.XpEvents;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Attackers are fake players made active by calling the class state with made-up times. Victims are creepers with no
 * AI: they are hostile, 20 health, and do not burn in daylight. A player victim has to be the helper's mock player,
 * because a fake player cannot be hurt, and it is hurt with a damage type that ignores the join invulnerability.
 */
@GameTestHolder(ModIdentity.MOD_ID)
@PrefixGameTestTemplate(false)
public final class XpEventsGameTests {

    private static final String TEMPLATE = "empty";
    private static final ResourceLocation REAPER = ModClasses.CRIMSON_REAPER;
    private static final Timings TIMINGS = new Timings(60, 100);
    private static final double TOLERANCE = 1e-9;

    private XpEventsGameTests() {
    }

    private static ServerPlayer activePlayer(GameTestHelper helper) {
        ServerPlayer player = GameTestSupport.fakePlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CRIMSON_REAPER_SCYTHE.get()));
        ClassSwitching.update(player, 0, TIMINGS);
        ClassSwitching.update(player, TIMINGS.attunementTicks(), TIMINGS);
        helper.assertTrue(ModClasses.CRIMSON_REAPER.equals(ClassSwitching.activeClass(player)), "the attacker should be active");
        return player;
    }

    private static Mob spawn(GameTestHelper helper, EntityType<? extends Mob> type) {
        Mob mob = helper.spawnWithNoFreeWill(type, 1, 1, 1);
        mob.setNoGravity(true);
        return mob;
    }

    private static DamageSource hitBy(GameTestHelper helper, ServerPlayer attacker) {
        return helper.getLevel().damageSources().playerAttack(attacker);
    }

    /** A hit that ignores the join invulnerability of the mock player, with the attacker as its cause. */
    private static DamageSource killTypeBy(GameTestHelper helper, ServerPlayer attacker) {
        Holder<DamageType> type = helper.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(DamageTypes.GENERIC_KILL);
        return new DamageSource(type, attacker);
    }

    /** Vanilla's hurt cooldown would shrink a second hit in the same tick, which is not what these tests are about. */
    private static void hurt(LivingEntity victim, DamageSource source, float amount) {
        victim.invulnerableTime = 0;
        victim.hurt(source, amount);
    }

    private static double xp(ServerPlayer player) {
        return MasteryService.xpOf(player, REAPER);
    }

    private static void expectXp(GameTestHelper helper, ServerPlayer player, double expected, String what) {
        double actual = xp(player);
        helper.assertTrue(Math.abs(actual - expected) < TOLERANCE, what + ": expected " + expected + " XP but had " + actual);
    }

    @GameTest(template = TEMPLATE)
    public static void aHitOnAHostileMobGivesAQuarterOfTheDamageAndOverkillIsCapped(GameTestHelper helper) {
        ServerPlayer attacker = activePlayer(helper);
        Mob creeper = spawn(helper, EntityType.CREEPER);
        hurt(creeper, hitBy(helper, attacker), 8);
        expectXp(helper, attacker, 2.0, "a hit of 8");

        ServerPlayer finisher = activePlayer(helper);
        Mob other = spawn(helper, EntityType.CREEPER);
        hurt(other, hitBy(helper, finisher), 1000);
        // Only the 20 health the creeper had counts as damage dealt (5), plus 10 for the kill: 15, not 250 plus 10.
        expectXp(helper, finisher, 15.0, "a hit of 1000 that kills a 20 health creeper");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void noXpWithoutAnActiveClass(GameTestHelper helper) {
        ServerPlayer neverHolding = GameTestSupport.fakePlayer(helper);
        hurt(spawn(helper, EntityType.CREEPER), hitBy(helper, neverHolding), 8);
        expectXp(helper, neverHolding, 0, "a player with no class weapon");

        ServerPlayer attuning = GameTestSupport.fakePlayer(helper);
        attuning.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CRIMSON_REAPER_SCYTHE.get()));
        ClassSwitching.update(attuning, 0, TIMINGS);
        hurt(spawn(helper, EntityType.CREEPER), hitBy(helper, attuning), 8);
        expectXp(helper, attuning, 0, "a player still attuning");

        ServerPlayer inert = activePlayer(helper);
        inert.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        ClassSwitching.update(inert, 70, TIMINGS);
        inert.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CRIMSON_REAPER_SCYTHE.get()));
        ClassSwitching.update(inert, 80, TIMINGS);
        helper.assertTrue(ClassSwitching.activeClass(inert) == null, "the player should be inert");
        hurt(spawn(helper, EntityType.CREEPER), hitBy(helper, inert), 8);
        expectXp(helper, inert, 0, "a player whose class is locked");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void noXpForDamageThatIsNotFromAPlayer(GameTestHelper helper) {
        ServerPlayer bystander = activePlayer(helper);
        Mob creeper = spawn(helper, EntityType.CREEPER);

        hurt(creeper, helper.getLevel().damageSources().generic(), 8);
        hurt(creeper, helper.getLevel().damageSources().mobAttack(spawn(helper, EntityType.PIG)), 8);
        hurt(creeper, helper.getLevel().damageSources().playerAttack(bystander), 0);

        expectXp(helper, bystander, 0, "damage from the world, from a mob, and a hit that did nothing");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void onlyHostileMobsGiveXp(GameTestHelper helper) {
        for (EntityType<? extends Mob> peaceful : java.util.List.of(EntityType.PIG, EntityType.VILLAGER, EntityType.IRON_GOLEM)) {
            ServerPlayer attacker = activePlayer(helper);
            Mob mob = spawn(helper, peaceful);
            hurt(mob, hitBy(helper, attacker), 5);
            hurt(mob, hitBy(helper, attacker), 1000);
            expectXp(helper, attacker, 0, peaceful + " damage and kill");
        }

        ServerPlayer hunter = activePlayer(helper);
        hurt(spawn(helper, EntityType.CREEPER), hitBy(helper, hunter), 5);
        helper.assertTrue(xp(hunter) > 0, "a hostile mob must give XP");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aMobFromASpawnerOrATrialSpawnerGivesATenth(GameTestHelper helper) {
        for (MobSpawnType type : new MobSpawnType[] {MobSpawnType.SPAWNER, MobSpawnType.TRIAL_SPAWNER}) {
            ServerPlayer attacker = activePlayer(helper);
            Mob creeper = spawn(helper, EntityType.CREEPER);
            EventHooks.finalizeMobSpawn(creeper, helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(creeper.blockPosition()), type, null);
            helper.assertTrue(creeper.getData(XpAttachments.FARMED_MOB), type + " must mark the mob");

            hurt(creeper, hitBy(helper, attacker), 8);
            expectXp(helper, attacker, 0.2, "a hit of 8 on a " + type + " mob");
        }

        ServerPlayer attacker = activePlayer(helper);
        Mob natural = spawn(helper, EntityType.CREEPER);
        EventHooks.finalizeMobSpawn(natural, helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(natural.blockPosition()),
                MobSpawnType.NATURAL, null);
        helper.assertTrue(natural.getExistingDataOrNull(XpAttachments.FARMED_MOB) == null, "a natural spawn must not be marked");
        hurt(natural, hitBy(helper, attacker), 8);
        expectXp(helper, attacker, 2.0, "a hit of 8 on a naturally spawned mob");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aMobMostlyHurtByTheEnvironmentGivesATenthButOneHurtMostlyByPlayersDoesNot(GameTestHelper helper) {
        ServerPlayer trapFarmer = activePlayer(helper);
        Mob trapped = spawn(helper, EntityType.CREEPER);
        hurt(trapped, helper.getLevel().damageSources().generic(), 15);
        hurt(trapped, hitBy(helper, trapFarmer), 5);
        // The 5 damage also kills the creeper (15 + 5 of 20 health): 5 / 4 for the damage and 20 / 2 for the kill, both a tenth.
        expectXp(helper, trapFarmer, (5 / 4.0 + 20 / 2.0) * 0.1, "5 damage and the kill after 15 of environmental damage");

        ServerPlayer fighter = activePlayer(helper);
        Mob fought = spawn(helper, EntityType.CREEPER);
        hurt(fought, helper.getLevel().damageSources().generic(), 5);
        hurt(fought, hitBy(helper, fighter), 15);
        expectXp(helper, fighter, 15 / 4.0 + 20 / 2.0, "15 damage and the kill after 5 of environmental damage");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void everyoneWhoHitABossGetsTheBossXpAndTheKillerNoExtraKillXp(GameTestHelper helper) {
        ServerPlayer first = activePlayer(helper);
        ServerPlayer second = activePlayer(helper);
        Mob boss = spawn(helper, EntityType.ELDER_GUARDIAN);

        hurt(boss, hitBy(helper, first), 10);
        hurt(boss, hitBy(helper, second), 10);
        hurt(boss, hitBy(helper, first), 1000);
        helper.assertTrue(boss.isDeadOrDying(), "the boss should be dead");
        // The death event ran with vanilla's player list, which holds no fake players, so nothing is paid out yet.
        expectXp(helper, second, 2.5, "the second player before the payout");

        Map<UUID, ServerPlayer> online = new HashMap<>();
        online.put(first.getUUID(), first);
        online.put(second.getUUID(), second);
        XpEvents.handleDeath(boss, hitBy(helper, first), online::get);

        // 10 damage is 2.5 XP. The killer's last hit was capped at the 60 health left, which is 15 more XP.
        expectXp(helper, first, 2.5 + 15 + 250, "the killer: damage XP and 250, and no kill XP on top");
        expectXp(helper, second, 2.5 + 250, "the other hitter: damage XP and 250");
        helper.succeed();
    }

    /** The game test server has player-versus-player damage off, so this test turns it on and puts it back. */
    @GameTest(template = TEMPLATE)
    public static void killingAPlayerGives25AssistsGive10AndRepeatsAreHalved(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        boolean pvpBefore = server.isPvpAllowed();
        server.setPvpAllowed(true);
        try {
            ServerPlayer killer = activePlayer(helper);
            ServerPlayer assistant = activePlayer(helper);
            ServerPlayer bystander = activePlayer(helper);
            ServerPlayer victim = GameTestSupport.hurtablePlayer(helper);

            victim.hurt(killTypeBy(helper, assistant), 5);
            victim.invulnerableTime = 0;
            victim.hurt(killTypeBy(helper, killer), 5);
            helper.assertTrue(victim.isAlive(), "the victim must survive the two hits");
            helper.assertTrue(victim.getHealth() < victim.getMaxHealth(), "the hits must land, but health is " + victim.getHealth());
            expectXp(helper, killer, 0, "hitting a player gives no damage XP");

            Map<UUID, ServerPlayer> online = new HashMap<>();
            for (ServerPlayer player : new ServerPlayer[] {killer, assistant, bystander}) {
                online.put(player.getUUID(), player);
            }
            XpEvents.handleDeath(victim, killTypeBy(helper, killer), online::get);
            expectXp(helper, killer, 25, "the killer");
            expectXp(helper, assistant, 10, "the assistant");
            expectXp(helper, bystander, 0, "a player who never hit the victim");

            XpEvents.handleDeath(victim, killTypeBy(helper, killer), online::get);
            expectXp(helper, killer, 25 + 12.5, "the second kill of the same player is halved");
            expectXp(helper, assistant, 10 + 5, "the second assist is halved");
        } finally {
            server.setPvpAllowed(pvpBefore);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aKillerWhoseClassIsNotActiveAndASelfKillGiveNothing(GameTestHelper helper) {
        ServerPlayer idleKiller = GameTestSupport.fakePlayer(helper);
        ServerPlayer victim = GameTestSupport.hurtablePlayer(helper);
        Map<UUID, ServerPlayer> online = Map.of(idleKiller.getUUID(), idleKiller);

        XpEvents.handleDeath(victim, killTypeBy(helper, idleKiller), online::get);
        expectXp(helper, idleKiller, 0, "a killer with no active class");

        XpEvents.handleDeath(victim, helper.getLevel().damageSources().generic(), online::get);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void theLedgersSurviveSavingAndStoredDamageIsRepaired(GameTestHelper helper) {
        UUID someone = UUID.randomUUID();
        DamageLedger damage = new DamageLedger(20, 15);
        PlayerKillLedger kills = PlayerKillLedger.EMPTY.record(someone, 40).ledger();
        HitLedger<ResourceLocation> hits = HitLedger.<ResourceLocation>empty().with(someone, REAPER, 99);

        helper.assertValueEqual(XpAttachments.DAMAGE_LEDGER_CODEC.parse(NbtOps.INSTANCE, encode(XpAttachments.DAMAGE_LEDGER_CODEC, damage)).getOrThrow(), damage, "damage ledger");
        helper.assertValueEqual(XpAttachments.KILL_LEDGER_CODEC.parse(NbtOps.INSTANCE, encode(XpAttachments.KILL_LEDGER_CODEC, kills)).getOrThrow().entries(), kills.entries(), "kill ledger");
        helper.assertValueEqual(XpAttachments.HIT_LEDGER_CODEC.parse(NbtOps.INSTANCE, encode(XpAttachments.HIT_LEDGER_CODEC, hits)).getOrThrow().hits(), hits.hits(), "hit ledger");

        net.minecraft.nbt.CompoundTag damaged = new net.minecraft.nbt.CompoundTag();
        damaged.putDouble("total", 10);
        damaged.putDouble("environmental", 99);
        DataResult<DamageLedger> repaired = XpAttachments.DAMAGE_LEDGER_CODEC.parse(NbtOps.INSTANCE, damaged);
        helper.assertValueEqual(repaired.getOrThrow(), new DamageLedger(10, 10), "environmental damage above the total is clamped");
        helper.succeed();
    }

    private static <T> Tag encode(com.mojang.serialization.Codec<T> codec, T value) {
        return codec.encodeStart(NbtOps.INSTANCE, value).getOrThrow();
    }
}
