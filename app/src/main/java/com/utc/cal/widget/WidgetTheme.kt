package com.utc.cal.widget

import android.content.Context
import androidx.core.content.ContextCompat
import com.utc.cal.R

/**
 * Bảng màu cố định của widget: nền trắng, chữ đen, màu nhấn xanh cho cuối tuần,
 * ngày hôm nay là vòng tròn đỏ chữ trắng. Không có tuỳ chọn cho người dùng đổi màu.
 */
internal object WidgetTheme {

    /** Nền của widget (bo góc, trắng). */
    val BACKGROUND = R.drawable.widget_bg

    /** Vòng tròn đánh dấu ngày hôm nay (widget vuông). */
    val TODAY_BACKGROUND = R.drawable.widget_today_bg

    /** Khối bo góc đánh dấu ngày hôm nay (widget chữ nhật, ô ngày không vuông). */
    val TODAY_BACKGROUND_RECT = R.drawable.widget_today_bg_rect

    fun text(context: Context): Int = ContextCompat.getColor(context, R.color.widget_text)

    fun accent(context: Context): Int = ContextCompat.getColor(context, R.color.widget_accent)

    /** Màu chữ hai cột cuối tuần (T7, CN) của lịch tháng. */
    fun weekend(context: Context): Int = ContextCompat.getColor(context, R.color.widget_weekend)

    fun todayText(context: Context): Int = ContextCompat.getColor(context, R.color.widget_today_text)
}
