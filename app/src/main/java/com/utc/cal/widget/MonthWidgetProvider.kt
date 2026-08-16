package com.utc.cal.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.text.Html
import android.widget.RemoteViews
import com.utc.cal.MainActivity
import com.utc.cal.R
import com.utc.cal.LunarUtils
import java.util.Calendar
import android.util.Log

class MonthWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateMonthWidget(context, appWidgetManager, appWidgetId)
        }
    }

    /** Người dùng đổi kích thước widget: vẽ lại để bật/tắt phần âm lịch. */
    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        updateMonthWidget(context, appWidgetManager, appWidgetId)
    }
}

/**
 * Kích thước tối thiểu (dp) của một ô ngày để chứa được hai dòng "dương lịch / âm lịch"
 * ở cỡ chữ 9.5sp. Suy ra từ bề rộng/cao launcher báo về, thay vì đếm số ô của launcher —
 * mỗi launcher chia lưới màn hình chính một kiểu.
 *
 * Ví dụ trên lưới 4 cột: widget 2x2 ≈ 155x155dp -> ô 18x19dp (chỉ đủ một dòng),
 * widget 3x3 ≈ 245x245dp -> ô 31x33dp (đủ hai dòng).
 */
private const val MIN_CELL_WIDTH_DP = 22
private const val MIN_CELL_HEIGHT_DP = 24

/** Phần chiều rộng bị padding hai bên của widget chiếm mất. */
private const val HORIZONTAL_CHROME_DP = 24

/** Ước lượng chiều cao phần tiêu đề để khởi động vòng lặp; sau đó tính lại theo cỡ chữ. */
private const val VERTICAL_CHROME_DP = 46

/** Padding dọc cố định của widget: root 6+6dp, tiêu đề 2dp, dòng âm lịch 2dp, hàng thứ 1dp. */
private const val FIXED_CHROME_DP = 17f

/**
 * Chiều cao một dòng chữ so với cỡ sp. Tiếng Việt có dấu trên lẫn dấu dưới nên cần rộng
 * hơn line height thường; 1.3f làm dòng "(Mùng ... ÂL)" bị cắt chân chữ.
 */
private const val LINE_HEIGHT_FACTOR = 1.45f

/** Padding mỗi bên trong ô ngày (khớp android:padding của cell trong widget_month.xml). */
private const val CELL_PADDING_DP = 2

/** Cắt bớt 5% chiều cao ô so với tỉ lệ widget cho lưới đỡ cao. */
private const val CELL_HEIGHT_SCALE = 0.95f

internal fun updateMonthWidget(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetId: Int
) {
    try {
        val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
        val views = buildMonthWidgetViews(
            context,
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0),
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
        )
        appWidgetManager.updateAppWidget(appWidgetId, views)
    } catch (e: Exception) {
        Log.e("MonthWidgetProvider", "Error updating widget", e)
    }
}

/**
 * Dựng nội dung widget cho kích thước launcher báo về (dp).
 * Truyền 0 nếu chưa biết kích thước — khi đó dùng cỡ chữ mặc định.
 */
