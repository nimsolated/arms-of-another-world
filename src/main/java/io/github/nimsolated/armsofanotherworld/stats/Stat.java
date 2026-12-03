package io.github.nimsolated.armsofanotherworld.stats;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.framework.hud.StatText;
import java.util.function.Function;
import net.minecraft.resources.ResourceLocation;

/** The cells of the stats panel in reading order, two per row: each stat's icon, name and how its value is written. */
public enum Stat {
    WEAPON_POWER("weapon_power", sheet -> StatText.oneDecimal(sheet.weaponPower())),
    OTHERWORLDLY_POWER("otherworldly_power", sheet -> StatText.oneDecimal(sheet.otherworldlyPower())),
    ATTACK_SPEED("attack_speed", sheet -> StatText.perSecondFine(sheet.attacksPerSecond())),
    COOLDOWN_REDUCTION("cooldown_reduction", sheet -> StatText.percent(sheet.cooldownReductionPercent())),
    WEAPON_RESISTANCE("weapon_resistance", sheet -> StatText.trimmed(sheet.weaponResistance())),
    OTHERWORLDLY_RESISTANCE("otherworldly_resistance", sheet -> StatText.trimmed(sheet.otherworldlyResistance())),
    HEALTH("health", sheet -> StatText.oneDecimal(sheet.maxHealth())),
    HEALTH_REGENERATION("health_regeneration", sheet -> StatText.perSecond(sheet.healthRegeneration())),
    MOVEMENT_SPEED("movement_speed", sheet -> StatText.perSecond(sheet.movementSpeed())),
    JUMP_HEIGHT("jump_height", sheet -> StatText.twoDecimals(sheet.jumpHeight())),
    LIFE_STEAL("life_steal", sheet -> StatText.percent(sheet.lifeSteal())),
    OTHERWORLDLY_VAMP("otherworldly_vamp", sheet -> StatText.percent(sheet.otherworldlyVamp())),
    WEAPON_PENETRATION("weapon_penetration",
            sheet -> StatText.flatAndPercent(sheet.weaponPenetrationFlat(), sheet.weaponPenetrationPercent())),
    OTHERWORLDLY_PENETRATION("otherworldly_penetration",
            sheet -> StatText.flatAndPercent(sheet.otherworldlyPenetrationFlat(), sheet.otherworldlyPenetrationPercent())),
    CRITICAL_CHANCE("critical_chance", sheet -> StatText.percent(sheet.criticalChance())),
    CRITICAL_DAMAGE("critical_damage", sheet -> StatText.percent(sheet.criticalDamage()));

    private final String id;
    private final ResourceLocation icon;
    private final Function<StatSheet, String> text;

    Stat(String id, Function<StatSheet, String> text) {
        this.id = id;
        this.icon = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "textures/gui/stat/" + id + ".png");
        this.text = text;
    }

    public String id() {
        return id;
    }

    public ResourceLocation icon() {
        return icon;
    }

    public String translationKey() {
        return "stat." + ModIdentity.MOD_ID + "." + id;
    }

    public String text(StatSheet sheet) {
        return text.apply(sheet);
    }
}
