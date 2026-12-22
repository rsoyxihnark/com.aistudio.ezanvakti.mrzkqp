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
            leadMinutes = 0
        )
    },
    val selectedDhikrId: String = "subhanallah"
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

        fun prayerEnabled(prayer: PrayerName) = booleanPreferencesKey("alert_enabled_${prayer.name}")
        fun prayerLead(prayer: PrayerName) = intPreferencesKey("alert_lead_${prayer.name}")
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

        val alerts = PrayerName.entries.associateWith { prayer ->
            PrayerAlertConfig(
                prayer = prayer,
                enabled = prefs[Keys.prayerEnabled(prayer)] ?: (prayer != PrayerName.GUNES),
                leadMinutes = (prefs[Keys.prayerLead(prayer)] ?: 0).coerceIn(0, 120)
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
            selectedDhikrId = prefs[Keys.SELECTED_DHIKR_ID] ?: "subhanallah"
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

    suspend fun updatePrayerAlert(prayer: PrayerName, enabled: Boolean, leadMinutes: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.prayerEnabled(prayer)] = enabled
            prefs[Keys.prayerLead(prayer)] = leadMinutes
        }
    }

    suspend fun updateSelectedDhikrId(dhikrId: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SELECTED_DHIKR_ID] = dhikrId
        }
    }
}
