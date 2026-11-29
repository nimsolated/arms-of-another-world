package io.github.nimsolated.armsofanotherworld.mastery;

import io.github.nimsolated.armsofanotherworld.framework.mastery.MasteryLooks;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Which look each class weapon of a player has, from the player's mastery level of that class and the look levels of its pick book. It is kept on the
 * player, sent to everyone who sees them (so each viewer draws the holder's weapon with the holder's look) and worked out again whenever the mastery
 * changes, at login and at respawn, so it is never saved.
 */
public final class WeaponLooks {

    private WeaponLooks() {
    }

    /** The look of this class's weapon for this player: 0 is the base look. Works on the client too, for any player it sees. */
    public static int tier(Player player, ResourceLocation classId) {
        // Read without creating it: creating an attachment sends it, and a player with no look has nothing to send.
        Map<ResourceLocation, Integer> looks = player.getExistingDataOrNull(ModAttachments.WEAPON_LOOKS);
        return looks == null ? 0 : looks.getOrDefault(classId, 0);
    }

    /** Works the looks out again from the mastery and stores them if they changed (which sends them to the viewers). */
    public static void update(ServerPlayer player) {
        Map<ResourceLocation, Integer> looks = new HashMap<>();
        for (ClassPickBook book : PickBooks.all()) {
            int tier = MasteryLooks.tier(book.lookLevels(), MasteryService.levelOf(player, book.classId()));
            if (tier > 0) {
                looks.put(book.classId(), tier);
            }
        }
        Map<ResourceLocation, Integer> stored = player.getExistingDataOrNull(ModAttachments.WEAPON_LOOKS);
        if (!looks.equals(stored == null ? Map.of() : stored)) {
            player.setData(ModAttachments.WEAPON_LOOKS, Map.copyOf(looks));
        }
    }

    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            update(player);
        }
    }

    /** A respawned player is a new entity; the mastery is copied to it, the looks are worked out again from it. */
    public static void onClone(PlayerEvent.Clone event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            update(player);
        }
    }
}
