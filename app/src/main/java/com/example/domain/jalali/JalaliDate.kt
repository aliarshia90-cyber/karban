package com.example.domain.jalali

import kotlinx.serialization.Serializable
import java.util.Calendar
import java.util.Locale
import kotlin.math.truncate

@Serializable
enum class JalaliDateFormat(val label: String, val example: String) {
    NUMERIC_SLASH("عددی با اسلش", "۱۴۰۵/۰۹/۱۶"),
    FULL_TEXT("متنی کامل", "۱۶ آذر ۱۴۰۵"),
    WEEKDAY_FULL("نام روز و تاریخ کامل", "دوشنبه، ۱۶ آذر ۱۴۰۵"),
}

val JALALI_MONTH_NAMES = listOf(
    "فروردین",
    "اردیبهشت",
    "خرداد",
    "تیر",
    "مرداد",
    "شهریور",
    "مهر",
    "آبان",
    "آذر",
    "دی",
    "بهمن",
    "اسفند",
)

val JALALI_WEEKDAY_NAMES = listOf(
    "شنبه",
    "یکشنبه",
    "دوشنبه",
    "سه‌شنبه",
    "چهارشنبه",
    "پنج‌شنبه",
    "جمعه",
)

val JALALI_WEEKDAY_SHORT_NAMES = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

private val BREAKS = intArrayOf(
    -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
    1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178,
)

private val PERSIAN_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

