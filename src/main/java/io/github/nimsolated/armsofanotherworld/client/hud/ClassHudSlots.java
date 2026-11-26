package io.github.nimsolated.armsofanotherworld.client.hud;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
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
     * @param icon the texture it is drawn with, sized to fit its slot exactly
     * @param ultimate whether it is drawn larger and locked until the unlock level
     */
    record Slot(ResourceLocation ability, String nameKey, ResourceLocation icon, boolean ultimate) {

        /** The icon is named after the ability, in the mod's ability icon folder. */
        static Slot of(ResourceLocation ability, String nameKey, boolean ultimate) {
            ResourceLocation icon = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "textures/gui/ability/" + ability.getPath() + ".png");
            return new Slot(ability, nameKey, icon, ultimate);
        }
    }

    private static final List<Slot> CRIMSON_REAPER = List.of(
            Slot.of(ReaperAbilities.BLOOD_SIPHON, "ability.armsofanotherworld.blood_siphon", false),
            Slot.of(ReaperAbilities.CRIMSON_PACT, "ability.armsofanotherworld.crimson_pact", false),
            Slot.of(ReaperAbilities.CRIMSON_FLOWER, "ability.armsofanotherworld.crimson_flower", false),
            Slot.of(ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD, "ability.armsofanotherworld.verdict_of_the_blood_god", true));

    private ClassHudSlots() {
    }

    /** The four slots of a class in key order, or null for a class with no HUD yet. */
    @Nullable
    static List<Slot> of(ResourceLocation classId) {
        return ModClasses.CRIMSON_REAPER.equals(classId) ? CRIMSON_REAPER : null;
    }
}
