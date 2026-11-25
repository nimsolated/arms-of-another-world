package io.github.nimsolated.armsofanotherworld.mastery;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The players a killer has recently killed or helped kill, so killing the same friend again and again earns less. It is
 * immutable, so every change is a new ledger, and it forgets what is older than the window.
 */
public final class PlayerKillLedger {

    /** Ten minutes. */
    public static final long WINDOW_TICKS = 12_000;
    /** A hard limit, so a killer who gets through many players inside the window cannot grow it without end. */
    public static final int MAX_ENTRIES = 64;

    public static final PlayerKillLedger EMPTY = new PlayerKillLedger(List.of());

    public record Entry(UUID victim, long tick) {
    }

    /** The new ledger, and how many times this victim was killed or assisted on within the window before now. */
    public record Recorded(PlayerKillLedger ledger, int repeats) {
    }

    private final List<Entry> entries;

    public PlayerKillLedger(List<Entry> entries) {
        this.entries = List.copyOf(entries);
    }

    public Recorded record(UUID victim, long now) {
        List<Entry> kept = new ArrayList<>(entries.size() + 1);
        int repeats = 0;
        for (Entry entry : entries) {
            if (now - entry.tick() < WINDOW_TICKS) {
                kept.add(entry);
                if (entry.victim().equals(victim)) {
                    repeats++;
                }
            }
        }
        kept.add(new Entry(victim, now));
        List<Entry> bounded = kept.size() > MAX_ENTRIES ? kept.subList(kept.size() - MAX_ENTRIES, kept.size()) : kept;
        return new Recorded(new PlayerKillLedger(bounded), repeats);
    }

    public List<Entry> entries() {
        return entries;
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }
}
