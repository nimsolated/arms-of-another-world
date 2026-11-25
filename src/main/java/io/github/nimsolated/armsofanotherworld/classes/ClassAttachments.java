package io.github.nimsolated.armsofanotherworld.classes;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ClassAttachments {

    public static final DeferredRegister<AttachmentType<?>> REGISTER =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ModIdentity.MOD_ID);

    /**
     * Neither saved nor copied on death, so logging out or dying clears the attunement and the lock, as the design
     * document says a death must.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ClassSwitchState<ResourceLocation>>> CLASS_STATE =
            REGISTER.register("class_state", () -> AttachmentType.builder(ClassSwitchState<ResourceLocation>::new).build());

    private ClassAttachments() {
    }
}
