package io.github.nimsolated.armsofanotherworld.mastery;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;

/** The pick book of each class, filled once as the mod starts, on the client as well as the server (the menu draws from it). */
public final class PickBooks {

    private static final Map<ResourceLocation, ClassPickBook> BOOKS = new ConcurrentHashMap<>();

    private PickBooks() {
    }

    public static void register(ClassPickBook book) {
        if (BOOKS.putIfAbsent(book.classId(), book) != null) {
            throw new IllegalStateException("a pick book is already registered for " + book.classId());
        }
    }

    public static Collection<ClassPickBook> all() {
        return BOOKS.values();
    }

    public static Optional<ClassPickBook> of(ResourceLocation classId) {
        return Optional.ofNullable(BOOKS.get(classId));
    }
}
