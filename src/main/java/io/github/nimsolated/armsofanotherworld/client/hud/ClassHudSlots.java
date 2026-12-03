package io.github.nimsolated.armsofanotherworld.client.hud;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;

/** What each class's HUD slots show, left to right. One place per class, so a new class only adds a list here. */
public final class ClassHudSlots {

    public enum Kind {
        /** Has no key and no cooldown. Its slot shows a count. */
        PASSIVE,
        ABILITY,
        /** Drawn larger and locked until the unlock level. */
        ULTIMATE
    }

    /**
     * @param id the id its cooldown is kept under, and its icon is named after
     * @param icon the texture it is drawn with, at its own size
     * @param keyIndex which of the four ability keys casts it, or -1 for the passive
     */
    public record Slot(ResourceLocation id, ResourceLocation icon, Kind kind, int keyIndex) {

        /** The icon is named after the ability, in the mod's ability icon folder. */
        static Slot of(ResourceLocation id, Kind kind, int keyIndex) {
            ResourceLocation icon = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "textures/gui/ability/" + id.getPath() + ".png");
            return new Slot(id, icon, kind, keyIndex);
        }

        /** The language key of the ability's name, such as "Blood Siphon". */
        public String nameKey() {
            return "ability." + ModIdentity.MOD_ID + "." + id.getPath();
        }
    }

    private static final List<Slot> CRIMSON_REAPER = List.of(
            Slot.of(ReaperAbilities.DEEP_WOUNDS, Kind.PASSIVE, -1),
            Slot.of(ReaperAbilities.BLOOD_SIPHON, Kind.ABILITY, 0),
            Slot.of(ReaperAbilities.CRIMSON_PACT, Kind.ABILITY, 1),
            Slot.of(ReaperAbilities.CRIMSON_FLOWER, Kind.ABILITY, 2),
            Slot.of(ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD, Kind.ULTIMATE, 3));

    private ClassHudSlots() {
    }

    /** The slots of every class, for what they all share, such as the ability names the tooltips color. A new class adds its list. */
    static List<Slot> ofEveryClass() {
        return CRIMSON_REAPER;
    }

    /** The slots of a class from left to right, or null for a class with no HUD yet. */
    @Nullable
    public static List<Slot> of(ResourceLocation classId) {
        return ModClasses.CRIMSON_REAPER.equals(classId) ? CRIMSON_REAPER : null;
    }
}
