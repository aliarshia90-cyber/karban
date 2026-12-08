package com.example.domain.prayer

import com.example.domain.jalali.JalaliDate
import com.example.domain.model.DailyPrayerTimes
import com.example.domain.model.PrayerCalculationMethod
import com.example.domain.model.PrayerCity
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

private const val IRAN_STANDARD_TIMEZONE_HOURS = 3.5

val PRESET_PRAYER_CITIES = listOf(
    PrayerCity("amol", "آمل", "مازندران", 36.4696, 52.3507),
    PrayerCity("tehran", "تهران", "تهران", 35.6892, 51.389),
    PrayerCity("sari", "ساری", "مازندران", 36.5633, 53.0601),
    PrayerCity("mashhad", "مشهد", "خراسان رضوی", 36.2605, 59.6168),
    PrayerCity("isfahan", "اصفهان", "اصفهان", 32.6546, 51.668),
    PrayerCity("shiraz", "شیراز", "فارس", 29.5918, 52.5837),
    PrayerCity("tabriz", "تبریز", "آذربایجان شرقی", 38.0962, 46.2738),
    PrayerCity("qom", "قم", "قم", 34.6416, 50.8746),
    PrayerCity("rasht", "رشت", "گیلان", 37.2808, 49.5832),
    PrayerCity("ahvaz", "اهواز", "خوزستان", 31.3183, 48.6706),
    PrayerCity("karaj", "کرج", "البرز", 35.84, 50.9391),
)

private fun degToRad(d: Double): Double = (d * PI) / 180.0
private fun radToDeg(r: Double): Double = (r * 180.0) / PI
private fun sinDeg(d: Double): Double = sin(degToRad(d))
private fun cosDeg(d: Double): Double = cos(degToRad(d))
private fun fixAngle(a: Double): Double = a - 360.0 * floor(a / 360.0)
private fun fixHour(h: Double): Double = h - 24.0 * floor(h / 24.0)

private fun sunPosition(jd: Double): Pair<Double, Double> {
    val d = jd - 2451545.0
    val g = fixAngle(357.529 + 0.98560028 * d)
    val q = fixAngle(280.459 + 0.98564736 * d)
    val l = fixAngle(q + 1.915 * sinDeg(g) + 0.02 * sinDeg(2.0 * g))
    val e = 23.439 - 0.00000036 * d

    val ra = radToDeg(atan2(cosDeg(e) * sinDeg(l), cosDeg(l))) / 15.0
    val decl = radToDeg(asin(sinDeg(e) * sinDeg(l)))
    val eqTime = q / 15.0 - fixHour(ra)
    return decl to eqTime
}

private fun hourAngle(angleDeg: Double, latitude: Double, declinationDeg: Double): Double {
    val num = -sinDeg(angleDeg) - sinDeg(latitude) * sinDeg(declinationDeg)
    val den = cosDeg(latitude) * cosDeg(declinationDeg)
    val cosVal = (num / den).coerceIn(-1.0, 1.0)
    return radToDeg(acos(cosVal)) / 15.0
}

private fun computeAngleTime(
    jdn: Double,
    baseTimeHours: Double,
    angleDeg: Double,
    latitude: Double,
    longitude: Double,
    timeZoneHours: Double,
    isMorning: Boolean,
): Double {
    var t = baseTimeHours / 24.0
    repeat(2) {
        val (decl, eqTime) = sunPosition(jdn + t)
        val noon = fixHour(12.0 - eqTime)
        val ha = hourAngle(angleDeg, latitude, decl)
        val solarHour = if (isMorning) noon - ha else noon + ha
        t = solarHour / 24.0
    }
    val (decl, eqTime) = sunPosition(jdn + t)
    val noon = fixHour(12.0 - eqTime)
    val ha = hourAngle(angleDeg, latitude, decl)
    val solarHour = if (isMorning) noon - ha else noon + ha
    return solarHour + timeZoneHours - longitude / 15.0
}

private fun hoursToMinutes(hours: Double): Int {
    val norm = fixHour(hours)
    return (norm * 60.0).roundToInt().coerceIn(0, 1439)
}

object PrayerTimesCalculator {
    val PRESET_CITIES: List<PrayerCity> = PRESET_PRAYER_CITIES

    fun calculateForDate(
        date: JalaliDate,
        cityId: String,
        cityName: String,
        latitude: Double,
        longitude: Double,
        method: PrayerCalculationMethod,
        timeZoneHours: Double = IRAN_STANDARD_TIMEZONE_HOURS,
    ): DailyPrayerTimes {
        val jdn = date.toJulianDayNumber() - 0.5 - longitude / 360.0
        val (_, eqTime0) = sunPosition(jdn)
        val dhuhrHours = fixHour(12.0 - eqTime0) + timeZoneHours - longitude / 15.0

        val fajrHours = computeAngleTime(
            jdn = jdn,
            baseTimeHours = 5.0,
            angleDeg = method.fajrAngle,
            latitude = latitude,
            longitude = longitude,
            timeZoneHours = timeZoneHours,
            isMorning = true,
        )

        val sunriseHours = computeAngleTime(
            jdn = jdn,
            baseTimeHours = 6.0,
            angleDeg = 0.833,
            latitude = latitude,
            longitude = longitude,
            timeZoneHours = timeZoneHours,
            isMorning = true,
        )

        val (_, eqT) = sunPosition(jdn + (dhuhrHours - timeZoneHours) / 24.0)
        val refinedDhuhr = fixHour(12.0 - eqT) + timeZoneHours - longitude / 15.0

        val sunsetHours = computeAngleTime(
            jdn = jdn,
            baseTimeHours = 18.0,
            angleDeg = 0.833,
            latitude = latitude,
            longitude = longitude,
            timeZoneHours = timeZoneHours,
            isMorning = false,
        )

        val maghribAngle = method.maghribAngle
        val maghribHours = if (maghribAngle != null) {
            computeAngleTime(
                jdn = jdn,
                baseTimeHours = 18.5,
                angleDeg = maghribAngle,
                latitude = latitude,
                longitude = longitude,
                timeZoneHours = timeZoneHours,
                isMorning = false,
            )
        } else {
            sunsetHours
        }

        return DailyPrayerTimes(
            dateKey = date.key,
            cityId = cityId,
            cityName = cityName,
            method = method,
            fajrMinutes = hoursToMinutes(fajrHours),
            sunriseMinutes = hoursToMinutes(sunriseHours),
            dhuhrMinutes = hoursToMinutes(refinedDhuhr),
            sunsetMinutes = hoursToMinutes(sunsetHours),
            maghribMinutes = hoursToMinutes(maghribHours),
            isFromCache = false,
        )
    }
}
