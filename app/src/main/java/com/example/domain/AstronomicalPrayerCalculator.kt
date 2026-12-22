package com.example.domain

import com.example.model.CalculationMethod
import com.example.model.DailyPrayerTimes
import com.example.model.PrayerDataSource
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

object AstronomicalPrayerCalculator {

    private const val KAABA_LAT = 21.422487
    private const val KAABA_LON = 39.826206
    private const val SUNRISE_SUNSET_ANGLE = 0.833

    fun resolveTimeZoneOffsetHours(
        year: Int,
        month: Int,
        day: Int,
        timeZoneId: String? = null
    ): Double {
        val zoneId = resolveCityZoneId(timeZoneId)
        val noonInstant = LocalDate.of(year, month, day)
            .atTime(12, 0)
            .atZone(zoneId)
        return noonInstant.offset.totalSeconds / 3600.0
    }

    fun calculateDay(
        year: Int,
        month: Int,
        day: Int,
        latitude: Double,
        longitude: Double,
        timeZoneOffsetHours: Double? = null,
        locationLabel: String,
        timeZoneId: String? = null,
        method: CalculationMethod = CalculationMethod.DIYANET
    ): DailyPrayerTimes {
        val offsetHours = timeZoneOffsetHours
            ?: resolveTimeZoneOffsetHours(year, month, day, timeZoneId)
        val jd = julianDate(year, month, day) - longitude / 360.0
        val (declination, eqTime) = sunPosition(jd)

        val solarNoon = 12.0 + offsetHours - longitude / 15.0 - eqTime

        val sunHalfDay = rawHourAngleOrNull(latitude, declination, SUNRISE_SUNSET_ANGLE) ?: 6.0
        val sunriseHours = solarNoon - sunHalfDay
        val sunsetHours = solarNoon + sunHalfDay
        val nightDuration = (24.0 - (sunsetHours - sunriseHours)).coerceIn(0.0, 24.0)

        val fajrHours = rawHourAngleOrNull(latitude, declination, method.fajrAngle)?.let { solarNoon - it }
            ?: (sunriseHours - (method.fajrAngle / 60.0) * nightDuration)
        val dhuhrHours = solarNoon + (method.dhuhrOffsetMinutes / 60.0)
        val asrHours = solarNoon + asrHourAngle(latitude, declination)
        val maghribHours = sunsetHours + (method.maghribOffsetMinutes / 60.0)
        val ishaHours = if (method.ishaFixedMinutesAfterMaghrib != null) {
            maghribHours + (method.ishaFixedMinutesAfterMaghrib / 60.0)
        } else {
            rawHourAngleOrNull(latitude, declination, method.ishaAngle)?.let { solarNoon + it }
                ?: (sunsetHours + (method.ishaAngle / 60.0) * nightDuration)
        }

        val localDate = LocalDate.of(year, month, day)
        val isoWeekday = localDate.dayOfWeek.value

        val (hYear, hMonth, hDay) = gregorianToHijri(year, month, day)
        val dateKey = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

        return DailyPrayerTimes(
            dateKey = dateKey,
            dayOfMonth = day,
            month = month,
            year = year,
            weekdayIndex = isoWeekday,
            hijriDay = hDay,
            hijriMonth = hMonth,
            hijriYear = hYear,
            imsak = formatHours(fajrHours),
            gunes = formatHours(sunriseHours),
            ogle = formatHours(dhuhrHours),
            ikindi = formatHours(asrHours),
            aksam = formatHours(maghribHours),
            yatsi = formatHours(ishaHours),
            source = PrayerDataSource.ASTRONOMICAL_OFFLINE,
            locationLabel = locationLabel
        )
    }

    fun calculateMonth(
        year: Int,
        month: Int,
        latitude: Double,
        longitude: Double,
        locationLabel: String,
        timeZoneId: String? = null,
        method: CalculationMethod = CalculationMethod.DIYANET
    ): List<DailyPrayerTimes> {
        val daysInMonth = YearMonth.of(year, month).lengthOfMonth()
        return (1..daysInMonth).map { day ->
            calculateDay(
                year = year,
                month = month,
                day = day,
                latitude = latitude,
                longitude = longitude,
                locationLabel = locationLabel,
                timeZoneId = timeZoneId,
                method = method
            )
        }
    }

