package io.github.nimsolated.armsofanotherworld.mastery;

import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

/** Reads and changes a player's mastery. Server side only: the data is synced to the player's client by the attachment. */
public final class MasteryService {

    /** The level before and after a change, so the caller can tell whether a level was gained. */
    public record LevelChange(int before, int after) {
        public boolean rose() {
            return after > before;
        }
    }

    private MasteryService() {
    }

    /** Reading never creates the attachment, so asking about a player who has no mastery syncs nothing. */
    public static double xpOf(Player player, ResourceLocation classId) {
        MasteryData data = player.getExistingDataOrNull(ModAttachments.MASTERY);
        return data == null ? 0.0 : data.xp(classId);
    }

    public static int levelOf(Player player, ResourceLocation classId) {
        return MasteryXp.levelFor(ServerConfig.masteryCurve(), xpOf(player, classId));
    }

    /** An award from play: the server's experience multiplier is applied first. */
    public static LevelChange award(ServerPlayer player, ResourceLocation classId, double baseXp) {
        return addXp(player, classId, XpRules.scale(baseXp, ServerConfig.xpMultiplier()));
    }

    /** Adds experience as it is, which is what an operator's command does. */
    public static LevelChange addXp(ServerPlayer player, ResourceLocation classId, double xp) {
        return setXp(player, classId, MasteryXp.add(xpOf(player, classId), xp));
    }

    public static LevelChange setXp(ServerPlayer player, ResourceLocation classId, double xp) {
        int before = levelOf(player, classId);
        player.setData(ModAttachments.MASTERY, player.getData(ModAttachments.MASTERY).with(classId, xp));
        int after = levelOf(player, classId);
        if (after != before) {
            WeaponLooks.update(player);
        }

        LevelChange change = new LevelChange(before, after);
        if (change.rose()) {
            notifyLevelUp(player, classId, before, after);
        }
        return change;
    }

    private static void notifyLevelUp(ServerPlayer player, ResourceLocation classId, int before, int level) {
        player.sendSystemMessage(Component.translatable("message.armsofanotherworld.level_up", ModClasses.nameOf(classId), level));
        player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 1.0f);
        for (int pickLevel : MasteryPickService.newlyAvailable(player, classId, before, level)) {
            player.sendSystemMessage(Component.translatable("message.armsofanotherworld.pick_available", pickLevel,
                    Component.keybind("key.armsofanotherworld.mastery_menu")));
        }
    }
}
