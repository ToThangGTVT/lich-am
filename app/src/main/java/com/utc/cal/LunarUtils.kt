package com.utc.cal

import kotlin.math.floor
import kotlin.math.sin

object LunarUtils {
    // Can (Thiên Can)
    val CAN = arrayOf("Giáp", "Ất", "Bính", "Đinh", "Mậu", "Kỷ", "Canh", "Tân", "Nhâm", "Quý")

    // Chi (Địa Chi)
    val CHI = arrayOf("Tý", "Sửu", "Dần", "Mão", "Thìn", "Tỵ", "Ngọ", "Mùi", "Thân", "Dậu", "Tuất", "Hợi")

    // 24 Tiết Khí
    val SOLAR_TERMS = arrayOf(
        "Xuân phân", "Thanh minh", "Cốc vũ", "Lập hạ", "Tiểu mãn", "Mang chủng",
        "Hạ chí", "Tiểu thử", "Đại thử", "Lập thu", "Xử thử", "Bạch lộ",
        "Thu phân", "Hàn lộ", "Sương giáng", "Lập đông", "Tiểu tuyết", "Đại tuyết",
        "Đông chí", "Tiểu hàn", "Đại hàn", "Lập xuân", "Vũ thủy", "Kinh trập"
    )

    private const val PI = Math.PI
    const val VIETNAM_TIMEZONE = 7.0

    fun getLunarDate(dd: Int, mm: Int, yyyy: Int): LunarDate {
        return convertSolar2Lunar(dd, mm, yyyy, VIETNAM_TIMEZONE)
    }

    fun getCanChiYear(lunarYear: Int): String {
        val can = ((lunarYear + 6) % 10 + 10) % 10
        val chi = ((lunarYear + 8) % 12 + 12) % 12
        return "${CAN[can]} ${CHI[chi]}"
    }

    fun getDayCanChi(dd: Int, mm: Int, yyyy: Int): String {
        val jd = jdFromDate(dd, mm, yyyy)
        val cc = ((jd + 9) % 10 + 10) % 10
        val ch = ((jd + 1) % 12 + 12) % 12
        return "${CAN[cc]} ${CHI[ch]}"
    }

    fun getMonthCanChi(month: Int, year: Int): String {
        val canYear = ((year + 6) % 10 + 10) % 10
        val canMonth = ((canYear * 2 + 2 + (month - 1)) % 10 + 10) % 10
        val chiMonth = ((month + 1) % 12 + 12) % 12
        return "${CAN[canMonth]} ${CHI[chiMonth]}"
    }

    /**
     * Tiết khí của ngày dương lịch. Một ngày mang tên tiết khí nếu thời điểm bắt đầu
     * tiết khí đó rơi vào trong ngày, nên phải lấy kinh độ mặt trời ở *cuối* ngày
     * địa phương (jd + 1 ứng với nửa đêm kết thúc ngày).
     */
    fun getSolarTerm(dd: Int, mm: Int, yyyy: Int, timeZone: Double = VIETNAM_TIMEZONE): String {
        val jd = jdFromDate(dd, mm, yyyy)
        val lambda = getSunLongitudeDegrees(jd + 1.0, timeZone)
        val index = (floor(lambda / 15.0).toInt() % 24 + 24) % 24
        return SOLAR_TERMS[index]
    }

    // --- Astronomical Algorithms (Jean Meeus & Ho Ngoc Duc) ---

    fun jdFromDate(dd: Int, mm: Int, yyyy: Int): Int {
        val a = (14 - mm) / 12
        val y = yyyy + 4800 - a
        val m = mm + 12 * a - 3
        var jd = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
        if (jd < 2299161) {
            jd = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - 32083
        }
        return jd
    }

    fun jdToDate(jd: Int): IntArray {
        val day: Int
        val month: Int
        val year: Int
        if (jd > 2299160) {
            val a = jd + 32044
            val b = (4 * a + 3) / 146097
            val c = a - (146097 * b) / 4
            val d = (4 * c + 3) / 1461
            val e = c - (1461 * d) / 4
            val m = (5 * e + 2) / 153
            day = e - (153 * m + 2) / 5 + 1
            month = m + 3 - 12 * (m / 10)
            year = b * 100 + d - 4800 + m / 10
        } else {
            val c = jd + 32082
            val d = (4 * c + 3) / 1461
            val e = c - (1461 * d) / 4
            val m = (5 * e + 2) / 153
            day = e - (153 * m + 2) / 5 + 1
            month = m + 3 - 12 * (m / 10)
            year = d - 4800 + m / 10
        }
        return intArrayOf(day, month, year)
    }

