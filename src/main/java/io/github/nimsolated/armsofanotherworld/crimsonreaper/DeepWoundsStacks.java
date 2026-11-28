package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.ToDoubleFunction;

/**
 * The Deep Wounds bleed on one target: for each Reaper, up to six stacks that each remember the Weapon Power from
 * when they were applied, and one expiry for all of them. Immutable, so every change is a new value. Times are game
 * ticks and are passed in.
 */
public final class DeepWoundsStacks {

    public static final int MAX_STACKS = 6;
    /** Six seconds. A stack is still there at the tick it expires on, which gives the sixth bleed tick. */
    public static final long DURATION_TICKS = 120;
    public static final long TICK_INTERVAL_TICKS = 20;

    public static final DeepWoundsStacks EMPTY = new DeepWoundsStacks(Map.of(), 0);

    public record OwnerStacks(List<Double> powerSnapshots, long expiresAt) {
        public OwnerStacks {
            powerSnapshots = List.copyOf(powerSnapshots);
        }
    }

    /** The state after a bleed tick, and the damage each Reaper deals with it. */
    public record Ticked(DeepWoundsStacks state, Map<UUID, Double> damage) {
    }

    private final Map<UUID, OwnerStacks> owners;
    private final long nextTickAt;

    public DeepWoundsStacks(Map<UUID, OwnerStacks> owners, long nextTickAt) {
        this.owners = Map.copyOf(owners);
        this.nextTickAt = nextTickAt;
    }

    /**
     * A hit adds up to {@code stacksToAdd} stacks to the owner's, up to the cap, and refreshes the duration of all their
     * stacks, even when the cap meant that none could be added.
     */
    public DeepWoundsStacks hit(UUID owner, double powerSnapshot, int stacksToAdd, long now) {
        if (!Double.isFinite(powerSnapshot) || powerSnapshot < 0) {
            throw new IllegalArgumentException("powerSnapshot must be finite and not negative: " + powerSnapshot);
        }
        if (stacksToAdd < 1) {
            throw new IllegalArgumentException("a hit adds at least one stack: " + stacksToAdd);
        }
        OwnerStacks current = owners.get(owner);
        List<Double> snapshots = new ArrayList<>(current == null ? List.of() : current.powerSnapshots());
        int room = MAX_STACKS - snapshots.size();
        for (int added = 0; added < Math.min(stacksToAdd, room); added++) {
            snapshots.add(powerSnapshot);
        }
        Map<UUID, OwnerStacks> updated = new HashMap<>(owners);
        updated.put(owner, new OwnerStacks(snapshots, now + DURATION_TICKS));
        return new DeepWoundsStacks(updated, owners.isEmpty() ? now + TICK_INTERVAL_TICKS : nextTickAt);
    }

    /** Without the stacks that have expired. */
    public DeepWoundsStacks pruned(long now) {
        Map<UUID, OwnerStacks> alive = new HashMap<>();
        owners.forEach((owner, stacks) -> {
            if (stacks.expiresAt() >= now) {
                alive.put(owner, stacks);
            }
        });
        return new DeepWoundsStacks(alive, nextTickAt);
    }

    public DeepWoundsStacks without(UUID owner) {
        Map<UUID, OwnerStacks> remaining = new HashMap<>(owners);
        remaining.remove(owner);
        return new DeepWoundsStacks(remaining, nextTickAt);
    }

    public boolean due(long now) {
        return !owners.isEmpty() && now >= nextTickAt;
    }

    /**
     * One bleed tick: drops expired stacks, works out what each owner's stacks deal, and moves the next tick one second
     * on. A late tick does not make up for the ones it missed.
     *
     * @param sharePerStack the share of Otherworldly Power one stack of this owner deals
     */
    public Ticked tick(long now, ToDoubleFunction<UUID> sharePerStack) {
        DeepWoundsStacks alive = pruned(now);
        Map<UUID, Double> damage = new HashMap<>();
        alive.owners.forEach((owner, stacks) -> {
            double share = sharePerStack.applyAsDouble(owner);
            double total = 0;
            for (double snapshot : stacks.powerSnapshots()) {
                total += snapshot * share;
            }
            damage.put(owner, total);
        });
        long next = nextTickAt + TICK_INTERVAL_TICKS;
        if (next <= now) {
            next = now + TICK_INTERVAL_TICKS;
        }
        return new Ticked(new DeepWoundsStacks(alive.owners, next), damage);
    }

    public int stacks(UUID owner) {
        OwnerStacks stacks = owners.get(owner);
        return stacks == null ? 0 : stacks.powerSnapshots().size();
    }

    public boolean isEmpty() {
        return owners.isEmpty();
    }

    /** How many stacks to show on the target: every Reaper's stacks added up, and no more than there are drops to show. */
    public int visibleStacks() {
        int total = 0;
        for (OwnerStacks owner : owners.values()) {
            total += owner.powerSnapshots().size();
        }
        return Math.min(total, MAX_STACKS);
    }

    /** The tick the last of the stacks runs out at, or 0 when there are none. */
    public long lastExpiry() {
        long last = 0;
        for (OwnerStacks owner : owners.values()) {
            last = Math.max(last, owner.expiresAt());
        }
        return last;
    }

    public Map<UUID, OwnerStacks> owners() {
        return owners;
    }
}
