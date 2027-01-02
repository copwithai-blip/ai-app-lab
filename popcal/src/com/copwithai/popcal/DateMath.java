package com.copwithai.popcal;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

public final class DateMath {
    private DateMath() {}

    /**
     * Resolves a target date for display. If repeatYearly is true and the date already
     * passed this calendar year, advances to the next year (clamping Feb 29 to Feb 28).
     */
    public static LocalDate effectiveTarget(LocalDate base, boolean repeatYearly, LocalDate today) {
        if (!repeatYearly) return base;
        LocalDate candidate = safeWithYear(base, today.getYear());
        if (candidate.isBefore(today)) {
            candidate = safeWithYear(base, today.getYear() + 1);
        }
        return candidate;
    }

    private static LocalDate safeWithYear(LocalDate date, int year) {
        if (date.getMonth() == Month.FEBRUARY && date.getDayOfMonth() == 29 && !LocalDate.of(year, 1, 1).isLeapYear()) {
            return LocalDate.of(year, Month.FEBRUARY, 28);
        }
        return LocalDate.of(year, date.getMonthValue(), date.getDayOfMonth());
    }

    /** Signed days from today to target: >0 future, 0 today, <0 past. */
    public static long daysBetween(LocalDate today, LocalDate target) {
        return ChronoUnit.DAYS.between(today, target);
    }

    /** Short uppercase label like "DAYS LEFT", "TODAY", "DAYS AGO". */
    public static String statusLabel(long signedDays) {
        if (signedDays > 1) return "DAYS LEFT";
        if (signedDays == 1) return "DAY LEFT";
        if (signedDays == 0) return "TODAY";
        if (signedDays == -1) return "DAY AGO";
        return "DAYS AGO";
    }

    /** Short uppercase date like "APR 3". */
    public static String shortDate(LocalDate date) {
        return date.getMonth().getDisplayName(TextStyle.SHORT, Locale.US).toUpperCase(Locale.US)
                + " " + date.getDayOfMonth();
    }

    /** Full uppercase weekday like "WEDNESDAY". */
    public static String weekdayUpper(LocalDate date) {
        return date.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.US).toUpperCase(Locale.US);
    }

    /** Short uppercase month like "DEC". */
    public static String monthShortUpper(YearMonth ym) {
        return ym.getMonth().getDisplayName(TextStyle.SHORT, Locale.US).toUpperCase(Locale.US);
    }

    /** Days remaining in the year (Dec 31 -> 0, Dec 30 -> 1). */
    public static int daysLeftInYear(LocalDate today) {
        return today.lengthOfYear() - today.getDayOfYear();
    }

    /** Progress fraction in [0, 1] from start to target relative to today. */
    public static float eventProgress(LocalDate created, LocalDate target, LocalDate today) {
        if (today.isAfter(target) || today.isEqual(target)) return 1f;
        LocalDate start = (created != null && created.isBefore(target)) ? created : target.minusDays(30);
        if (today.isBefore(start)) return 0f;
        long total = Math.max(1L, ChronoUnit.DAYS.between(start, target));
        long done = Math.max(0L, ChronoUnit.DAYS.between(start, today));
        return clamp01((float) done / (float) total);
    }

    /** Progress fraction in [0, 1] through the current year. */
    public static float yearProgress(LocalDate today) {
        int len = Math.max(1, today.lengthOfYear());
        return clamp01((float) today.getDayOfYear() / (float) len);
    }

    /** Progress fraction in [0, 1] through the current day given minute-of-day (0..1439). */
    public static float dayProgress(int hour24, int minute) {
        int totalMin = Math.max(0, Math.min(1439, hour24 * 60 + minute));
        return clamp01(totalMin / 1439f);
    }

    /**
     * Returns a 42-element array (6 rows x 7 cols) for a month calendar.
     * Values > 0 are day numbers of that month; 0 means empty padding cell.
     */
    public static int[] monthGrid(YearMonth ym, boolean startMonday) {
        int[] grid = new int[42];
        DayOfWeek first = ym.atDay(1).getDayOfWeek();
        int offset = startMonday ? (first.getValue() - 1) : (first.getValue() % 7);
        int days = ym.lengthOfMonth();
        for (int d = 1; d <= days; d++) {
            grid[offset + d - 1] = d;
        }
        return grid;
    }

    /** Number of active rows (4, 5, or 6) needed to display the given month cleanly. */
    public static int monthRowCount(YearMonth ym, boolean startMonday) {
        DayOfWeek first = ym.atDay(1).getDayOfWeek();
        int offset = startMonday ? (first.getValue() - 1) : (first.getValue() % 7);
        int totalCells = offset + ym.lengthOfMonth();
        return (totalCells + 6) / 7;
    }

    public static float clamp01(float v) {
        if (v < 0f) return 0f;
        if (v > 1f) return 1f;
        return v;
    }
}
