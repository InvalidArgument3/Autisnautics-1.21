package com.invalidargument3.steambridge;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

/** Pure-Java sanitization, auth, and payload helpers (no MC/NeoForge imports). */
final class BridgeUtil {

    static final int MAX_MSG_CHARS = 500;
    static final int MAX_LINES = 4;
    static final int MAX_SENDER_CHARS = 48;

    private BridgeUtil() {}

    static boolean validToken(String expected, String supplied) {
        if (expected == null || expected.isEmpty() || supplied == null) return false;
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                supplied.getBytes(StandardCharsets.UTF_8));
    }

    static String maskToken(String t) {
        if (t == null || t.length() <= 4) return "****";
        return "****" + t.substring(t.length() - 4);
    }

    static String sanitizeSender(String raw) {
        String s = stripFormatting(raw).replaceAll("[\\r\\n\\t]+", " ").trim();
        if (s.isEmpty()) return "Steam";
        return s.length() > MAX_SENDER_CHARS ? s.substring(0, MAX_SENDER_CHARS) : s;
    }

    static List<String> sanitizeLines(String raw) {
        if (raw == null || raw.isEmpty()) return List.of();
        String cleaned = stripFormatting(raw).replace("\r\n", "\n").replace('\r', '\n');
        if (cleaned.length() > MAX_MSG_CHARS) {
            cleaned = cleaned.substring(0, MAX_MSG_CHARS) + "...";
        }
        List<String> out = new ArrayList<>();
        for (String part : cleaned.split("\n")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                out.add(trimmed);
                if (out.size() >= MAX_LINES) break;
            }
        }
        return out;
    }

    static String stripFormatting(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\u00A7') {
                if (i + 1 < s.length()) i++;
                continue;
            }
            if (c < 0x20 && c != '\n' && c != '\r' && c != '\t') continue;
            if (c == 0x7F) continue;
            sb.append(c);
        }
        return sb.toString();
    }

    static String buildPayload(String type, String player, String message) {
        StringBuilder sb = new StringBuilder(64);
        sb.append("{\"type\":").append(jsonString(type));
        if (player != null) sb.append(",\"player\":").append(jsonString(player));
        if (message != null) sb.append(",\"message\":").append(jsonString(message));
        sb.append('}');
        return sb.toString();
    }

    static String jsonString(String s) {
        if (s == null) return "null";
        StringBuilder sb = new StringBuilder(s.length() + 2);
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        sb.append('"');
        return sb.toString();
    }
}
