package io.github.nimsolated.armsofanotherworld.hud;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntPredicate;
import java.util.function.Predicate;
import java.util.function.ToLongFunction;

/**
 * What the server last said about an effect running on nearby entities, one value for each entity id, each with the world tick it ends at.
 * It is only touched on the client's main thread, and it holds no client classes so the server can load it too.
 *
 * @param <V> what is known about one entity's effect
 */
public final class TimedEntityStore<V> {

    private final Map<Integer, V> byEntity = new HashMap<>();
    private final ToLongFunction<V> endsAt;
    private final Predicate<V> over;

    /**
     * @param endsAt the world tick a value ends at; it is still running on that tick
     * @param over whether a value says the effect has stopped, which forgets the entity
     */
    public TimedEntityStore(ToLongFunction<V> endsAt, Predicate<V> over) {
        this.endsAt = endsAt;
        this.over = over;
    }

    /** The latest word replaces the one before it, and one that says the effect is over forgets the entity. */
    public void record(int entityId, V value) {
        if (over.test(value)) {
            byEntity.remove(entityId);
        } else {
            byEntity.put(entityId, value);
        }
    }

    /** The value while it is running, which includes the tick it ends on, or null. */
    public V live(int entityId, long now) {
        V value = byEntity.get(entityId);
        return value == null || now > endsAt.applyAsLong(value) ? null : value;
    }

    public boolean contains(int entityId) {
        return byEntity.containsKey(entityId);
    }

    public Map<Integer, V> entries() {
        return Collections.unmodifiableMap(byEntity);
    }

    /** Forgets what has run out, and every entity that {@code stillThere} does not accept, such as one that died or left the world. */
    public void prune(long now, IntPredicate stillThere) {
        byEntity.entrySet().removeIf(entry -> now > endsAt.applyAsLong(entry.getValue()) || !stillThere.test(entry.getKey()));
    }

    /** For when the player joins or leaves a world, so the next one does not start with old effects. */
    public void clear() {
        byEntity.clear();
    }
}
