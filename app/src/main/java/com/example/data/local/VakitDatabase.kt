package com.example.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "prayer_times_cache")
data class CachedPrayerDayEntity(
    @PrimaryKey val id: String,
    val locationKey: String,
    val dateKey: String,
    val year: Int,
    val month: Int,
    val dayOfMonth: Int,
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
    val locationLabel: String,
    val updatedAt: Long
)

@Entity(tableName = "zikir_records")
data class ZikirSessionEntity(
    @PrimaryKey val dhikrId: String,
    val currentCount: Int,
    val targetCount: Int,
    val lifetimeCount: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "completed_prayers",
    primaryKeys = ["dateKey", "prayerName"]
)
data class CompletedPrayerEntity(
    val dateKey: String,
    val prayerName: String
)

@Entity(tableName = "kaza_counts")
data class KazaCountEntity(
    @PrimaryKey val prayerName: String,
    val count: Int
)

@Entity(tableName = "sadaqah_entries")
data class SadaqahEntryEntity(
    @PrimaryKey val id: String,
    val note: String,
    val amount: Double,
    val timestamp: Long
)

@Entity(tableName = "custom_dhikrs")
data class CustomDhikrEntity(
    @PrimaryKey val id: String,
    val titleTr: String,
    val titleEn: String,
    val arabicText: String,
    val transliteration: String,
    val meaningTr: String,
    val meaningEn: String,
    val defaultTarget: Int
)

@Dao
interface PrayerTimesDao {
    @Query("SELECT * FROM prayer_times_cache WHERE locationKey = :locationKey AND year = :year AND month = :month ORDER BY dayOfMonth ASC")
    fun observeMonth(locationKey: String, year: Int, month: Int): Flow<List<CachedPrayerDayEntity>>

    @Query("SELECT * FROM prayer_times_cache WHERE locationKey = :locationKey AND year = :year AND month = :month ORDER BY dayOfMonth ASC")
    suspend fun getMonth(locationKey: String, year: Int, month: Int): List<CachedPrayerDayEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(days: List<CachedPrayerDayEntity>)

    @Query("DELETE FROM prayer_times_cache WHERE dateKey < :cutoffDateKey")
    suspend fun deleteBeforeDate(cutoffDateKey: String)
}

@Dao
interface ZikirDao {
    @Query("SELECT * FROM zikir_records")
    fun observeAll(): Flow<List<ZikirSessionEntity>>

    @Query("SELECT * FROM zikir_records WHERE dhikrId = :dhikrId LIMIT 1")
    suspend fun getById(dhikrId: String): ZikirSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: ZikirSessionEntity)

    @Query("DELETE FROM zikir_records WHERE dhikrId = :dhikrId")
    suspend fun deleteById(dhikrId: String)
}

@Dao
interface WorshipDao {
    @Query("SELECT * FROM completed_prayers ORDER BY dateKey ASC")
    fun observeCompletedPrayers(): Flow<List<CompletedPrayerEntity>>

    @Query("SELECT * FROM completed_prayers WHERE dateKey = :dateKey AND prayerName = :prayerName LIMIT 1")
    suspend fun getCompletedPrayer(dateKey: String, prayerName: String): CompletedPrayerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompletedPrayer(entry: CompletedPrayerEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCompletedPrayers(entries: List<CompletedPrayerEntity>)

    @Query("DELETE FROM completed_prayers WHERE dateKey = :dateKey AND prayerName = :prayerName")
    suspend fun deleteCompletedPrayer(dateKey: String, prayerName: String)

    @Query("DELETE FROM completed_prayers WHERE dateKey = :dateKey")
    suspend fun deleteCompletedPrayersForDate(dateKey: String)

    @Query("DELETE FROM completed_prayers WHERE dateKey < :cutoffDateKey")
    suspend fun deleteCompletedPrayersBefore(cutoffDateKey: String)

    @Query("SELECT * FROM kaza_counts")
    fun observeKazaCounts(): Flow<List<KazaCountEntity>>

    @Query("SELECT * FROM kaza_counts WHERE prayerName = :prayerName LIMIT 1")
    suspend fun getKazaCount(prayerName: String): KazaCountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertKazaCount(entry: KazaCountEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertKazaCounts(entries: List<KazaCountEntity>)

    @Query("SELECT * FROM sadaqah_entries ORDER BY timestamp DESC")
    fun observeSadaqahEntries(): Flow<List<SadaqahEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSadaqah(entry: SadaqahEntryEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSadaqahEntries(entries: List<SadaqahEntryEntity>)

    @Query("DELETE FROM sadaqah_entries WHERE id = :id")
    suspend fun deleteSadaqah(id: String)

    @Query("SELECT * FROM custom_dhikrs ORDER BY rowid ASC")
    fun observeCustomDhikrs(): Flow<List<CustomDhikrEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomDhikr(entry: CustomDhikrEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCustomDhikrs(entries: List<CustomDhikrEntity>)

    @Query("DELETE FROM custom_dhikrs WHERE id = :id")
    suspend fun deleteCustomDhikr(id: String)
}

@Database(
    entities = [
        CachedPrayerDayEntity::class,
        ZikirSessionEntity::class,
        CompletedPrayerEntity::class,
        KazaCountEntity::class,
        SadaqahEntryEntity::class,
        CustomDhikrEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class VakitDatabase : RoomDatabase() {
    abstract fun prayerTimesDao(): PrayerTimesDao
    abstract fun zikirDao(): ZikirDao
    abstract fun worshipDao(): WorshipDao

    companion object {
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `completed_prayers` (`dateKey` TEXT NOT NULL, `prayerName` TEXT NOT NULL, PRIMARY KEY(`dateKey`, `prayerName`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `kaza_counts` (`prayerName` TEXT NOT NULL, `count` INTEGER NOT NULL, PRIMARY KEY(`prayerName`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `sadaqah_entries` (`id` TEXT NOT NULL, `note` TEXT NOT NULL, `amount` REAL NOT NULL, `timestamp` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `custom_dhikrs` (`id` TEXT NOT NULL, `titleTr` TEXT NOT NULL, `titleEn` TEXT NOT NULL, `arabicText` TEXT NOT NULL, `transliteration` TEXT NOT NULL, `meaningTr` TEXT NOT NULL, `meaningEn` TEXT NOT NULL, `defaultTarget` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val mappings = listOf(
                    "IMSAK" to "FAJR",
                    "OGLE" to "DHUHR",
                    "IKINDI" to "ASR",
                    "AKSAM" to "MAGHRIB",
                    "YATSI" to "ISHA",
                    "GUNES" to "WITR"
                )
                mappings.forEach { (oldKey, newKey) ->
                    db.execSQL(
                        "UPDATE `kaza_counts` SET `count` = `count` + COALESCE((SELECT `count` FROM `kaza_counts` WHERE `prayerName` = '$oldKey'), 0) WHERE `prayerName` = '$newKey'"
                    )
                    db.execSQL(
                        "INSERT OR IGNORE INTO `kaza_counts` (`prayerName`, `count`) SELECT '$newKey', `count` FROM `kaza_counts` WHERE `prayerName` = '$oldKey'"
                    )
                    db.execSQL("DELETE FROM `kaza_counts` WHERE `prayerName` = '$oldKey'")
                }
            }
        }
    }
}