object PersianFormatters {
    fun toPersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(PERSIAN_DIGITS[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toPersianDigits(number: Int): String = toPersianDigits(number.toString())

    fun toPersianDigits(number: Long): String = toPersianDigits(number.toString())

    fun toLatinDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch.code) {
                in 0x06F0..0x06F9 -> sb.append(('0'.code + (ch.code - 0x06F0)).toChar())
                in 0x0660..0x0669 -> sb.append(('0'.code + (ch.code - 0x0660)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toEnglishDigits(input: String): String = toLatinDigits(input)

    fun formatTimeOfDay(totalMinutes: Int): String {
        val normalized = ((totalMinutes % 1440) + 1440) % 1440
        val h = normalized / 60
        val m = normalized % 60
        return toPersianDigits(String.format(Locale.US, "%02d:%02d", h, m))
    }

    fun formatMinutesAsClock(totalMinutes: Int): String = formatTimeOfDay(totalMinutes)

    fun formatDurationCompact(totalMinutes: Int): String {
        val safe = maxOf(0, totalMinutes)
        val h = safe / 60
        val m = safe % 60
        return toPersianDigits(String.format(Locale.US, "%02d:%02d", h, m))
    }

    fun formatDurationWords(totalMinutes: Int): String {
        val safe = maxOf(0, totalMinutes)
        val h = safe / 60
        val m = safe % 60
        if (h == 0 && m == 0) return "۰ ساعت"
        if (h > 0 && m == 0) return "${toPersianDigits(h)} ساعت"
        if (h == 0) return "${toPersianDigits(m)} دقیقه"
        return "${toPersianDigits(h)} ساعت و ${toPersianDigits(m)} دقیقه"
    }

    fun formatDecimalDays(days: Double): String {
        val rounded = truncate(days * 10.0).toInt()
        if (rounded % 10 == 0) {
            return toPersianDigits(rounded / 10)
        }
        return toPersianDigits(String.format(Locale.US, "%.1f", days).replace('.', '٫'))
    }
}

private data class JalCalResult(val leap: Int, val gy: Int, val march: Int)

private fun jalCal(jy: Int): JalCalResult {
    val gy = jy + 621
    var leapJ = -14
    var jp = BREAKS[0]
    var jump = 0

    for (i in 1 until BREAKS.size) {
        val jm = BREAKS[i]
        jump = jm - jp
        if (jy < jm) break
        leapJ += (jump / 33) * 8 + (jump % 33) / 4
        jp = jm
    }

    var n = jy - jp
    leapJ += (n / 33) * 8 + ((n % 33) + 3) / 4
    if (jump % 33 == 4 && jump - n == 4) {
        leapJ += 1
    }

    val leapG = gy / 4 - (((gy / 100) + 1) * 3) / 4 - 150
    val march = 20 + leapJ - leapG

    if (jump - n < 6) {
        n = n - jump + ((jump + 4) / 33) * 33
    }
    var leap = (((n + 1) % 33) - 1) % 4
    if (leap == -1) leap = 4

    return JalCalResult(leap, gy, march)
}

fun gregorianToJulianDay(year: Int, month: Int, day: Int): Int {
    val a = (14 - month) / 12
    val y = year + 4800 - a
    val m = month + 12 * a - 3
    return day +
        (153 * m + 2) / 5 +
        365 * y +
        y / 4 -
        y / 100 +
        y / 400 -
        32045
}

fun julianDayToGregorian(jdn: Int): Triple<Int, Int, Int> {
    val a = jdn + 32044
    val b = (4 * a + 3) / 146097
    val c = a - (146097 * b) / 4
    val d = (4 * c + 3) / 1461
    val e = c - (1461 * d) / 4
    val m = (5 * e + 2) / 153
    val day = e - (153 * m + 2) / 5 + 1
    val month = m + 3 - 12 * (m / 10)
    val year = 100 * b + d - 4800 + m / 10
    return Triple(year, month, day)
}

@Serializable
data class JalaliDate(
    val year: Int,
    val month: Int,
    val day: Int,
) : Comparable<JalaliDate> {

    init {
        require(month in 1..12) { "Invalid Jalali month: $month" }
        val maxDays = daysInMonth(year, month)
        require(day in 1..maxDays) { "Invalid Jalali day $day for $year/$month" }
    }

    val key: String
        get() = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    val monthName: String
        get() = JALALI_MONTH_NAMES[month - 1]

    /**
     * Returns Persian weekday index: 0 = Saturday (شنبه) ... 6 = Friday (جمعه)
     */
    fun persianDayOfWeek(): Int {
        val jdn = toJulianDayNumber()
        return (((jdn + 2) % 7) + 7) % 7
    }

    fun weekdayName(): String = JALALI_WEEKDAY_NAMES[persianDayOfWeek()]

    fun weekdayShortName(): String = JALALI_WEEKDAY_SHORT_NAMES[persianDayOfWeek()]

    fun format(format: JalaliDateFormat = JalaliDateFormat.NUMERIC_SLASH): String {
        val y = PersianFormatters.toPersianDigits(String.format(Locale.US, "%04d", year))
        val m = PersianFormatters.toPersianDigits(String.format(Locale.US, "%02d", month))
        val d = PersianFormatters.toPersianDigits(String.format(Locale.US, "%02d", day))
        val dayNoPad = PersianFormatters.toPersianDigits(day)
        return when (format) {
            JalaliDateFormat.NUMERIC_SLASH -> "$y/$m/$d"
            JalaliDateFormat.FULL_TEXT -> "$dayNoPad $monthName $y"
            JalaliDateFormat.WEEKDAY_FULL -> "${weekdayName()}، $dayNoPad $monthName $y"
        }
    }

    fun formatNumeric(): String = format(JalaliDateFormat.NUMERIC_SLASH)

    fun plusDays(days: Int): JalaliDate =
        fromJulianDayNumber(toJulianDayNumber() + days)

    fun plusMonths(months: Int): JalaliDate {
        val totalMonths = year * 12 + (month - 1) + months
        val newYear = Math.floorDiv(totalMonths, 12)
        val newMonth = Math.floorMod(totalMonths, 12) + 1
        val clampedDay = minOf(day, daysInMonth(newYear, newMonth))
        return JalaliDate(newYear, newMonth, clampedDay)
    }

    fun toJulianDayNumber(): Int {
        val (_, gy, march) = jalCal(year)
        return gregorianToJulianDay(gy, 3, march) +
            (month - 1) * 31 -
            (month / 7) * (month - 7) +
            day -
            1
    }

    fun toGregorianTriple(): Triple<Int, Int, Int> =
        julianDayToGregorian(toJulianDayNumber())

    override fun compareTo(other: JalaliDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    companion object {
        fun isLeapYear(year: Int): Boolean = jalCal(year).leap == 0

        fun daysInMonth(year: Int, month: Int): Int = when (month) {
            in 1..6 -> 31
            in 7..11 -> 30
            12 -> if (isLeapYear(year)) 30 else 29
            else -> throw IllegalArgumentException("Invalid Jalali month: $month")
        }

        fun fromGregorian(gYear: Int, gMonth: Int, gDay: Int): JalaliDate {
            val jdn = gregorianToJulianDay(gYear, gMonth, gDay)
            return fromJulianDayNumber(jdn)
        }

        fun fromJulianDayNumber(jdn: Int): JalaliDate {
            val (gy, _, _) = julianDayToGregorian(jdn)
            var jy = gy - 621
            val (leap, _, march) = jalCal(jy)
            val jdn1f = gregorianToJulianDay(gy, 3, march)
            var k = jdn - jdn1f

            if (k >= 0) {
                if (k <= 185) {
                    val jm = 1 + k / 31
                    val jd = (k % 31) + 1
                    return JalaliDate(jy, jm, jd)
                } else {
                    k -= 186
                }
            } else {
                jy -= 1
                k += 179
                if (leap == 1) k += 1
            }
            val jm = 7 + k / 30
            val jd = (k % 30) + 1
            return JalaliDate(jy, jm, jd)
        }

        fun today(): JalaliDate {
            val cal = Calendar.getInstance()
            return fromGregorian(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH),
            )
        }

        fun parseKey(key: String): JalaliDate? {
            val parts = key.trim().split('-')
            if (parts.size != 3) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val d = parts[2].toIntOrNull() ?: return null
            return runCatching { JalaliDate(y, m, d) }.getOrNull()
        }
    }
}
