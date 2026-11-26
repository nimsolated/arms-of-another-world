package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.framework.combat.AttackHold;
import io.github.nimsolated.armsofanotherworld.framework.combat.ComboTracker;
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

    /** On whatever is bleeding. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<DeepWoundsStacks>> DEEP_WOUNDS =
            REGISTER.register("deep_wounds", () -> AttachmentType.builder(() -> DeepWoundsStacks.EMPTY).build());

    private ReaperAttachments() {
    }
}
