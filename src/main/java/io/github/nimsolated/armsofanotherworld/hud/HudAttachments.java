package io.github.nimsolated.armsofanotherworld.hud;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class HudAttachments {

    public static final DeferredRegister<AttachmentType<?>> REGISTER =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ModIdentity.MOD_ID);

    /** What the client was last told, so the next tick sends nothing unless it changed. Not saved, so a relog sends it again. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<HudState>> LAST_SENT =
            REGISTER.register("last_hud_state", () -> AttachmentType.<HudState>builder(() -> null).build());

    private HudAttachments() {
    }
}
