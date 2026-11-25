package io.github.nimsolated.armsofanotherworld.mastery;

import java.util.Map;

/** Which mobs are bosses for mastery experience, by entity type id. */
public final class XpBosses {

    private static final Map<String, XpRules.BossTier> TIERS = Map.of(
            "minecraft:ender_dragon", XpRules.BossTier.TOP,
            "minecraft:wither", XpRules.BossTier.TOP,
            "minecraft:warden", XpRules.BossTier.MID,
            "minecraft:elder_guardian", XpRules.BossTier.MID);

    private XpBosses() {
    }

    /** The tier of a boss, or null when the entity type is not one. */
    public static XpRules.BossTier tierOf(String entityTypeId) {
        return TIERS.get(entityTypeId);
    }
}
