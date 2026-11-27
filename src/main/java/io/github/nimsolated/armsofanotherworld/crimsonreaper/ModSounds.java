package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import io.github.nimsolated.armsofanotherworld.ModIdentity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModSounds {

    public static final DeferredRegister<SoundEvent> REGISTER = DeferredRegister.create(Registries.SOUND_EVENT, ModIdentity.MOD_ID);

    /** A low wet whoosh for each hit of the combo. sounds.json picks one of three variants each time. */
    public static final DeferredHolder<SoundEvent, SoundEvent> REAPER_SWING = register("reaper_swing");
    /** The deeper, longer spinning sweep of the charged attack, ending in a heavy wet thud. */
    public static final DeferredHolder<SoundEvent, SoundEvent> REAPER_REAP = register("reaper_reap");

    /** A short wet slice when Deep Wounds stacks are put on a target. */
    public static final DeferredHolder<SoundEvent, SoundEvent> DEEP_WOUNDS_APPLY = register("deep_wounds_apply");
    /** Two drops, for each bleed tick. */
    public static final DeferredHolder<SoundEvent, SoundEvent> DEEP_WOUNDS_TICK = register("deep_wounds_tick");

    private ModSounds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return REGISTER.register(name, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, name)));
    }
}
