package io.github.nimsolated.armsofanotherworld.crimsonreaper;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class DeepWoundsVisibleStacksTest {

    private static final UUID FIRST = new UUID(0, 1);
    private static final UUID SECOND = new UUID(0, 2);

    @Test
    void theStacksOfEveryReaperAddUpAndAreHeldAtWhatIsDrawn() {
        DeepWoundsStacks one = DeepWoundsStacks.EMPTY.hit(FIRST, 10, 2, 100);
        assertEquals(2, one.visibleStacks());

        DeepWoundsStacks two = one.hit(SECOND, 10, 3, 110);
        assertEquals(5, two.visibleStacks(), "two Reapers' stacks are shown together");

        DeepWoundsStacks nine = two.hit(FIRST, 10, 4, 120);
        assertEquals(9, nine.visibleStacks(), "more than six are shown, in a second row");

        DeepWoundsStacks many = DeepWoundsStacks.EMPTY.hit(FIRST, 10, false, 12, 12, 120).hit(SECOND, 10, false, 4, 12, 120);
        assertEquals(DeepWoundsStacks.MAX_DRAWN_STACKS, many.visibleStacks(), "but no more than there are drops: two rows of six");
        assertEquals(12, DeepWoundsStacks.MAX_DRAWN_STACKS);
        assertEquals(0, DeepWoundsStacks.EMPTY.visibleStacks());
    }

    @Test
    void theLastExpiryIsTheLatestOfAnyReaper() {
        DeepWoundsStacks state = DeepWoundsStacks.EMPTY.hit(FIRST, 10, 1, 100).hit(SECOND, 10, 1, 150);
        assertEquals(150 + DeepWoundsStacks.DURATION_TICKS, state.lastExpiry());
        assertEquals(0, DeepWoundsStacks.EMPTY.lastExpiry());
    }
}
