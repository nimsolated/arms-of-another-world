package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import com.mojang.serialization.Codec;
import io.github.nimsolated.armsofanotherworld.framework.ability.CooldownTracker;
import io.github.nimsolated.armsofanotherworld.framework.combat.AttackHold;
import io.github.nimsolated.armsofanotherworld.framework.combat.ComboTracker;
import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Neither is saved or copied: a combo and a bleed are over by the time anyone logs out, and a death clears both. */
public final class ReaperAttachments {

    public static final DeferredRegister<AttachmentType<?>> REGISTER =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ModIdentity.MOD_ID);

    /** On the Reaper: where they are in the three-hit string. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ComboTracker>> COMBO =
            REGISTER.register("combo", () -> AttachmentType.builder(() -> new ComboTracker(ReaperCombat.HITS_IN_STRING)).build());

    /** On the Reaper: the attack button's press, for telling a tap from a charge. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<AttackHold>> ATTACK_HOLD =
            REGISTER.register("attack_hold", () -> AttachmentType.builder(AttackHold::new).build());

    /** On the Reaper: the dash that comes before a charged attack's sweep, while it runs. Gone with a logout or a death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ReapDash>> REAP_DASH =
            REGISTER.register("reap_dash", () -> AttachmentType.<ReapDash>builder(() -> null).build());

    public static final Codec<CooldownTracker<ResourceLocation>> COOLDOWNS_CODEC =
            Codec.unboundedMap(ResourceLocation.CODEC, Codec.LONG).xmap(CooldownTracker::new, CooldownTracker::entries);

    /**
     * Kept through logout and death, so neither resets a cooldown. Ready-at ticks of the world's clock keep running while
     * the player is away, because the clock only moves while the world is loaded and ticking.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CooldownTracker<ResourceLocation>>> ABILITY_COOLDOWNS =
            REGISTER.register("ability_cooldowns", () -> AttachmentType.builder(() -> CooldownTracker.<ResourceLocation>empty())
                    .serialize(COOLDOWNS_CODEC, tracker -> !tracker.entries().isEmpty())
                    .copyOnDeath()
                    .build());

    /** On the Reaper: the Blood Siphon that is draining someone, if any. Gone with a logout or a death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SiphonLink>> SIPHON_LINK =
            REGISTER.register("siphon_link", () -> AttachmentType.<SiphonLink>builder(() -> null).build());

    /** On the Reaper: the Crimson Pact that is running, if any. Gone with a logout or a death, like the power it gave. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<PactBuff>> PACT_BUFF =
            REGISTER.register("pact_buff", () -> AttachmentType.<PactBuff>builder(() -> null).build());

    /** On the Reaper: the ids of the targets that have their maximum Deep Wounds stacks, for the level 10 boost of power. Gone with a logout or a death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Set<UUID>>> CAPPED_TARGETS =
            REGISTER.register("capped_targets", () -> AttachmentType.<Set<UUID>>builder(() -> Set.of()).build());

    /** On whatever is bleeding. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<DeepWoundsStacks>> DEEP_WOUNDS =
            REGISTER.register("deep_wounds", () -> AttachmentType.builder(() -> DeepWoundsStacks.EMPTY).build());

    private ReaperAttachments() {
    }
}
