package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.debugWarn
import com.example.model.DhikrPreset
import com.example.model.KazaPrayerType
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.worshipStore: DataStore<Preferences> by preferencesDataStore(name = "vakit_worship_state")

@JsonClass(generateAdapter = true)
data class SadaqahEntry(
    val id: String,
    val note: String,
    val amount: Double,
    val timestamp: Long
)

data class WorshipTrackerState(
    val completedPrayersByDate: Map<String, Set<String>> = emptyMap(),
    val kazaCounts: Map<KazaPrayerType, Int> = emptyMap(),
    val fastingDebtCount: Int = 0,
    val fastingCompletedCount: Int = 0,
    val sadaqahEntries: List<SadaqahEntry> = emptyList(),
    val customDhikrs: List<DhikrPreset> = emptyList(),
    val favoriteDhikrIds: Set<String> = emptySet(),
    val favoriteDuaIds: Set<String> = emptySet(),
    val fridayChecklistIds: Set<String> = emptySet(),
    val fridayDateKey: String = "",
    val hadithFontScale: Float = 1.0f
)

data class WorshipScalarPreferences(
    val fastingDebtCount: Int = 0,
    val fastingCompletedCount: Int = 0,
    val favoriteDhikrIds: Set<String> = emptySet(),
    val favoriteDuaIds: Set<String> = emptySet(),
    val fridayChecklistIds: Set<String> = emptySet(),
    val fridayDateKey: String = "",
    val hadithFontScale: Float = 1.0f
)

data class LegacyWorshipSnapshot(
    val alreadyMigrated: Boolean,
    val completedPrayers: Map<String, List<String>>,
    val kazaCounts: Map<String, Int>,
    val sadaqahEntries: List<SadaqahEntry>,
    val customDhikrs: List<DhikrPreset>,
    val completedOk: Boolean,
    val kazaOk: Boolean,
    val sadaqahOk: Boolean,
    val dhikrsOk: Boolean
)

