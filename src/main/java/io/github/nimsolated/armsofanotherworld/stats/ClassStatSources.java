package io.github.nimsolated.armsofanotherworld.stats;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;

/** The stat source of each class, filled once as the mod starts. */
public final class ClassStatSources {

    private static final Map<ResourceLocation, ClassStatSource> SOURCES = new ConcurrentHashMap<>();

    private ClassStatSources() {
    }

    public static void register(ResourceLocation classId, ClassStatSource source) {
        if (SOURCES.putIfAbsent(classId, source) != null) {
            throw new IllegalStateException("a stat source is already registered for " + classId);
        }
    }

    public static Optional<ClassStatSource> of(ResourceLocation classId) {
        return Optional.ofNullable(SOURCES.get(classId));
    }
}
