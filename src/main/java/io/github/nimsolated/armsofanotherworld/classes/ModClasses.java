package io.github.nimsolated.armsofanotherworld.classes;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** The ids of the classes. This is only a list of ids, which mastery is stored under, not a registry. */
public final class ModClasses {

    public static final ResourceLocation CRIMSON_REAPER =
            ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "crimson_reaper");

    public static final List<ResourceLocation> ALL = List.of(CRIMSON_REAPER);

    private ModClasses() {
    }

    public static boolean isKnown(ResourceLocation classId) {
        return ALL.contains(classId);
    }

    public static Component nameOf(ResourceLocation classId) {
        return Component.translatable("class." + classId.getNamespace() + "." + classId.getPath());
    }
}
