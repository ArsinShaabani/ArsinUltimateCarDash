package ir.arsin.ultimatecardash.hardware

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.acos
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * Pure-Kotlin Offline Astronomical Sunrise / Sunset Calculator (USNO / NOAA Solar Zenith Algorithm):
 * Computes exact local sunrise and sunset times for any GPS `(lat, lon)` and date with ZERO internet,
 * powering automatic Day / OLED Night switching in ArsinUltimateCarDash v3.3.0.
 */
object AstronomicalSunCalc {

    data class SunTimes(
        val sunriseHoursLocal: Double,
        val sunsetHoursLocal: Double,
        val sunriseLabel: String,
        val sunsetLabel: String,
        val isNightNow: Boolean
    )

    private const val OFFICIAL_ZENITH_DEG = 90.833333

    fun computeForNow(lat: Double, lon: Double): SunTimes {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val tzHours = TimeZone.getDefault().getOffset(cal.timeInMillis) / 3_600_000.0
        val currentHourLocal = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0
        return compute(lat, lon, year, month, day, tzHours, currentHourLocal)
    }

    fun compute(
        lat: Double,
        lon: Double,
        year: Int,
        month: Int,
        day: Int,
        tzOffsetHours: Double,
        currentHourLocal: Double
    ): SunTimes {
        val n1 = floor(275.0 * month / 9.0)
        val n2 = floor((month + 9.0) / 12.0)
        val n3 = 1.0 + floor((year - 4.0 * floor(year / 4.0) + 2.0) / 3.0)
        val dayOfYear = (n1 - (n2 * n3) + day - 30.0).coerceIn(1.0, 366.0)

        val rise = calcEventLocalHours(lat, lon, dayOfYear, tzOffsetHours, isSunrise = true)
        val set = calcEventLocalHours(lat, lon, dayOfYear, tzOffsetHours, isSunrise = false)

        val safeRise = rise ?: 6.5
        val safeSet = set ?: 18.5
        val isNight = currentHourLocal < safeRise || currentHourLocal >= safeSet

        return SunTimes(
            sunriseHoursLocal = safeRise,
            sunsetHoursLocal = safeSet,
            sunriseLabel = formatHours(safeRise),
            sunsetLabel = formatHours(safeSet),
            isNightNow = isNight
        )
    }

    private fun calcEventLocalHours(
        lat: Double,
        lon: Double,
        dayOfYear: Double,
        tzOffsetHours: Double,
        isSunrise: Boolean
    ): Double? {
        val lngHour = lon / 15.0
        val t = dayOfYear + ((if (isSunrise) 6.0 else 18.0) - lngHour) / 24.0
        val meanAnomaly = (0.9856 * t) - 3.289

        var trueLon = meanAnomaly +
            (1.916 * sin(Math.toRadians(meanAnomaly))) +
            (0.020 * sin(Math.toRadians(2.0 * meanAnomaly))) +
            282.634
        trueLon = normalizeDeg(trueLon)

        var ra = Math.toDegrees(atan(0.91764 * tan(Math.toRadians(trueLon))))
        ra = normalizeDeg(ra)
        val lQuad = floor(trueLon / 90.0) * 90.0
        val raQuad = floor(ra / 90.0) * 90.0
        ra = (ra + (lQuad - raQuad)) / 15.0

        val sinDec = 0.39782 * sin(Math.toRadians(trueLon))
        val cosDec = cos(Math.toRadians(Math.toDegrees(kotlin.math.asin(sinDec.coerceIn(-1.0, 1.0)))))

        val cosH = (cos(Math.toRadians(OFFICIAL_ZENITH_DEG)) - (sinDec * sin(Math.toRadians(lat)))) /
            (cosDec * cos(Math.toRadians(lat)))
        if (cosH > 1.0 || cosH < -1.0) return null // Polar night / midnight sun

        val hDeg = if (isSunrise) {
            360.0 - Math.toDegrees(acos(cosH))
        } else {
            Math.toDegrees(acos(cosH))
        }
        val hHours = hDeg / 15.0
        val localMeanTime = hHours + ra - (0.06571 * t) - 6.622
        var utc = localMeanTime - lngHour
        while (utc < 0.0) utc += 24.0
        while (utc >= 24.0) utc -= 24.0
        var local = utc + tzOffsetHours
        while (local < 0.0) local += 24.0
        while (local >= 24.0) local -= 24.0
        return local
    }

    private fun normalizeDeg(d: Double): Double {
        var x = d % 360.0
        if (x < 0.0) x += 360.0
        return x
    }

    fun formatHours(hours: Double): String {
        val totalMin = ((hours * 60.0) + 0.5).toInt().coerceIn(0, 1439)
        return "%02d:%02d".format(totalMin / 60, totalMin % 60)
    }
}
