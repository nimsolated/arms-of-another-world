package io.github.nimsolated.armsofanotherworld.hud;

import io.github.nimsolated.armsofanotherworld.classes.ClassWeaponItem;
import io.github.nimsolated.armsofanotherworld.network.StatSheetPayload;
import io.github.nimsolated.armsofanotherworld.stats.StatSheet;
import io.github.nimsolated.armsofanotherworld.stats.StatSheets;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Keeps the stats panel of a player holding a class weapon up to date, sending only when a shown stat changed. */
public final class StatSheetSync {

    /** A quarter second is quick enough for a panel to read and keeps the work off most ticks. */
    public static final int CHECK_INTERVAL_TICKS = 5;

    private StatSheetSync() {
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % CHECK_INTERVAL_TICKS == 0) {
            sync(player);
        }
    }

    /** @return whether a message was sent */
    public static boolean sync(ServerPlayer player) {
        StatSheet sheet = toSend(player);
        if (sheet == null || !Connections.canReceive(player, StatSheetPayload.TYPE)) {
            return false;
        }
        PacketDistributor.sendToPlayer(player, new StatSheetPayload(sheet));
        player.setData(HudAttachments.LAST_STAT_SHEET, sheet);
        return true;
    }

    /** The sheet the client needs, or null when no class weapon is held or the client already has it. */
    @Nullable
    public static StatSheet toSend(ServerPlayer player) {
        // The panel only shows while a class weapon is held, so nobody else costs more than this check.
        if (!(player.getMainHandItem().getItem() instanceof ClassWeaponItem weapon)) {
            return null;
        }
        StatSheet sheet = StatSheets.of(player, weapon.classId());
        return sheet == null || sheet.equals(player.getExistingDataOrNull(HudAttachments.LAST_STAT_SHEET)) ? null : sheet;
    }
}