    fun getNewMoonDay(k: Int, timeZone: Double = VIETNAM_TIMEZONE): Int {
        val T = k / 1236.85
        val T2 = T * T
        val T3 = T2 * T
        val dr = PI / 180.0
        var Jd1 = 2415020.75933 + 29.53058868 * k + 0.0001178 * T2 - 0.000000155 * T3
        Jd1 += 0.00033 * sin((166.56 + 132.87 * T - 0.009173 * T2) * dr)

        val M = 359.2242 + 29.10535608 * k - 0.0000333 * T2 - 0.00000347 * T3
        val Mpr = 306.0253 + 385.81691806 * k + 0.0107306 * T2 + 0.00001236 * T3
        val F = 21.2964 + 390.67050646 * k - 0.0016528 * T2 - 0.00000239 * T3

        var C1 = (0.1734 - 0.000393 * T) * sin(M * dr) + 0.0021 * sin(2 * M * dr)
        C1 = C1 - 0.4068 * sin(Mpr * dr) + 0.0161 * sin(2 * Mpr * dr)
        C1 = C1 - 0.0004 * sin(3 * Mpr * dr)
        C1 = C1 + 0.0104 * sin(2 * F * dr) - 0.0051 * sin((M + Mpr) * dr)
        C1 = C1 - 0.0074 * sin((M - Mpr) * dr) + 0.0004 * sin((2 * F + M) * dr)
        C1 = C1 - 0.0004 * sin((2 * F - M) * dr) - 0.0006 * sin((2 * F + Mpr) * dr)
        C1 = C1 + 0.0010 * sin((2 * F - Mpr) * dr) + 0.0005 * sin((M + 2 * Mpr) * dr)

        val deltat = if (T < -11) {
            0.001 + 0.000839 * T + 0.0002261 * T2 - 0.00000845 * T3 - 0.000000081 * T * T3
        } else {
            -0.000278 + 0.000265 * T + 0.000262 * T2
        }

        val Jd = Jd1 + C1 - deltat
        return floor(Jd + 0.5 + timeZone / 24.0).toInt()
    }

    /**
     * Kinh độ mặt trời (độ) vào lúc nửa đêm địa phương mở đầu ngày [dayNumber].
     * Nửa đêm giờ địa phương ứng với JD = dayNumber - 0.5 - timeZone/24.
     */
    fun getSunLongitudeDegrees(dayNumber: Double, timeZone: Double = VIETNAM_TIMEZONE): Double {
        val T = (dayNumber - 0.5 - timeZone / 24.0 - 2451545.0) / 36525.0
        val T2 = T * T
        val dr = PI / 180.0
        val L0 = 280.46646 + 36000.76983 * T + 0.0003032 * T2
        val M = 357.52911 + 35999.05029 * T - 0.0001537 * T2
        var C = (1.914602 - 0.004817 * T - 0.000014 * T2) * sin(M * dr)
        C += (0.019993 - 0.000101 * T) * sin(2 * M * dr) + 0.000289 * sin(3 * M * dr)
        val theta = L0 + C
        val omega = 125.04 - 1934.136 * T
        val lambda = theta - 0.00569 - 0.00478 * sin(omega * dr)
        return ((lambda % 360.0) + 360.0) % 360.0
    }

    fun getSunLongitude(dayNumber: Double, timeZone: Double = VIETNAM_TIMEZONE): Int {
        val lambda = getSunLongitudeDegrees(dayNumber, timeZone)
        return floor(lambda / 30.0).toInt()
    }

