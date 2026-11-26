package io.github.nimsolated.armsofanotherworld.client.hud;

import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;

/** What each class's HUD slots show. One place per class, so a new class only adds a list here. */
final class ClassHudSlots {

    /**
     * @param ability the id its cooldown is kept under
     * @param nameKey the translation key of its name
     * @param initial the letter drawn as its placeholder icon
     * @param color the ARGB color of that placeholder icon
     * @param ultimate whether it is drawn larger and locked until the unlock level
     */
    record Slot(ResourceLocation ability, String nameKey, String initial, int color, boolean ultimate) {
    }

    private static final List<Slot> CRIMSON_REAPER = List.of(
            new Slot(ReaperAbilities.BLOOD_SIPHON, "ability.armsofanotherworld.blood_siphon", "S", 0xFF9B1C31, false),
            new Slot(ReaperAbilities.CRIMSON_PACT, "ability.armsofanotherworld.crimson_pact", "P", 0xFF6E1D6B, false),
            new Slot(ReaperAbilities.CRIMSON_FLOWER, "ability.armsofanotherworld.crimson_flower", "F", 0xFFD6546C, false),
            new Slot(ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD, "ability.armsofanotherworld.verdict_of_the_blood_god", "V", 0xFF3B0A14, true));

    private ClassHudSlots() {
    }

    /** The four slots of a class in key order, or null for a class with no HUD yet. */
    @Nullable
    static List<Slot> of(ResourceLocation classId) {
        return ModClasses.CRIMSON_REAPER.equals(classId) ? CRIMSON_REAPER : null;
    }
}