internal fun buildMonthWidgetViews(
    context: Context,
    minWidth: Int,
    minHeight: Int
): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.widget_month)

    run {
        val settings = com.utc.cal.WidgetSettingsManager(context)
        val startOnMonday = settings.startOnMonday

        val sizeKnown = minWidth > 0 && minHeight > 0

        val widgetRatio = if (sizeKnown) minWidth.toFloat() / minHeight else 1f
        val availWidth = if (sizeKnown) minWidth - HORIZONTAL_CHROME_DP.toFloat() else 0f
        // Theo cạnh ngắn: widget thấp mà rộng thì tiêu đề to sẽ ăn hết chỗ của lưới ngày.
        val titleSp = if (sizeKnown) {
            (minOf(minWidth, minHeight) * 0.08f).coerceIn(12f, 24f)
        } else 12f
        val subtitleSp = (titleSp * 0.62f + 1f).coerceIn(9f, 16f)

        // Ô ngày giữ đúng tỉ lệ của widget: lấy ô to nhất có tỉ lệ đó mà lưới 7x6 vẫn lọt
        // vào chỗ trống, phần thừa để hai bên/trên dưới (căn giữa) — xem phần setViewPadding.
        //
        // Chiều cao phần tiêu đề (tiêu đề + dòng âm lịch + hàng thứ) lại phụ thuộc chính cỡ
        // chữ mình đang tính, nên lặp vài vòng cho hội tụ: đoán -> tính ô -> tính lại tiêu đề.
        var availHeight = if (sizeKnown) minHeight - VERTICAL_CHROME_DP.toFloat() else 0f
        var boxWidth = 0f
        var boxHeight = 0f
        var cellWidth = 0f
        var cellHeight = 0f
        var isCompact = false
        var showLunar = settings.showLunarDate
        var daySp = if (showLunar) 9.5f else 9f
        var headerSp = 10f

        if (sizeKnown) {
            repeat(3) {
                boxWidth = minOf(availWidth / 7f, availHeight / 6f * widgetRatio)
                boxHeight = boxWidth / widgetRatio * CELL_HEIGHT_SCALE

                // Cỡ 2x2 quá chật cho hai dòng chữ mỗi ô: chỉ hiện âm lịch từ 3x3 trở lên.
                // Chỗ trống thật sự cho chữ trong một ô, đã trừ padding hai bên.
                cellWidth = boxWidth - 2 * CELL_PADDING_DP
                cellHeight = boxHeight - 2 * CELL_PADDING_DP
                isCompact = cellWidth < MIN_CELL_WIDTH_DP || cellHeight < MIN_CELL_HEIGHT_DP
                showLunar = settings.showLunarDate && !isCompact

                // Widget càng to thì chữ càng to, để lịch không bị lọt thỏm trong ô rộng.
                daySp = if (showLunar) {
                    (cellHeight * 0.42f).coerceIn(9.5f, 20f)
                } else {
                    (cellHeight * 0.62f).coerceIn(9f, 28f)
                }
                // Hàng thứ ăn theo bề ngang ô, nhưng không được to hơn số ngày.
                headerSp = minOf(cellWidth * 0.45f, daySp * 1.05f).coerceIn(9f, 16f)

                val textLines = titleSp + headerSp + if (showLunar) subtitleSp else 0f
                availHeight = minHeight - (FIXED_CHROME_DP + LINE_HEIGHT_FACTOR * textLines)
            }

            // Android 12+ cho đặt chiều cao view từ RemoteViews: ép đúng chiều cao đã tính
            // cho tiêu đề / dòng âm lịch / hàng thứ, khỏi phải đoán -> ô khít đúng tỉ lệ.
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                views.setViewLayoutHeight(
                    R.id.widget_month_year, LINE_HEIGHT_FACTOR * titleSp,
                    android.util.TypedValue.COMPLEX_UNIT_DIP
                )
                views.setViewLayoutHeight(
                    R.id.widget_lunar_subtitle, LINE_HEIGHT_FACTOR * subtitleSp,
                    android.util.TypedValue.COMPLEX_UNIT_DIP
                )
                views.setViewLayoutHeight(
                    R.id.header_row, LINE_HEIGHT_FACTOR * headerSp,
                    android.util.TypedValue.COMPLEX_UNIT_DIP
                )
            }
        }

        // Widget vuông -> ngày hôm nay là vòng tròn; chữ nhật -> khối bo góc cho cân ô.
        val isSquare = !sizeKnown ||
            kotlin.math.abs(minWidth - minHeight) <= maxOf(minWidth, minHeight) * 0.12f

        // Hàng/cột đều dùng layout_weight nên tự trải hết chỗ; chèn padding để bó lưới lại
        // đúng bằng 7 x boxWidth và 6 x boxHeight, phần thừa chia đều hai bên.
        if (sizeKnown) {
            val density = context.resources.displayMetrics.density
            // Chiều cao ép ở trên là tổng cả padding, nên bỏ paddingBottom 2dp của dòng âm lịch
            // (khai báo trong layout) để chữ có dấu không bị cắt chân.
            views.setViewPadding(R.id.widget_lunar_subtitle, (4 * density).toInt(), 0, 0, 0)

            val padX = (((availWidth - boxWidth * 7f) / 2f).coerceAtLeast(0f) * density).toInt()
            val padY = (((availHeight - boxHeight * 6f) / 2f).coerceAtLeast(0f) * density).toInt()
            views.setViewPadding(R.id.header_row, padX, 0, padX, 0)
            views.setViewPadding(R.id.grid_container, padX, padY, padX, padY)
        }

        Log.d(
            "MonthWidgetProvider",
            "size ${minWidth}x${minHeight}dp ratio=${"%.2f".format(widgetRatio)} " +
                "cell=${"%.1f".format(boxWidth)}x${"%.1f".format(boxHeight)}dp " +
                "compact=$isCompact day=${daySp}sp"
        )

        val weekendColor = WidgetTheme.weekend(context)
        val textColor = WidgetTheme.text(context)
        val todayTextColor = WidgetTheme.todayText(context)

        views.setInt(R.id.widget_root, "setBackgroundResource", WidgetTheme.BACKGROUND)

        val headerIds = intArrayOf(
            R.id.header_0, R.id.header_1, R.id.header_2, R.id.header_3,
            R.id.header_4, R.id.header_5, R.id.header_6
        )
        val cellIds = arrayOf(
            intArrayOf(R.id.cell_0_0, R.id.cell_0_1, R.id.cell_0_2, R.id.cell_0_3, R.id.cell_0_4, R.id.cell_0_5, R.id.cell_0_6),
            intArrayOf(R.id.cell_1_0, R.id.cell_1_1, R.id.cell_1_2, R.id.cell_1_3, R.id.cell_1_4, R.id.cell_1_5, R.id.cell_1_6),
            intArrayOf(R.id.cell_2_0, R.id.cell_2_1, R.id.cell_2_2, R.id.cell_2_3, R.id.cell_2_4, R.id.cell_2_5, R.id.cell_2_6),
            intArrayOf(R.id.cell_3_0, R.id.cell_3_1, R.id.cell_3_2, R.id.cell_3_3, R.id.cell_3_4, R.id.cell_3_5, R.id.cell_3_6),
            intArrayOf(R.id.cell_4_0, R.id.cell_4_1, R.id.cell_4_2, R.id.cell_4_3, R.id.cell_4_4, R.id.cell_4_5, R.id.cell_4_6),
            intArrayOf(R.id.cell_5_0, R.id.cell_5_1, R.id.cell_5_2, R.id.cell_5_3, R.id.cell_5_4, R.id.cell_5_5, R.id.cell_5_6)
        )

        val dayNames = if (startOnMonday) {
            arrayOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
        } else {
            arrayOf("CN", "T2", "T3", "T4", "T5", "T6", "T7")
        }

        for (i in 0..6) {
            views.setTextViewText(headerIds[i], dayNames[i])
            val isWeekend = if (startOnMonday) (i == 5 || i == 6) else (i == 0 || i == 6)
            views.setTextColor(headerIds[i], if (isWeekend) weekendColor else textColor)
            views.setTextViewTextSize(headerIds[i], android.util.TypedValue.COMPLEX_UNIT_SP, headerSp)
        }

        views.setTextColor(R.id.widget_month_year, textColor)
        views.setTextColor(R.id.widget_lunar_subtitle, textColor)
        views.setTextViewTextSize(R.id.widget_month_year, android.util.TypedValue.COMPLEX_UNIT_SP, titleSp)
        views.setTextViewTextSize(R.id.widget_lunar_subtitle, android.util.TypedValue.COMPLEX_UNIT_SP, subtitleSp)

        val calendar = Calendar.getInstance()
        val currentDay = calendar.get(Calendar.DAY_OF_MONTH)
        val month = calendar.get(Calendar.MONTH)
        val year = calendar.get(Calendar.YEAR)

        views.setTextViewText(R.id.widget_month_year, "$currentDay Tháng ${month + 1} $year")

        // Today's lunar date shown under the title, e.g. "23/6 ÂL"
        val todayLunar = LunarUtils.getLunarDate(currentDay, month + 1, year)
        views.setTextViewText(R.id.widget_lunar_subtitle, "(Mùng ${todayLunar.day} Th ${todayLunar.month} ÂL)")
        // Dòng "Mùng ... ÂL" của hôm nay luôn hiện, kể cả cỡ 2x2 (chỉ tắt theo cài đặt),
        // vì nó là thông tin âm lịch quan trọng nhất và chỉ tốn một dòng.
        views.setViewVisibility(
            R.id.widget_lunar_subtitle,
            if (settings.showLunarDate) android.view.View.VISIBLE else android.view.View.GONE
        )

        val clone = calendar.clone() as Calendar
        clone.set(Calendar.DAY_OF_MONTH, 1)
        var firstDayOfWeek = clone.get(Calendar.DAY_OF_WEEK) - 1 // 0 = Sunday

        if (startOnMonday) {
            firstDayOfWeek = (firstDayOfWeek - 1 + 7) % 7 // 0 = Monday
        }

        val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)

        var dayCounter = 1

        for (r in 0..5) {
            for (c in 0..6) {
                val cellId = cellIds[r][c]
                val cellName = context.resources.getResourceEntryName(cellId)
                val bgCellId = context.resources.getIdentifier(cellName + "_bg", "id", context.packageName)
                if (r == 0 && c < firstDayOfWeek) {
                    views.setTextViewText(cellId, "")
                    views.setViewVisibility(bgCellId, android.view.View.INVISIBLE)
                } else if (dayCounter <= daysInMonth) {
                    // Chỉ số dương lịch in đậm; số âm lịch dòng dưới để chữ thường.
                    if (showLunar) {
                        val lunarDate = LunarUtils.getLunarDate(dayCounter, month + 1, year)
                        val lunarStr = if (lunarDate.day == 1) "${lunarDate.day}/${lunarDate.month}" else "${lunarDate.day}"
                        val htmlText = Html.fromHtml("<b>$dayCounter</b><br><small>$lunarStr</small>", Html.FROM_HTML_MODE_LEGACY)
                        views.setTextViewText(cellId, htmlText)
                    } else {
                        val htmlText = Html.fromHtml("<b>$dayCounter</b>", Html.FROM_HTML_MODE_LEGACY)
                        views.setTextViewText(cellId, htmlText)
                    }
                    views.setTextViewTextSize(cellId, android.util.TypedValue.COMPLEX_UNIT_SP, daySp)

                    if (dayCounter == currentDay) {
                        views.setViewVisibility(bgCellId, android.view.View.VISIBLE)
                        // Dùng background (phủ kín view) thay vì src + fitCenter: fitCenter lấy
                        // cạnh ngắn nên khối đỏ luôn nhỏ hơn ô và hở ra hai bên.
                        //
                        // Ô ngày không vuông (đã cắt 5% chiều cao) nên nếu phủ kín ô thì hình
                        // tròn sẽ thành elip. Với widget vuông, ép view thành vuông cạnh bằng
                        // cạnh ngắn của ô — Android 12+ mới đặt được kích thước từ RemoteViews,
                        // máy cũ hơn quay về src + fitCenter (cũng tròn, chỉ nhỏ hơn chút).
                        val canSizeViews = sizeKnown &&
                            android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
                        if (isSquare && !canSizeViews) {
                            views.setInt(bgCellId, "setBackgroundResource", 0)
                            views.setImageViewResource(bgCellId, WidgetTheme.TODAY_BACKGROUND)
                        } else {
                            if (canSizeViews) {
                                val side = minOf(boxWidth, boxHeight)
                                val w = if (isSquare) side else boxWidth
                                val h = if (isSquare) side else boxHeight
                                views.setViewLayoutWidth(
                                    bgCellId, w, android.util.TypedValue.COMPLEX_UNIT_DIP
                                )
                                views.setViewLayoutHeight(
                                    bgCellId, h, android.util.TypedValue.COMPLEX_UNIT_DIP
                                )
                            }
                            views.setImageViewResource(bgCellId, 0)
                            views.setInt(
                                bgCellId, "setBackgroundResource",
                                if (isSquare) WidgetTheme.TODAY_BACKGROUND
                                else WidgetTheme.TODAY_BACKGROUND_RECT
                            )
                        }
                        views.setTextColor(cellId, todayTextColor)
                    } else {
                        val isWeekend = if (startOnMonday) (c == 5 || c == 6) else (c == 0 || c == 6)
                        views.setViewVisibility(bgCellId, android.view.View.INVISIBLE)
                        views.setTextColor(cellId, if (isWeekend) weekendColor else textColor)
                    }
                    dayCounter++
                } else {
                    views.setTextViewText(cellId, "")
                    views.setViewVisibility(bgCellId, android.view.View.INVISIBLE)
                }
            }
        }

        val intent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
    }

    return views
}
