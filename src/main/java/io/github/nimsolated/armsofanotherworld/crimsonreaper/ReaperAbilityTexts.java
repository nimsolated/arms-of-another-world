package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.framework.hud.StatText;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/**
 * The numbers each of the Reaper's ability descriptions is filled with, in the order of the placeholders of its English text
 * ({@code ability.armsofanotherworld.<id>.description}). They come from the server config (which the server sends to each client)
 * and the ability's own constants, so a description never disagrees with what the ability does. The picks do not change them; what
 * a pick changes is a line of its own below the description ({@link #pickLines}).
 */
public final class ReaperAbilityTexts {

    private static final double PERCENT = 100.0;
    private static final double TICKS_PER_SECOND = 20.0;
    private static final String CAPSTONE_NAME_KEY = "tooltip." + ModIdentity.MOD_ID + ".capstone";
    /** The mastery level whose pick changes each ability. The attack button's level (8) changes none of them. */
    private static final Map<ResourceLocation, Integer> PICK_LEVELS = Map.of(ReaperAbilities.BLOOD_SIPHON, ReaperPicks.SIPHON_LEVEL,
            ReaperAbilities.CRIMSON_PACT, ReaperPicks.PACT_LEVEL, ReaperAbilities.CRIMSON_FLOWER, ReaperPicks.FLOWER_LEVEL,
            ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD, ReaperPicks.VERDICT_LEVEL, ReaperAbilities.DEEP_WOUNDS, ReaperPicks.DEEP_WOUNDS_LEVEL);

    /** A line a pick or the capstone level adds below an ability's description: the name it starts with, and its text's language key. */
    public record PickLine(Component name, String textKey) {
    }

    private ReaperAbilityTexts() {
    }

    /** The texts of the numbers for an ability, empty for an id that is not one of the Reaper's. */
    public static String[] args(ResourceLocation ability, int masteryLevel) {
        if (ReaperAbilities.DEEP_WOUNDS.equals(ability)) {
            return new String[] {String.valueOf(DeepWoundsStacks.MAX_STACKS), percent(DeepWoundsMath.BASE_SHARE),
                    percent(DeepWoundsMath.SHARE_PER_LEVEL), seconds(DeepWoundsStacks.DURATION_TICKS)};
        }
        if (ReaperAbilities.BLOOD_SIPHON.equals(ability)) {
            // One drain a second, so the link lasts as many seconds as it drains.
            return new String[] {StatText.trimmed(ServerConfig.bloodSiphonCastRangeBlocks()), StatText.trimmed(BloodSiphon.totalHealth(masteryLevel)),
                    String.valueOf(BloodSiphon.BASE_INSTANCES), StatText.trimmed(ServerConfig.bloodSiphonBreakDistanceBlocks())};
        }
        if (ReaperAbilities.CRIMSON_PACT.equals(ability)) {
            return new String[] {percent(ServerConfig.crimsonPactHealthShare()), percent(ServerConfig.crimsonPactPowerPerHealthLost()),
                    seconds(ServerConfig.crimsonPactDurationTicks())};
        }
        if (ReaperAbilities.CRIMSON_FLOWER.equals(ability)) {
            return new String[] {StatText.trimmed(ServerConfig.crimsonFlowerCastRangeBlocks()), seconds(ServerConfig.crimsonFlowerFuseTicks()),
                    percent(ServerConfig.crimsonFlowerDamageShare()), StatText.trimmed(ServerConfig.crimsonFlowerBurstRadiusBlocks())};
        }
        if (ReaperAbilities.VERDICT_OF_THE_BLOOD_GOD.equals(ability)) {
            return new String[] {StatText.trimmed(ServerConfig.verdictCastRangeBlocks()), seconds(ServerConfig.verdictDelayTicks()),
                    percent(ServerConfig.verdictOpShare()), percent(ServerConfig.verdictMissingHealthShare())};
        }
        return new String[0];
    }

    /**
     * The lines of what changes this ability for this player: the pick they have at its level (green, as the mastery menu shows a
     * chosen pick), then the capstone level's part for it (gold). Empty for an id that is not one of the Reaper's, or before either.
     */
    public static List<PickLine> pickLines(ResourceLocation ability, Player player) {
        Integer level = PICK_LEVELS.get(ability);
        if (level == null) {
            return List.of();
        }
        List<PickLine> lines = new ArrayList<>();
        for (PickOption option : PickOption.values()) {
            if (ReaperPicks.isPicked(player, level, option)) {
                lines.add(new PickLine(Component.translatable(ReaperPicks.BOOK.nameKey(level, option)).withStyle(ChatFormatting.GREEN),
                        ReaperPicks.BOOK.descriptionKey(level, option)));
            }
        }
        if (ReaperPicks.isCapstone(player)) {
            lines.add(new PickLine(Component.translatable(CAPSTONE_NAME_KEY, ReaperPicks.CAPSTONE_LEVEL).withStyle(ChatFormatting.GOLD),
                    ReaperPicks.BOOK.capstoneKey(ability.getPath())));
        }
        return lines;
    }

    /** A share as the number of its percent, without the sign, which the text has: 0.2 is "20". */
    private static String percent(double share) {
        return StatText.trimmed(share * PERCENT);
    }

    private static String seconds(long ticks) {
        return StatText.trimmed(ticks / TICKS_PER_SECOND);
    }
}