    fun getLunarMonth11(yy: Int, timeZone: Double = VIETNAM_TIMEZONE): Int {
        val off = jdFromDate(31, 12, yy) - 2415021
        val k = floor(off / 29.530588853).toInt()
        var nm = getNewMoonDay(k, timeZone)
        val sunLong = getSunLongitude(nm.toDouble(), timeZone)
        if (sunLong >= 9) {
            nm = getNewMoonDay(k - 1, timeZone)
        }
        return nm
    }

    fun getLeapMonthOffset(a11: Int, timeZone: Double = VIETNAM_TIMEZONE): Int {
        val k = floor((a11 - 2415021.076998695) / 29.530588853 + 0.5).toInt()
        var last = 0
        var i = 1
        var arc = getSunLongitude(getNewMoonDay(k + i, timeZone).toDouble(), timeZone)
        do {
            last = arc
            i++
            arc = getSunLongitude(getNewMoonDay(k + i, timeZone).toDouble(), timeZone)
        } while (arc != last && i < 14)
        return i - 1
    }

    fun convertSolar2Lunar(dd: Int, mm: Int, yy: Int, timeZone: Double = VIETNAM_TIMEZONE): LunarDate {
        val dayNumber = jdFromDate(dd, mm, yy)
        var k = floor((dayNumber - 2415021.076998695) / 29.530588853).toInt() + 1
        var monthStart = getNewMoonDay(k, timeZone)
        // k chỉ là ước lượng; lùi cho tới khi điểm sóc không vượt quá ngày đang xét
        // (nếu không, ngày âm lịch có thể ra 0 — ví dụ 7/5/2054, 9/4/2062).
        while (monthStart > dayNumber) {
            k -= 1
            monthStart = getNewMoonDay(k, timeZone)
        }
        var a11 = getLunarMonth11(yy, timeZone)
        var b11 = a11
        var lunarYear: Int
        if (a11 >= monthStart) {
            lunarYear = yy
            a11 = getLunarMonth11(yy - 1, timeZone)
        } else {
            lunarYear = yy + 1
            b11 = getLunarMonth11(yy + 1, timeZone)
        }

        val lunarDay = dayNumber - monthStart + 1
        val diff = floor((monthStart - a11) / 29.0).toInt()
        var isLeap = false
        var lunarMonth = diff + 11

        if (b11 - a11 > 365) {
            val leapMonthDiff = getLeapMonthOffset(a11, timeZone)
            if (diff >= leapMonthDiff) {
                lunarMonth = diff + 10
                if (diff == leapMonthDiff) {
                    isLeap = true
                }
            }
        }

        if (lunarMonth > 12) {
            lunarMonth -= 12
        }
        if (lunarMonth >= 11 && diff < 4) {
            lunarYear -= 1
        }

        return LunarDate(lunarDay, lunarMonth, lunarYear, isLeap)
    }

    fun convertLunar2Solar(lunarDay: Int, lunarMonth: Int, lunarYear: Int, isLeap: Boolean = false, timeZone: Double = VIETNAM_TIMEZONE): IntArray {
        val a11 = if (lunarMonth < 11) getLunarMonth11(lunarYear - 1, timeZone) else getLunarMonth11(lunarYear, timeZone)
        val b11 = if (lunarMonth < 11) getLunarMonth11(lunarYear, timeZone) else getLunarMonth11(lunarYear + 1, timeZone)
        val k = floor((a11 - 2415021.076998695) / 29.530588853 + 0.5).toInt()
        var off = lunarMonth - 11
        if (off < 0) off += 12

        if (b11 - a11 > 365) {
            val leapOff = getLeapMonthOffset(a11, timeZone)
            val leapMonth = (leapOff - 2 + 12) % 12
            if (isLeap && lunarMonth != leapMonth) {
                return intArrayOf(0, 0, 0)
            } else if (isLeap || off >= leapOff) {
                off += 1
            }
        } else if (isLeap) {
            return intArrayOf(0, 0, 0)
        }

        val monthStart = getNewMoonDay(k + off, timeZone)
        return jdToDate(monthStart + lunarDay - 1)
    }
}

data class LunarDate(
    val day: Int,
    val month: Int,
    val year: Int,
    val isLeap: Boolean = false
) {
    override fun toString(): String {
        return "$day/$month${if (isLeap) " (Nhuận)" else ""}/$year"
    }
}
