package com.utc.cal

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.utc.cal.databinding.ActivityMainBinding
import com.utc.cal.databinding.DialogSettingsBinding
import com.utc.cal.widget.CalendarWidgetProvider
import com.utc.cal.widget.MonthWidgetProvider
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var settings: WidgetSettingsManager
    private lateinit var pagerAdapter: MonthPagerAdapter

    private var selectedDate: Calendar = Calendar.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        settings = WidgetSettingsManager(this)

        pagerAdapter = MonthPagerAdapter(settings.startOnMonday) { clicked ->
            selectedDate = clicked
            pagerAdapter.selectedDate = clicked
            pagerAdapter.notifyItemChanged(binding.viewPager.currentItem)
            bindDetails(clicked)
        }
        pagerAdapter.selectedDate = selectedDate

        binding.viewPager.adapter = pagerAdapter
        binding.viewPager.setCurrentItem(MonthPagerAdapter.ANCHOR, false)
        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) = updateHeader(position)
        })

        binding.btnPrev.setOnClickListener {
            binding.viewPager.currentItem = binding.viewPager.currentItem - 1
        }
        binding.btnNext.setOnClickListener {
            binding.viewPager.currentItem = binding.viewPager.currentItem + 1
        }
        binding.fabSettings.setOnClickListener { showSettingsDialog() }

        buildWeekdayHeader()
        updateHeader(MonthPagerAdapter.ANCHOR)
        bindDetails(selectedDate)
    }

    private fun updateHeader(position: Int) {
        val cal = Calendar.getInstance()
        cal.add(Calendar.MONTH, position - MonthPagerAdapter.ANCHOR)
        binding.tvMonthYear.text =
            "Tháng ${cal.get(Calendar.MONTH) + 1}, ${cal.get(Calendar.YEAR)}"
    }

    private fun buildWeekdayHeader() {
        val days = if (settings.startOnMonday) {
            listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
        } else {
            listOf("CN", "T2", "T3", "T4", "T5", "T6", "T7")
        }
        binding.llDowHeader.removeAllViews()
        days.forEach { d ->
            val tv = TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                )
                gravity = Gravity.CENTER
                text = d
                textSize = 12f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                val weekend = d == "CN" || d == "T7"
                setTextColor(
                    com.google.android.material.color.MaterialColors.getColor(
                        this,
                        if (weekend) com.google.android.material.R.attr.colorError
                        else com.google.android.material.R.attr.colorOnSurfaceVariant,
                        Color.BLACK
                    )
                )
            }
            binding.llDowHeader.addView(tv)
        }
    }

    private fun bindDetails(date: Calendar) {
        val dd = date.get(Calendar.DAY_OF_MONTH)
        val mm = date.get(Calendar.MONTH) + 1
        val yyyy = date.get(Calendar.YEAR)

        val lunar = LunarUtils.getLunarDate(dd, mm, yyyy)
        val dayCanChi = LunarUtils.getDayCanChi(dd, mm, yyyy)
        val monthCanChi = LunarUtils.getMonthCanChi(lunar.month, lunar.year)
        val yearCanChi = LunarUtils.getCanChiYear(lunar.year)

        val dowNames = listOf(
            "Chủ Nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy"
        )
        val dow = dowNames[date.get(Calendar.DAY_OF_WEEK) - 1]

        val d = binding.details
        d.tvDayOfWeek.text = dow
        d.tvSolarDay.text = dd.toString()
        d.tvSolarMonthYear.text = "Tháng $mm, $yyyy"
        d.tvLunarDay.text = String.format(Locale.getDefault(), "%02d", lunar.day)
        d.tvLunarMonth.text =
            "/${String.format(Locale.getDefault(), "%02d", lunar.month)}${if (lunar.isLeap) " Nhuận" else ""}"
        d.tvYearCanchi.text = "Năm $yearCanChi"
        d.tvDayCanchi.text = dayCanChi
        d.tvMonthCanchi.text = monthCanChi
    }

    private fun showSettingsDialog() {
        val dialogBinding = DialogSettingsBinding.inflate(layoutInflater)

        dialogBinding.switchShowLunar.isChecked = settings.showLunarDate
        dialogBinding.switchStartMonday.isChecked = settings.startOnMonday

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.settings_title)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.save) { _, _ ->
                settings.showLunarDate = dialogBinding.switchShowLunar.isChecked
                settings.startOnMonday = dialogBinding.switchStartMonday.isChecked

                // Refresh the in-app calendar (week start may have changed)
                pagerAdapter.startOnMonday = settings.startOnMonday
                buildWeekdayHeader()
                pagerAdapter.notifyDataSetChanged()

                updateWidgets()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun updateWidgets() {
        val manager = AppWidgetManager.getInstance(this)
        listOf(MonthWidgetProvider::class.java, CalendarWidgetProvider::class.java).forEach { cls ->
            val intent = Intent(this, cls).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                val ids = manager.getAppWidgetIds(ComponentName(this@MainActivity, cls))
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            sendBroadcast(intent)
        }
    }
}