    fun calculateQiblaBearing(latitude: Double, longitude: Double): Double {
        val lat1 = Math.toRadians(latitude)
        val lon1 = Math.toRadians(longitude)
        val lat2 = Math.toRadians(KAABA_LAT)
        val lon2 = Math.toRadians(KAABA_LON)
        val dLon = lon2 - lon1

        val y = sin(dLon)
        val x = cos(lat1) * tan(lat2) - sin(lat1) * cos(dLon)
        val bearing = Math.toDegrees(atan2(y, x))
        return (bearing + 360.0) % 360.0
    }

    fun haversineDistanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = (sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)).coerceIn(0.0, 1.0)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    fun bearingDegrees(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val dLambda = Math.toRadians(lon2 - lon1)
        val y = sin(dLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }

    fun gregorianToHijri(year: Int, month: Int, day: Int): Triple<Int, Int, Int> {
        var m = month
        var y = year
        if (m < 3) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        var b = 2 - a + floor(a / 4.0)
        if (y < 1583) b = 0.0
        val jd = floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524

        val iYear = 10631.0 / 30.0
        val epochAstro = 1948084.0
        val shift1 = 8.01 / 60.0

        var z = jd - epochAstro
        val cyc = floor(z / 10631.0)
        z -= 10631.0 * cyc
        val j = floor((z - shift1) / iYear)
        val hijriYear = (30 * cyc + j).toInt()
        z -= floor(j * iYear + shift1)
        var hijriMonth = floor((z + 28.5001) / 29.5).toInt()
        if (hijriMonth == 13) hijriMonth = 12
        val hijriDay = (z - floor(29.5001 * hijriMonth - 29)).toInt().coerceIn(1, 30)

        return Triple(hijriYear, hijriMonth.coerceIn(1, 12), hijriDay)
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2 * g))

        val e = 23.439 - 0.00000036 * d
        val ra = Math.toDegrees(atan2(cosDeg(e) * sinDeg(l), cosDeg(l))) / 15.0
        val decl = Math.toDegrees(asin(sinDeg(e) * sinDeg(l)))
        val eqTime = fixHour(q / 15.0 - fixHour(ra) + 12.0) - 12.0
        return decl to eqTime
    }

    private fun rawHourAngleOrNull(latitude: Double, declination: Double, angle: Double): Double? {
        val num = -sinDeg(angle) - sinDeg(latitude) * sinDeg(declination)
        val den = cosDeg(latitude) * cosDeg(declination)
        if (abs(den) < 1e-9) return null
        val ratio = num / den
        if (ratio !in -1.0..1.0) return null
        return Math.toDegrees(acos(ratio)) / 15.0
    }

    private fun asrHourAngle(latitude: Double, declination: Double): Double {
        val altitudeDeg = Math.toDegrees(atan(1.0 / (1.0 + tan(Math.toRadians(abs(latitude - declination))))))
        val num = sinDeg(altitudeDeg) - sinDeg(latitude) * sinDeg(declination)
        val den = cosDeg(latitude) * cosDeg(declination)
        val ratio = (num / den).coerceIn(-1.0, 1.0)
        return Math.toDegrees(acos(ratio)) / 15.0
    }

    private fun formatHours(hoursInput: Double): String {
        val hFixed = fixHour(hoursInput)
        val totalMinutes = (hFixed * 60.0).roundToInt() % (24 * 60)
        val hh = (totalMinutes / 60) % 24
        val mm = totalMinutes % 60
        return String.format(Locale.US, "%02d:%02d", hh, mm)
    }

    private fun fixAngle(a: Double): Double {
        var res = a % 360.0
        if (res < 0) res += 360.0
        return res
    }

    private fun fixHour(h: Double): Double {
        var res = h % 24.0
        if (res < 0) res += 24.0
        return res
    }

    private fun sinDeg(deg: Double) = sin(deg * PI / 180.0)
    private fun cosDeg(deg: Double) = cos(deg * PI / 180.0)
}
