package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.mastery.ClassPickBook;
import java.util.List;

/**
 * The Crimson Reaper's mastery picks: Blood Siphon (1), Crimson Pact (5), Crimson Flower (6), Verdict of the Blood God (7), the attack
 * button (8) and Deep Wounds (9), and the level that enhances everything (10). The texts are in the language file under the book's keys.
 */
public final class ReaperPicks {

    public static final ClassPickBook BOOK = new ClassPickBook(ModClasses.CRIMSON_REAPER, List.of(1, 5, 6, 7, 8, 9), 10);

    private ReaperPicks() {
    }
}
