package com.example.domain

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.example.model.PrayerName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

internal val vakitBackgroundScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

internal fun debugWarn(tag: String, message: String, error: Throwable? = null) {
    if (BuildConfig.DEBUG) {
        runCatching {
            if (error != null) {
                Log.w(tag, message, error)
            } else {
                Log.w(tag, message)
            }
        }
    }
}

internal fun parseHhMmOrNull(hhmm: String): Pair<Int, Int>? {
    val colonIdx = hhmm.indexOf(':')
    if (colonIdx <= 0 || colonIdx + 1 >= hhmm.length) return null
    val hh = hhmm.substring(0, colonIdx).trim().toIntOrNull() ?: return null
    val mm = hhmm.substring(colonIdx + 1).trim().take(2).toIntOrNull() ?: return null
    if (hh !in 0..23 || mm !in 0..59) return null
    return hh to mm
}

internal fun resolveCityZoneId(timeZoneId: String?): ZoneId {
    if (timeZoneId.isNullOrBlank()) return ZoneId.systemDefault()
    return runCatching { ZoneId.of(timeZoneId) }.getOrDefault(ZoneId.systemDefault())
}

internal fun cityLocalDate(
    timeZoneId: String?,
    nowMillis: Long = System.currentTimeMillis()
): LocalDate = Instant.ofEpochMilli(nowMillis).atZone(resolveCityZoneId(timeZoneId)).toLocalDate()

internal fun cityLocalTime(
    timeZoneId: String?,
    nowMillis: Long = System.currentTimeMillis()
): LocalTime = Instant.ofEpochMilli(nowMillis).atZone(resolveCityZoneId(timeZoneId)).toLocalTime()

internal fun isAfterMaghribToday(
    currentPrayer: PrayerName,
    isAfterYatsiToday: Boolean
): Boolean = currentPrayer == PrayerName.AKSAM ||
    (currentPrayer == PrayerName.YATSI && isAfterYatsiToday)

internal fun isIslamicFridayActive(
    weekdayIndex: Int,
    isAfterMaghribToday: Boolean
): Boolean = (weekdayIndex == 4 && isAfterMaghribToday) ||
    (weekdayIndex == 5 && !isAfterMaghribToday)

internal fun islamicFridayChecklistKey(
    dateKey: String,
    weekdayIndex: Int,
    isAfterMaghribToday: Boolean
): String? {
    if (!isIslamicFridayActive(weekdayIndex, isAfterMaghribToday)) return null
    return if (weekdayIndex == 4) {
        runCatching { LocalDate.parse(dateKey).plusDays(1).toString() }.getOrDefault(dateKey)
    } else {
        dateKey
    }
}

internal fun inferTimeZoneId(
    latitude: Double,
    longitude: Double,
    countryCode: String?
): String {
    when (countryCode?.uppercase(Locale.US)) {
        "TR" -> return "Europe/Istanbul"
        "SA" -> return "Asia/Riyadh"
        "GB" -> return "Europe/London"
        "DE" -> return "Europe/Berlin"
        "AT" -> return "Europe/Vienna"
        "NL" -> return "Europe/Amsterdam"
        "FR" -> return "Europe/Paris"
        "BA" -> return "Europe/Sarajevo"
        "AZ" -> return "Asia/Baku"
        "CY" -> return "Asia/Nicosia"
        "PS", "IL" -> return "Asia/Jerusalem"
        "EG" -> return "Africa/Cairo"
        "AE" -> return "Asia/Dubai"
        "PK" -> return "Asia/Karachi"
        "MY" -> return "Asia/Kuala_Lumpur"
        "JP" -> return "Asia/Tokyo"
    }
    val nearest = CityCatalog.allCities
        .filter { !it.timeZoneId.isNullOrBlank() }
        .minByOrNull { city ->
            AstronomicalPrayerCalculator.haversineDistanceMeters(
                latitude, longitude, city.latitude, city.longitude
            )
        }
    if (nearest != null) {
        val distMeters = AstronomicalPrayerCalculator.haversineDistanceMeters(
            latitude, longitude, nearest.latitude, nearest.longitude
        )
        if (distMeters <= 400_000.0 && !nearest.timeZoneId.isNullOrBlank()) {
            return nearest.timeZoneId
        }
    }
    return ZoneId.systemDefault().id
}

internal fun sharePlainText(context: Context, chooserTitle: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooser = Intent.createChooser(intent, chooserTitle).apply {
        if (context !is android.app.Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    runCatching {
        context.startActivity(chooser)
    }.onFailure { err ->
        debugWarn("VakitShare", "Failed to launch share sheet", err)
    }
}
