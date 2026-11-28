package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.nimsolated.armsofanotherworld.framework.ability.CooldownTracker;
import io.github.nimsolated.armsofanotherworld.mastery.MasteryPickService;
import java.util.Collection;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /armsofanotherworld cooldowns refresh [players]}, for operators (permission level 2): clears every ability cooldown, the
 * charged attack's cooldown and the wait before the mastery picks can be reset again, of the players given, or of the player who runs it
 * when none is given. Their picks stay.
 */
public final class CooldownCommand {

    private static final int OPERATOR_PERMISSION_LEVEL = 2;

    private CooldownCommand() {
    }

    public static void register(RegisterCommandsEvent event) {
        registerOn(event.getDispatcher());
    }

    /** Takes the dispatcher itself so that a test can register this command alone, without the other commands that share its first word. */
    public static void registerOn(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("armsofanotherworld")
                .requires(source -> source.hasPermission(OPERATOR_PERMISSION_LEVEL))
                .then(Commands.literal("cooldowns")
                        .requires(source -> source.hasPermission(OPERATOR_PERMISSION_LEVEL))
                        .then(Commands.literal("refresh")
                                .executes(context -> refresh(context, List.of(context.getSource().getPlayerOrException())))
                                .then(Commands.argument("players", EntityArgument.players())
                                        .executes(context -> refresh(context, EntityArgument.getPlayers(context, "players")))))));
    }

    /** Clears every cooldown of the player: the abilities', the charged attack's and the wait before the picks can be reset. */
    public static void refresh(ServerPlayer player) {
        player.setData(ReaperAttachments.ABILITY_COOLDOWNS, CooldownTracker.<ResourceLocation>empty());
        player.getData(ReaperAttachments.ATTACK_HOLD).clearChargedCooldown();
        MasteryPickService.clearRespecCooldowns(player);
    }

    private static int refresh(CommandContext<CommandSourceStack> context, Collection<ServerPlayer> players) throws CommandSyntaxException {
        players.forEach(CooldownCommand::refresh);
        if (players.size() == 1) {
            context.getSource().sendSuccess(() -> Component.translatable("commands.armsofanotherworld.cooldowns.refresh.single",
                    players.iterator().next().getDisplayName()), true);
        } else {
            context.getSource().sendSuccess(() -> Component.translatable("commands.armsofanotherworld.cooldowns.refresh.multiple", players.size()), true);
        }
        return players.size();
    }
}
