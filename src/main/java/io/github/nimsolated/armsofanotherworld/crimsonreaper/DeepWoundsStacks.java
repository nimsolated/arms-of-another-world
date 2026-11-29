package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.ToDoubleFunction;

/**
 * The Deep Wounds bleed on one target: for each Reaper, their stacks, each remembering the power and the damage type from when it was applied
 * (Weapon Power and Weapon Damage, or with the Infected Wounds pick Otherworldly Power and Otherworldly Damage), and one expiry for all of them. The
 * usual most is six stacks and the Deeper Wounds pick makes it twelve, which the caller gives. Immutable, so every change is a new value. Times are
 * game ticks and are passed in.
 */
public final class DeepWoundsStacks {

    /** The usual most stacks one Reaper can have on a target. */
    public static final int MAX_STACKS = 6;
    /** The drops over a target are drawn in rows of this many, and a second row holds the stacks above it (the Deeper Wounds pick makes twelve possible). */
    public static final int DROPS_PER_ROW = 6;
    /** The most stacks that are drawn over a target: two rows of drops. */
    public static final int MAX_DRAWN_STACKS = 2 * DROPS_PER_ROW;
    /** Six seconds. A stack is still there at the tick it expires on, which gives the sixth bleed tick. */
    public static final long DURATION_TICKS = 120;
    public static final long TICK_INTERVAL_TICKS = 20;

    public static final DeepWoundsStacks EMPTY = new DeepWoundsStacks(Map.of(), 0);

    /** One stack: the power it stores, and whether it bleeds Otherworldly Damage and not Weapon Damage. */
    public record Stack(double power, boolean otherworldly) {
    }

    public record OwnerStacks(List<Stack> stacks, long expiresAt) {
        public OwnerStacks {
            stacks = List.copyOf(stacks);
        }

        /** The power each stack stored, in the order they were applied. */
        public List<Double> powerSnapshots() {
            List<Double> powers = new ArrayList<>(stacks.size());
            for (Stack stack : stacks) {
                powers.add(stack.power());
            }
            return powers;
        }
    }

    /**
     * The state after a bleed tick, and what each Reaper's stacks deal with it: the Weapon Damage part (the usual bleed) and the Otherworldly Damage part
     * (the stacks made with the Infected Wounds pick).
     */
    public record Ticked(DeepWoundsStacks state, Map<UUID, Double> damage, Map<UUID, Double> otherworldlyDamage) {
    }

    private final Map<UUID, OwnerStacks> owners;
    private final long nextTickAt;

    public DeepWoundsStacks(Map<UUID, OwnerStacks> owners, long nextTickAt) {
        this.owners = Map.copyOf(owners);
        this.nextTickAt = nextTickAt;
    }

    /** A hit of Weapon Damage stacks with the usual cap of six. */
    public DeepWoundsStacks hit(UUID owner, double powerSnapshot, int stacksToAdd, long now) {
        return hit(owner, powerSnapshot, false, stacksToAdd, MAX_STACKS, now);
    }

    /**
     * A hit adds up to {@code stacksToAdd} stacks to the owner's, up to {@code cap}, and refreshes the duration of all their stacks, even when the cap
     * meant that none could be added. Stacks above a cap that was lowered since stay until they expire, and no more are added until there is room.
     */
    public DeepWoundsStacks hit(UUID owner, double powerSnapshot, boolean otherworldly, int stacksToAdd, int cap, long now) {
        return hit(owner, powerSnapshot, otherworldly, stacksToAdd, cap, DURATION_TICKS, now);
    }

    /** The same with the time the owner's stacks now last (the level 10 enhancement makes it twice the usual). */
    public DeepWoundsStacks hit(UUID owner, double powerSnapshot, boolean otherworldly, int stacksToAdd, int cap, long durationTicks, long now) {
        if (durationTicks < 1) {
            throw new IllegalArgumentException("a stack lasts at least one tick: " + durationTicks);
        }
        if (!Double.isFinite(powerSnapshot) || powerSnapshot < 0) {
            throw new IllegalArgumentException("powerSnapshot must be finite and not negative: " + powerSnapshot);
        }
        if (stacksToAdd < 1) {
            throw new IllegalArgumentException("a hit adds at least one stack: " + stacksToAdd);
        }
        if (cap < 1) {
            throw new IllegalArgumentException("the cap is at least one stack: " + cap);
        }
        OwnerStacks current = owners.get(owner);
        // Expired stacks wait for the next bleed tick to be pruned, so a hit before it must not bring them back.
        List<Stack> stacks = new ArrayList<>(current == null || current.expiresAt() < now ? List.of() : current.stacks());
        int room = Math.max(0, cap - stacks.size());
        for (int added = 0; added < Math.min(stacksToAdd, room); added++) {
            stacks.add(new Stack(powerSnapshot, otherworldly));
        }
        Map<UUID, OwnerStacks> updated = new HashMap<>(owners);
        updated.put(owner, new OwnerStacks(stacks, now + durationTicks));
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
     * @param sharePerStack the share of power one stack of this owner deals
     */
    public Ticked tick(long now, ToDoubleFunction<UUID> sharePerStack) {
        DeepWoundsStacks alive = pruned(now);
        Map<UUID, Double> weapon = new HashMap<>();
        Map<UUID, Double> otherworldly = new HashMap<>();
        alive.owners.forEach((owner, stacks) -> {
            double share = sharePerStack.applyAsDouble(owner);
            double weaponTotal = 0;
            double otherworldlyTotal = 0;
            for (Stack stack : stacks.stacks()) {
                if (stack.otherworldly()) {
                    otherworldlyTotal += stack.power() * share;
                } else {
                    weaponTotal += stack.power() * share;
                }
            }
            weapon.put(owner, weaponTotal);
            otherworldly.put(owner, otherworldlyTotal);
        });
        long next = nextTickAt + TICK_INTERVAL_TICKS;
        if (next <= now) {
            next = now + TICK_INTERVAL_TICKS;
        }
        return new Ticked(new DeepWoundsStacks(alive.owners, next), weapon, otherworldly);
    }

    public int stacks(UUID owner) {
        OwnerStacks stacks = owners.get(owner);
        return stacks == null ? 0 : stacks.stacks().size();
    }

    public boolean isEmpty() {
        return owners.isEmpty();
    }

    /** How many stacks to show on the target: every Reaper's stacks added up, and no more than there are drops to show (two rows of six). */
    public int visibleStacks() {
        int total = 0;
        for (OwnerStacks owner : owners.values()) {
            total += owner.stacks().size();
        }
        return Math.min(total, MAX_DRAWN_STACKS);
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
