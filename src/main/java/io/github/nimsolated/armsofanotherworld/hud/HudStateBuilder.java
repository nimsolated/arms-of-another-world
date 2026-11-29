package io.github.nimsolated.armsofanotherworld.hud;

import io.github.nimsolated.armsofanotherworld.classes.ClassAttachments;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.CrimsonPactCast;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.PactBuff;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAbilities;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperAttachments;
import io.github.nimsolated.armsofanotherworld.crimsonreaper.ReaperPicks;
import io.github.nimsolated.armsofanotherworld.framework.ability.CooldownTracker;
import io.github.nimsolated.armsofanotherworld.framework.mastery.MasteryProgress;
import io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState;
import io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Phase;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryService;
import io.github.nimsolated.armsofanotherworld.stats.ModAttributes;
import io.github.nimsolated.armsofanotherworld.stats.StatAttachments;
import io.github.nimsolated.armsofanotherworld.stats.TimedAttributeBoosts;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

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
        if (phase == Phase.ATTUNING) {
            phaseEndsAt = now + classState.ticksRemaining(now);
            phaseTotalTicks = ServerConfig.classSwitchTimings().attunementTicks();
        }

        Map<ResourceLocation, HudState.AbilityCooldown> cooldowns = new HashMap<>();
        CooldownTracker<ResourceLocation> tracker = player.getExistingDataOrNull(ReaperAttachments.ABILITY_COOLDOWNS);
        if (tracker != null) {
            HudState lastSent = player.getExistingDataOrNull(HudAttachments.LAST_SENT);
            tracker.entries().forEach((ability, readyAt) -> {
                if (readyAt > now) {
                    HudState.AbilityCooldown sent = lastSent == null ? null : lastSent.cooldowns().get(ability);
                    // The same cooldown keeps the length it was sent with: "what is left" below changes every tick, and the state with it.
                    long totalTicks = sent != null && sent.readyAt() == readyAt ? sent.totalTicks()
                            // Never less than what is left, so the sweep cannot start over full if the picks changed since the cast.
                            : Math.max(ReaperAbilities.cooldownTicks(player, ability), readyAt - now);
                    cooldowns.put(ability, new HudState.AbilityCooldown(readyAt, totalTicks));
                }
            });
        }

        Optional<ResourceLocation> held = Optional.ofNullable(classState.heldClass());
        ResourceLocation shownClass = held.orElse(ModClasses.CRIMSON_REAPER);
        int level = MasteryService.levelOf(player, shownClass);
        int xpPermille = MasteryProgress.permille(ServerConfig.masteryCurve(), MasteryService.xpOf(player, shownClass));

        long pactEndsAt = 0;
        long pactTotalTicks = 0;
        int pactPower = 0;
        boolean pactWeaponPower = false;
        PactBuff pact = player.getExistingDataOrNull(ReaperAttachments.PACT_BUFF);
        // The power sits on one of two attributes depending on the pick.
        AttributeModifier weaponModifier = player.getAttribute(ModAttributes.WEAPON_POWER).getModifier(CrimsonPactCast.MODIFIER_ID);
        AttributeModifier pactModifier = weaponModifier != null ? weaponModifier
                : player.getAttribute(ModAttributes.OTHERWORLDLY_POWER).getModifier(CrimsonPactCast.MODIFIER_ID);
        if (pact != null && pact.expiresAt() > now && pactModifier != null) {
            pactEndsAt = pact.expiresAt();
            pactTotalTicks = pact.totalTicks();
            pactPower = (int) Math.round(pactModifier.amount());
            pactWeaponPower = weaponModifier != null;
        }

        long guardEndsAt = 0;
        int guardResistance = 0;
        Map<ResourceLocation, TimedAttributeBoosts.Boost> boosts = player.getExistingDataOrNull(StatAttachments.TIMED_BOOSTS);
        TimedAttributeBoosts.Boost guard = boosts == null ? null : boosts.get(ReaperPicks.FLOWER_GUARD_ID);
        if (guard != null && guard.expiresAt() > now) {
            guardEndsAt = guard.expiresAt();
            guardResistance = (int) Math.round(guard.amounts().getOrDefault(ModAttributes.WEAPON_RESISTANCE, 0.0));
        }
        return new HudState(phase, held, phaseEndsAt, phaseTotalTicks, cooldowns, level, ReaperAbilities.unlockLevels(), pactEndsAt,
                pactTotalTicks, pactPower, pactWeaponPower, guardEndsAt, guardResistance, xpPermille);
    }
}
