package com.example.data.repository

import com.example.data.local.CompletedPrayerEntity
import com.example.data.local.CustomDhikrEntity
import com.example.data.local.KazaCountEntity
import com.example.data.local.SadaqahEntry
import com.example.data.local.SadaqahEntryEntity
import com.example.data.local.WorshipDao
import com.example.data.local.WorshipDataStore
import com.example.data.local.WorshipTrackerState
import com.example.data.local.ZikirDao
import com.example.domain.cityLocalDate
import com.example.model.DhikrPreset
import com.example.model.KazaPrayerType
import com.example.model.PrayerName
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.format.DateTimeFormatter
import java.util.UUID

class WorshipRepository(
    private val dao: WorshipDao,
    private val store: WorshipDataStore,
    private val zikirDao: ZikirDao? = null
) {
    private val migrationMutex = Mutex()
    private val mutationMutex = Mutex()
    @Volatile
    private var migrationAttempted = false
    @Volatile
    private var lastPrunedDateKey: String? = null

    val stateFlow: Flow<WorshipTrackerState> = combine(
        dao.observeCompletedPrayers(),
        dao.observeKazaCounts(),
        dao.observeSadaqahEntries(),
        dao.observeCustomDhikrs(),
        store.scalarsFlow
    ) { completedRows, kazaRows, sadaqahRows, customDhikrRows, scalars ->
        val completedMap = completedRows.groupBy(
            keySelector = { it.dateKey },
            valueTransform = { it.prayerName }
        ).mapValues { (_, names) -> names.toSet() }

        val kazaMapByKey = mutableMapOf<KazaPrayerType, Int>()
        kazaRows.forEach { row ->
            val type = KazaPrayerType.fromLegacyKey(row.prayerName) ?: return@forEach
            kazaMapByKey[type] = (kazaMapByKey[type] ?: 0) + row.count.coerceAtLeast(0)
        }
        val kazaMap = KazaPrayerType.entries.associateWith { type -> kazaMapByKey[type] ?: 0 }

        val sadaqahList = sadaqahRows.map { row ->
            SadaqahEntry(
                id = row.id,
                note = row.note,
                amount = row.amount.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0,
                timestamp = row.timestamp
            )
        }

        val customDhikrs = customDhikrRows.map { row ->
            DhikrPreset(
                id = row.id,
                titleTr = row.titleTr,
                titleEn = row.titleEn,
                arabicText = row.arabicText,
                transliteration = row.transliteration,
                meaningTr = row.meaningTr,
                meaningEn = row.meaningEn,
                defaultTarget = row.defaultTarget.coerceAtLeast(0)
            )
        }

        WorshipTrackerState(
            completedPrayersByDate = completedMap,
            kazaCounts = kazaMap,
            fastingDebtCount = scalars.fastingDebtCount,
            fastingCompletedCount = scalars.fastingCompletedCount,
            sadaqahEntries = sadaqahList,
            customDhikrs = customDhikrs,
            favoriteDhikrIds = scalars.favoriteDhikrIds,
            favoriteDuaIds = scalars.favoriteDuaIds,
            fridayChecklistIds = scalars.fridayChecklistIds,
            fridayDateKey = scalars.fridayDateKey,
            hadithFontScale = scalars.hadithFontScale
        )
    }

    suspend fun ensureMigrated() {
        if (migrationAttempted) return
        migrationMutex.withLock {
            if (migrationAttempted) return
            val snapshot = store.readLegacySnapshotForMigration()
            if (snapshot.alreadyMigrated) {
                migrationAttempted = true
                return
            }

            if (snapshot.completedOk) {
                val completedEntities = snapshot.completedPrayers.flatMap { (dateKey, prayers) ->
                    prayers.distinct().map { prayer -> CompletedPrayerEntity(dateKey = dateKey, prayerName = prayer) }
                }
                if (completedEntities.isNotEmpty()) {
                    dao.insertCompletedPrayers(completedEntities)
                }
            }

            if (snapshot.kazaOk) {
                val aggregated = linkedMapOf<KazaPrayerType, Int>()
                snapshot.kazaCounts.forEach { (name, count) ->
                    val type = KazaPrayerType.fromLegacyKey(name) ?: return@forEach
                    aggregated[type] = (aggregated[type] ?: 0) + count.coerceAtLeast(0)
                }
                val kazaEntities = aggregated.map { (type, count) ->
                    KazaCountEntity(prayerName = type.name, count = count)
                }
                if (kazaEntities.isNotEmpty()) {
                    dao.insertKazaCounts(kazaEntities)
                }
            }

            if (snapshot.sadaqahOk) {
                val sadaqahEntities = snapshot.sadaqahEntries.map { entry ->
                    SadaqahEntryEntity(
                        id = entry.id,
                        note = entry.note,
                        amount = if (entry.amount.isFinite()) entry.amount.coerceAtLeast(0.0) else 0.0,
                        timestamp = entry.timestamp
                    )
                }
                if (sadaqahEntities.isNotEmpty()) {
                    dao.insertSadaqahEntries(sadaqahEntities)
                }
            }

            if (snapshot.dhikrsOk) {
                val dhikrEntities = snapshot.customDhikrs.map { preset ->
                    CustomDhikrEntity(
                        id = preset.id,
                        titleTr = preset.titleTr,
                        titleEn = preset.titleEn,
                        arabicText = preset.arabicText,
                        transliteration = preset.transliteration,
                        meaningTr = preset.meaningTr,
                        meaningEn = preset.meaningEn,
                        defaultTarget = preset.defaultTarget.coerceAtLeast(0)
                    )
                }
                if (dhikrEntities.isNotEmpty()) {
                    dao.insertCustomDhikrs(dhikrEntities)
                }
            }

            val allOk = snapshot.completedOk && snapshot.kazaOk && snapshot.sadaqahOk && snapshot.dhikrsOk
            store.finishLegacyMigration(
                clearCompleted = snapshot.completedOk,
                clearKaza = snapshot.kazaOk,
                clearSadaqah = snapshot.sadaqahOk,
                clearDhikrs = snapshot.dhikrsOk,
                markFullyMigrated = allOk
            )
            migrationAttempted = true
        }
    }

    suspend fun toggleDailyPrayer(dateKey: String, prayer: PrayerName) {
        ensureMigrated()
        mutationMutex.withLock {
            val existing = dao.getCompletedPrayer(dateKey, prayer.name)
            if (existing != null) {
                dao.deleteCompletedPrayer(dateKey, prayer.name)
            } else {
                dao.insertCompletedPrayer(CompletedPrayerEntity(dateKey = dateKey, prayerName = prayer.name))
            }
            pruneOldPrayerLogsIfNeeded(dateKey)
        }
    }

    suspend fun markAllDailyPrayers(dateKey: String, prayers: List<PrayerName>) {
        ensureMigrated()
        mutationMutex.withLock {
            dao.deleteCompletedPrayersForDate(dateKey)
            val entries = prayers.distinct().map {
                CompletedPrayerEntity(dateKey = dateKey, prayerName = it.name)
            }
            if (entries.isNotEmpty()) {
                dao.insertCompletedPrayers(entries)
            }
            pruneOldPrayerLogsIfNeeded(dateKey)
        }
    }

    private suspend fun pruneOldPrayerLogsIfNeeded(referenceDateKey: String) {
        if (lastPrunedDateKey == referenceDateKey) return
        val cutoffKey = cityLocalDate(null).minusDays(365).format(DateTimeFormatter.ISO_LOCAL_DATE)
        dao.deleteCompletedPrayersBefore(cutoffKey)
        lastPrunedDateKey = referenceDateKey
    }

    suspend fun adjustKaza(prayer: KazaPrayerType, delta: Int) {
        ensureMigrated()
        mutationMutex.withLock {
            val current = dao.getKazaCount(prayer.name)?.count ?: 0
            val next = (current + delta).coerceAtLeast(0)
            dao.upsertKazaCount(KazaCountEntity(prayerName = prayer.name, count = next))
        }
    }

    suspend fun adjustFastingDebt(deltaDebt: Int, deltaCompleted: Int = 0) {
        store.adjustFastingDebt(deltaDebt, deltaCompleted)
    }

    suspend fun addSadaqah(note: String, amount: Double) {
        ensureMigrated()
        val safeAmount = if (amount.isFinite()) amount.coerceAtLeast(0.0) else 0.0
        val now = System.currentTimeMillis()
        dao.insertSadaqah(
            SadaqahEntryEntity(
                id = "${now}_${UUID.randomUUID().toString().take(8)}",
                note = note.trim(),
                amount = safeAmount,
                timestamp = now
            )
        )
    }

    suspend fun deleteSadaqah(id: String) {
        ensureMigrated()
        dao.deleteSadaqah(id)
    }

    suspend fun addCustomDhikr(
        title: String,
        target: Int,
        titleEn: String = title,
        arabicText: String = "سُبْحَانَ اللَّهِ",
        transliteration: String = title,
        meaningTr: String = "Özel Zikir",
        meaningEn: String = "Custom Dhikr",
        preferredId: String? = null
    ): String? {
        ensureMigrated()
        val clean = title.trim()
        if (clean.isEmpty()) return null
        val newId = preferredId ?: "custom_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        dao.upsertCustomDhikr(
            CustomDhikrEntity(
                id = newId,
                titleTr = clean,
                titleEn = titleEn.trim().ifEmpty { clean },
                arabicText = arabicText,
                transliteration = transliteration.trim().ifEmpty { clean },
                meaningTr = meaningTr,
                meaningEn = meaningEn,
                defaultTarget = target.coerceAtLeast(0)
            )
        )
        return newId
    }

    suspend fun deleteCustomDhikr(id: String) {
        ensureMigrated()
        dao.deleteCustomDhikr(id)
        zikirDao?.deleteById(id)
        store.removeFavoriteDhikr(id)
    }

    suspend fun toggleFavoriteDhikr(id: String) {
        store.toggleFavoriteDhikr(id)
    }

    suspend fun toggleFavoriteDua(id: String) {
        store.toggleFavoriteDua(id)
    }

    suspend fun toggleFridayTask(todayKey: String, taskId: String) {
        store.toggleFridayTask(todayKey, taskId)
    }

    suspend fun setHadithFontScale(scale: Float) {
        store.setHadithFontScale(scale)
    }
}