class WorshipDataStore(
    private val context: Context,
    moshi: Moshi
) {
    private val mapSetAdapter = moshi.adapter<Map<String, List<String>>>(
        Types.newParameterizedType(
            Map::class.java,
            String::class.java,
            Types.newParameterizedType(List::class.java, String::class.java)
        )
    )
    private val kazaMapAdapter = moshi.adapter<Map<String, Int>>(
        Types.newParameterizedType(Map::class.java, String::class.java, Int::class.javaObjectType)
    )
    private val sadaqahListAdapter = moshi.adapter<List<SadaqahEntry>>(
        Types.newParameterizedType(List::class.java, SadaqahEntry::class.java)
    )
    private val dhikrListAdapter = moshi.adapter<List<DhikrPreset>>(
        Types.newParameterizedType(List::class.java, DhikrPreset::class.java)
    )

    private object Keys {
        val COMPLETED_PRAYERS_JSON = stringPreferencesKey("completed_prayers_json")
        val KAZA_COUNTS_JSON = stringPreferencesKey("kaza_counts_json")
        val FASTING_DEBT = intPreferencesKey("fasting_debt")
        val FASTING_COMPLETED = intPreferencesKey("fasting_completed")
        val SADAQAH_JSON = stringPreferencesKey("sadaqah_json")
        val CUSTOM_DHIKR_JSON = stringPreferencesKey("custom_dhikr_json")
        val FAVORITE_DHIKRS = stringSetPreferencesKey("favorite_dhikrs")
        val FAVORITE_DUAS = stringSetPreferencesKey("favorite_duas")
        val FRIDAY_CHECKLIST = stringSetPreferencesKey("friday_checklist")
        val FRIDAY_DATE_KEY = stringPreferencesKey("friday_date_key")
        val HADITH_FONT_SCALE = floatPreferencesKey("hadith_font_scale")
        val MIGRATED_TO_ROOM_V2 = booleanPreferencesKey("migrated_to_room_v2")
    }

    val scalarsFlow: Flow<WorshipScalarPreferences> = context.worshipStore.data.map { prefs ->
        WorshipScalarPreferences(
            fastingDebtCount = prefs[Keys.FASTING_DEBT] ?: 0,
            fastingCompletedCount = prefs[Keys.FASTING_COMPLETED] ?: 0,
            favoriteDhikrIds = prefs[Keys.FAVORITE_DHIKRS] ?: emptySet(),
            favoriteDuaIds = prefs[Keys.FAVORITE_DUAS] ?: emptySet(),
            fridayChecklistIds = prefs[Keys.FRIDAY_CHECKLIST] ?: emptySet(),
            fridayDateKey = prefs[Keys.FRIDAY_DATE_KEY] ?: "",
            hadithFontScale = (prefs[Keys.HADITH_FONT_SCALE] ?: 1.0f).coerceIn(0.8f, 1.4f)
        )
    }

    suspend fun readLegacySnapshotForMigration(): LegacyWorshipSnapshot {
        val prefs = context.worshipStore.data.first()
        if (prefs[Keys.MIGRATED_TO_ROOM_V2] == true) {
            return LegacyWorshipSnapshot(
                alreadyMigrated = true,
                completedPrayers = emptyMap(),
                kazaCounts = emptyMap(),
                sadaqahEntries = emptyList(),
                customDhikrs = emptyList(),
                completedOk = true,
                kazaOk = true,
                sadaqahOk = true,
                dhikrsOk = true
            )
        }

        val (pOk, pMap) = parseJsonOrFlag("completed_prayers_json", prefs[Keys.COMPLETED_PRAYERS_JSON]) {
            mapSetAdapter.fromJson(it)
        }
        val (kOk, kMap) = parseJsonOrFlag("kaza_counts_json", prefs[Keys.KAZA_COUNTS_JSON]) {
            kazaMapAdapter.fromJson(it)
        }
        val (sOk, sList) = parseJsonOrFlag("sadaqah_json", prefs[Keys.SADAQAH_JSON]) {
            sadaqahListAdapter.fromJson(it)
        }
        val (dOk, dList) = parseJsonOrFlag("custom_dhikr_json", prefs[Keys.CUSTOM_DHIKR_JSON]) {
            dhikrListAdapter.fromJson(it)
        }

        return LegacyWorshipSnapshot(
            alreadyMigrated = false,
            completedPrayers = pMap.orEmpty(),
            kazaCounts = kMap.orEmpty(),
            sadaqahEntries = sList.orEmpty(),
            customDhikrs = dList.orEmpty(),
            completedOk = pOk,
            kazaOk = kOk,
            sadaqahOk = sOk,
            dhikrsOk = dOk
        )
    }

    suspend fun finishLegacyMigration(
        clearCompleted: Boolean,
        clearKaza: Boolean,
        clearSadaqah: Boolean,
        clearDhikrs: Boolean,
        markFullyMigrated: Boolean
    ) {
        context.worshipStore.edit { prefs ->
            if (clearCompleted) prefs.remove(Keys.COMPLETED_PRAYERS_JSON)
            if (clearKaza) prefs.remove(Keys.KAZA_COUNTS_JSON)
            if (clearSadaqah) prefs.remove(Keys.SADAQAH_JSON)
            if (clearDhikrs) prefs.remove(Keys.CUSTOM_DHIKR_JSON)
            if (markFullyMigrated) prefs[Keys.MIGRATED_TO_ROOM_V2] = true
        }
    }

    private fun <T> parseJsonOrFlag(keyName: String, raw: String?, parse: (String) -> T?): Pair<Boolean, T?> {
        if (raw.isNullOrBlank()) return true to null
        return try {
            val parsed = parse(raw)
            if (parsed != null) true to parsed else {
                debugWarn("WorshipDataStore", "Legacy key $keyName parsed to null")
                false to null
            }
        } catch (e: Exception) {
            debugWarn("WorshipDataStore", "Failed to parse legacy key $keyName", e)
            false to null
        }
    }

    suspend fun adjustFastingDebt(deltaDebt: Int, deltaCompleted: Int = 0) {
        context.worshipStore.edit { prefs ->
            val debt = ((prefs[Keys.FASTING_DEBT] ?: 0) + deltaDebt).coerceAtLeast(0)
            val comp = ((prefs[Keys.FASTING_COMPLETED] ?: 0) + deltaCompleted).coerceAtLeast(0)
            prefs[Keys.FASTING_DEBT] = debt
            prefs[Keys.FASTING_COMPLETED] = comp
        }
    }

    suspend fun removeFavoriteDhikr(id: String) {
        context.worshipStore.edit { prefs ->
            val favs = (prefs[Keys.FAVORITE_DHIKRS] ?: emptySet()).toMutableSet()
            if (favs.remove(id)) {
                prefs[Keys.FAVORITE_DHIKRS] = favs
            }
        }
    }

    suspend fun toggleFavoriteDhikr(id: String) {
        context.worshipStore.edit { prefs ->
            val current = (prefs[Keys.FAVORITE_DHIKRS] ?: emptySet()).toMutableSet()
            if (!current.add(id)) current.remove(id)
            prefs[Keys.FAVORITE_DHIKRS] = current
        }
    }

    suspend fun toggleFavoriteDua(id: String) {
        context.worshipStore.edit { prefs ->
            val current = (prefs[Keys.FAVORITE_DUAS] ?: emptySet()).toMutableSet()
            if (!current.add(id)) current.remove(id)
            prefs[Keys.FAVORITE_DUAS] = current
        }
    }

    suspend fun toggleFridayTask(todayKey: String, taskId: String) {
        context.worshipStore.edit { prefs ->
            val storedDate = prefs[Keys.FRIDAY_DATE_KEY] ?: ""
            val current = if (storedDate == todayKey) {
                (prefs[Keys.FRIDAY_CHECKLIST] ?: emptySet()).toMutableSet()
            } else {
                mutableSetOf()
            }
            if (!current.add(taskId)) current.remove(taskId)
            prefs[Keys.FRIDAY_DATE_KEY] = todayKey
            prefs[Keys.FRIDAY_CHECKLIST] = current
        }
    }

    suspend fun setHadithFontScale(scale: Float) {
        context.worshipStore.edit { prefs ->
            prefs[Keys.HADITH_FONT_SCALE] = scale.coerceIn(0.8f, 1.4f)
        }
    }
}
