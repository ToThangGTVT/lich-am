package com.utc.cal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Kiểm thử tính đúng đắn của thuật toán Âm lịch.
 *
 * Các giá trị kỳ vọng được đối chiếu với bản gốc thuật toán Hồ Ngọc Đức
 * (https://github.com/vanng822/amlich, lib/amlich-aa98.js) ở múi giờ +7.
 */
class CalendarNavigationTest {

    private fun assertLunar(
        dd: Int, mm: Int, yyyy: Int,
        lunarDay: Int, lunarMonth: Int, lunarYear: Int, leap: Boolean = false
    ) {
        val l = LunarUtils.getLunarDate(dd, mm, yyyy)
        assertEquals(
            "Âm lịch của $dd/$mm/$yyyy",
            "$lunarDay/$lunarMonth${if (leap) " nhuận" else ""}/$lunarYear",
            "${l.day}/${l.month}${if (l.isLeap) " nhuận" else ""}/${l.year}"
        )
    }

    /** Ngày âm phải luôn trong 1..30 và tháng âm trong 1..12 trên toàn dải hỗ trợ. */
    @Test
    fun lunarDatesStayInRangeOverTwoCenturies() {
        for (yyyy in 1900..2100) {
            for (mm in 1..12) {
                val daysInMonth = when (mm) {
                    1, 3, 5, 7, 8, 10, 12 -> 31
                    4, 6, 9, 11 -> 30
                    else -> if (yyyy % 4 == 0 && (yyyy % 100 != 0 || yyyy % 400 == 0)) 29 else 28
                }
                for (dd in 1..daysInMonth) {
                    val lunar = LunarUtils.getLunarDate(dd, mm, yyyy)
                    assertTrue(
                        "Ngày âm ngoài khoảng 1..30 cho $dd/$mm/$yyyy -> ${lunar.day}",
                        lunar.day in 1..30
                    )
                    assertTrue(
                        "Tháng âm ngoài khoảng 1..12 cho $dd/$mm/$yyyy -> ${lunar.month}",
                        lunar.month in 1..12
                    )
                }
            }
        }
    }

    /** Chuyển dương -> âm -> dương phải quay về đúng ngày ban đầu. */
    @Test
    fun solarLunarRoundTripIsStable() {
        for (yyyy in 1950..2050) {
            for (mm in 1..12) {
                for (dd in intArrayOf(1, 9, 17, 25, 28)) {
                    val l = LunarUtils.getLunarDate(dd, mm, yyyy)
                    val back = LunarUtils.convertLunar2Solar(l.day, l.month, l.year, l.isLeap)
                    assertEquals(
                        "Round-trip $dd/$mm/$yyyy qua âm ${l.day}/${l.month}/${l.year}",
                        "$dd/$mm/$yyyy",
                        "${back[0]}/${back[1]}/${back[2]}"
                    )
                }
            }
        }
    }

    /** Mùng 1 Tết của các năm gần đây. */
    @Test
    fun tetDatesMatchPublishedCalendar() {
        val tet = arrayOf(
            intArrayOf(2020, 25, 1), intArrayOf(2021, 12, 2), intArrayOf(2022, 1, 2),
            intArrayOf(2023, 22, 1), intArrayOf(2024, 10, 2), intArrayOf(2025, 29, 1),
            intArrayOf(2026, 17, 2), intArrayOf(2027, 6, 2), intArrayOf(2028, 26, 1),
            intArrayOf(2029, 13, 2), intArrayOf(2030, 2, 2), intArrayOf(2031, 23, 1),
            intArrayOf(2032, 11, 2), intArrayOf(2033, 31, 1), intArrayOf(2034, 19, 2),
            intArrayOf(2035, 8, 2)
        )
        for ((year, dd, mm) in tet.map { Triple(it[0], it[1], it[2]) }) {
            assertLunar(dd, mm, year, 1, 1, year)
            val solar = LunarUtils.convertLunar2Solar(1, 1, year)
            assertEquals("Tết $year", "$dd/$mm/$year", "${solar[0]}/${solar[1]}/${solar[2]}")
        }
    }

    /** Tháng nhuận: kiểm tra ngày cuối tháng thường và mùng 1 tháng nhuận. */
    @Test
    fun leapMonthsMatchPublishedCalendar() {
        // Canh Tý 2020 nhuận tháng 4
        assertLunar(22, 5, 2020, 30, 4, 2020)
        assertLunar(23, 5, 2020, 1, 4, 2020, leap = true)
        // Quý Mão 2023 nhuận tháng 2
        assertLunar(21, 3, 2023, 30, 2, 2023)
        assertLunar(22, 3, 2023, 1, 2, 2023, leap = true)
        // Ất Tỵ 2025 nhuận tháng 6
        assertLunar(24, 7, 2025, 30, 6, 2025)
        assertLunar(25, 7, 2025, 1, 6, 2025, leap = true)
        // Quý Sửu 2033 nhuận tháng 11 (ca khó nhất của thuật toán)
        assertLunar(21, 12, 2033, 30, 11, 2033)
        assertLunar(22, 12, 2033, 1, 11, 2033, leap = true)

        // Năm không nhuận thì convertLunar2Solar phải từ chối
        val invalid = LunarUtils.convertLunar2Solar(1, 5, 2024, isLeap = true)
        assertEquals(0, invalid[0])
        // Nhuận tháng 11/2033 phải chuyển ngược được (trước đây trả về 0/0/0)
        val leap11 = LunarUtils.convertLunar2Solar(1, 11, 2033, isLeap = true)
        assertEquals("22/12/2033", "${leap11[0]}/${leap11[1]}/${leap11[2]}")
    }

    /** Các ca biên từng cho ra kết quả sai. */
    @Test
    fun knownEdgeCases() {
        // Ca biên 11/10/2026 (trước đây bị lỗi thành ngày 31)
        assertLunar(11, 10, 2026, 2, 9, 2026)
        // Điểm sóc rơi rất sát nửa đêm giờ VN
        assertLunar(12, 8, 2026, 30, 6, 2026)
        assertLunar(13, 8, 2026, 1, 7, 2026)
        // Ước lượng k lệch một chu kỳ -> từng cho ra "ngày 0"
        assertLunar(7, 5, 2054, 30, 3, 2054)
        assertLunar(9, 4, 2062, 30, 2, 2062)
        // Giáp Dần 2034: Tết muộn, từng bị tính nhầm sang 20/1
        assertLunar(20, 1, 2034, 1, 12, 2033)
        assertLunar(19, 2, 2034, 1, 1, 2034)
    }

    @Test
    fun canChiIsCorrect() {
        assertEquals("Giáp Thìn", LunarUtils.getCanChiYear(2024))
        assertEquals("Ất Tỵ", LunarUtils.getCanChiYear(2025))
        assertEquals("Bính Ngọ", LunarUtils.getCanChiYear(2026))
        // 1/1/2000 là ngày Mậu Ngọ
        assertEquals("Mậu Ngọ", LunarUtils.getDayCanChi(1, 1, 2000))
        // Năm Giáp/Kỷ thì tháng Giêng là Bính Dần
        assertEquals("Bính Dần", LunarUtils.getMonthCanChi(1, 2024))
        // Năm Ất/Canh thì tháng Giêng là Mậu Dần
        assertEquals("Mậu Dần", LunarUtils.getMonthCanChi(1, 2025))
    }

    /** Ngày mang tên tiết khí là ngày chứa thời điểm bắt đầu tiết khí đó. */
    @Test
    fun solarTermsFallOnCorrectDay() {
        assertEquals("Đại hàn", LunarUtils.getSolarTerm(3, 2, 2026))
        assertEquals("Lập xuân", LunarUtils.getSolarTerm(4, 2, 2026))
        assertEquals("Xuân phân", LunarUtils.getSolarTerm(20, 3, 2026))
        assertEquals("Thanh minh", LunarUtils.getSolarTerm(5, 4, 2026))
        assertEquals("Hạ chí", LunarUtils.getSolarTerm(21, 6, 2026))
        assertEquals("Đông chí", LunarUtils.getSolarTerm(22, 12, 2026))
        assertFalse("Đông chí" == LunarUtils.getSolarTerm(21, 12, 2026))
    }
}
