package com.copwithai.popcal;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Pure Canvas renderer for Pop Cal so both the home screen widget and in-app live preview
 * share identical geometry, dot-matrix typography, and zero-clipping calendar math.
 */
public final class WidgetRenderer {
    // Keep RemoteViews ARGB_8888 bitmaps safely under Android Binder limits on older launchers.
    private static final int MAX_WIDGET_PIXELS = 240_000;

    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("h:mm", Locale.US);
    private static final DateTimeFormatter AMPM_FMT = DateTimeFormatter.ofPattern("a", Locale.US);

    private static final class Palette {
        final int cardBg;
        final int border;
        final int divider;
        final int textPrimary;
        final int textMuted;
        final int textPast;
        final int accent;
        final int onAccent;
        final int arcTrack;
        final int pillBg;
        final int sunDot;

        Palette(int themeId, int accentId) {
            accent = Prefs.accentColor(accentId, themeId);
            if (themeId == Prefs.THEME_LIGHT) {
                cardBg = 0xFFF5F5F2;
                border = 0xFFDCDCD6;
                divider = 0xFFE2E2DC;
                textPrimary = 0xFF121212;
                textMuted = 0xFF6B6B68;
                textPast = 0xFFB0B0AA;
                arcTrack = 0xFFD2D2CC;
                pillBg = 0xFFE9E9E4;
                sunDot = 0xFFEAB308;
            } else if (themeId == Prefs.THEME_CHARCOAL) {
                cardBg = 0xFF1A1A1A;
                border = 0xFF2F2F2F;
                divider = 0xFF2C2C2C;
                textPrimary = 0xFFFFFFFF;
                textMuted = 0xFF8E8E93;
                textPast = 0xFF6E6E74;
                arcTrack = 0xFF343436;
                pillBg = 0xFF262628;
                sunDot = 0xFFFFD60A;
            } else {
                cardBg = 0xFF060606;
                border = 0xFF232323;
                divider = 0xFF1D1D1D;
                textPrimary = 0xFFFFFFFF;
                textMuted = 0xFF86868B;
                textPast = 0xFF6A6A70;
                arcTrack = 0xFF2C2C2E;
                pillBg = 0xFF18181A;
                sunDot = 0xFFFFD60A;
            }
            onAccent = (accentId == Prefs.ACCENT_MONO && themeId != Prefs.THEME_LIGHT)
                    ? 0xFF0A0A0A
                    : (accentId == Prefs.ACCENT_AMBER ? 0xFF111111 : 0xFFFFFFFF);
        }
    }

    private WidgetRenderer() {}

    public static Bitmap renderForWidget(Context ctx, int widthPx, int heightPx, boolean drawCardBg) {
        int w = Math.max(400, widthPx);
        int h = Math.max(180, heightPx);
        long pixels = (long) w * (long) h;
        if (pixels > MAX_WIDGET_PIXELS) {
            float scale = (float) Math.sqrt((double) MAX_WIDGET_PIXELS / (double) pixels);
            w = Math.max(400, Math.round(w * scale));
            h = Math.max(180, Math.round(h * scale));
        }
        return render(ctx, w, h, drawCardBg, false);
    }

    public static Bitmap renderForPreview(Context ctx, int widthPx, int heightPx) {
        return render(ctx, Math.max(400, widthPx), Math.max(180, heightPx), true, true);
    }

