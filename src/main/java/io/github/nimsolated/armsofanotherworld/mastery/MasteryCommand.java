package io.github.nimsolated.armsofanotherworld.mastery;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /armsofanotherworld mastery <player> <class> get | add <xp> | set <xp>}, for operators. It is how mastery is
 * given, reset and checked by hand until play awards it.
 */
public final class MasteryCommand {

    private static final int OPERATOR_PERMISSION_LEVEL = 2;
    /** Far above the experience of the top level, and it keeps a typed 1e999 from parsing as infinity. */
    private static final double MAX_XP_ARGUMENT = 1e15;

    private static final int MAX_PICK_LEVEL_ARGUMENT = 1000;

    private MasteryCommand() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("armsofanotherworld")
                .requires(source -> source.hasPermission(OPERATOR_PERMISSION_LEVEL))
                .then(Commands.literal("mastery")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("class", ResourceLocationArgument.id())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggestResource(ModClasses.ALL, builder))
                                        .then(Commands.literal("get").executes(MasteryCommand::get))
                                        .then(Commands.literal("add")
                                                .then(Commands.argument("xp", DoubleArgumentType.doubleArg(0, MAX_XP_ARGUMENT))
                                                        .executes(context -> change(context, true))))
                                        .then(Commands.literal("set")
                                                .then(Commands.argument("xp", DoubleArgumentType.doubleArg(0, MAX_XP_ARGUMENT))
                                                        .executes(context -> change(context, false))))
                                        .then(Commands.literal("pick")
                                                .then(Commands.argument("level", IntegerArgumentType.integer(1, MAX_PICK_LEVEL_ARGUMENT))
                                                        .then(Commands.literal("a").executes(context -> pick(context, PickOption.A)))
                                                        .then(Commands.literal("b").executes(context -> pick(context, PickOption.B)))))
                                        .then(Commands.literal("respec").executes(MasteryCommand::respec))))));
    }

    private static ResourceLocation knownClass(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ResourceLocation classId = ResourceLocationArgument.getId(context, "class");
        if (!ModClasses.isKnown(classId)) {
            throw new SimpleCommandExceptionType(
                    Component.translatable("commands.armsofanotherworld.mastery.unknown_class", classId.toString())).create();
        }
        return classId;
    }

    private static int get(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "player");
        ResourceLocation classId = knownClass(context);
        int level = MasteryService.levelOf(player, classId);
        context.getSource().sendSuccess(() -> Component.translatable("commands.armsofanotherworld.mastery.get",
                player.getDisplayName(), formatXp(MasteryService.xpOf(player, classId)), ModClasses.nameOf(classId), level), false);
        return level;
    }

    private static int change(CommandContext<CommandSourceStack> context, boolean add) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "player");
        ResourceLocation classId = knownClass(context);
        double xp = DoubleArgumentType.getDouble(context, "xp");

        MasteryService.LevelChange change = add
                ? MasteryService.addXp(player, classId, xp)
                : MasteryService.setXp(player, classId, xp);
        String key = add ? "commands.armsofanotherworld.mastery.add" : "commands.armsofanotherworld.mastery.set";
        context.getSource().sendSuccess(() -> Component.translatable(key, formatXp(xp), player.getDisplayName(),
                ModClasses.nameOf(classId), change.after()), true);
        return change.after();
    }

    /** Picks with the same rules as the menu (a level the player has reached, once per level). */
    private static int pick(CommandContext<CommandSourceStack> context, PickOption option) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "player");
        ResourceLocation classId = knownClass(context);
        int level = IntegerArgumentType.getInteger(context, "level");
        MasteryPickService.PickOutcome outcome = MasteryPickService.pick(player, classId, level, option);
        if (outcome != MasteryPickService.PickOutcome.PICKED) {
            throw new SimpleCommandExceptionType(Component.translatable("message.armsofanotherworld.pick_refused." + outcome.key(), level)).create();
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.armsofanotherworld.mastery.pick", option.name(), level,
                ModClasses.nameOf(classId), player.getDisplayName()), true);
        return level;
    }

    /** Resets the picks of the class and ends the respec cooldown, so an operator can set picks up again at once. */
    private static int respec(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "player");
        ResourceLocation classId = knownClass(context);
        if (!MasteryPickService.forceRespec(player, classId)) {
            throw new SimpleCommandExceptionType(Component.translatable("message.armsofanotherworld.respec_refused.nothing_to_reset")).create();
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.armsofanotherworld.mastery.respec",
                ModClasses.nameOf(classId), player.getDisplayName()), true);
        return 1;
    }

    private static String formatXp(double xp) {
        return String.format(Locale.ROOT, "%.2f", xp);
    }
}
