package io.github.nimsolated.armsofanotherworld.classes;

import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState;
import io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Phase;
import io.github.nimsolated.armsofanotherworld.framework.switching.ClassSwitchState.Timings;
import java.util.Objects;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Connects the class state machine to the weapon a player holds. Server side. */
public final class ClassSwitching {

    private static final int TICKS_PER_SECOND = 20;

    private ClassSwitching() {
    }

    /** The class of the weapon in the main hand, or null. The off-hand never gives a class. */
    public static ResourceLocation heldClass(Player player) {
        return player.getMainHandItem().getItem() instanceof ClassWeaponItem weapon ? weapon.classId() : null;
    }

    /** The class whose abilities can be used right now, or null while attuning, locked or holding no class weapon. */
    public static ResourceLocation activeClass(Player player) {
        ClassSwitchState<ResourceLocation> state = player.getExistingDataOrNull(ClassAttachments.CLASS_STATE);
        return state == null ? null : state.activeClass();
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            update(player, player.level().getGameTime(), ServerConfig.classSwitchTimings());
        }
    }

    /** Advances a player's class state to {@code now} and says so on the action bar when it changed. */
    public static Phase update(ServerPlayer player, long now, Timings timings) {
        ResourceLocation held = heldClass(player);
        // A player who never held a class weapon gets no state object at all, which keeps the common tick free.
        ClassSwitchState<ResourceLocation> state = held == null
                ? player.getExistingDataOrNull(ClassAttachments.CLASS_STATE)
                : player.getData(ClassAttachments.CLASS_STATE);
        if (state == null) {
            return Phase.NEUTRAL;
        }

        Phase phaseBefore = state.phase();
        ResourceLocation heldBefore = state.heldClass();
        Phase phaseAfter = state.update(held, now, timings);
        if (phaseAfter != phaseBefore || !Objects.equals(heldBefore, state.heldClass())) {
            announce(player, state, now);
        }
        return phaseAfter;
    }

    private static void announce(ServerPlayer player, ClassSwitchState<ResourceLocation> state, long now) {
        ResourceLocation held = state.heldClass();
        long seconds = (state.ticksRemaining(now) + TICKS_PER_SECOND - 1) / TICKS_PER_SECOND;
        Component message = switch (state.phase()) {
            case ATTUNING -> Component.translatable("message.armsofanotherworld.class_attuning", ModClasses.nameOf(held), seconds);
            case ACTIVE -> Component.translatable("message.armsofanotherworld.class_ready", ModClasses.nameOf(held));
            case INERT -> Component.translatable("message.armsofanotherworld.class_locked", ModClasses.nameOf(held), seconds);
            case NEUTRAL -> null;
        };
        if (message != null) {
            player.displayClientMessage(message, true);
        }
    }
}
