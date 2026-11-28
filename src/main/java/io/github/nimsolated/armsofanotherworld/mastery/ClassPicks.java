package io.github.nimsolated.armsofanotherworld.mastery;

import io.github.nimsolated.armsofanotherworld.framework.mastery.MasteryPicks;

/**
 * What a player has chosen in one class, and the game time from which they may respec it again. A time in the past (or 0) means they
 * may respec now.
 */
public record ClassPicks(MasteryPicks picks, long respecReadyAt) {

    public static final ClassPicks EMPTY = new ClassPicks(MasteryPicks.EMPTY, 0L);
}
