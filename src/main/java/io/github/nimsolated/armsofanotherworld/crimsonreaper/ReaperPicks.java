package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.mastery.ClassPickBook;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryPickService;
import java.util.List;
import net.minecraft.world.entity.player.Player;

/**
 * The Crimson Reaper's mastery picks: Blood Siphon (1), Crimson Pact (5), Crimson Flower (6), Verdict of the Blood God (7), the attack
 * button (8) and Deep Wounds (9), and the level that enhances everything (10). The texts are in the language file under the book's keys.
 * Each ability asks {@link #isPicked} when it is used, and keeps the answer in whatever it starts, so a reset never changes what is running.
 */
public final class ReaperPicks {

    public static final int SIPHON_LEVEL = 1;
    public static final int PACT_LEVEL = 5;
    public static final int FLOWER_LEVEL = 6;
    public static final int VERDICT_LEVEL = 7;
    public static final int ATTACKS_LEVEL = 8;
    public static final int DEEP_WOUNDS_LEVEL = 9;
    public static final int CAPSTONE_LEVEL = 10;

    public static final ClassPickBook BOOK = new ClassPickBook(ModClasses.CRIMSON_REAPER,
            List.of(SIPHON_LEVEL, PACT_LEVEL, FLOWER_LEVEL, VERDICT_LEVEL, ATTACKS_LEVEL, DEEP_WOUNDS_LEVEL), CAPSTONE_LEVEL);

    private ReaperPicks() {
    }

    /** Whether this player has picked this option at this level and has the level for it. */
    public static boolean isPicked(Player player, int level, PickOption option) {
        return MasteryPickService.isPicked(player, ModClasses.CRIMSON_REAPER, level, option);
    }
}
