package io.github.nimsolated.armsofanotherworld.hud;

import io.github.nimsolated.armsofanotherworld.classes.ClassAttachments;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAttachments;
import io.github.nimsolated.armsofanotherworld.framework.ability.CooldownTracker;
import io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState;
import io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Phase;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Reads a player's HUD state from the server's data. */
public final class HudStateBuilder {

    private HudStateBuilder() {
    }

    /** Null for a player who has never held a class weapon, who has nothing to show. */
    @Nullable
    public static HudState of(ServerPlayer player, long now) {
        ClassSwitchState<ResourceLocation> classState = player.getExistingDataOrNull(ClassAttachments.CLASS_STATE);
        if (classState == null) {
            return null;
        }
        Phase phase = classState.phase();
        long phaseEndsAt = 0;
        long phaseTotalTicks = 0;
        if (phase == Phase.ATTUNING || phase == Phase.INERT) {
            phaseEndsAt = now + classState.ticksRemaining(now);
            ClassSwitchState.Timings timings = ServerConfig.classSwitchTimings();
            phaseTotalTicks = phase == Phase.ATTUNING ? timings.attunementTicks() : timings.swapLockTicks();
        }

        Map<ResourceLocation, HudState.AbilityCooldown> cooldowns = new HashMap<>();
        CooldownTracker<ResourceLocation> tracker = player.getExistingDataOrNull(ReaperAttachments.ABILITY_COOLDOWNS);
        if (tracker != null) {
            tracker.entries().forEach((ability, readyAt) -> {
                if (readyAt > now) {
                    cooldowns.put(ability, new HudState.AbilityCooldown(readyAt, ReaperAbilities.cooldownTicks(ability)));
                }
            });
        }

        Optional<ResourceLocation> held = Optional.ofNullable(classState.heldClass());
        int level = MasteryService.levelOf(player, held.orElse(ModClasses.CRIMSON_REAPER));
        return new HudState(phase, held, phaseEndsAt, phaseTotalTicks, cooldowns, level, ServerConfig.verdictUnlockLevel());
    }
}