    public static Bitmap render(Context ctx, int w, int h, boolean drawCardBg, boolean drawStaticClock) {
        int themeId = Prefs.getTheme(ctx);
        int accentId = Prefs.getAccent(ctx);
        int mode = Prefs.getMode(ctx);
        boolean monStart = Prefs.isMondayStart(ctx);
        boolean dimPast = Prefs.isDimPast(ctx);
        LocalDate today = LocalDate.now();
        YearMonth displayed = Prefs.displayedMonth(ctx, today);
        List<CountEvent> events = Prefs.loadEvents(ctx);
        CountEvent pinned = Prefs.getPinnedEvent(ctx, events);

        Palette pal = new Palette(themeId, accentId);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        float padX = w * 0.044f;
        float padY = h * 0.095f;
        float splitX = w * 0.425f;

        if (drawCardBg) {
            float radius = Math.min(w, h) * 0.16f;
            RectF card = new RectF(1f, 1f, w - 1f, h - 1f);
            p.setStyle(Paint.Style.FILL);
            p.setColor(pal.cardBg);
            c.drawRoundRect(card, radius, radius, p);

            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1.2f, h * 0.005f));
            p.setColor(pal.border);
            c.drawRoundRect(card, radius, radius, p);
        }

        // Subtle divider between left hero panel and right calendar panel.
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, w * 0.0018f));
        p.setColor(pal.divider);
        c.drawLine(splitX, padY * 1.15f, splitX, h - padY * 1.15f, p);

        // --- LEFT PANEL ---
        float leftX = padX;
        float leftW = splitX - padX - w * 0.025f;
        String weekday = DateMath.weekdayUpper(today);
        float headerDotH = h * 0.072f;
        drawDotTextLeft(c, p, weekday, leftX, padY + headerDotH * 0.05f, headerDotH, leftW, 1.0f, pal.accent);

        if (mode == Prefs.MODE_CLOCK) {
            renderLeftClock(c, p, pal, leftX, leftW, padY, h, today, pinned, drawStaticClock);
        } else if (mode == Prefs.MODE_YEAR) {
            int leftDays = DateMath.daysLeftInYear(today);
            float progress = DateMath.yearProgress(today);
            String title = String.valueOf(today.getYear()) + " LEFT";
            String footer = "DAY " + today.getDayOfYear() + "/" + today.lengthOfYear();
            renderLeftHero(c, p, pal, leftX, leftW, padY, h, String.valueOf(leftDays), title, footer, progress, false);
        } else {
            if (pinned != null) {
                LocalDate target = pinned.effectiveTarget(today);
                long signed = DateMath.daysBetween(today, target);
                String heroNum = String.valueOf(Math.abs(signed));
                String topLabel = DateMath.statusLabel(signed);
                String shortTitle = shorten(pinned.title, 11).toUpperCase(Locale.US);
                String footer = shortTitle.isEmpty()
                        ? DateMath.shortDate(target)
                        : DateMath.shortDate(target) + " " + shortTitle;
                float progress = DateMath.eventProgress(pinned.createdDate, target, today);
                renderLeftHero(c, p, pal, leftX, leftW, padY, h, heroNum, topLabel, footer, progress, false);
            } else {
                int leftDays = DateMath.daysLeftInYear(today);
                float progress = DateMath.yearProgress(today);
                renderLeftHero(c, p, pal, leftX, leftW, padY, h,
                        String.valueOf(leftDays), "DAYS LEFT", "NEW YEAR", progress, false);
            }
        }

        // --- RIGHT PANEL (CALENDAR GRID) ---
        float calLeft = splitX + w * 0.028f;
        float calRight = w - padX;
        float calW = calRight - calLeft;
        renderCalendar(c, p, pal, calLeft, calW, padY, h, today, displayed, events, pinned, monStart, dimPast,
                Prefs.getMonthOffset(ctx) != 0);

        return bmp;
    }

    private static void renderLeftHero(Canvas c, Paint p, Palette pal,
                                       float leftX, float leftW, float padY, float h,
                                       String number, String label, String footer,
                                       float progress, boolean useSunDot) {
        // Subtle status label above hero dot-matrix number
        p.setStyle(Paint.Style.FILL);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        p.setColor(pal.textMuted);
        float labelSize = h * 0.056f;
        p.setTextSize(labelSize);
        p.setTextAlign(Paint.Align.LEFT);
        p.setLetterSpacing(0.10f);
        float labelY = padY + h * 0.175f;
        c.drawText(label, leftX, labelY, p);
        p.setLetterSpacing(0f);

        // Iconic white dot-matrix hero number (auto-fits 1..4 digits cleanly)
        float maxHeroH = h * 0.34f;
        float heroY = labelY + h * 0.055f;
        drawDotTextLeft(c, p, number, leftX, heroY, maxHeroH, leftW, 0.9f, pal.textPrimary);

        // Bottom arc progress indicator (matching screenshot's horizon curve)
        float arcY = h - padY - h * 0.03f;
        drawHorizonArc(c, p, pal, leftX, leftW, arcY, h * 0.075f, progress, useSunDot ? pal.sunDot : pal.accent);

        // Crisp target date / short label above arc
        float footerH = h * 0.056f;
        float footerY = arcY - h * 0.195f;
        drawDotTextLeft(c, p, shorten(footer, 13), leftX, footerY, footerH, leftW, 0.9f, pal.accent);
    }

    private static void renderLeftClock(Canvas c, Paint p, Palette pal,
                                        float leftX, float leftW, float padY, float h,
                                        LocalDate today, CountEvent pinned, boolean drawStaticClock) {
        LocalTime now = LocalTime.now();
        float dayProg = DateMath.dayProgress(now.getHour(), now.getMinute());

        if (drawStaticClock) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(pal.textPrimary);
            p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
            p.setTextSize(h * 0.255f);
            p.setTextAlign(Paint.Align.LEFT);
            String timeStr = now.format(CLOCK_FMT);
            float timeY = h * 0.50f;
            c.drawText(timeStr, leftX - h * 0.01f, timeY, p);

            float tw = p.measureText(timeStr);
            String ampm = now.format(AMPM_FMT).toUpperCase(Locale.US);
            drawDotTextLeft(c, p, ampm, leftX + tw + h * 0.025f, timeY - h * 0.07f,
                    h * 0.068f, Math.max(20f, leftW - tw), 0.9f, pal.textMuted);
        }

        // Compact days-count badge right above the day-progress sun arc
        String badge;
        if (pinned != null) {
            LocalDate target = pinned.effectiveTarget(today);
            long signed = DateMath.daysBetween(today, target);
            badge = (signed == 0)
                    ? "TODAY · " + DateMath.shortDate(target)
                    : Math.abs(signed) + (signed > 0 ? "D LEFT · " : "D AGO · ") + DateMath.shortDate(target);
        } else {
            badge = DateMath.daysLeftInYear(today) + "D LEFT IN " + today.getYear();
        }
        p.setStyle(Paint.Style.FILL);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        p.setTextSize(h * 0.052f);
        float pillPadH = h * 0.032f;
        float pillH = h * 0.115f;
        float pillY = h - padY - h * 0.255f;
        float textW = Math.min(leftW - pillPadH * 2.4f, p.measureText(badge));
        float dotR = h * 0.015f;
        RectF pill = new RectF(leftX, pillY, leftX + Math.min(leftW, textW + pillPadH * 2.1f + dotR * 2.8f), pillY + pillH);
        p.setColor(pal.pillBg);
        c.drawRoundRect(pill, pillH * 0.5f, pillH * 0.5f, p);

        p.setColor(pal.accent);
        c.drawCircle(pill.left + pillPadH * 0.95f, pill.centerY(), dotR, p);

        p.setColor(pal.textPrimary);
        p.setTextAlign(Paint.Align.LEFT);
        Paint.FontMetrics fm = p.getFontMetrics();
        float textBase = pill.centerY() - (fm.ascent + fm.descent) * 0.5f;
        c.drawText(badge, pill.left + pillPadH * 1.15f + dotR * 2.2f, textBase, p);

        // Day progress horizon arc with glowing sun dot (just like the screenshot)
        float arcY = h - padY - h * 0.025f;
        drawHorizonArc(c, p, pal, leftX, leftW, arcY, h * 0.068f, dayProg, pal.sunDot);
    }

    private static void drawHorizonArc(Canvas c, Paint p, Palette pal,
                                       float leftX, float width, float baseY, float arcLift,
                                       float progress, int dotColor) {
        float t = DateMath.clamp01(progress);
        float x0 = leftX + width * 0.02f;
        float x2 = leftX + width * 0.96f;
        float x1 = (x0 + x2) * 0.5f;
        float y0 = baseY;
        float y2 = baseY;
        float y1 = baseY - arcLift * 2f;

        // Subtle track curve
        Path track = new Path();
        track.moveTo(x0, y0);
        track.quadTo(x1, y1, x2, y2);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.5f, arcLift * 0.09f));
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(pal.arcTrack);
        c.drawPath(track, p);

        // Active filled segment up to t (sample cleanly)
        Path active = new Path();
        active.moveTo(x0, y0);
        int steps = 20;
        for (int i = 1; i <= steps; i++) {
            float u = (t * i) / steps;
            float inv = 1f - u;
            float px = inv * inv * x0 + 2f * inv * u * x1 + u * u * x2;
            float py = inv * inv * y0 + 2f * inv * u * y1 + u * u * y2;
            active.lineTo(px, py);
        }
        p.setColor(dotColor);
        p.setAlpha(155);
        c.drawPath(active, p);
        p.setAlpha(255);

        // Subtle endpoint ticks (matching screenshot's minimal markers)
        p.setStyle(Paint.Style.FILL);
        p.setColor(pal.textPast);
        float tickR = Math.max(1.4f, arcLift * 0.08f);
        c.drawCircle(x0, y0 + tickR * 3.0f, tickR, p);
        c.drawCircle(x2, y2 + tickR * 3.0f, tickR, p);

        // Position of indicator dot along quadratic curve
        float inv = 1f - t;
        float dx = inv * inv * x0 + 2f * inv * t * x1 + t * t * x2;
        float dy = inv * inv * y0 + 2f * inv * t * y1 + t * t * y2;

        float dotR = Math.max(4f, arcLift * 0.25f);
        p.setColor(dotColor);
        p.setAlpha(65);
        c.drawCircle(dx, dy, dotR * 1.9f, p);
        p.setAlpha(255);
        c.drawCircle(dx, dy, dotR, p);
    }

    private static void renderCalendar(Canvas c, Paint p, Palette pal,
                                       float calLeft, float calW, float padY, float h,
                                       LocalDate today, YearMonth displayed,
                                       List<CountEvent> events, CountEvent pinned,
                                       boolean monStart, boolean dimPast, boolean isShifted) {
        // Month header row
        String monthStr = DateMath.monthShortUpper(displayed);
        float monthDotH = h * 0.072f;
        float monthW = drawDotTextLeft(c, p, monthStr, calLeft + calW * 0.015f,
                padY + monthDotH * 0.05f, monthDotH, calW * 0.55f, 1.0f, pal.accent);

        // Show year softly when browsing another year or right beside month
        p.setStyle(Paint.Style.FILL);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        p.setTextSize(h * 0.054f);
        p.setColor(isShifted ? pal.textPrimary : pal.textMuted);
        p.setTextAlign(Paint.Align.LEFT);
        String yr = String.valueOf(displayed.getYear());
        c.drawText(yr, calLeft + calW * 0.015f + monthW + calW * 0.03f, padY + monthDotH * 0.92f, p);

        // Minimal < and > month-nav chevrons at top right
        float chevY = padY + monthDotH * 0.54f;
        float chevS = h * 0.028f;
        float rightChevX = calLeft + calW * 0.955f;
        float leftChevX = calLeft + calW * 0.845f;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.8f, h * 0.009f));
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(pal.textMuted);

        Path lp = new Path();
        lp.moveTo(leftChevX + chevS * 0.55f, chevY - chevS);
        lp.lineTo(leftChevX - chevS * 0.55f, chevY);
        lp.lineTo(leftChevX + chevS * 0.55f, chevY + chevS);
        c.drawPath(lp, p);

        Path rp = new Path();
        rp.moveTo(rightChevX - chevS * 0.55f, chevY - chevS);
        rp.lineTo(rightChevX + chevS * 0.55f, chevY);
        rp.lineTo(rightChevX - chevS * 0.55f, chevY + chevS);
        c.drawPath(rp, p);

        // Weekday header row
        String[] headers = monStart
                ? new String[]{"M", "T", "W", "T", "F", "S", "S"}
                : new String[]{"S", "M", "T", "W", "T", "F", "S"};
        float colW = calW / 7f;
        float dowY = padY + h * 0.175f;
        p.setStyle(Paint.Style.FILL);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        p.setTextSize(h * 0.056f);
        p.setColor(pal.textMuted);
        p.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < 7; i++) {
            c.drawText(headers[i], calLeft + colW * (i + 0.5f), dowY, p);
        }

        // Collect event day markers for the displayed month
        Set<Integer> eventDays = new HashSet<>();
        int pinnedDay = -1;
        for (CountEvent ev : events) {
            LocalDate eff = ev.effectiveTarget(today);
            if (YearMonth.from(eff).equals(displayed)) {
                eventDays.add(eff.getDayOfMonth());
                if (pinned != null && ev.id.equals(pinned.id)) {
                    pinnedDay = eff.getDayOfMonth();
                }
            } else if (ev.repeatYearly && ev.targetDate.getMonthValue() == displayed.getMonthValue()) {
                int dom = Math.min(ev.targetDate.getDayOfMonth(), displayed.lengthOfMonth());
                eventDays.add(dom);
            }
        }

        // Calendar grid rows
        int[] grid = DateMath.monthGrid(displayed, monStart);
        int rows = DateMath.monthRowCount(displayed, monStart);
        float gridTop = dowY + h * 0.045f;
        float gridBottom = h - padY * 0.65f;
        float rowH = (gridBottom - gridTop) / Math.max(5, rows);

        float dayTextSize = Math.min(rowH * 0.60f, colW * 0.52f);
        p.setTextSize(dayTextSize);
        Paint.FontMetrics fm = p.getFontMetrics();
        float circleR = Math.min(rowH, colW) * 0.43f;

        for (int r = 0; r < rows; r++) {
            float cy = gridTop + rowH * (r + 0.5f);
            float baseY = cy - (fm.ascent + fm.descent) * 0.5f;
            for (int col = 0; col < 7; col++) {
                int day = grid[r * 7 + col];
                if (day <= 0) continue;

                float cx = calLeft + colW * (col + 0.5f);
                LocalDate cellDate = displayed.atDay(day);
                boolean isToday = cellDate.equals(today);
                boolean isPast = dimPast && cellDate.isBefore(today);
                boolean isPinned = (day == pinnedDay);
                boolean isEvent = eventDays.contains(day);

                if (isToday) {
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(pal.accent);
                    c.drawCircle(cx, cy, circleR, p);
                    p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
                    p.setColor(pal.onAccent);
                    c.drawText(String.valueOf(day), cx, baseY, p);
                } else {
                    if (isPinned) {
                        p.setStyle(Paint.Style.STROKE);
                        p.setStrokeWidth(Math.max(1.5f, circleR * 0.14f));
                        p.setColor(pal.accent);
                        c.drawCircle(cx, cy, circleR * 0.94f, p);
                    }
                    p.setStyle(Paint.Style.FILL);
                    p.setTypeface(Typeface.create(Typeface.SANS_SERIF, isPinned ? Typeface.BOLD : Typeface.NORMAL));
                    p.setColor(isPast ? pal.textPast : pal.textPrimary);
                    c.drawText(String.valueOf(day), cx, baseY, p);

                    if (isEvent && !isPinned) {
                        p.setColor(pal.accent);
                        float dr = Math.max(1.8f, circleR * 0.14f);
                        c.drawCircle(cx, cy + circleR * 0.88f, dr, p);
                    }
                }
            }
        }
    }

    private static float drawDotTextLeft(Canvas c, Paint p, String text,
                                         float x, float topY, float targetH,
                                         float maxW, float charGapUnits, int color) {
        if (text == null || text.isEmpty()) return 0f;
        float unitsW = DotFont.measureUnits(text, charGapUnits);
        float pitchByH = targetH / DotFont.ROWS;
        float pitchByW = (unitsW > 0f) ? (maxW / unitsW) : pitchByH;
        float pitch = Math.min(pitchByH, pitchByW);
        float radius = pitch * 0.41f;
        float yOffset = topY + (targetH - pitch * DotFont.ROWS) * 0.5f;

        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        float cursor = x;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch == ' ') {
                cursor += (2.5f + charGapUnits) * pitch;
                continue;
            }
            String[] rows = DotFont.glyph(ch);
            for (int r = 0; r < DotFont.ROWS; r++) {
                String row = rows[r];
                for (int col = 0; col < DotFont.COLS; col++) {
                    if (row.charAt(col) == '#') {
                        c.drawCircle(cursor + (col + 0.5f) * pitch,
                                yOffset + (r + 0.5f) * pitch,
                                radius, p);
                    }
                }
            }
            cursor += (DotFont.COLS + charGapUnits) * pitch;
        }
        return cursor - x - (charGapUnits * pitch);
    }

    private static String shorten(String s, int max) {
        if (s == null) return "";
        String t = s.trim();
        if (t.length() <= max) return t;
        return t.substring(0, Math.max(1, max - 1)).trim() + ".";
    }
}
