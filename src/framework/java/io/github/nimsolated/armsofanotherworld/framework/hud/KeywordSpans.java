package io.github.nimsolated.armsofanotherworld.framework.hud;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * Finds the keywords in a text, so a tooltip can color them. At each place the longest keyword wins ("Health Regeneration"
 * over "Health"), and a keyword counts only as whole words: no letter or digit may touch it on either side ("Health" is not
 * found in "Healthy"). The spans never overlap and come in the order of the text. Matching is case sensitive.
 */
public final class KeywordSpans {

    /** The text from {@code start} up to, not including, {@code end} is {@code keyword}. */
    public record Span(int start, int end, String keyword) {
    }

    private KeywordSpans() {
    }

    public static List<Span> find(String text, Collection<String> keywords) {
        List<String> longestFirst = keywords.stream().filter(keyword -> !keyword.isEmpty())
                .sorted(Comparator.comparingInt(String::length).reversed()).toList();
        List<Span> spans = new ArrayList<>();
        int at = 0;
        while (at < text.length()) {
            Span found = startsWordAt(text, at) ? longestAt(text, at, longestFirst) : null;
            if (found == null) {
                at++;
            } else {
                spans.add(found);
                at = found.end();
            }
        }
        return spans;
    }

    private static Span longestAt(String text, int at, List<String> longestFirst) {
        for (String keyword : longestFirst) {
            int end = at + keyword.length();
            if (text.startsWith(keyword, at) && (end == text.length() || !isWordChar(text.charAt(end)))) {
                return new Span(at, end, keyword);
            }
        }
        return null;
    }

    private static boolean startsWordAt(String text, int at) {
        return at == 0 || !isWordChar(text.charAt(at - 1));
    }

    private static boolean isWordChar(char c) {
        return Character.isLetterOrDigit(c);
    }
}
