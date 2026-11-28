package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.framework.ability.CooldownTracker;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.stats.ModAttributes;
import io.github.nimsolated.armsofanotherworld.stats.ModDamageTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Ability 2: trades a share of the Reaper's current health for Otherworldly Power for a while. The Stabilized Pact pick makes it cool down
 * 6 seconds sooner and last 3 seconds longer, and the Pact of the Blade pick makes the bonus Weapon Power instead.
 */
public final class CrimsonPactCast {

    private static final long TICKS_PER_SECOND = 20;
    /** The id of the attribute modifier that carries the power, so the HUD can read how much it gives. */
    public static final ResourceLocation MODIFIER_ID = ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, "crimson_pact");

    private CrimsonPactCast() {
    }

    /** A cast that is still cooling down changes nothing and starts no new cooldown. */
    public static void cast(ServerPlayer reaper, long now) {
        CooldownTracker<ResourceLocation> cooldowns = reaper.getData(ReaperAttachments.ABILITY_COOLDOWNS);
        long remaining = cooldowns.remainingTicks(ReaperAbilities.CRIMSON_PACT, now);
        if (remaining > 0) {
            long seconds = (remaining + TICKS_PER_SECOND - 1) / TICKS_PER_SECOND;
            reaper.displayClientMessage(Component.translatable("message.armsofanotherworld.ability_cooldown",
                    Component.translatable("ability.armsofanotherworld.crimson_pact"), seconds), true);
            return;
        }

        // The level 10 enhancement: nothing is paid, and the bonus is what the cast costs at full health, whatever health the Reaper has.
        boolean costless = ReaperPicks.isCapstone(reaper);
        double lost = costless
                ? CrimsonPactMath.capstoneBonusHealth(reaper.getMaxHealth(), ServerConfig.crimsonPactHealthShare())
                : CrimsonPactMath.healthLost(reaper.getHealth(), reaper.getMaxHealth(), ServerConfig.crimsonPactHealthShare(), CrimsonPactMath.MIN_HEALTH_LEFT);
        double gained = CrimsonPactMath.powerGained(lost, ServerConfig.crimsonPactPowerPerHealthLost());

        // Pure Damage has no cause, so the Reaper earns no XP or kill credit from hurting themself. A creative player
        // takes nothing here but still gets the power, worked out from what the cast would have taken.
        if (!costless) {
            reaper.hurt(ModDamageTypes.source(reaper.serverLevel(), ModDamageTypes.PURE_DAMAGE), (float) lost);
        }

        // The power is an attribute modifier, so everything that reads that power sees it, including the snapshots that stacks and flowers
        // take while it lasts. The picks are read now: a reset while it runs does not change it.
        boolean stabilized = ReaperPicks.isPicked(reaper, ReaperPicks.PACT_LEVEL, PickOption.A);
        boolean ofTheBlade = ReaperPicks.isPicked(reaper, ReaperPicks.PACT_LEVEL, PickOption.B);
        removePower(reaper);
        AttributeInstance power = reaper.getAttribute(ofTheBlade ? ModAttributes.WEAPON_POWER : ModAttributes.OTHERWORLDLY_POWER);
        power.addTransientModifier(new AttributeModifier(MODIFIER_ID, gained, AttributeModifier.Operation.ADD_VALUE));
        PactBuff buff = PactBuff.startedAt(now, CrimsonPactMath.durationTicks(ServerConfig.crimsonPactDurationTicks(), stabilized));
        reaper.setData(ReaperAttachments.PACT_BUFF, buff);
        CrimsonPactSync.started(reaper, buff.expiresAt());

        reaper.setData(ReaperAttachments.ABILITY_COOLDOWNS,
                cooldowns.pruned(now).started(ReaperAbilities.CRIMSON_PACT, now, ReaperAbilities.cooldownTicks(reaper, ReaperAbilities.CRIMSON_PACT)));
    }

    /** Runs for every player every tick, so a player with no buff must cost next to nothing. */
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer reaper && reaper.hasData(ReaperAttachments.PACT_BUFF)) {
            tick(reaper, reaper.level().getGameTime());
        }
    }

    /** Ends the power when it has run out or the Reaper has died. */
    public static void tick(ServerPlayer reaper, long now) {
        PactBuff buff = reaper.getExistingDataOrNull(ReaperAttachments.PACT_BUFF);
        if (buff != null && (buff.expired(now) || !reaper.isAlive())) {
            endBuff(reaper);
        }
    }

    /** Takes the power away and tells the players near the Reaper that it is over. */
    public static void endBuff(ServerPlayer reaper) {
        removePower(reaper);
        reaper.removeData(ReaperAttachments.PACT_BUFF);
        CrimsonPactSync.ended(reaper);
    }

    /** The power sits on one of two attributes depending on the pick, so both are cleared, whichever carries it. */
    private static void removePower(ServerPlayer reaper) {
        reaper.getAttribute(ModAttributes.OTHERWORLDLY_POWER).removeModifier(MODIFIER_ID);
        reaper.getAttribute(ModAttributes.WEAPON_POWER).removeModifier(MODIFIER_ID);
    }
}
