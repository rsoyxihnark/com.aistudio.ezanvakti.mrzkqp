package com.example.data.repository

import com.example.data.local.CachedPrayerDayEntity
import com.example.data.local.PrayerTimesDao
import com.example.data.network.AlAdhanApi
import com.example.domain.AstronomicalPrayerCalculator
import com.example.domain.cityLocalDate
import com.example.domain.debugWarn
import com.example.model.CalculationMethod
import com.example.model.CityOption
import com.example.model.DailyPrayerTimes
import com.example.model.PrayerDataSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

class PrayerTimesRepository(
    private val api: AlAdhanApi,
    private val dao: PrayerTimesDao,
    private val nowMillisProvider: () -> Long = { System.currentTimeMillis() }
) {
    private val locksMutex = Mutex()
    private val monthMutexes = mutableMapOf<String, Mutex>()
    private val _offlineSyncFailedFlow = MutableStateFlow(false)
    val offlineSyncFailedFlow: StateFlow<Boolean> = _offlineSyncFailedFlow.asStateFlow()

    private suspend fun mutexFor(monthKey: String): Mutex = locksMutex.withLock {
        if (monthMutexes.size > 48 && !monthMutexes.containsKey(monthKey)) {
            val iter = monthMutexes.entries.iterator()
            while (iter.hasNext() && monthMutexes.size > 32) {
                if (!iter.next().value.isLocked) iter.remove()
            }
        }
        monthMutexes.getOrPut(monthKey) { Mutex() }
    }

    fun locationKey(city: CityOption, method: CalculationMethod = CalculationMethod.DIYANET): String {
        val base = String.format(Locale.US, "%.3f_%.3f", city.latitude, city.longitude)
        return if (method == CalculationMethod.DIYANET) base else "${base}_m${method.apiId}"
    }

    fun observeMonth(
        city: CityOption,
        year: Int,
        month: Int,
        method: CalculationMethod = CalculationMethod.DIYANET
    ): Flow<List<DailyPrayerTimes>> {
        val key = locationKey(city, method)
        val expectedDays = YearMonth.of(year, month).lengthOfMonth()
        return dao.observeMonth(key, year, month).map { cached ->
            if (cached.size >= expectedDays) {
                cached.map { it.toDomain() }
            } else {
                val byDay = cached.associateBy { it.dayOfMonth }
                AstronomicalPrayerCalculator.calculateMonth(
                    year = year,
                    month = month,
                    latitude = city.latitude,
                    longitude = city.longitude,
                    locationLabel = city.name,
                    timeZoneId = city.timeZoneId,
                    method = method
                ).map { fallback -> byDay[fallback.dayOfMonth]?.toDomain() ?: fallback }
            }
        }
    }

    fun observeMonthAndNext(
        city: CityOption,
        year: Int,
        month: Int,
        method: CalculationMethod = CalculationMethod.DIYANET
    ): Flow<List<DailyPrayerTimes>> {
        val nextYm = YearMonth.of(year, month).plusMonths(1)
        return combine(
            observeMonth(city, year, month, method),
            observeMonth(city, nextYm.year, nextYm.monthValue, method)
        ) { curDays, nextDays -> curDays + nextDays }
    }

    suspend fun refreshMonthIfNeeded(
        city: CityOption,
        year: Int,
        month: Int,
        force: Boolean = false,
        method: CalculationMethod = CalculationMethod.DIYANET
    ) {
        val key = locationKey(city, method)
        val lockKey = "${key}_${year}_${month}"
        mutexFor(lockKey).withLock {
            val expectedDays = YearMonth.of(year, month).lengthOfMonth()

            val existing = dao.getMonth(key, year, month)
            val nowMillis = nowMillisProvider()
            val oldestUpdate = existing.minOfOrNull { it.updatedAt } ?: 0L
            val isStale = existing.size < expectedDays ||
                (nowMillis - oldestUpdate) > 7L * 24 * 60 * 60 * 1000
            if (!force && !isStale) {
                _offlineSyncFailedFlow.value = false
                return
            }

            try {
                val response = api.getMonthlyCalendar(
                    year = year,
                    month = month,
                    latitude = city.latitude,
                    longitude = city.longitude,
                    method = method.apiId
                )
                if (response.code == 200 && response.data.isNotEmpty()) {
                    val now = nowMillisProvider()
                    val entities = response.data.mapNotNull { dto ->
                        val dayNum = dto.date.gregorian.day.toIntOrNull() ?: return@mapNotNull null
                        val monthNum = dto.date.gregorian.month.number
                        val yearNum = dto.date.gregorian.year.toIntOrNull() ?: year
                        if (yearNum !in 1900..2200 || monthNum !in 1..12 || dayNum !in 1..YearMonth.of(yearNum, monthNum).lengthOfMonth()) {
                            return@mapNotNull null
                        }
                        val isoDow = LocalDate.of(yearNum, monthNum, dayNum).dayOfWeek.value
                        val dateKey = String.format(Locale.US, "%04d-%02d-%02d", yearNum, monthNum, dayNum)
                        val imsak = cleanTimeOrNull(dto.timings.fajr) ?: return@mapNotNull null
                        val gunes = cleanTimeOrNull(dto.timings.sunrise) ?: return@mapNotNull null
                        val ogle = cleanTimeOrNull(dto.timings.dhuhr) ?: return@mapNotNull null
                        val ikindi = cleanTimeOrNull(dto.timings.asr) ?: return@mapNotNull null
                        val aksam = cleanTimeOrNull(dto.timings.maghrib) ?: return@mapNotNull null
                        val yatsi = cleanTimeOrNull(dto.timings.isha) ?: return@mapNotNull null
                        CachedPrayerDayEntity(
                            id = "${key}_$dateKey",
                            locationKey = key,
                            dateKey = dateKey,
                            year = yearNum,
                            month = monthNum,
                            dayOfMonth = dayNum,
                            weekdayIndex = isoDow,
                            hijriDay = dto.date.hijri.day.toIntOrNull() ?: 1,
                            hijriMonth = dto.date.hijri.month.number.coerceIn(1, 12),
                            hijriYear = dto.date.hijri.year.toIntOrNull() ?: 1448,
                            imsak = imsak,
                            gunes = gunes,
                            ogle = ogle,
                            ikindi = ikindi,
                            aksam = aksam,
                            yatsi = yatsi,
                            locationLabel = city.name,
                            updatedAt = now
                        )
                    }
                    if (entities.isNotEmpty()) {
                        dao.insertAll(entities)
                        val cutoffDateKey = cityLocalDate(city.timeZoneId, now)
                            .minusDays(60)
                            .format(DateTimeFormatter.ISO_LOCAL_DATE)
                        dao.deleteBeforeDate(cutoffDateKey)
                        _offlineSyncFailedFlow.value = false
                    } else {
                        _offlineSyncFailedFlow.value = true
                    }
                } else {
                    _offlineSyncFailedFlow.value = true
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                debugWarn("PrayerTimesRepo", "Failed to refresh $year-$month for ${city.name}", e)
                _offlineSyncFailedFlow.value = true
            }
        }
    }

    suspend fun getTodayAndTomorrow(
        city: CityOption,
        method: CalculationMethod = CalculationMethod.DIYANET
    ): Pair<DailyPrayerTimes, DailyPrayerTimes> {
        val today = cityLocalDate(city.timeZoneId, nowMillisProvider())
        val tomorrow = today.plusDays(1)

        val key = locationKey(city, method)
        val monthDays = dao.getMonth(key, today.year, today.monthValue)
        val todayTimes = monthDays.firstOrNull { it.dayOfMonth == today.dayOfMonth }?.toDomain()
            ?: AstronomicalPrayerCalculator.calculateDay(
                year = today.year,
                month = today.monthValue,
                day = today.dayOfMonth,
                latitude = city.latitude,
                longitude = city.longitude,
                locationLabel = city.name,
                timeZoneId = city.timeZoneId,
                method = method
            )

        val tMonthDays = if (tomorrow.monthValue == today.monthValue && tomorrow.year == today.year) {
            monthDays
        } else {
            dao.getMonth(key, tomorrow.year, tomorrow.monthValue)
        }
        val tomorrowTimes = tMonthDays.firstOrNull { it.dayOfMonth == tomorrow.dayOfMonth }?.toDomain()
            ?: AstronomicalPrayerCalculator.calculateDay(
                year = tomorrow.year,
                month = tomorrow.monthValue,
                day = tomorrow.dayOfMonth,
                latitude = city.latitude,
                longitude = city.longitude,
                locationLabel = city.name,
                timeZoneId = city.timeZoneId,
                method = method
            )

        return todayTimes to tomorrowTimes
    }

    private fun cleanTimeOrNull(raw: String): String? {
        val trimmed = raw.substringBefore(" ").trim()
        val parts = trimmed.split(":")
        val hh = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val mm = parts.getOrNull(1)?.toIntOrNull() ?: return null
        if (hh !in 0..23 || mm !in 0..59) return null
        return String.format(Locale.US, "%02d:%02d", hh, mm)
    }

    private fun CachedPrayerDayEntity.toDomain(): DailyPrayerTimes = DailyPrayerTimes(
        dateKey = dateKey,
        dayOfMonth = dayOfMonth,
        month = month,
        year = year,
        weekdayIndex = weekdayIndex,
        hijriDay = hijriDay,
        hijriMonth = hijriMonth,
        hijriYear = hijriYear,
        imsak = imsak,
        gunes = gunes,
        ogle = ogle,
        ikindi = ikindi,
        aksam = aksam,
        yatsi = yatsi,
        source = PrayerDataSource.ALADHAN_API,
        locationLabel = locationLabel
    )
}
