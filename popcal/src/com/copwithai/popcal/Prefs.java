package com.copwithai.popcal;

import android.content.Context;
import android.content.SharedPreferences;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

public final class Prefs {
    private static final String NAME = "popcal_prefs";
    private static final String KEY_EVENTS = "events_lines";
    private static final String KEY_PINNED = "pinned_id";
    private static final String KEY_MODE = "panel_mode";      // 0 = Days, 1 = Clock+Days, 2 = Year
    private static final String KEY_THEME = "theme_id";       // 0 = Black, 1 = Charcoal, 2 = Light
    private static final String KEY_ACCENT = "accent_id";     // 0 = Red, 1 = Amber, 2 = Mint, 3 = Mono
    private static final String KEY_MON_START = "week_mon";
    private static final String KEY_DIM_PAST = "dim_past";
    private static final String KEY_MONTH_OFFSET = "month_offset";
    private static final String KEY_INIT = "seeded_v1";

    public static final int MODE_DAYS = 0;
    public static final int MODE_CLOCK = 1;
    public static final int MODE_YEAR = 2;

    public static final int THEME_BLACK = 0;
    public static final int THEME_CHARCOAL = 1;
    public static final int THEME_LIGHT = 2;

    public static final int ACCENT_RED = 0;
    public static final int ACCENT_AMBER = 1;
    public static final int ACCENT_MINT = 2;
    public static final int ACCENT_MONO = 3;

    private Prefs() {}

    private static SharedPreferences sp(Context ctx) {
        return ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public static void ensureSeeded(Context ctx) {
        SharedPreferences p = sp(ctx);
        if (p.getBoolean(KEY_INIT, false)) return;
        LocalDate today = LocalDate.now();
        List<CountEvent> list = new ArrayList<>();
        LocalDate newYear = LocalDate.of(today.getYear() + 1, 1, 1);
        CountEvent first = CountEvent.create("New Year", newYear, today, true);
        list.add(first);
        saveEvents(ctx, list);
        p.edit()
                .putString(KEY_PINNED, first.id)
                .putBoolean(KEY_INIT, true)
                .putInt(KEY_MODE, MODE_DAYS)
                .putInt(KEY_THEME, THEME_BLACK)
                .putInt(KEY_ACCENT, ACCENT_RED)
                .putBoolean(KEY_MON_START, true)
                .putBoolean(KEY_DIM_PAST, true)
                .putInt(KEY_MONTH_OFFSET, 0)
                .apply();
    }

    public static List<CountEvent> loadEvents(Context ctx) {
        ensureSeeded(ctx);
        String raw = sp(ctx).getString(KEY_EVENTS, "");
        List<CountEvent> out = new ArrayList<>();
        if (raw == null || raw.isEmpty()) return out;
        String[] lines = raw.split("\n");
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) continue;
            CountEvent ev = CountEvent.fromSimpleJson(trimmed);
            if (ev != null) out.add(ev);
        }
        return out;
    }

    public static void saveEvents(Context ctx, List<CountEvent> events) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < events.size(); i++) {
            if (i > 0) sb.append('\n');
            sb.append(events.get(i).toJsonLine());
        }
        sp(ctx).edit().putString(KEY_EVENTS, sb.toString()).apply();
    }

    public static String getPinnedId(Context ctx) {
        ensureSeeded(ctx);
        return sp(ctx).getString(KEY_PINNED, "");
    }

    public static void setPinnedId(Context ctx, String id) {
        sp(ctx).edit().putString(KEY_PINNED, id == null ? "" : id).apply();
    }

    public static CountEvent getPinnedEvent(Context ctx, List<CountEvent> events) {
        if (events == null || events.isEmpty()) return null;
        String pinned = getPinnedId(ctx);
        for (CountEvent ev : events) {
            if (ev.id.equals(pinned)) return ev;
        }
        return events.get(0);
    }

    public static int getMode(Context ctx) {
        ensureSeeded(ctx);
        return sp(ctx).getInt(KEY_MODE, MODE_DAYS);
    }

    public static void setMode(Context ctx, int mode) {
        sp(ctx).edit().putInt(KEY_MODE, mode).apply();
    }

    public static int getTheme(Context ctx) {
        ensureSeeded(ctx);
        return sp(ctx).getInt(KEY_THEME, THEME_BLACK);
    }

    public static void setTheme(Context ctx, int theme) {
        sp(ctx).edit().putInt(KEY_THEME, theme).apply();
    }

    public static int getAccent(Context ctx) {
        ensureSeeded(ctx);
        return sp(ctx).getInt(KEY_ACCENT, ACCENT_RED);
    }

    public static void setAccent(Context ctx, int accent) {
        sp(ctx).edit().putInt(KEY_ACCENT, accent).apply();
    }

    public static boolean isMondayStart(Context ctx) {
        ensureSeeded(ctx);
        return sp(ctx).getBoolean(KEY_MON_START, true);
    }

    public static void setMondayStart(Context ctx, boolean mon) {
        sp(ctx).edit().putBoolean(KEY_MON_START, mon).apply();
    }

    public static boolean isDimPast(Context ctx) {
        ensureSeeded(ctx);
        return sp(ctx).getBoolean(KEY_DIM_PAST, true);
    }

    public static void setDimPast(Context ctx, boolean dim) {
        sp(ctx).edit().putBoolean(KEY_DIM_PAST, dim).apply();
    }

    public static int getMonthOffset(Context ctx) {
        return sp(ctx).getInt(KEY_MONTH_OFFSET, 0);
    }

    public static void shiftMonthOffset(Context ctx, int delta) {
        int next = Math.max(-24, Math.min(60, getMonthOffset(ctx) + delta));
        sp(ctx).edit().putInt(KEY_MONTH_OFFSET, next).apply();
    }

    public static void resetMonthOffset(Context ctx) {
        sp(ctx).edit().putInt(KEY_MONTH_OFFSET, 0).apply();
    }

    public static YearMonth displayedMonth(Context ctx, LocalDate today) {
        return YearMonth.from(today).plusMonths(getMonthOffset(ctx));
    }

    public static int accentColor(int accentId, int themeId) {
        switch (accentId) {
            case ACCENT_AMBER: return 0xFFF59E0B;
            case ACCENT_MINT:  return 0xFF10B981;
            case ACCENT_MONO:  return themeId == THEME_LIGHT ? 0xFF111111 : 0xFFFFFFFF;
            case ACCENT_RED:
            default:           return 0xFFD71921;
        }
    }
}
