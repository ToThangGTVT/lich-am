package com.utc.cal

import android.content.Context
import android.content.SharedPreferences

/**
 * Cài đặt dùng chung giữa app và các widget.
 *
 * Màu sắc widget cố định (nền trắng, xem [com.utc.cal.widget.WidgetTheme]) nên ở đây
 * chỉ còn các tuỳ chọn về nội dung hiển thị.
 */
class WidgetSettingsManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("widget_settings", Context.MODE_PRIVATE)

    var showLunarDate: Boolean
        get() = prefs.getBoolean("show_lunar", true)
        set(value) = prefs.edit().putBoolean("show_lunar", value).apply()

    var startOnMonday: Boolean
        get() = prefs.getBoolean("start_on_monday", true)
        set(value) = prefs.edit().putBoolean("start_on_monday", value).apply()
}
