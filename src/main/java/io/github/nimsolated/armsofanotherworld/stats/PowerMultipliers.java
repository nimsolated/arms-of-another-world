package io.github.nimsolated.armsofanotherworld.stats;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/**
 * Named factors that multiply a player's whole power (Otherworldly Power and Weapon Power alike, read by {@link PowerSources}), so a class can make
 * "30% more power while something is true" without a modifier on each attribute, and the factor covers the class base and what gear and effects give.
 * Each source has its own id, so several can be on at once and each can be taken off by itself. Server side.
 */
public final class PowerMultipliers {

    private PowerMultipliers() {
    }

    /** The product of every factor, 1 when there are none. */
    public static double factor(Player player) {
        Map<ResourceLocation, Double> sources = player.getExistingDataOrNull(StatAttachments.POWER_MULTIPLIERS);
        if (sources == null || sources.isEmpty()) {
            return 1.0;
        }
        double product = 1.0;
        for (double factor : sources.values()) {
            product *= factor;
        }
        return product;
    }

    /** Sets this source's factor (replacing its earlier one). A factor that is not above nothing, or not a number, is refused. */
    public static void set(Player player, ResourceLocation source, double factor) {
        if (!Double.isFinite(factor) || factor <= 0) {
            throw new IllegalArgumentException("a power factor must be finite and above 0: " + factor);
        }
        Map<ResourceLocation, Double> updated = new HashMap<>(player.getData(StatAttachments.POWER_MULTIPLIERS));
        updated.put(source, factor);
        player.setData(StatAttachments.POWER_MULTIPLIERS, Map.copyOf(updated));
    }

    public static void remove(Player player, ResourceLocation source) {
        Map<ResourceLocation, Double> current = player.getExistingDataOrNull(StatAttachments.POWER_MULTIPLIERS);
        if (current == null || !current.containsKey(source)) {
            return;
        }
        Map<ResourceLocation, Double> updated = new HashMap<>(current);
        updated.remove(source);
        if (updated.isEmpty()) {
            player.removeData(StatAttachments.POWER_MULTIPLIERS);
        } else {
            player.setData(StatAttachments.POWER_MULTIPLIERS, Map.copyOf(updated));
        }
    }

    public static boolean has(Player player, ResourceLocation source) {
        Map<ResourceLocation, Double> current = player.getExistingDataOrNull(StatAttachments.POWER_MULTIPLIERS);
        return current != null && current.containsKey(source);
    }
}
