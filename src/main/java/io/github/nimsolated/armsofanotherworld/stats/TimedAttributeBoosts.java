package io.github.nimsolated.armsofanotherworld.stats;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Attribute bonuses that last a while and then go: a boost has an id, the attributes it raises and when it ends. Granting one that is already there
 * refreshes it, and each is taken off by itself when its time is over (or when the player dies). Server side; the attributes that are synced to the
 * client show it there.
 */
public final class TimedAttributeBoosts {

    /** One boost: the game tick it ends at and how much it adds to each attribute. */
    public record Boost(long expiresAt, Map<Holder<Attribute>, Double> amounts) {
        public Boost {
            amounts = Map.copyOf(amounts);
        }
    }

    private TimedAttributeBoosts() {
    }

    /** Adds {@code amounts} to the attributes for {@code durationTicks} from {@code now}, or refreshes the boost with this id. */
    public static void grant(ServerPlayer player, ResourceLocation id, Map<Holder<Attribute>, Double> amounts, long durationTicks, long now) {
        Map<ResourceLocation, Boost> current = player.getData(StatAttachments.TIMED_BOOSTS);
        Boost earlier = current.get(id);
        if (earlier != null) {
            strip(player, id, earlier);
        }
        amounts.forEach((attribute, amount) -> {
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance != null) {
                instance.addTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
            }
        });
        Map<ResourceLocation, Boost> updated = new HashMap<>(current);
        updated.put(id, new Boost(now + durationTicks, amounts));
        player.setData(StatAttachments.TIMED_BOOSTS, Map.copyOf(updated));
    }

    public static boolean isActive(ServerPlayer player, ResourceLocation id) {
        Map<ResourceLocation, Boost> current = player.getExistingDataOrNull(StatAttachments.TIMED_BOOSTS);
        return current != null && current.containsKey(id);
    }

    /** Runs for every player every tick, so a player with no boost must cost next to nothing. */
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.hasData(StatAttachments.TIMED_BOOSTS)) {
            tick(player, player.level().getGameTime());
        }
    }

    /** Takes off the boosts whose time is over, and all of them from a player who has died. */
    public static void tick(ServerPlayer player, long now) {
        Map<ResourceLocation, Boost> current = player.getExistingDataOrNull(StatAttachments.TIMED_BOOSTS);
        if (current == null) {
            return;
        }
        Map<ResourceLocation, Boost> kept = new HashMap<>();
        current.forEach((id, boost) -> {
            if (player.isAlive() && now < boost.expiresAt()) {
                kept.put(id, boost);
            } else {
                strip(player, id, boost);
            }
        });
        if (kept.size() == current.size()) {
            return;
        }
        if (kept.isEmpty()) {
            player.removeData(StatAttachments.TIMED_BOOSTS);
        } else {
            player.setData(StatAttachments.TIMED_BOOSTS, Map.copyOf(kept));
        }
    }

    private static void strip(ServerPlayer player, ResourceLocation id, Boost boost) {
        boost.amounts().keySet().forEach(attribute -> {
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance != null) {
                instance.removeModifier(id);
            }
        });
    }
}
