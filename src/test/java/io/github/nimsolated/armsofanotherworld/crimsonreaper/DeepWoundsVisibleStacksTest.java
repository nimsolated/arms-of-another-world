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

        DeepWoundsStacks many = two.hit(FIRST, 10, 4, 120).hit(SECOND, 10, 4, 120);
        assertEquals(DeepWoundsStacks.MAX_STACKS, many.visibleStacks(), "but no more than there are drops");
        assertEquals(0, DeepWoundsStacks.EMPTY.visibleStacks());
    }

    @Test
    void theLastExpiryIsTheLatestOfAnyReaper() {
        DeepWoundsStacks state = DeepWoundsStacks.EMPTY.hit(FIRST, 10, 1, 100).hit(SECOND, 10, 1, 150);
        assertEquals(150 + DeepWoundsStacks.DURATION_TICKS, state.lastExpiry());
        assertEquals(0, DeepWoundsStacks.EMPTY.lastExpiry());
    }
}
