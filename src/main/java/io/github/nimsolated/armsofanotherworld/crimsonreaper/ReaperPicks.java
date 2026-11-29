package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.mastery.ClassPickBook;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryPickService;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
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

    /** The Verdict's kills, a permanent counter of the class (see the capstone of the Verdict). */
    public static final String COUNTER_VERDICT_KILLS = "verdict_kills";
    /** The ids of what the capstone puts on the Reaper: the power boost of Deep Wounds, and the resistance of the Crimson Flower. */
    public static final ResourceLocation DEEP_WOUNDS_POWER_ID = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "deep_wounds_max_stacks");
    public static final ResourceLocation FLOWER_GUARD_ID = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "crimson_flower_guard");

    public static final ClassPickBook BOOK = new ClassPickBook(ModClasses.CRIMSON_REAPER,
            List.of(SIPHON_LEVEL, PACT_LEVEL, FLOWER_LEVEL, VERDICT_LEVEL, ATTACKS_LEVEL, DEEP_WOUNDS_LEVEL), CAPSTONE_LEVEL, List.of(COUNTER_VERDICT_KILLS),
            // The scythe's look changes at level 8 (thorns and a glowing edge) and at level 10 (a longer, jagged blade and the sigil halo).
            List.of(ATTACKS_LEVEL, CAPSTONE_LEVEL));

    private ReaperPicks() {
    }

    /** Whether the player has the level that enhances every ability (level 10, which has no pick). It is read when an ability is cast or a stack applied, like a pick. */
    public static boolean isCapstone(Player player) {
        // Read the way the unlock check reads it, so a test player whose mastery cannot be stored is counted too.
        return player instanceof ServerPlayer serverPlayer
                ? ReaperAbilities.masteryLevelOf(serverPlayer) >= CAPSTONE_LEVEL
                : MasteryService.levelOf(player, ModClasses.CRIMSON_REAPER) >= CAPSTONE_LEVEL;
    }

    /** Whether this player has picked this option at this level and has the level for it. */
    public static boolean isPicked(Player player, int level, PickOption option) {
        return MasteryPickService.isPicked(player, ModClasses.CRIMSON_REAPER, level, option);
    }
}
