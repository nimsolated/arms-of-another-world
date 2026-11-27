package io.github.nimsolated.armsofanotherworld.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class SiphonLinkVisualStoreTest {

    @AfterEach
    void forgetEverything() {
        SiphonLinkVisualStore.clear();
    }

    @Test
    void aLinkIsKeptForItsReaperWithItsTargetAndItsEnd() {
        SiphonLinkVisualStore.record(3, 9, 200);
        assertEquals(new SiphonLinkVisualStore.Link(9, 200), SiphonLinkVisualStore.links().get(3));
        assertEquals(1, SiphonLinkVisualStore.links().size());
    }

    @Test
    void aNewLinkOfTheSameReaperReplacesTheOldOne() {
        SiphonLinkVisualStore.record(3, 9, 200);
        SiphonLinkVisualStore.record(3, 11, 400);
        assertEquals(new SiphonLinkVisualStore.Link(11, 400), SiphonLinkVisualStore.links().get(3));
        assertEquals(1, SiphonLinkVisualStore.links().size());
    }

    @Test
    void anEndOfZeroOrLessMeansTheLinkIsOver() {
        SiphonLinkVisualStore.record(3, 9, 200);
        SiphonLinkVisualStore.record(3, 0, 0);
        assertTrue(SiphonLinkVisualStore.links().isEmpty(), "the stream stops when the server says the link is over");
    }

    @Test
    void aLinkWhoseEndHasPassedIsForgottenOnItsOwnSoALostMessageCannotLeaveAStreamRunningForever() {
        SiphonLinkVisualStore.record(3, 9, 200);
        SiphonLinkVisualStore.prune(200, id -> true);
        assertEquals(1, SiphonLinkVisualStore.links().size(), "it is still running on the tick it ends on");
        SiphonLinkVisualStore.prune(201, id -> true);
        assertTrue(SiphonLinkVisualStore.links().isEmpty(), "and gone after it");
    }

    @Test
    void aReaperWhoIsGoneTakesTheirLinkWithThem() {
        SiphonLinkVisualStore.record(3, 9, 500);
        SiphonLinkVisualStore.record(4, 9, 500);
        SiphonLinkVisualStore.prune(100, id -> id != 3);
        assertEquals(1, SiphonLinkVisualStore.links().size());
        assertTrue(SiphonLinkVisualStore.links().containsKey(4));
    }

    @Test
    void leavingTheWorldClearsEveryLink() {
        SiphonLinkVisualStore.record(3, 9, 500);
        SiphonLinkVisualStore.clear();
        assertTrue(SiphonLinkVisualStore.links().isEmpty());
    }
}
