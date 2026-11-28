package io.github.nimsolated.armsofanotherworld.stats;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** What the stat helpers keep on a player. None of it is saved or copied: a boost is over by the time anyone logs out, and a death clears it. */
public final class StatAttachments {

    public static final DeferredRegister<AttachmentType<?>> REGISTER =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ModIdentity.MOD_ID);

    /** The named factors that multiply a player's power, see {@link PowerMultipliers}. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Map<ResourceLocation, Double>>> POWER_MULTIPLIERS =
            REGISTER.register("power_multipliers", () -> AttachmentType.<Map<ResourceLocation, Double>>builder(() -> Map.of()).build());

    /** The timed attribute boosts a player has, see {@link TimedAttributeBoosts}. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Map<ResourceLocation, TimedAttributeBoosts.Boost>>> TIMED_BOOSTS =
            REGISTER.register("timed_boosts", () -> AttachmentType.<Map<ResourceLocation, TimedAttributeBoosts.Boost>>builder(() -> Map.of()).build());

    private StatAttachments() {
    }
}
