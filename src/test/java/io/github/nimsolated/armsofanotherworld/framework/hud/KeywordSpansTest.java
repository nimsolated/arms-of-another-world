package io.github.nimsolated.armsofanotherworld.framework.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.nimsolated.armsofanotherworld.framework.hud.KeywordSpans.Span;
import java.util.List;
import org.junit.jupiter.api.Test;

class KeywordSpansTest {

    private static final List<String> KEYWORDS = List.of("Health", "Health Regeneration", "Weapon Damage", "Otherworldly Damage",
            "Otherworldly Power", "Weapon Power");

    @Test
    void theLongestKeywordWinsWhereTwoStartAtTheSamePlace() {
        assertEquals(List.of(new Span(4, 23, "Health Regeneration")), KeywordSpans.find("Raw Health Regeneration", KEYWORDS));
    }

    @Test
    void everyKeywordIsFoundInOrderAndPlainTextBetweenIsLeftOut() {
        String text = "Deals 260% of your Otherworldly Power as Otherworldly Damage, and heals Health.";
        assertEquals(List.of(new Span(19, 37, "Otherworldly Power"), new Span(41, 60, "Otherworldly Damage"), new Span(72, 78, "Health")),
                KeywordSpans.find(text, KEYWORDS));
    }

    @Test
    void aKeywordCountsOnlyAsWholeWords() {
        assertEquals(List.of(), KeywordSpans.find("Healthy and unHealth and Health2", KEYWORDS), "letters or digits touching it");
        assertEquals(List.of(new Span(1, 7, "Health")), KeywordSpans.find("(Health)", KEYWORDS), "punctuation does not");
        assertEquals(List.of(new Span(0, 6, "Health")), KeywordSpans.find("Health", KEYWORDS), "the whole text");
    }

    @Test
    void matchingIsCaseSensitiveAndEmptyKeywordsAndTextsFindNothing() {
        assertEquals(List.of(), KeywordSpans.find("weapon damage", KEYWORDS));
        assertEquals(List.of(), KeywordSpans.find("", KEYWORDS));
        assertEquals(List.of(), KeywordSpans.find("Health", List.of("")));
    }

    @Test
    void aShorterKeywordStillMatchesWhereTheLongerOneDoesNotFit() {
        assertEquals(List.of(new Span(0, 6, "Health"), new Span(11, 17, "Health")), KeywordSpans.find("Health and Health Regen", KEYWORDS),
                "\"Health Regen\" is not \"Health Regeneration\", so it is Health");
    }
}
