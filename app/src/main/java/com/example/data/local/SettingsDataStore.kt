package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.CityCatalog
import com.example.model.AppLanguage
import com.example.model.CalculationMethod
import com.example.model.CityOption
import com.example.model.FlipClockDisplayMode
import com.example.model.FlipClockSize
import com.example.model.FlipClockTheme
import com.example.model.NotificationSoundMode
import com.example.model.PrayerAlertConfig
import com.example.model.PrayerName
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "vakit_preferences")

data class UserPreferences(
    val selectedCity: CityOption = CityCatalog.defaultCity,
    val isGpsLocation: Boolean = false,
    val language: AppLanguage = AppLanguage.TR,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val soundMode: NotificationSoundMode = NotificationSoundMode.ADHAN_CHIME,
    val calculationMethod: CalculationMethod = CalculationMethod.DIYANET,
    val alertConfigs: Map<PrayerName, PrayerAlertConfig> = PrayerName.entries.associateWith { prayer ->
        PrayerAlertConfig(
            prayer = prayer,
            enabled = prayer != PrayerName.GUNES,
            leadMinutesSet = if (prayer == PrayerName.YATSI) setOf(0, 15) else setOf(0)
        )
    },
    val selectedDhikrId: String = "subhanallah",
    val hourlyTimeAnnouncementEnabled: Boolean = true,
    val clockModeEnabled: Boolean = false,
    val clockModeDisplay: FlipClockDisplayMode = FlipClockDisplayMode.NORMAL_CLOCK,
    val clockModeTheme: FlipClockTheme = FlipClockTheme.MYSTIC_FOREST,
    val clockModeSize: FlipClockSize = FlipClockSize.MEDIUM,
    val githubUpdateRepo: String = ""
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val CITY_NAME = stringPreferencesKey("city_name")
        val CITY_REGION = stringPreferencesKey("city_region")
        val CITY_COUNTRY = stringPreferencesKey("city_country")
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val IS_GPS = booleanPreferencesKey("is_gps")
        val IS_TURKISH_PROVINCE = booleanPreferencesKey("is_turkish_province")
        val CITY_TIME_ZONE_ID = stringPreferencesKey("city_time_zone_id")
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SOUND_MODE = stringPreferencesKey("sound_mode")
        val CALCULATION_METHOD = stringPreferencesKey("calculation_method")
        val SELECTED_DHIKR_ID = stringPreferencesKey("selected_dhikr_id")
        val HOURLY_TIME_ANNOUNCEMENT = booleanPreferencesKey("hourly_time_announcement_enabled")
        val CLOCK_MODE_ENABLED = booleanPreferencesKey("clock_mode_enabled")
        val CLOCK_MODE_DISPLAY = stringPreferencesKey("clock_mode_display")
        val CLOCK_MODE_THEME = stringPreferencesKey("clock_mode_theme")
        val CLOCK_MODE_SIZE = stringPreferencesKey("clock_mode_size")
        val GITHUB_UPDATE_REPO = stringPreferencesKey("github_update_repo")
        val YATSI_15_DEFAULT_APPLIED = booleanPreferencesKey("yatsi_15_default_applied_v1")

        fun prayerEnabled(prayer: PrayerName) = booleanPreferencesKey("alert_enabled_${prayer.name}")
        fun prayerLead(prayer: PrayerName) = intPreferencesKey("alert_lead_${prayer.name}")
        fun prayerLeads(prayer: PrayerName) = stringPreferencesKey("alert_leads_${prayer.name}")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val defaultCity = CityCatalog.defaultCity
        val country = prefs[Keys.CITY_COUNTRY] ?: defaultCity.country
        val isTrProvince = prefs[Keys.IS_TURKISH_PROVINCE]
            ?: (country == "Türkiye" || country == "Turkey")
        val savedTz = prefs[Keys.CITY_TIME_ZONE_ID]?.takeIf { it.isNotBlank() }
            ?: if (isTrProvince) "Europe/Istanbul" else null
        val city = CityOption(
            name = prefs[Keys.CITY_NAME] ?: defaultCity.name,
            region = prefs[Keys.CITY_REGION] ?: defaultCity.region,
            country = country,
            latitude = prefs[Keys.LATITUDE] ?: defaultCity.latitude,
            longitude = prefs[Keys.LONGITUDE] ?: defaultCity.longitude,
            isTurkishProvince = isTrProvince,
            timeZoneId = savedTz
        )
        val language = prefs[Keys.LANGUAGE]?.let { code ->
            AppLanguage.entries.firstOrNull { it.code == code }
        } ?: AppLanguage.TR

        val themeMode = prefs[Keys.THEME_MODE]?.let { name ->
            ThemeMode.entries.firstOrNull { it.name == name }
        } ?: ThemeMode.SYSTEM

        val soundMode = prefs[Keys.SOUND_MODE]?.let { name ->
            NotificationSoundMode.entries.firstOrNull { it.name == name }
        } ?: NotificationSoundMode.ADHAN_CHIME

        val calculationMethod = prefs[Keys.CALCULATION_METHOD]?.let { name ->
            CalculationMethod.entries.firstOrNull { it.name == name }
        } ?: CalculationMethod.DIYANET

        val yatsiDefaultApplied = prefs[Keys.YATSI_15_DEFAULT_APPLIED] ?: false
        val alerts = PrayerName.entries.associateWith { prayer ->
            val rawSet = prefs[Keys.prayerLeads(prayer)]
            val parsedLeadSet = if (rawSet != null) {
                parseLeadMinutesSet(rawSet)
            } else {
                val legacy = prefs[Keys.prayerLead(prayer)]
                if (legacy != null) normalizeLeadMinutesSet(listOf(legacy))
                else if (prayer == PrayerName.YATSI) setOf(0, 15) else setOf(0)
            }
            val leadSet = when {
                prayer == PrayerName.YATSI && !yatsiDefaultApplied -> (parsedLeadSet + 15).toSortedSet()
                prayer == PrayerName.AKSAM && !yatsiDefaultApplied -> (parsedLeadSet - 15).toSortedSet().ifEmpty { setOf(0) }
                else -> parsedLeadSet
            }
            val enabled = if (prayer == PrayerName.YATSI && !yatsiDefaultApplied) {
                true
            } else {
                prefs[Keys.prayerEnabled(prayer)] ?: (prayer != PrayerName.GUNES)
            }
            PrayerAlertConfig(
                prayer = prayer,
                enabled = enabled,
                leadMinutesSet = leadSet
            )
        }

        UserPreferences(
            selectedCity = city,
            isGpsLocation = prefs[Keys.IS_GPS] ?: false,
            language = language,
            themeMode = themeMode,
            soundMode = soundMode,
            calculationMethod = calculationMethod,
            alertConfigs = alerts,
            selectedDhikrId = prefs[Keys.SELECTED_DHIKR_ID] ?: "subhanallah",
            hourlyTimeAnnouncementEnabled = prefs[Keys.HOURLY_TIME_ANNOUNCEMENT] ?: true,
            clockModeEnabled = prefs[Keys.CLOCK_MODE_ENABLED] ?: false,
            clockModeDisplay = prefs[Keys.CLOCK_MODE_DISPLAY]?.let { name ->
                FlipClockDisplayMode.entries.firstOrNull { it.name == name }
            } ?: FlipClockDisplayMode.NORMAL_CLOCK,
            clockModeTheme = prefs[Keys.CLOCK_MODE_THEME]?.let { name ->
                FlipClockTheme.entries.firstOrNull { it.name == name }
            } ?: FlipClockTheme.MYSTIC_FOREST,
            clockModeSize = prefs[Keys.CLOCK_MODE_SIZE]?.let { name ->
                FlipClockSize.entries.firstOrNull { it.name == name }
            } ?: FlipClockSize.MEDIUM,
            githubUpdateRepo = prefs[Keys.GITHUB_UPDATE_REPO] ?: ""
        )
    }

    suspend fun updateLocation(city: CityOption, isGps: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CITY_NAME] = city.name
            prefs[Keys.CITY_REGION] = city.region
            prefs[Keys.CITY_COUNTRY] = city.country
            prefs[Keys.LATITUDE] = city.latitude
            prefs[Keys.LONGITUDE] = city.longitude
            prefs[Keys.IS_GPS] = isGps
            prefs[Keys.IS_TURKISH_PROVINCE] = city.isTurkishProvince
            if (city.timeZoneId.isNullOrBlank()) {
                prefs.remove(Keys.CITY_TIME_ZONE_ID)
            } else {
                prefs[Keys.CITY_TIME_ZONE_ID] = city.timeZoneId
            }
        }
    }

    suspend fun updateLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
        }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun updateSoundMode(mode: NotificationSoundMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SOUND_MODE] = mode.name
        }
    }

    suspend fun updateCalculationMethod(method: CalculationMethod) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CALCULATION_METHOD] = method.name
        }
    }

    suspend fun updatePrayerAlert(prayer: PrayerName, enabled: Boolean, leadMinutesSet: Set<Int>) {
        val normalized = normalizeLeadMinutesSet(leadMinutesSet)
        context.dataStore.edit { prefs ->
            prefs[Keys.prayerEnabled(prayer)] = enabled
            prefs[Keys.prayerLeads(prayer)] = normalized.joinToString(",")
            prefs[Keys.prayerLead(prayer)] = normalized.first()
            if (prayer == PrayerName.YATSI || prayer == PrayerName.AKSAM) {
                prefs[Keys.YATSI_15_DEFAULT_APPLIED] = true
            }
        }
    }

    suspend fun ensureYatsi15DefaultMigrated() {
        context.dataStore.edit { prefs ->
            if (prefs[Keys.YATSI_15_DEFAULT_APPLIED] == true) return@edit
            val yatsiRaw = prefs[Keys.prayerLeads(PrayerName.YATSI)]
            val yatsiCurrent = if (yatsiRaw != null) {
                parseLeadMinutesSet(yatsiRaw)
            } else {
                val legacy = prefs[Keys.prayerLead(PrayerName.YATSI)]
                if (legacy != null) normalizeLeadMinutesSet(listOf(legacy)) else setOf(0)
            }
            val yatsiUpdated = (yatsiCurrent + 15).toSortedSet()
            prefs[Keys.prayerEnabled(PrayerName.YATSI)] = true
            prefs[Keys.prayerLeads(PrayerName.YATSI)] = yatsiUpdated.joinToString(",")
            prefs[Keys.prayerLead(PrayerName.YATSI)] = yatsiUpdated.first()

            val aksamRaw = prefs[Keys.prayerLeads(PrayerName.AKSAM)]
            if (aksamRaw != null) {
                val aksamUpdated = (parseLeadMinutesSet(aksamRaw) - 15).toSortedSet().ifEmpty { sortedSetOf(0) }
                prefs[Keys.prayerLeads(PrayerName.AKSAM)] = aksamUpdated.joinToString(",")
                prefs[Keys.prayerLead(PrayerName.AKSAM)] = aksamUpdated.first()
            }
            prefs[Keys.YATSI_15_DEFAULT_APPLIED] = true
        }
    }

    suspend fun updateSelectedDhikrId(dhikrId: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SELECTED_DHIKR_ID] = dhikrId
        }
    }

    suspend fun updateHourlyTimeAnnouncement(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.HOURLY_TIME_ANNOUNCEMENT] = enabled
        }
    }

    suspend fun updateClockMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CLOCK_MODE_ENABLED] = enabled
        }
    }

    suspend fun updateClockModeDisplay(mode: FlipClockDisplayMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CLOCK_MODE_DISPLAY] = mode.name
        }
    }

    suspend fun updateClockModeTheme(theme: FlipClockTheme) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CLOCK_MODE_THEME] = theme.name
        }
    }

    suspend fun updateClockModeSize(size: FlipClockSize) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CLOCK_MODE_SIZE] = size.name
        }
    }

    suspend fun updateGithubUpdateRepo(repo: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.GITHUB_UPDATE_REPO] = repo.trim()
        }
    }
}

private fun normalizeLeadMinutesSet(values: Iterable<Int>): Set<Int> {
    val result = sortedSetOf<Int>()
    for (value in values) {
        when {
            value <= 0 -> result.add(0)
            else -> result.add(15)
        }
    }
    return if (result.isEmpty()) setOf(0) else result
}

internal fun parseLeadMinutesSet(raw: String): Set<Int> {
    val parsed = raw.split(',')
        .mapNotNull { it.trim().toIntOrNull() }
    return normalizeLeadMinutesSet(parsed)
}
