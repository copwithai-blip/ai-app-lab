package com.copwithai.popcal;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public class MainActivity extends Activity {
    private ImageView previewImg;
    private LinearLayout eventsContainer;
    private LinearLayout calendarGrid;
    private TextView calMonthTitle;
    private TextView modeDays, modeClock, modeYear;
    private TextView themeBlack, themeCharcoal, themeLight;
    private TextView accentRed, accentAmber, accentMint, accentMono;
    private TextView weekMon, weekSun, dimToggle;
    private TextView previewMonthLabel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Prefs.ensureSeeded(this);
        PopCalWidget.scheduleMidnightRefresh(this);
        setContentView(R.layout.activity_main);

        previewImg = findViewById(R.id.preview_widget);
        previewMonthLabel = findViewById(R.id.preview_month_label);
        eventsContainer = findViewById(R.id.events_container);
        calendarGrid = findViewById(R.id.app_calendar_grid);
        calMonthTitle = findViewById(R.id.app_cal_month);

        modeDays = findViewById(R.id.chip_mode_days);
        modeClock = findViewById(R.id.chip_mode_clock);
        modeYear = findViewById(R.id.chip_mode_year);

        themeBlack = findViewById(R.id.chip_theme_black);
        themeCharcoal = findViewById(R.id.chip_theme_charcoal);
        themeLight = findViewById(R.id.chip_theme_light);

        accentRed = findViewById(R.id.chip_accent_red);
        accentAmber = findViewById(R.id.chip_accent_amber);
        accentMint = findViewById(R.id.chip_accent_mint);
        accentMono = findViewById(R.id.chip_accent_mono);

        weekMon = findViewById(R.id.chip_week_mon);
        weekSun = findViewById(R.id.chip_week_sun);
        dimToggle = findViewById(R.id.chip_dim_past);

        findViewById(R.id.btn_add_widget).setOnClickListener(v -> requestPinWidget());
        findViewById(R.id.btn_add_event).setOnClickListener(v -> showEventDialog(null, null));

        findViewById(R.id.btn_prev_m).setOnClickListener(v -> {
            Prefs.shiftMonthOffset(this, -1);
            refreshAll();
        });
        findViewById(R.id.btn_next_m).setOnClickListener(v -> {
            Prefs.shiftMonthOffset(this, 1);
            refreshAll();
        });
        calMonthTitle.setOnClickListener(v -> {
            Prefs.resetMonthOffset(this);
            refreshAll();
        });

        modeDays.setOnClickListener(v -> { Prefs.setMode(this, Prefs.MODE_DAYS); refreshAll(); });
        modeClock.setOnClickListener(v -> { Prefs.setMode(this, Prefs.MODE_CLOCK); refreshAll(); });
        modeYear.setOnClickListener(v -> { Prefs.setMode(this, Prefs.MODE_YEAR); refreshAll(); });

        themeBlack.setOnClickListener(v -> { Prefs.setTheme(this, Prefs.THEME_BLACK); refreshAll(); });
        themeCharcoal.setOnClickListener(v -> { Prefs.setTheme(this, Prefs.THEME_CHARCOAL); refreshAll(); });
        themeLight.setOnClickListener(v -> { Prefs.setTheme(this, Prefs.THEME_LIGHT); refreshAll(); });

        accentRed.setOnClickListener(v -> { Prefs.setAccent(this, Prefs.ACCENT_RED); refreshAll(); });
        accentAmber.setOnClickListener(v -> { Prefs.setAccent(this, Prefs.ACCENT_AMBER); refreshAll(); });
        accentMint.setOnClickListener(v -> { Prefs.setAccent(this, Prefs.ACCENT_MINT); refreshAll(); });
        accentMono.setOnClickListener(v -> { Prefs.setAccent(this, Prefs.ACCENT_MONO); refreshAll(); });

        weekMon.setOnClickListener(v -> { Prefs.setMondayStart(this, true); refreshAll(); });
        weekSun.setOnClickListener(v -> { Prefs.setMondayStart(this, false); refreshAll(); });
        dimToggle.setOnClickListener(v -> { Prefs.setDimPast(this, !Prefs.isDimPast(this)); refreshAll(); });

        previewImg.post(this::refreshAll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (previewImg != null && previewImg.getWidth() > 0) {
            refreshAll();
        }
    }

    private void refreshAll() {
        renderPreview();
        updateChips();
        renderEventsList();
        renderAppCalendar();
        PopCalWidget.updateAll(this);
    }

    private void renderPreview() {
        int w = previewImg.getWidth();
        if (w <= 0) {
            w = getResources().getDisplayMetrics().widthPixels - dp(32);
        }
        int h = Math.round(w / 2.22f);
        ViewGroup.LayoutParams lp = previewImg.getLayoutParams();
        lp.height = h;
        previewImg.setLayoutParams(lp);
        Bitmap bmp = WidgetRenderer.renderForPreview(this, w, h);
        previewImg.setImageBitmap(bmp);

        LocalDate today = LocalDate.now();
        YearMonth ym = Prefs.displayedMonth(this, today);
        int offset = Prefs.getMonthOffset(this);
        previewMonthLabel.setText(offset == 0
                ? "LIVE PREVIEW · " + DateMath.shortDate(today)
                : "BROWSING · " + DateMath.monthShortUpper(ym) + " " + ym.getYear());
    }

    private void updateChips() {
        int mode = Prefs.getMode(this);
        styleChip(modeDays, mode == Prefs.MODE_DAYS);
        styleChip(modeClock, mode == Prefs.MODE_CLOCK);
        styleChip(modeYear, mode == Prefs.MODE_YEAR);

        int theme = Prefs.getTheme(this);
        styleChip(themeBlack, theme == Prefs.THEME_BLACK);
        styleChip(themeCharcoal, theme == Prefs.THEME_CHARCOAL);
        styleChip(themeLight, theme == Prefs.THEME_LIGHT);

        int accent = Prefs.getAccent(this);
        styleChip(accentRed, accent == Prefs.ACCENT_RED);
        styleChip(accentAmber, accent == Prefs.ACCENT_AMBER);
        styleChip(accentMint, accent == Prefs.ACCENT_MINT);
        styleChip(accentMono, accent == Prefs.ACCENT_MONO);

        boolean mon = Prefs.isMondayStart(this);
        styleChip(weekMon, mon);
        styleChip(weekSun, !mon);

        boolean dim = Prefs.isDimPast(this);
        dimToggle.setText(dim ? "Dim Past: ON" : "Dim Past: OFF");
        styleChip(dimToggle, dim);
    }

    private void styleChip(TextView tv, boolean active) {
        tv.setBackgroundResource(active ? R.drawable.bg_chip_active : R.drawable.bg_chip);
        tv.setTextColor(active ? 0xFFFFFFFF : 0xFFA1A1AA);
    }

    private void renderEventsList() {
        eventsContainer.removeAllViews();
        List<CountEvent> events = Prefs.loadEvents(this);
        CountEvent pinned = Prefs.getPinnedEvent(this, events);
        LocalDate today = LocalDate.now();
        int accentColor = Prefs.accentColor(Prefs.getAccent(this), Prefs.THEME_BLACK);

        if (events.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("No countdowns yet. Widget shows days left in " + today.getYear() + ".\nTap + Add to pin your own date.");
            empty.setTextColor(0xFF8E8E93);
            empty.setTextSize(13f);
            empty.setPadding(dp(4), dp(8), dp(4), dp(8));
            eventsContainer.addView(empty);
            return;
        }

        LayoutInflater inf = LayoutInflater.from(this);
        for (CountEvent ev : events) {
            View row = inf.inflate(R.layout.item_event, eventsContainer, false);
            boolean isPinned = pinned != null && pinned.id.equals(ev.id);
            row.setBackgroundResource(isPinned ? R.drawable.bg_card_active : R.drawable.bg_card);

            LocalDate target = ev.effectiveTarget(today);
            long signed = DateMath.daysBetween(today, target);
            float progress = DateMath.eventProgress(ev.createdDate, target, today);

            TextView badge = row.findViewById(R.id.ev_badge);
            TextView title = row.findViewById(R.id.ev_title);
            TextView subtitle = row.findViewById(R.id.ev_subtitle);
            TextView count = row.findViewById(R.id.ev_count);
            TextView unit = row.findViewById(R.id.ev_unit);
            ProgressBar bar = row.findViewById(R.id.ev_progress);

            title.setText(ev.title.isEmpty() ? "Untitled Event" : ev.title);
            subtitle.setText(DateMath.shortDate(target) + ", " + target.getYear()
                    + (ev.repeatYearly ? "  ·  Yearly" : ""));
            count.setText(String.valueOf(Math.abs(signed)));
            unit.setText(DateMath.statusLabel(signed));
            bar.setProgress(Math.round(progress * 100f));
            bar.setProgressTintList(android.content.res.ColorStateList.valueOf(accentColor));

            badge.setVisibility(isPinned ? View.VISIBLE : View.GONE);
            badge.setTextColor(accentColor);

            row.setOnClickListener(v -> {
                Prefs.setPinnedId(this, ev.id);
                refreshAll();
                Toast.makeText(this, "Pinned to widget", Toast.LENGTH_SHORT).show();
            });
            row.findViewById(R.id.ev_edit).setOnClickListener(v -> showEventDialog(ev, null));
            eventsContainer.addView(row);
        }
    }

    private void renderAppCalendar() {
        calendarGrid.removeAllViews();
        LocalDate today = LocalDate.now();
        YearMonth ym = Prefs.displayedMonth(this, today);
        boolean mon = Prefs.isMondayStart(this);
        List<CountEvent> events = Prefs.loadEvents(this);
        int accent = Prefs.accentColor(Prefs.getAccent(this), Prefs.THEME_BLACK);

        calMonthTitle.setText(DateMath.monthShortUpper(ym) + " " + ym.getYear());
        calMonthTitle.setTextColor(accent);

        String[] headers = mon
                ? new String[]{"M", "T", "W", "T", "F", "S", "S"}
                : new String[]{"S", "M", "T", "W", "T", "F", "S"};
        LinearLayout headerRow = new LinearLayout(this);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        for (String h : headers) {
            TextView tv = new TextView(this);
            tv.setText(h);
            tv.setGravity(Gravity.CENTER);
            tv.setTextSize(11f);
            tv.setTypeface(Typeface.DEFAULT_BOLD);
            tv.setTextColor(0xFF6E6E73);
            tv.setPadding(0, dp(4), 0, dp(6));
            headerRow.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        calendarGrid.addView(headerRow);

        int[] grid = DateMath.monthGrid(ym, mon);
        int rows = DateMath.monthRowCount(ym, mon);
        for (int r = 0; r < rows; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int col = 0; col < 7; col++) {
                int day = grid[r * 7 + col];
                TextView cell = new TextView(this);
                cell.setGravity(Gravity.CENTER);
                cell.setTextSize(13f);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(36), 1f);
                lp.setMargins(dp(2), dp(2), dp(2), dp(2));
                if (day <= 0) {
                    cell.setText("");
                } else {
                    LocalDate date = ym.atDay(day);
                    boolean isToday = date.equals(today);
                    boolean hasEvent = hasEventOn(events, date, today);
                    cell.setText(String.valueOf(day));
                    if (isToday) {
                        cell.setBackgroundResource(R.drawable.bg_chip_active);
                        cell.getBackground().setTint(accent);
                        cell.setTextColor(Prefs.getAccent(this) == Prefs.ACCENT_AMBER ? 0xFF111111 : 0xFFFFFFFF);
                        cell.setTypeface(Typeface.DEFAULT_BOLD);
                    } else if (hasEvent) {
                        cell.setBackgroundResource(R.drawable.bg_card_active);
                        cell.setTextColor(accent);
                        cell.setTypeface(Typeface.DEFAULT_BOLD);
                    } else {
                        cell.setTextColor(date.isBefore(today) ? 0xFF55555A : 0xFFE5E5EA);
                    }
                    cell.setOnClickListener(v -> showEventDialog(null, date));
                }
                row.addView(cell, lp);
            }
            calendarGrid.addView(row);
        }
    }

    private boolean hasEventOn(List<CountEvent> events, LocalDate date, LocalDate today) {
        for (CountEvent ev : events) {
            if (ev.effectiveTarget(today).equals(date)) return true;
            if (ev.repeatYearly && ev.targetDate.getMonthValue() == date.getMonthValue()
                    && Math.min(ev.targetDate.getDayOfMonth(), date.lengthOfMonth()) == date.getDayOfMonth()) {
                return true;
            }
        }
        return false;
    }

    private void showEventDialog(CountEvent existing, LocalDate prefillDate) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_event, null);
        EditText titleInput = view.findViewById(R.id.input_title);
        TextView dateBtn = view.findViewById(R.id.btn_pick_date);
        CheckBox repeatBox = view.findViewById(R.id.check_repeat);

        titleInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        final LocalDate[] picked = new LocalDate[]{
                existing != null ? existing.targetDate
                        : (prefillDate != null ? prefillDate : LocalDate.now().plusDays(30))
        };

        if (existing != null) {
            titleInput.setText(existing.title);
            repeatBox.setChecked(existing.repeatYearly);
        }
        dateBtn.setText(DateMath.shortDate(picked[0]) + ", " + picked[0].getYear());
        dateBtn.setOnClickListener(v -> {
            DatePickerDialog dp = new DatePickerDialog(this, (picker, y, m, d) -> {
                picked[0] = LocalDate.of(y, m + 1, d);
                dateBtn.setText(DateMath.shortDate(picked[0]) + ", " + picked[0].getYear());
            }, picked[0].getYear(), picked[0].getMonthValue() - 1, picked[0].getDayOfMonth());
            dp.show();
        });

        AlertDialog.Builder b = new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert);
        b.setTitle(existing == null ? "New Countdown" : "Edit Countdown");
        b.setView(view);
        b.setPositiveButton("Save", (dlg, which) -> {
            String title = titleInput.getText().toString().trim();
            if (title.isEmpty()) title = "Countdown";
            List<CountEvent> list = Prefs.loadEvents(this);
            if (existing == null) {
                CountEvent ev = CountEvent.create(title, picked[0], LocalDate.now(), repeatBox.isChecked());
                list.add(ev);
                Prefs.saveEvents(this, list);
                Prefs.setPinnedId(this, ev.id);
            } else {
                for (CountEvent ev : list) {
                    if (ev.id.equals(existing.id)) {
                        ev.title = title;
                        ev.targetDate = picked[0];
                        ev.repeatYearly = repeatBox.isChecked();
                        break;
                    }
                }
                Prefs.saveEvents(this, list);
            }
            refreshAll();
        });
        if (existing != null) {
            b.setNeutralButton("Delete", (dlg, which) -> {
                List<CountEvent> list = Prefs.loadEvents(this);
                list.removeIf(ev -> ev.id.equals(existing.id));
                Prefs.saveEvents(this, list);
                if (existing.id.equals(Prefs.getPinnedId(this))) {
                    Prefs.setPinnedId(this, list.isEmpty() ? "" : list.get(0).id);
                }
                refreshAll();
            });
        }
        b.setNegativeButton("Cancel", null);
        b.show();
    }

    private void requestPinWidget() {
        AppWidgetManager awm = AppWidgetManager.getInstance(this);
        ComponentName provider = new ComponentName(this, PopCalWidget.class);
        if (awm.isRequestPinAppWidgetSupported()) {
            awm.requestPinAppWidget(provider, null, null);
        } else {
            Toast.makeText(this,
                    "Long-press your home screen -> Widgets -> Pop Cal",
                    Toast.LENGTH_LONG).show();
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
