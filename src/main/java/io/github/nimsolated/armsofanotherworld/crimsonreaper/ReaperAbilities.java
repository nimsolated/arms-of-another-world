package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.framework.stats.CooldownReduction;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import io.github.nimsolated.armsofanotherworld.stats.ClassStats;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;

/** The Crimson Reaper's ability keys. The client only says which key was pressed, and the server decides what it does. */
public final class ReaperAbilities {

    /** The id of the passive, which has no cooldown and is only used to name its icon. */
    public static final ResourceLocation DEEP_WOUNDS = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "deep_wounds");
    public static final ResourceLocation BLOOD_SIPHON = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "blood_siphon");

    public static final ResourceLocation CRIMSON_PACT = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "crimson_pact");

    public static final ResourceLocation CRIMSON_FLOWER = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "crimson_flower");

    public static final ResourceLocation VERDICT_OF_THE_BLOOD_GOD = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "verdict_of_the_blood_god");

    private ReaperAbilities() {
    }

    /**
     * How long an ability's cooldown is in all for this player, in ticks, or 0 for an id that is not one of the Reaper's abilities: its
     * base after the player's Cooldown Reduction (the attribute and the cooldown picks).
     */
    public static long cooldownTicks(Player player, ResourceLocation ability) {
        long baseTicks = baseCooldownTicks(ability);
        if (baseTicks == 0) {
            return 0;
        }
        return CooldownReduction.ticks(baseTicks, ClassStats.cooldownFactor(player, ModClasses.CRIMSON_REAPER));
    }

    /** An ability's cooldown from the config before any Cooldown Reduction, in ticks, or 0 for an id that is not one of the Reaper's abilities. */
    public static long baseCooldownTicks(ResourceLocation ability) {
        if (BLOOD_SIPHON.equals(ability)) {
            return ServerConfig.bloodSiphonCooldownTicks();
        }
        if (CRIMSON_PACT.equals(ability)) {
            return ServerConfig.crimsonPactCooldownTicks();
        }
        if (CRIMSON_FLOWER.equals(ability)) {
            return ServerConfig.crimsonFlowerCooldownTicks();
        }
        if (VERDICT_OF_THE_BLOOD_GOD.equals(ability)) {
            return ServerConfig.verdictCooldownTicks();
        }
        return 0;
    }

    /** The ability that a key slot (1 to 4) casts, or null for a slot that has none. */
    public static ResourceLocation abilityOfSlot(int slot) {
        return switch (slot) {
            case 1 -> BLOOD_SIPHON;
            case 2 -> CRIMSON_PACT;
            case 3 -> CRIMSON_FLOWER;
            case 4 -> VERDICT_OF_THE_BLOOD_GOD;
            default -> null;
        };
    }

    /** The mastery level an ability unlocks at, or 0 for an id that is not one of the Reaper's abilities. */
    public static int unlockLevel(ResourceLocation ability) {
        if (BLOOD_SIPHON.equals(ability)) {
            return ServerConfig.bloodSiphonUnlockLevel();
        }
        if (CRIMSON_PACT.equals(ability)) {
            return ServerConfig.crimsonPactUnlockLevel();
        }
        if (CRIMSON_FLOWER.equals(ability)) {
            return ServerConfig.crimsonFlowerUnlockLevel();
        }
        if (VERDICT_OF_THE_BLOOD_GOD.equals(ability)) {
            return ServerConfig.verdictUnlockLevel();
        }
        return 0;
    }

    /**
     * For tests only: players whose mastery cannot be stored, because a mock player's connection cannot take the sync of the data that
     * holds it, get the level they are given here instead. Keyed by the player itself and weakly, so nothing is kept past a test.
     */
    private static final Map<ServerPlayer, Integer> TEST_LEVELS = Collections.synchronizedMap(new WeakHashMap<>());

    public static void pretendMasteryLevelForTests(ServerPlayer player, int level) {
        TEST_LEVELS.put(player, level);
    }

    static int masteryLevelOf(ServerPlayer player) {
        Integer pretended = TEST_LEVELS.get(player);
        return pretended != null ? pretended : MasteryService.levelOf(player, ModClasses.CRIMSON_REAPER);
    }

    /** The unlock level of each key slot, slot 1 first, which is what the HUD draws its padlocks from. */
    public static List<Integer> unlockLevels() {
        return List.of(unlockLevel(BLOOD_SIPHON), unlockLevel(CRIMSON_PACT), unlockLevel(CRIMSON_FLOWER), unlockLevel(VERDICT_OF_THE_BLOOD_GOD));
    }

    /**
     * Does nothing for a slot that has no ability yet, and for a player who is not the active Reaper. An ability whose unlock level the
     * player's mastery has not reached is refused with a message on the action bar, and costs no cooldown.
     */
    public static void cast(ServerPlayer player, int slot, long now) {
        if (!ReaperInput.isActiveReaper(player)) {
            return;
        }
        ResourceLocation ability = abilityOfSlot(slot);
        if (ability != null) {
            int required = unlockLevel(ability);
            if (masteryLevelOf(player) < required) {
                player.displayClientMessage(Component.translatable("message.armsofanotherworld.ability_locked",
                        Component.translatable("ability.armsofanotherworld." + ability.getPath()), required), true);
                return;
            }
        }
        switch (slot) {
            case 1 -> BloodSiphonCast.cast(player, now);
            case 2 -> CrimsonPactCast.cast(player, now);
            case 3 -> CrimsonFlowerCast.cast(player, now);
            case 4 -> VerdictCast.cast(player, now);
            default -> {
            }
        }
    }
}
