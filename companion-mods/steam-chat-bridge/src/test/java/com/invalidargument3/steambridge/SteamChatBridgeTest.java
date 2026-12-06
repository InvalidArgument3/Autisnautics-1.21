package com.invalidargument3.steambridge;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SteamChatBridgeTest {

    @Test
    void stripsFormattingAndControlChars() {
        assertEquals("hello world", BridgeUtil.stripFormatting("\u00A7c\u00A7lhello\u0000 world\u007F"));
        assertEquals("Steam", BridgeUtil.sanitizeSender("\u00A74  \n\t "));
        assertEquals("Alice Bob", BridgeUtil.sanitizeSender("Alice\n\tBob"));
    }

    @Test
    void splitsAndCapsLines() {
        List<String> lines = BridgeUtil.sanitizeLines("a\n\nb\nc\nd\ne");
        assertEquals(List.of("a", "b", "c", "d"), lines);
        assertEquals(List.of(), BridgeUtil.sanitizeLines("   \n\r  "));
    }

    @Test
    void validatesTokens() {
        assertTrue(BridgeUtil.validToken("secret123", "secret123"));
        assertFalse(BridgeUtil.validToken("secret123", "secret124"));
        assertFalse(BridgeUtil.validToken("secret123", null));
        assertFalse(BridgeUtil.validToken("", ""));
        assertEquals("****5678", BridgeUtil.maskToken("12345678"));
    }

    @Test
    void buildsEscapedJsonPayload() {
        String json = BridgeUtil.buildPayload("chat", "Steve", "hi \"there\"\n\\ok");
        assertEquals("{\"type\":\"chat\",\"player\":\"Steve\",\"message\":\"hi \\\"there\\\"\\n\\\\ok\"}", json);
    }
}
