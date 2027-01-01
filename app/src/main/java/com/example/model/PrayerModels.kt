package com.example.model

import com.squareup.moshi.JsonClass

enum class PrayerName(val index: Int) {
    IMSAK(0),
    GUNES(1),
    OGLE(2),
    IKINDI(3),
    AKSAM(4),
    YATSI(5);

    companion object {
        fun fromIndex(index: Int): PrayerName = entries.firstOrNull { it.index == index } ?: IMSAK
    }
}

enum class PrayerDataSource {
    ALADHAN_API,
    ASTRONOMICAL_OFFLINE
}

enum class KazaPrayerType {
    FAJR,
    DHUHR,
    ASR,
    MAGHRIB,
    ISHA,
    WITR;

    companion object {
        fun fromLegacyKey(raw: String): KazaPrayerType? = when (raw) {
            "FAJR", "IMSAK" -> FAJR
            "DHUHR", "OGLE" -> DHUHR
            "ASR", "IKINDI" -> ASR
            "MAGHRIB", "AKSAM" -> MAGHRIB
            "ISHA", "YATSI" -> ISHA
            "WITR", "GUNES" -> WITR
            else -> null
        }
    }
}

enum class CalculationMethod(
    val apiId: Int,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val dhuhrOffsetMinutes: Double = 0.0,
    val maghribOffsetMinutes: Double = 0.0,
    val ishaFixedMinutesAfterMaghrib: Int? = null
) {
    DIYANET(13, 18.0, 17.0, 5.0, 7.0, null),
    MWL(3, 18.0, 17.0, 0.0, 0.0, null),
    ISNA(2, 15.0, 15.0, 0.0, 0.0, null),
    EGYPT(5, 19.5, 17.5, 0.0, 0.0, null),
    UMM_AL_QURA(4, 18.5, 0.0, 0.0, 0.0, 90),
    KARACHI(1, 18.0, 18.0, 0.0, 0.0, null);

    companion object {
        fun fromApiId(id: Int): CalculationMethod = entries.firstOrNull { it.apiId == id } ?: DIYANET
    }
}

data class DailyPrayerTimes(
    val dateKey: String,
    val dayOfMonth: Int,
    val month: Int,
    val year: Int,
    val weekdayIndex: Int,
    val hijriDay: Int,
    val hijriMonth: Int,
    val hijriYear: Int,
    val imsak: String,
    val gunes: String,
    val ogle: String,
    val ikindi: String,
    val aksam: String,
    val yatsi: String,
    val source: PrayerDataSource,
    val locationLabel: String
) {
    fun timeFor(prayer: PrayerName): String = when (prayer) {
        PrayerName.IMSAK -> imsak
        PrayerName.GUNES -> gunes
        PrayerName.OGLE -> ogle
        PrayerName.IKINDI -> ikindi
        PrayerName.AKSAM -> aksam
        PrayerName.YATSI -> yatsi
    }
}

data class CityOption(
    val name: String,
    val region: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val isTurkishProvince: Boolean = true,
    val timeZoneId: String? = null
) {
    val displayTitle: String
        get() = when {
            region.isNotBlank() && region != name -> "$name, $region"
            country.isNotBlank() -> "$name, $country"
            else -> name
        }
}

enum class AppLanguage(val code: String) {
    TR("tr"),
    EN("en")
}

enum class NotificationSoundMode {
    ADHAN_CHIME,
    GENTLE_TONE,
    SILENT
}

data class PrayerAlertConfig(
    val prayer: PrayerName,
    val enabled: Boolean,
    val leadMinutesSet: Set<Int> = setOf(0)
) {
    val leadMinutes: Int
        get() = leadMinutesSet.minOrNull() ?: 0
}

enum class FlipClockDisplayMode {
    NORMAL_CLOCK,
    NEXT_PRAYER
}

enum class FlipClockTheme {
    MYSTIC_FOREST,
    AMOLED_BLACK,
    DESERT_DUSK,
    EMERALD_MOSQUE
}

enum class FlipClockSize {
    SMALL,
    MEDIUM,
    LARGE
}

data class NearbyMosque(
    val id: Long,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val distanceMeters: Double,
    val bearingDegrees: Double,
    val address: String? = null
)

@JsonClass(generateAdapter = true)
data class DhikrPreset(
    val id: String,
    val titleTr: String,
    val titleEn: String,
    val arabicText: String,
    val transliteration: String,
    val meaningTr: String,
    val meaningEn: String,
    val defaultTarget: Int
)

data class DuaItem(
    val id: String,
    val categoryTr: String,
    val categoryEn: String,
    val titleTr: String,
    val titleEn: String,
    val arabicText: String,
    val transliteration: String,
    val meaningTr: String,
    val meaningEn: String,
    val reference: String
)
