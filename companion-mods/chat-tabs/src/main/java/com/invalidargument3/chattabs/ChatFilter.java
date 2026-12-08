package com.invalidargument3.chattabs;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

final class ChatFilter {
    private static final Pattern SPOILER = Pattern.compile("\\|\\|.*?(?:\\|\\||\\z)", Pattern.DOTALL);

    enum Tab {
        ALL, PLAYERS, SYSTEM, MATCHES
    }

    record Line(boolean player, String text) {}

    private final List<String> keywords;

    ChatFilter(List<? extends String> keywords) {
        this.keywords = keywords.stream()
                .map(String::strip)
                .filter(keyword -> !keyword.isEmpty())
                .map(keyword -> keyword.toLowerCase(Locale.ROOT))
                .toList();
    }

    boolean shows(Tab tab, Line line) {
        return switch (tab) {
            case ALL -> true;
            case PLAYERS -> line.player();
            case SYSTEM -> !line.player();
            case MATCHES -> matches(line.text());
        };
    }

    private boolean matches(String text) {
        String normalized = text.toLowerCase(Locale.ROOT);
        return keywords.stream().anyMatch(normalized::contains);
    }

    static String hideSpoilers(String text) {
        return SPOILER.matcher(text).replaceAll("[spoiler]");
    }
}
