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

    /** The link of Blood Siphon opening: a suction that swells and ends in a gulp. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOD_SIPHON_CAST = register("blood_siphon_cast");
    /** One drain landing on the target. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOD_SIPHON_DRAIN = register("blood_siphon_drain");
    /** The health coming back to the Reaper from a drain. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOD_SIPHON_HEAL = register("blood_siphon_heal");
    /** The link snapping, whether it ran out or broke. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOD_SIPHON_END = register("blood_siphon_end");

    /** Crimson Pact being cast: a double heartbeat and a wet squelch as the health is paid. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CRIMSON_PACT_CAST = register("crimson_pact_cast");
    /** The power of Crimson Pact running out: a soft falling exhale. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CRIMSON_PACT_END = register("crimson_pact_end");

    private ModSounds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return REGISTER.register(name, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(ModIdentity.MOD_ID, name)));
    }
}
