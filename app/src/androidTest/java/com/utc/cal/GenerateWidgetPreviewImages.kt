package com.utc.cal

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Canvas
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.test.platform.app.InstrumentationRegistry
import com.utc.cal.widget.buildMonthWidgetViews
import org.junit.Assume
import org.junit.Test

/**
 * Công cụ, không phải test: render layout preview của widget ra PNG cho
 * `android:previewImage`. Bị bỏ qua trong lần chạy test bình thường, chỉ chạy khi
 * truyền tham số `genPreview`:
 *
 *   adb shell rm -f "/sdcard/Download/widget_preview_*"
 *   ./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.genPreview=1
 *   adb pull /sdcard/Download/widget_preview_month.png app/src/main/res/drawable-nodpi/
 *   adb pull /sdcard/Download/widget_preview_day.png app/src/main/res/drawable-nodpi/
 *
 * (Phải xoá file cũ trước, nếu không MediaStore sẽ ghi thành "... (1).png".)
 */
class GenerateWidgetPreviewImages {

    @Test
    fun generate() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        Assume.assumeNotNull(InstrumentationRegistry.getArguments().getString("genPreview"))
        val density = instrumentation.targetContext.resources.displayMetrics.density

        // Render đúng cỡ mặc định 3x3 để ảnh trong trình chọn widget khớp lúc thả ra.
        renderMonthWidget(245, 245, "widget_preview_month.png")
        render(R.layout.widget_calendar, (150 * density).toInt(), (150 * density).toInt(),
            "widget_preview_day.png")
    }

    /**
     * Render widget lịch tháng ở vài cỡ để xem chữ có to lên theo kích thước không.
     * Chạy như trên nhưng với `-P...runnerArguments.sizeCheck=1`.
     */
    @Test
    fun renderSizes() {
        Assume.assumeNotNull(InstrumentationRegistry.getArguments().getString("sizeCheck"))
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val density = context.resources.displayMetrics.density

        // dp mà launcher báo về cho 2x2 / 3x3 / 4x4 / 4x2 trên lưới 4 cột của máy này
        for ((w, h) in listOf(152 to 152, 245 to 245, 330 to 330, 330 to 152)) {
            renderMonthWidget(w, h, "widget_size_${w}x${h}.png")
        }
    }

    /** Dựng widget lịch tháng qua đúng đường code thật rồi vẽ ra PNG. */
    private fun renderMonthWidget(widthDp: Int, heightDp: Int, fileName: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val density = context.resources.displayMetrics.density
        val width = (widthDp * density).toInt()
        val height = (heightDp * density).toInt()
        var bitmap: Bitmap? = null
        instrumentation.runOnMainSync {
            val views = buildMonthWidgetViews(context, widthDp, heightDp)
            val view: View = views.apply(context, FrameLayout(context) as ViewGroup)
            view.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
            )
            view.layout(0, 0, width, height)
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bmp))
            bitmap = bmp
        }
        save(bitmap!!, fileName)
    }

    private fun render(layoutRes: Int, width: Int, height: Int, fileName: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        var bitmap: Bitmap? = null
        instrumentation.runOnMainSync {
            val view = LayoutInflater.from(context).inflate(layoutRes, null)
            view.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
            )
            view.layout(0, 0, width, height)
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bmp))
            bitmap = bmp
        }
        save(bitmap!!, fileName)
    }

    /**
     * Ghi vào thư mục Download qua MediaStore để `adb pull` lấy được
     * (thư mục riêng của app trên Android 11+ không đọc được từ adb).
     */
    private fun save(bitmap: Bitmap, fileName: String) {
        val resolver = InstrumentationRegistry.getInstrumentation().targetContext.contentResolver
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        resolver.delete(collection, "${MediaStore.Downloads.DISPLAY_NAME}=?", arrayOf(fileName))
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, "image/png")
        }
        val uri = resolver.insert(collection, values)!!
        resolver.openOutputStream(uri)!!.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
