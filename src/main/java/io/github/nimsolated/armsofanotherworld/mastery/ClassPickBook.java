package io.github.nimsolated.armsofanotherworld.mastery;

import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import java.util.List;
import java.util.Locale;
import net.minecraft.resources.ResourceLocation;

/**
 * What a class offers as mastery picks: the levels that have an A/B pick, and the level above them that enhances everything without a
 * pick. The texts are found by name, so a class only has to put its texts in the language file under the keys below. It also lists the
 * class's counters and the levels at which its weapon's look changes ({@code lookLevels}, see {@code MasteryLooks}).
 */
public record ClassPickBook(ResourceLocation classId, List<Integer> pickLevels, int capstoneLevel, List<String> counters, List<Integer> lookLevels) {

    /** A class with no counters. */
    public ClassPickBook(ResourceLocation classId, List<Integer> pickLevels, int capstoneLevel) {
        this(classId, pickLevels, capstoneLevel, List.of());
    }

    /** A class whose weapon has no mastery looks. */
    public ClassPickBook(ResourceLocation classId, List<Integer> pickLevels, int capstoneLevel, List<String> counters) {
        this(classId, pickLevels, capstoneLevel, counters, List.of());
    }

    public ClassPickBook {
        pickLevels = List.copyOf(pickLevels);
        counters = List.copyOf(counters);
        lookLevels = List.copyOf(lookLevels);
        if (pickLevels.isEmpty()) {
            throw new IllegalArgumentException("a class with a pick book has at least one pick level");
        }
        int previous = 0;
        for (int level : pickLevels) {
            if (level <= previous) {
                throw new IllegalArgumentException("the pick levels must be positive and in rising order: " + pickLevels);
            }
            previous = level;
        }
        if (capstoneLevel <= previous) {
            throw new IllegalArgumentException("the capstone level must come after the last pick level: " + capstoneLevel);
        }
    }

    private String base() {
        return "pick." + classId.getNamespace() + "." + classId.getPath();
    }

    /** The name of what this level's pick enhances, such as an ability. */
    public String targetKey(int level) {
        return base() + "." + level + ".target";
    }

    public String nameKey(int level, PickOption option) {
        return base() + "." + level + "." + option.name().toLowerCase(Locale.ROOT) + ".name";
    }

    public String descriptionKey(int level, PickOption option) {
        return base() + "." + level + "." + option.name().toLowerCase(Locale.ROOT) + ".description";
    }

    /** The line of the menu that shows this counter, such as a count of kills. */
    public String counterKey(String name) {
        return base() + ".counter." + name;
    }

    /** What the capstone level does for every ability. */
    public String capstoneKey() {
        return base() + "." + capstoneLevel + ".capstone";
    }

    /** What the capstone level does for one part of the class, such as one ability, named by its id's path. */
    public String capstoneKey(String part) {
        return capstoneKey() + "." + part;
    }
}
