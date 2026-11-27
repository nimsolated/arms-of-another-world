package io.github.nimsolated.armsofanotherworld.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class DeepWoundsVisualStoreTest {

    @AfterEach
    void forgetEverything() {
        DeepWoundsVisualStore.clear();
    }

    @Test
    void anEntityShowsTheStacksTheServerSaidUntilTheyRunOut() {
        DeepWoundsVisualStore.record(7, 3, 200);
        assertEquals(3, DeepWoundsVisualStore.stacks(7, 100));
        assertEquals(3, DeepWoundsVisualStore.stacks(7, 200), "a stack is still there on the tick it runs out on");
        assertEquals(0, DeepWoundsVisualStore.stacks(7, 201), "and gone after it");
        assertEquals(0, DeepWoundsVisualStore.stacks(8, 100), "an entity nothing was said about shows nothing");
    }

    @Test
    void aNewCountReplacesTheOldOneAndZeroStopsTheBleeding() {
        DeepWoundsVisualStore.record(7, 2, 200);
        DeepWoundsVisualStore.record(7, 5, 260);
        assertEquals(5, DeepWoundsVisualStore.stacks(7, 250), "the later word counts, with its later expiry");
        DeepWoundsVisualStore.record(7, 0, 0);
        assertEquals(0, DeepWoundsVisualStore.stacks(7, 0));
        assertTrue(DeepWoundsVisualStore.entries().isEmpty(), "nothing is kept for an entity that stopped bleeding");
    }

    @Test
    void pruningForgetsWhatRanOutAndWhoeverIsGone() {
        DeepWoundsVisualStore.record(1, 2, 100);
        DeepWoundsVisualStore.record(2, 2, 500);
        DeepWoundsVisualStore.record(3, 2, 500);
        DeepWoundsVisualStore.prune(300, id -> id != 3);
        assertEquals(1, DeepWoundsVisualStore.entries().size(), "the one that ran out and the one that is gone are forgotten");
        assertEquals(2, DeepWoundsVisualStore.stacks(2, 300));
    }

    @Test
    void leavingTheWorldClearsEverything() {
        DeepWoundsVisualStore.record(1, 2, 100);
        DeepWoundsVisualStore.clear();
        assertTrue(DeepWoundsVisualStore.entries().isEmpty());
    }
}
