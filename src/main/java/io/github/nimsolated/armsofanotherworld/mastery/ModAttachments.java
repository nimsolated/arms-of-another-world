package io.github.nimsolated.armsofanotherworld.mastery;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModAttachments {

    public static final DeferredRegister<AttachmentType<?>> REGISTER =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ModIdentity.MOD_ID);

    /** Kept through death, and sent only to its owner: nobody else's client needs another player's mastery. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<MasteryData>> MASTERY =
            REGISTER.register("mastery", () -> AttachmentType.builder(() -> MasteryData.EMPTY)
                    .serialize(MasteryData.CODEC)
                    .copyOnDeath()
                    .sync((holder, receiver) -> holder == receiver, MasteryData.STREAM_CODEC)
                    .build());

    private ModAttachments() {
    }
}
