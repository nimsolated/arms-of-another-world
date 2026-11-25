package io.github.nimsolated.armsofanotherworld.mastery;

import io.github.nimsolated.armsofanotherworld.classes.ClassSwitching;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * Gives mastery experience to the class a player is using. Only hostile mobs and bosses count, the class must be active
 * (so never while attuning), and only damage and kills by the player themselves, or their arrows, count.
 */
public final class XpEvents {

    /** Ten seconds: a hit this recent on a player who then dies to someone else is an assist. */
    public static final long ASSIST_WINDOW_TICKS = 200;

    private XpEvents() {
    }

    /** A mob that came out of a spawner or a trial spawner is a farm, and gives less experience. */
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        MobSpawnType type = event.getSpawnType();
        if (type == MobSpawnType.SPAWNER || type == MobSpawnType.TRIAL_SPAWNER) {
            event.getEntity().setData(XpAttachments.FARMED_MOB, Boolean.TRUE);
        }
    }

    /** Runs last, so it sees the damage that will really be applied after every other listener changed it. */
    public static void onDamage(LivingDamageEvent.Pre event) {
        LivingEntity victim = event.getEntity();
        float damage = event.getNewDamage();
        // An exception in an event handler would crash the tick, so damage that is not a usable number is ignored.
        if (victim.level().isClientSide() || !Float.isFinite(damage) || damage <= 0) {
            return;
        }
        Entity cause = event.getSource().getEntity();

        if (givesXp(victim)) {
            victim.setData(XpAttachments.DAMAGE_LEDGER, victim.getData(XpAttachments.DAMAGE_LEDGER).add(damage, cause == null));
        }
        if (!(cause instanceof ServerPlayer attacker) || attacker == victim) {
            return;
        }
        ResourceLocation classId = ClassSwitching.activeClass(attacker);
        if (classId == null) {
            return;
        }
        long now = victim.level().getGameTime();

        if (victim instanceof ServerPlayer target) {
            target.setData(XpAttachments.RECENT_HITTERS,
                    target.getData(XpAttachments.RECENT_HITTERS).with(attacker.getUUID(), classId, now));
        } else if (givesXp(victim)) {
            // Damage past the mob's last health is not damage dealt, so a huge hit cannot be turned into experience.
            double dealt = Math.min(damage, victim.getHealth());
            MasteryService.award(attacker, classId, XpRules.damageXp(dealt) * farmMultiplier(victim));
            if (XpBosses.tierOf(typeId(victim)) != null) {
                victim.setData(XpAttachments.BOSS_HITS,
                        victim.getData(XpAttachments.BOSS_HITS).with(attacker.getUUID(), classId, now));
            }
        }
    }

    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        MinecraftServer server = victim.getServer();
        if (victim.level().isClientSide() || server == null) {
            return;
        }
        handleDeath(victim, event.getSource(), server.getPlayerList()::getPlayer);
    }

    /**
     * The experience for a death. {@code online} finds a player who is not the killer (an assistant or a hitter of a
     * boss), and is a parameter so a test can supply players that vanilla's player list does not hold.
     */
    public static void handleDeath(LivingEntity victim, DamageSource source, Function<UUID, ServerPlayer> online) {
        if (victim instanceof ServerPlayer dead) {
            awardPlayerKill(dead, source, online);
        } else if (givesXp(victim)) {
            XpRules.BossTier tier = XpBosses.tierOf(typeId(victim));
            if (tier != null) {
                awardBossKill(victim, tier, online);
            } else if (source.getEntity() instanceof ServerPlayer killer) {
                ResourceLocation classId = ClassSwitching.activeClass(killer);
                if (classId != null) {
                    MasteryService.award(killer, classId, XpRules.killXp(victim.getMaxHealth()) * farmMultiplier(victim));
                }
            }
        }
    }

    /** Everyone who hit the boss gets the full reward, for the class they hit it with, instead of a normal kill reward. */
    private static void awardBossKill(LivingEntity boss, XpRules.BossTier tier, Function<UUID, ServerPlayer> online) {
        HitLedger<ResourceLocation> hits = boss.getExistingDataOrNull(XpAttachments.BOSS_HITS);
        if (hits == null) {
            return;
        }
        hits.all().forEach((playerId, classId) -> {
            ServerPlayer hitter = online.apply(playerId);
            if (hitter != null) {
                MasteryService.award(hitter, classId, XpRules.bossKillXp(tier));
            }
        });
    }

    private static void awardPlayerKill(ServerPlayer dead, DamageSource source, Function<UUID, ServerPlayer> online) {
        if (!(source.getEntity() instanceof ServerPlayer killer) || killer == dead) {
            return;
        }
        long now = dead.level().getGameTime();

        ResourceLocation killerClass = ClassSwitching.activeClass(killer);
        if (killerClass != null) {
            awardPlayerKill(killer, killerClass, dead.getUUID(), false, now);
        }

        HitLedger<ResourceLocation> hitters = dead.getExistingDataOrNull(XpAttachments.RECENT_HITTERS);
        if (hitters == null) {
            return;
        }
        hitters.within(now, ASSIST_WINDOW_TICKS).forEach((playerId, classId) -> {
            if (playerId.equals(killer.getUUID()) || playerId.equals(dead.getUUID())) {
                return;
            }
            ServerPlayer assistant = online.apply(playerId);
            if (assistant != null) {
                awardPlayerKill(assistant, classId, dead.getUUID(), true, now);
            }
        });
    }

    private static void awardPlayerKill(ServerPlayer player, ResourceLocation classId, UUID victim, boolean assist, long now) {
        PlayerKillLedger.Recorded recorded = player.getData(XpAttachments.KILL_LEDGER).record(victim, now);
        player.setData(XpAttachments.KILL_LEDGER, recorded.ledger());
        MasteryService.award(player, classId, XpRules.playerKillXp(assist, recorded.repeats()));
    }

    /** Hostile mobs and bosses: every mob of the monster category. Animals, villagers and golems give nothing. */
    private static boolean givesXp(LivingEntity entity) {
        return entity instanceof Mob && entity.getType().getCategory() == MobCategory.MONSTER;
    }

    /** A tenth for a mob from a spawner or one the environment mostly killed, and the full amount otherwise. */
    private static double farmMultiplier(LivingEntity mob) {
        boolean fromSpawner = Boolean.TRUE.equals(mob.getExistingDataOrNull(XpAttachments.FARMED_MOB));
        DamageLedger ledger = mob.getExistingDataOrNull(XpAttachments.DAMAGE_LEDGER);
        return XpRules.antiFarmMultiplier(fromSpawner || (ledger != null && ledger.mostlyEnvironmental()));
    }

    private static String typeId(LivingEntity entity) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
    }
}
