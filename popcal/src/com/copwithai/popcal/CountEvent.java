package com.copwithai.popcal;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.UUID;

public final class CountEvent {
    public String id;
    public String title;
    public LocalDate targetDate;
    public LocalDate createdDate;
    public boolean repeatYearly;

    public CountEvent(String id, String title, LocalDate targetDate, LocalDate createdDate, boolean repeatYearly) {
        this.id = (id == null || id.isEmpty()) ? UUID.randomUUID().toString() : id;
        this.title = (title == null) ? "" : title.trim();
        this.targetDate = targetDate;
        this.createdDate = (createdDate != null) ? createdDate : targetDate;
        this.repeatYearly = repeatYearly;
    }

    public static CountEvent create(String title, LocalDate targetDate, LocalDate today, boolean repeatYearly) {
        return new CountEvent(UUID.randomUUID().toString(), title, targetDate, today, repeatYearly);
    }

    public LocalDate effectiveTarget(LocalDate today) {
        return DateMath.effectiveTarget(targetDate, repeatYearly, today);
    }

    public String toJsonLine() {
        return "{\"id\":\"" + escape(id)
                + "\",\"title\":\"" + escape(title)
                + "\",\"target\":\"" + targetDate.toString()
                + "\",\"created\":\"" + createdDate.toString()
                + "\",\"repeat\":" + (repeatYearly ? "true" : "false")
                + "}";
    }

    public static CountEvent fromSimpleJson(String obj) {
        if (obj == null) return null;
        String id = extractString(obj, "id");
        String title = extractString(obj, "title");
        String targetStr = extractString(obj, "target");
        String createdStr = extractString(obj, "created");
        boolean repeat = extractBool(obj, "repeat");
        if (targetStr == null) return null;
        try {
            LocalDate target = LocalDate.parse(targetStr);
            LocalDate created = (createdStr != null) ? LocalDate.parse(createdStr) : target;
            return new CountEvent(id, title, target, created, repeat);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    // Minimal escaping so CountEvent stays pure Java and testable without android.org.json stubs.
    static String escape(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\\': sb.append("\\\\"); break;
                case '"': sb.append("\\\""); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default: sb.append(c); break;
            }
        }
        return sb.toString();
    }

    static String unescape(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char next = s.charAt(++i);
                switch (next) {
                    case 'n': sb.append('\n'); break;
                    case 'r': sb.append('\r'); break;
                    case 't': sb.append('\t'); break;
                    case '"': sb.append('"'); break;
                    case '\\': sb.append('\\'); break;
                    default: sb.append(next); break;
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static String extractString(String obj, String key) {
        String needle = "\"" + key + "\":\"";
        int start = obj.indexOf(needle);
        if (start < 0) return null;
        start += needle.length();
        StringBuilder sb = new StringBuilder();
        for (int i = start; i < obj.length(); i++) {
            char c = obj.charAt(i);
            if (c == '\\' && i + 1 < obj.length()) {
                sb.append(c).append(obj.charAt(++i));
            } else if (c == '"') {
                return unescape(sb.toString());
            } else {
                sb.append(c);
            }
        }
        return null;
    }

    private static boolean extractBool(String obj, String key) {
        String needle = "\"" + key + "\":";
        int start = obj.indexOf(needle);
        if (start < 0) return false;
        return obj.startsWith("true", start + needle.length());
    }
}
