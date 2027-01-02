package com.copwithai.popcal;

import java.time.LocalDate;
import java.time.YearMonth;

/**
 * Standalone pure-Java self-check for DateMath, DotFont, and CountEvent.
 */
public final class SelfCheck {
    private static int passed = 0;

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAIL: " + msg);
        passed++;
    }

    public static void main(String[] args) {
        LocalDate dec30 = LocalDate.of(2026, 12, 30);
        check(DateMath.daysBetween(dec30, LocalDate.of(2027, 4, 3)) == 94, "Dec 30 2026 -> Apr 3 2027 = 94 days");
        check(DateMath.daysBetween(dec30, dec30) == 0, "same day = 0");
        check(DateMath.daysBetween(dec30, LocalDate.of(2026, 12, 29)) == -1, "yesterday = -1");
        check(DateMath.statusLabel(94).equals("DAYS LEFT"), "label 94");
        check(DateMath.statusLabel(1).equals("DAY LEFT"), "label 1");
        check(DateMath.statusLabel(0).equals("TODAY"), "label 0");
        check(DateMath.statusLabel(-1).equals("DAY AGO"), "label -1");
        check(DateMath.statusLabel(-5).equals("DAYS AGO"), "label -5");
        check(DateMath.weekdayUpper(dec30).equals("WEDNESDAY"), "Dec 30 2026 is Wednesday");
        check(DateMath.shortDate(LocalDate.of(2027, 4, 3)).equals("APR 3"), "APR 3 format");
        check(DateMath.daysLeftInYear(dec30) == 1, "days left in 2026 from Dec 30 = 1");
        check(DateMath.daysLeftInYear(LocalDate.of(2026, 12, 31)) == 0, "Dec 31 -> 0 left");

        // Yearly rollover & leap day safety
        check(DateMath.effectiveTarget(LocalDate.of(2020, 4, 3), true, dec30).equals(LocalDate.of(2027, 4, 3)),
                "yearly repeat advances passed date to 2027");
        check(DateMath.effectiveTarget(LocalDate.of(2024, 2, 29), true, LocalDate.of(2026, 1, 10))
                .equals(LocalDate.of(2026, 2, 28)), "leap day clamps to Feb 28 in non-leap year");
        check(DateMath.effectiveTarget(LocalDate.of(2024, 2, 29), true, LocalDate.of(2028, 1, 10))
                .equals(LocalDate.of(2028, 2, 29)), "leap day stays Feb 29 in leap year");
        check(DateMath.effectiveTarget(LocalDate.of(2026, 12, 1), false, dec30).equals(LocalDate.of(2026, 12, 1)),
                "non-repeating past date stays unchanged");

        // Progress bounds
        float ep = DateMath.eventProgress(LocalDate.of(2026, 12, 20), LocalDate.of(2027, 1, 9), dec30);
        check(Math.abs(ep - 0.5f) < 0.01f, "midpoint progress ~ 0.5");
        check(DateMath.eventProgress(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 1), dec30) == 1f, "past event progress = 1");
        check(DateMath.dayProgress(12, 0) > 0.49f && DateMath.dayProgress(12, 0) < 0.51f, "noon day progress ~ 0.5");
        check(DateMath.yearProgress(dec30) > 0.99f, "Dec 30 year progress > 0.99");

        // Calendar grid checks (Dec 2026 starts on Tuesday!)
        int[] decMon = DateMath.monthGrid(YearMonth.of(2026, 12), true);
        check(decMon[0] == 0 && decMon[1] == 1 && decMon[31] == 31, "Dec 2026 Mon-start grid");
        check(DateMath.monthRowCount(YearMonth.of(2026, 12), true) == 5, "Dec 2026 Mon-start = 5 rows");
        int[] decSun = DateMath.monthGrid(YearMonth.of(2026, 12), false);
        check(decSun[0] == 0 && decSun[1] == 0 && decSun[2] == 1 && decSun[32] == 31, "Dec 2026 Sun-start grid");
        int[] febMon = DateMath.monthGrid(YearMonth.of(2026, 2), true);
        check(febMon[6] == 1 && febMon[33] == 28 && febMon[34] == 0, "Feb 2026 starts Sun and has 28 days");
        check(YearMonth.of(2028, 2).lengthOfMonth() == 29, "Feb 2028 has 29 days");

        // DotFont checks
        String sample = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ:-+/. ";
        for (int i = 0; i < sample.length(); i++) {
            String[] g = DotFont.glyph(sample.charAt(i));
            check(g.length == DotFont.ROWS, "glyph row count for " + sample.charAt(i));
            for (String row : g) check(row.length() == DotFont.COLS, "glyph col count");
        }
        check(DotFont.measureUnits("94", 0.9f) > 10f, "measure 94");

        // CountEvent JSON round-trip with special characters
        CountEvent orig = new CountEvent("id-1", "Mom's \"50th\" \\ Trip\nDay", LocalDate.of(2027, 4, 3), dec30, true);
        CountEvent back = CountEvent.fromSimpleJson(orig.toJsonLine());
        check(back != null, "deserialized non-null");
        check(back.id.equals(orig.id), "id round-trip");
        check(back.title.equals(orig.title), "title escape round-trip");
        check(back.targetDate.equals(orig.targetDate), "target round-trip");
        check(back.createdDate.equals(orig.createdDate), "created round-trip");
        check(back.repeatYearly == orig.repeatYearly, "repeat round-trip");

        System.out.println("ALL " + passed + " CHECKS PASSED");
    }
}
