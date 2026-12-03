package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.framework.hud.StatText;
import net.minecraft.resources.ResourceLocation;

/**
 * The numbers each of the Reaper's ability descriptions is filled with, in the order of the placeholders of its English text
 * ({@code ability.armsofanotherworld.<id>.description}). They come from the server config (which the server sends to each client)
 * and the ability's own constants, so a description never disagrees with what the ability does. The picks do not change them.
 */
public final class ReaperAbilityTexts {

    private static final double PERCENT = 100.0;
    private static final double TICKS_PER_SECOND = 20.0;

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

    /** A share as the number of its percent, without the sign, which the text has: 0.2 is "20". */
    private static String percent(double share) {
        return StatText.trimmed(share * PERCENT);
    }

    private static String seconds(long ticks) {
        return StatText.trimmed(ticks / TICKS_PER_SECOND);
    }
}
