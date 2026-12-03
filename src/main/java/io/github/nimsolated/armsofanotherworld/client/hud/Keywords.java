package io.github.nimsolated.armsofanotherworld.client.hud;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.framework.hud.KeywordSpans;
import io.github.nimsolated.armsofanotherworld.stats.DamageNumberKind;
import io.github.nimsolated.armsofanotherworld.stats.Stat;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * The colors of the words a tooltip highlights: each stat's name, the three damage types' names and every ability's name. The Weapon
 * stats are written in the Weapon Damage orange and the Otherworldly ones in the Otherworldly teal, as the damage numbers and the HUD
 * already do, and the abilities in the gold of a tooltip's title.
 */
public final class Keywords {

    private static final int WEAPON = DamageNumberKind.WEAPON.rgb();
    private static final int OTHERWORLDLY = DamageNumberKind.OTHERWORLDLY.rgb();
    private static final int HEALTH = 0xFF5555;
    private static final int CRITICAL = 0xFFD54A;
    private static final int OTHER = 0x8FD3FF;
    /** The gold an ability's name is written in, in its tooltip's title and wherever another text names it. */
    public static final int ABILITY_NAME = 0xFFD54A;
    /** The light gray a tooltip's text is written in, around its colored keywords. */
    public static final int DESCRIPTION = 0xAAAAAA;

    // The names are in the player's language, so the table is made again when the language changes.
    @Nullable
    private static String tableLanguage;
    private static Map<String, Integer> table = Map.of();

    private Keywords() {
    }

    public static int colorOf(Stat stat) {
        return switch (stat) {
            case WEAPON_POWER, WEAPON_RESISTANCE, WEAPON_PENETRATION, LIFE_STEAL -> WEAPON;
            case OTHERWORLDLY_POWER, OTHERWORLDLY_RESISTANCE, OTHERWORLDLY_PENETRATION, OTHERWORLDLY_VAMP -> OTHERWORLDLY;
            case HEALTH, HEALTH_REGENERATION -> HEALTH;
            case CRITICAL_CHANCE, CRITICAL_DAMAGE -> CRITICAL;
            case ATTACK_SPEED, COOLDOWN_REDUCTION, MOVEMENT_SPEED, JUMP_HEIGHT -> OTHER;
        };
    }

    /** The language key of a damage type's name, such as "Weapon Damage". */
    public static String damageKindKey(DamageNumberKind kind) {
        return "damage_kind." + ModIdentity.MOD_ID + "." + kind.name().toLowerCase(Locale.ROOT);
    }

    /**
     * A text in the player's language, read the way the game reads its own: a lone "%" ("it never reaches 100%") stays a percent
     * sign, where I18n.get's String.format would show "Format error" instead of the text.
     */
    public static String text(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }

    /** The text in {@code baseColor}, with every stat name, damage type name and ability name in it in its own color. */
    public static MutableComponent highlight(String text, int baseColor) {
        Map<String, Integer> colors = table();
        MutableComponent line = Component.empty();
        int at = 0;
        for (KeywordSpans.Span span : KeywordSpans.find(text, colors.keySet())) {
            if (span.start() > at) {
                line.append(Component.literal(text.substring(at, span.start())).withColor(baseColor));
            }
            line.append(Component.literal(span.keyword()).withColor(colors.get(span.keyword())));
            at = span.end();
        }
        if (at < text.length()) {
            line.append(Component.literal(text.substring(at)).withColor(baseColor));
        }
        return line;
    }

    // shortcut: a resource pack that renames a stat in the same language keeps the old name here until the language changes; rebuild on
    // resource reload if that ever matters.
    private static Map<String, Integer> table() {
        String language = Minecraft.getInstance().getLanguageManager().getSelected();
        if (!language.equals(tableLanguage)) {
            Map<String, Integer> colors = new HashMap<>();
            for (Stat stat : Stat.values()) {
                colors.put(I18n.get(stat.translationKey()), colorOf(stat));
            }
            for (DamageNumberKind kind : DamageNumberKind.values()) {
                colors.put(I18n.get(damageKindKey(kind)), kind.rgb());
            }
            for (ClassHudSlots.Slot slot : ClassHudSlots.ofEveryClass()) {
                colors.put(I18n.get(slot.nameKey()), ABILITY_NAME);
            }
            table = Map.copyOf(colors);
            tableLanguage = language;
        }
        return table;
    }
}
