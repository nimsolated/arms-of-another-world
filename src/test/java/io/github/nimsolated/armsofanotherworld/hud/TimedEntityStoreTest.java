package io.github.nimsolated.armsofanotherworld.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.nimsolated.armsofanotherworld.hud.VisualStores.SiphonLink;
import io.github.nimsolated.armsofanotherworld.hud.VisualStores.Wounds;
import org.junit.jupiter.api.Test;

class TimedEntityStoreTest {

    private static TimedEntityStore<Wounds> woundsStore() {
        return new TimedEntityStore<>(Wounds::expiresAt, wounds -> wounds.stacks() <= 0);
    }

    @Test
    void aValueIsLiveUntilAndOnTheTickItEndsAndGoneAfter() {
        TimedEntityStore<Wounds> store = woundsStore();
        store.record(7, new Wounds(3, 200));

        assertEquals(new Wounds(3, 200), store.live(7, 100));
        assertEquals(new Wounds(3, 200), store.live(7, 200), "still there on the tick it runs out on");
        assertNull(store.live(7, 201), "and gone after it");
        assertNull(store.live(8, 100), "an entity nothing was said about shows nothing");
    }

    @Test
    void theLaterWordReplacesTheEarlierAndOneThatSaysOverForgetsTheEntity() {
        TimedEntityStore<SiphonLink> store = new TimedEntityStore<>(SiphonLink::endsAt, link -> link.endsAt() <= 0);
        store.record(3, new SiphonLink(9, 200));
        store.record(3, new SiphonLink(11, 400));

        assertEquals(new SiphonLink(11, 400), store.entries().get(3));
        assertEquals(1, store.entries().size());

        store.record(3, new SiphonLink(0, 0));
        assertTrue(store.entries().isEmpty(), "the effect stops when the server says it is over");
    }

    @Test
    void pruneForgetsWhatRanOutAndWhatIsNoLongerThereButKeepsTheLastTick() {
        TimedEntityStore<Long> store = new TimedEntityStore<>(endsAt -> endsAt, endsAt -> endsAt <= 0);
        store.record(1, 100L);
        store.record(2, 500L);
        store.record(3, 500L);
        store.record(4, 300L);

        store.prune(300, id -> id != 3);

        assertFalse(store.contains(1), "ran out");
        assertTrue(store.contains(2));
        assertFalse(store.contains(3), "no longer there");
        assertTrue(store.contains(4), "still on the tick it ends on");
    }

    @Test
    void clearForgetsEverything() {
        TimedEntityStore<Wounds> store = woundsStore();
        store.record(1, new Wounds(2, 100));

        store.clear();

        assertTrue(store.entries().isEmpty());
    }
}
