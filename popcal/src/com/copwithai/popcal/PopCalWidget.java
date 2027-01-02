package com.copwithai.popcal;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.widget.RemoteViews;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;

public class PopCalWidget extends AppWidgetProvider {
    public static final String ACTION_PREV_MONTH = "com.copwithai.popcal.PREV_MONTH";
    public static final String ACTION_NEXT_MONTH = "com.copwithai.popcal.NEXT_MONTH";
    public static final String ACTION_RESET_MONTH = "com.copwithai.popcal.RESET_MONTH";
    public static final String ACTION_MIDNIGHT_REFRESH = "com.copwithai.popcal.MIDNIGHT_REFRESH";

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        scheduleMidnightRefresh(context);
        for (int id : appWidgetIds) {
            updateOne(context, manager, id);
        }
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int appWidgetId, Bundle newOptions) {
        updateOne(context, manager, appWidgetId);
    }

    @Override
    public void onEnabled(Context context) {
        scheduleMidnightRefresh(context);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (intent == null || intent.getAction() == null) return;
        String action = intent.getAction();
        boolean refresh = false;
        switch (action) {
            case ACTION_PREV_MONTH:
                Prefs.shiftMonthOffset(context, -1);
                refresh = true;
                break;
            case ACTION_NEXT_MONTH:
                Prefs.shiftMonthOffset(context, 1);
                refresh = true;
                break;
            case ACTION_RESET_MONTH:
                Prefs.resetMonthOffset(context);
                refresh = true;
                break;
            case ACTION_MIDNIGHT_REFRESH:
            case Intent.ACTION_DATE_CHANGED:
            case Intent.ACTION_TIME_CHANGED:
            case Intent.ACTION_TIMEZONE_CHANGED:
            case Intent.ACTION_BOOT_COMPLETED:
                // Jump back to current month on midnight rollover so "today" stays visible.
                if (ACTION_MIDNIGHT_REFRESH.equals(action) || Intent.ACTION_DATE_CHANGED.equals(action)) {
                    Prefs.resetMonthOffset(context);
                }
                scheduleMidnightRefresh(context);
                refresh = true;
                break;
            default:
                break;
        }
        if (refresh) {
            updateAll(context);
        }
    }

    public static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        ComponentName comp = new ComponentName(context, PopCalWidget.class);
        int[] ids = manager.getAppWidgetIds(comp);
        for (int id : ids) {
            updateOne(context, manager, id);
        }
    }

    public static void updateOne(Context context, AppWidgetManager manager, int widgetId) {
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        Bundle opts = manager.getAppWidgetOptions(widgetId);
        int minW = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320);
        int minH = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 140);
        int maxW = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, minW);
        int maxH = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, minH);

        float dpW = Math.max(240f, (minW + maxW) * 0.5f);
        float dpH = Math.max(115f, (minH + maxH) * 0.5f);
        int targetW = Math.round(dpW * dm.density);
        int targetH = Math.round(dpH * dm.density);

        // Enforce a pleasant wide aspect if launcher reports skewed bounds.
        if (targetW < targetH * 1.85f) {
            targetH = Math.round(targetW / 2.15f);
        }

        int mode = Prefs.getMode(context);
        int theme = Prefs.getTheme(context);
        int layoutId = (mode == Prefs.MODE_CLOCK) ? R.layout.widget_clock_cal : R.layout.widget_popcal;
        RemoteViews views = new RemoteViews(context.getPackageName(), layoutId);

        int bgRes = (theme == Prefs.THEME_LIGHT)
                ? R.drawable.bg_widget_light
                : (theme == Prefs.THEME_CHARCOAL ? R.drawable.bg_widget_charcoal : R.drawable.bg_widget_black);
        views.setInt(R.id.widget_root, "setBackgroundResource", bgRes);

        Bitmap bmp = WidgetRenderer.renderForWidget(context, targetW, targetH, false);
        views.setImageViewBitmap(R.id.widget_canvas, bmp);

        if (mode == Prefs.MODE_CLOCK) {
            int textColor = (theme == Prefs.THEME_LIGHT) ? 0xFF121212 : 0xFFFFFFFF;
            int mutedColor = (theme == Prefs.THEME_LIGHT) ? 0xFF6B6B68 : 0xFF86868B;
            views.setTextColor(R.id.widget_clock_main, textColor);
            views.setTextColor(R.id.widget_clock_ampm, mutedColor);
        }

        // Interactive click hotspots: open app, prev month, reset month, next month.
        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent openPi = PendingIntent.getActivity(context, 10, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_root, openPi);

        views.setOnClickPendingIntent(R.id.btn_prev_month, actionPi(context, ACTION_PREV_MONTH, 11));
        views.setOnClickPendingIntent(R.id.btn_reset_month, actionPi(context, ACTION_RESET_MONTH, 12));
        views.setOnClickPendingIntent(R.id.btn_next_month, actionPi(context, ACTION_NEXT_MONTH, 13));

        try {
            manager.updateAppWidget(widgetId, views);
        } catch (RuntimeException ex) {
            // shortcut: retry once at smaller bitmap size if a launcher imposes a strict binder cap.
            Bitmap small = WidgetRenderer.renderForWidget(context, 480, 215, false);
            views.setImageViewBitmap(R.id.widget_canvas, small);
            manager.updateAppWidget(widgetId, views);
        }
    }

    private static PendingIntent actionPi(Context ctx, String action, int reqCode) {
        Intent i = new Intent(ctx, PopCalWidget.class);
        i.setAction(action);
        return PendingIntent.getBroadcast(ctx, reqCode, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Schedules an inexact wake-free refresh just after local midnight (no special permissions). */
    public static void scheduleMidnightRefresh(Context context) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        ZonedDateTime nextMidnight = LocalDate.now().plusDays(1)
                .atStartOfDay(ZoneId.systemDefault())
                .plusSeconds(30);
        PendingIntent pi = actionPi(context, ACTION_MIDNIGHT_REFRESH, 99);
        am.setAndAllowWhileIdle(AlarmManager.RTC, nextMidnight.toInstant().toEpochMilli(), pi);
    }
}
