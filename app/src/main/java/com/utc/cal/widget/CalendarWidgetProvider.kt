package com.utc.cal.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.utc.cal.MainActivity
import com.utc.cal.LunarUtils
import com.utc.cal.R
import java.util.Calendar

class CalendarWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }
}

internal fun updateAppWidget(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetId: Int
) {
    val views = RemoteViews(context.packageName, R.layout.widget_calendar)

    val settings = com.utc.cal.WidgetSettingsManager(context)
    val showLunar = settings.showLunarDate

    val accentColor = WidgetTheme.accent(context)
    val textColor = WidgetTheme.text(context)

    views.setInt(R.id.widget_root, "setBackgroundResource", WidgetTheme.BACKGROUND)
    views.setTextColor(R.id.widget_day, accentColor)
    views.setTextColor(R.id.widget_month_year, textColor)
    views.setTextColor(R.id.widget_day_of_week, accentColor)
    views.setTextColor(R.id.widget_lunar_date, textColor)

    val calendar = Calendar.getInstance()
    val day = calendar.get(Calendar.DAY_OF_MONTH)
    val month = calendar.get(Calendar.MONTH) + 1
    val year = calendar.get(Calendar.YEAR)

    val dayOfWeekList = listOf("Chủ Nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy")
    val dayOfWeek = dayOfWeekList[calendar.get(Calendar.DAY_OF_WEEK) - 1]

    val lunarDate = LunarUtils.getLunarDate(day, month, year)
    val lunarText = "${lunarDate.day}/${lunarDate.month}${if (lunarDate.isLeap) " (Nhuận)" else ""} (ÂL)"

    views.setTextViewText(R.id.widget_day, day.toString())
    views.setTextViewText(R.id.widget_month_year, "Tháng $month, $year")
    views.setTextViewText(R.id.widget_day_of_week, dayOfWeek)
    if (showLunar) {
        views.setTextViewText(R.id.widget_lunar_date, lunarText)
        views.setTextViewTextSize(R.id.widget_day, android.util.TypedValue.COMPLEX_UNIT_SP, 54f)
    } else {
        views.setTextViewText(R.id.widget_lunar_date, "")
        views.setTextViewTextSize(R.id.widget_day, android.util.TypedValue.COMPLEX_UNIT_SP, 68f)
    }

    // Setup click intent to open main activity
    val intent = Intent(context, MainActivity::class.java)
    val pendingIntent = PendingIntent.getActivity(
        context,
        0,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    views.setOnClickPendingIntent(R.id.widget_day, pendingIntent)
    views.setOnClickPendingIntent(R.id.widget_month_year, pendingIntent)

    appWidgetManager.updateAppWidget(appWidgetId, views)
}
