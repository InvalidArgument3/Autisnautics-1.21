package com.invalidargument3.chattabs;

import com.invalidargument3.chattabs.ChatFilter.Line;
import com.invalidargument3.chattabs.ChatFilter.Tab;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChatFilterTest {
    @Test
    void separatesPlayerAndSystemMessagesWhileKeepingBothInAll() {
        ChatFilter filter = new ChatFilter(List.of());
        Line player = new Line(true, "Alex: Hello");
        Line system = new Line(false, "Alex joined the game");

        assertTrue(filter.shows(Tab.ALL, player));
        assertTrue(filter.shows(Tab.ALL, system));
        assertTrue(filter.shows(Tab.PLAYERS, player));
        assertFalse(filter.shows(Tab.PLAYERS, system));
        assertTrue(filter.shows(Tab.SYSTEM, system));
        assertFalse(filter.shows(Tab.SYSTEM, player));
    }

    @Test
    void matchesAnyConfiguredSubstringInEitherMessageType() {
        ChatFilter filter = new ChatFilter(List.of(" [Steam] ", "<Bot>", " "));

        assertTrue(filter.shows(Tab.MATCHES, new Line(false, "[STEAM] Alex: Hello")));
        assertTrue(filter.shows(Tab.MATCHES, new Line(true, "Alex: <bot> help")));
        assertFalse(filter.shows(Tab.MATCHES, new Line(false, "Alex joined the game")));
        assertFalse(new ChatFilter(List.of()).shows(Tab.MATCHES, new Line(false, "[Steam] Hello")));
    }

    @Test
    void hidesSpoilersInThePlainTextView() {
        assertEquals("before [spoiler] middle [spoiler] after",
                ChatFilter.hideSpoilers("before ||hidden|| middle ||more\nhidden|| after"));
        assertEquals("before [spoiler]", ChatFilter.hideSpoilers("before ||unfinished"));
        assertEquals("ordinary | text", ChatFilter.hideSpoilers("ordinary | text"));
    }
}
