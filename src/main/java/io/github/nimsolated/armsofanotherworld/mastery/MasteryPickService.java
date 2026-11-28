package io.github.nimsolated.armsofanotherworld.mastery;

import io.github.nimsolated.armsofanotherworld.classes.ModClasses;
import io.github.nimsolated.armsofanotherworld.config.ServerConfig;
import io.github.nimsolated.armsofanotherworld.framework.mastery.MasteryPicks;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickOption;
import io.github.nimsolated.armsofanotherworld.framework.mastery.PickRules;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Reads and changes a player's mastery picks. Server side only for changes: the data is synced to the player's client by the attachment.
 * It knows no class by name, only the pick books the classes registered.
 */
public final class MasteryPickService {

    public enum PickOutcome {
        PICKED,
        UNKNOWN_CLASS,
        NOT_A_PICK_LEVEL,
        LEVEL_NOT_REACHED,
        ALREADY_PICKED;

        /** The end of the language key of the message that says why a pick was refused. */
        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum RespecOutcome {
        RESET,
        UNKNOWN_CLASS,
        NOTHING_TO_RESET,
        ON_COOLDOWN;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private static final int TICKS_PER_SECOND = 20;

    private MasteryPickService() {
    }

    /** Reading never creates the attachment, so asking about a player who has no picks syncs nothing. */
    public static ClassPicks picksOf(Player player, ResourceLocation classId) {
        PickData data = player.getExistingDataOrNull(ModAttachments.MASTERY_PICKS);
        return data == null ? ClassPicks.EMPTY : data.of(classId);
    }

    /** Whether this option is picked at this level and counts, which is what every pick's effect asks when it is used. */
    public static boolean isPicked(Player player, ResourceLocation classId, int level, PickOption option) {
        return picksOf(player, classId).picks().isActive(level, option, MasteryService.levelOf(player, classId));
    }

    public static PickOutcome pick(ServerPlayer player, ResourceLocation classId, int level, PickOption option) {
        Optional<ClassPickBook> book = PickBooks.of(classId);
        if (book.isEmpty()) {
            return PickOutcome.UNKNOWN_CLASS;
        }
        ClassPicks current = picksOf(player, classId);
        PickRules.PickResult result = PickRules.checkPick(level, book.get().pickLevels(), MasteryService.levelOf(player, classId), current.picks());
        return switch (result) {
            case OK -> {
                store(player, classId, current.withPicks(current.picks().with(level, option)));
                yield PickOutcome.PICKED;
            }
            case NOT_A_PICK_LEVEL -> PickOutcome.NOT_A_PICK_LEVEL;
            case LEVEL_NOT_REACHED -> PickOutcome.LEVEL_NOT_REACHED;
            case ALREADY_PICKED -> PickOutcome.ALREADY_PICKED;
        };
    }

    /** Resets every pick of the class and starts the respec cooldown, unless it is still running or there is nothing to reset. */
    public static RespecOutcome respec(ServerPlayer player, ResourceLocation classId, long now) {
        if (PickBooks.of(classId).isEmpty()) {
            return RespecOutcome.UNKNOWN_CLASS;
        }
        ClassPicks current = picksOf(player, classId);
        return switch (PickRules.checkRespec(now, current.respecReadyAt(), current.picks())) {
            case OK -> {
                store(player, classId, current.withPicks(MasteryPicks.EMPTY).withRespecReadyAt(now + ServerConfig.masteryRespecCooldownTicks()));
                yield RespecOutcome.RESET;
            }
            case NOTHING_TO_RESET -> RespecOutcome.NOTHING_TO_RESET;
            case ON_COOLDOWN -> RespecOutcome.ON_COOLDOWN;
        };
    }

    /** For operators: resets the picks and clears the cooldown too. Returns whether there was anything to reset or clear. */
    public static boolean forceRespec(ServerPlayer player, ResourceLocation classId) {
        ClassPicks current = picksOf(player, classId);
        if (current.picks().isEmpty() && current.respecReadyAt() == 0L) {
            return false;
        }
        // The counters are permanent progress and stay.
        store(player, classId, current.withPicks(MasteryPicks.EMPTY).withRespecReadyAt(0L));
        return true;
    }

    /** For operators: clears the wait before the next reset of every class, and keeps the picks. */
    public static void clearRespecCooldowns(ServerPlayer player) {
        PickData data = player.getExistingDataOrNull(ModAttachments.MASTERY_PICKS);
        if (data == null) {
            return;
        }
        PickData updated = data;
        for (var entry : data.byClass().entrySet()) {
            if (entry.getValue().respecReadyAt() != 0L) {
                updated = updated.with(entry.getKey(), entry.getValue().withRespecReadyAt(0L));
            }
        }
        if (!updated.equals(data)) {
            player.setData(ModAttachments.MASTERY_PICKS, updated);
        }
    }

    /** A class's counter, such as the kills of its ultimate. */
    public static int counter(Player player, ResourceLocation classId, String name) {
        return picksOf(player, classId).counter(name);
    }

    /** Adds to a class's counter (it never goes below nothing or past what an int holds). A respec never changes it. */
    public static void addCounter(ServerPlayer player, ResourceLocation classId, String name, int delta) {
        ClassPicks current = picksOf(player, classId);
        long sum = (long) current.counter(name) + delta;
        store(player, classId, current.withCounter(name, (int) Math.min(Integer.MAX_VALUE, sum)));
    }

    private static void store(ServerPlayer player, ResourceLocation classId, ClassPicks picks) {
        player.setData(ModAttachments.MASTERY_PICKS, player.getData(ModAttachments.MASTERY_PICKS).with(classId, picks));
    }

    /**
     * A pick asked for by the player's client. The server decides, so a client that asks for a level it has not reached, a second pick or
     * an option this version does not have gets nothing but a line saying why. Empty when the option was not one.
     */
    public static Optional<PickOutcome> handlePick(ServerPlayer player, ResourceLocation classId, int level, int optionId) {
        Optional<PickOption> option = PickOption.byId(optionId);
        if (option.isEmpty()) {
            return Optional.empty();
        }
        PickOutcome outcome = pick(player, classId, level, option.get());
        if (outcome != PickOutcome.PICKED) {
            player.sendSystemMessage(Component.translatable("message.armsofanotherworld.pick_refused." + outcome.key(), level));
        }
        return Optional.of(outcome);
    }

    public static RespecOutcome handleRespec(ServerPlayer player, ResourceLocation classId, long now) {
        RespecOutcome outcome = respec(player, classId, now);
        if (outcome == RespecOutcome.RESET) {
            player.sendSystemMessage(Component.translatable("message.armsofanotherworld.respec_done", ModClasses.nameOf(classId)));
        } else if (outcome == RespecOutcome.ON_COOLDOWN) {
            long seconds = (PickRules.remainingTicks(now, picksOf(player, classId).respecReadyAt()) + TICKS_PER_SECOND - 1) / TICKS_PER_SECOND;
            player.sendSystemMessage(Component.translatable("message.armsofanotherworld.respec_refused.on_cooldown", seconds));
        } else {
            player.sendSystemMessage(Component.translatable("message.armsofanotherworld.respec_refused." + outcome.key()));
        }
        return outcome;
    }

    /** The pick levels the player has reached by rising from {@code before} to {@code after} and has not yet picked at. */
    public static List<Integer> newlyAvailable(Player player, ResourceLocation classId, int before, int after) {
        List<Integer> available = new ArrayList<>();
        PickBooks.of(classId).ifPresent(book -> {
            MasteryPicks picks = picksOf(player, classId).picks();
            for (int level : book.pickLevels()) {
                if (level > before && level <= after && picks.get(level).isEmpty()) {
                    available.add(level);
                }
            }
        });
        return available;
    }
}
