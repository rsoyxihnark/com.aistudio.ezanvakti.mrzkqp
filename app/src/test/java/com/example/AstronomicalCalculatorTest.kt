package com.example

import com.example.data.local.CachedPrayerDayEntity
import com.example.data.local.PrayerTimesDao
import com.example.data.local.ZikirDao
import com.example.data.local.ZikirSessionEntity
import com.example.data.network.AlAdhanApi
import com.example.data.network.AlAdhanCalendarResponse
import com.example.data.network.AlAdhanDateDto
import com.example.data.network.AlAdhanDayDto
import com.example.data.network.AlAdhanGregorianDto
import com.example.data.network.AlAdhanHijriDto
import com.example.data.network.AlAdhanMonthNumDto
import com.example.data.network.AlAdhanTimingsDto
import com.example.data.network.OverpassApi
import com.example.data.network.OverpassElementDto
import com.example.data.network.OverpassResponse
import com.example.data.repository.MosqueRepository
import com.example.data.repository.PrayerTimesRepository
import com.example.data.repository.ZikirRepository
import com.example.domain.AstronomicalPrayerCalculator
import com.example.domain.CityCatalog
import com.example.domain.DuaZikirCatalog
import com.example.domain.IslamicContentCatalog
import com.example.domain.inferTimeZoneId
import com.example.domain.parseHhMmOrNull
import com.example.localization.EnglishStrings
import com.example.localization.TurkishStrings
import com.example.localization.normalizeTurkishSearch
import com.example.model.CalculationMethod
import com.example.model.CityOption
import com.example.model.KazaPrayerType
import com.example.model.PrayerName
import com.example.ui.screens.computeQiblaAlignment
import com.example.ui.screens.extractTrueAzimuthDegrees
import com.example.ui.screens.extractTrueAzimuthWithMode
import com.example.ui.screens.smoothCompassStep
import com.example.ui.viewmodel.clampYearMonthToMinimum
import com.example.data.local.parseLeadMinutesSet
import com.example.model.AppLanguage
import com.example.model.PrayerAlertConfig
import android.content.pm.ActivityInfo
import com.example.notifications.findNextPrayerAlertCandidate
import com.example.notifications.formatPrayerReminderSpeech
import com.example.notifications.formatSpokenTime
import com.example.notifications.nextTopOfHourMillis
import com.example.ui.screens.resolvePhysicalLandscapeOrientation
import com.example.widgets.computeCurrentPrayer
import com.example.widgets.computeNextWidgetInfo
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class AstronomicalCalculatorTest {

    @Test
    fun istanbulPrayerTimesAreChronological() {
        val day = AstronomicalPrayerCalculator.calculateDay(
            year = 2026,
            month = 12,
            day = 17,
            latitude = 41.0082,
            longitude = 28.9784,
            timeZoneOffsetHours = 3.0,
            locationLabel = "İstanbul"
        )

        val times = listOf(day.imsak, day.gunes, day.ogle, day.ikindi, day.aksam, day.yatsi)
        times.forEach { t ->
            assertTrue("Expected HH:mm format for $t", t.matches(Regex("\\d{2}:\\d{2}")))
        }
        assertTrue(day.imsak < day.gunes)
        assertTrue(day.gunes < day.ogle)
        assertTrue(day.ogle < day.ikindi)
        assertTrue(day.ikindi < day.aksam)
        assertTrue(day.aksam < day.yatsi)
    }

    @Test
    fun istanbulQiblaBearingIsSouthEast() {
        val bearing = AstronomicalPrayerCalculator.calculateQiblaBearing(41.0082, 28.9784)
        assertTrue("Expected ~151.6 deg, got $bearing", bearing in 149.0..154.0)
    }

    @Test
    fun ankaraQiblaBearingIsAccurate() {
        val bearing = AstronomicalPrayerCalculator.calculateQiblaBearing(39.9334, 32.8597)
        assertTrue("Expected ~159 deg, got $bearing", bearing in 156.0..162.0)
    }

    @Test
    fun hijriConversionProducesValidDate() {
        val (hYear, hMonth, hDay) = AstronomicalPrayerCalculator.gregorianToHijri(2026, 12, 17)
        assertEquals(1448, hYear)
        assertTrue(hMonth in 1..12)
        assertTrue(hDay in 1..30)
    }

    @Test
    fun turkishCatalogContainsAll81Provinces() {
        assertEquals(81, CityCatalog.turkishProvinces.size)
        assertTrue(DuaZikirCatalog.dhikrPresets.isNotEmpty())
        assertTrue(DuaZikirCatalog.dailyDuas.isNotEmpty())
    }

    @Test
    fun esma99ContainsStrictly99NumberedNames() {
        val names = IslamicContentCatalog.esma99
        assertEquals(99, names.size)
        assertEquals((1..99).toList(), names.map { it.number })
        assertTrue(names.all { it.arabic.isNotBlank() && it.nameTr.isNotBlank() && it.nameEn.isNotBlank() })
    }

    @Test
    fun islamicContentCatalogIntegrityChecksOut() {
        assertTrue(IslamicContentCatalog.hadiths.isNotEmpty())
        assertTrue(IslamicContentCatalog.shortSurahs.isNotEmpty())
        assertTrue(IslamicContentCatalog.farzGroups.isNotEmpty())
        assertTrue(IslamicContentCatalog.upcomingReligiousDays(TurkishStrings).isNotEmpty())
    }

    @Test
    fun turkishSearchNormalizationFoldsDiacritics() {
        assertEquals("istanbul", "İSTANBUL".normalizeTurkishSearch())
        assertEquals("isik saglik omer cukur", "Işık Sağlık Ömer Çukur".normalizeTurkishSearch())
        assertEquals("rahim", "Rahîm".normalizeTurkishSearch())
    }

    @Test
    fun monthlyCalculationMatchesCalendarDaysAndHaversineIsReasonable() {
        val febLeap = AstronomicalPrayerCalculator.calculateMonth(2024, 2, 41.0082, 28.9784, "İstanbul")
        val febNonLeap = AstronomicalPrayerCalculator.calculateMonth(2026, 2, 41.0082, 28.9784, "İstanbul")
        assertEquals(29, febLeap.size)
        assertEquals(28, febNonLeap.size)

        val distMeters = AstronomicalPrayerCalculator.haversineDistanceMeters(41.0082, 28.9784, 39.9334, 32.8597)
        assertTrue("Expected ~350 km, got ${distMeters / 1000} km", distMeters in 340_000.0..365_000.0)
    }

    @Test
    fun kazaPrayerTypeMapsCurrentAndLegacyKeysAndRejectsUnknown() {
        assertEquals(KazaPrayerType.FAJR, KazaPrayerType.fromLegacyKey("FAJR"))
        assertEquals(KazaPrayerType.FAJR, KazaPrayerType.fromLegacyKey("IMSAK"))
        assertEquals(KazaPrayerType.DHUHR, KazaPrayerType.fromLegacyKey("OGLE"))
        assertEquals(KazaPrayerType.ASR, KazaPrayerType.fromLegacyKey("IKINDI"))
        assertEquals(KazaPrayerType.MAGHRIB, KazaPrayerType.fromLegacyKey("AKSAM"))
        assertEquals(KazaPrayerType.ISHA, KazaPrayerType.fromLegacyKey("YATSI"))
        assertEquals(KazaPrayerType.WITR, KazaPrayerType.fromLegacyKey("WITR"))
        assertEquals(KazaPrayerType.WITR, KazaPrayerType.fromLegacyKey("GUNES"))
        assertNull(KazaPrayerType.fromLegacyKey("UNKNOWN"))
    }

    @Test
    fun inferTimeZoneIdResolvesCountryCodesAndNearbyCatalogCities() {
        assertEquals("Europe/Istanbul", inferTimeZoneId(41.0082, 28.9784, "tr"))
        assertEquals("Europe/London", inferTimeZoneId(51.5072, -0.1276, "GB"))
        assertEquals("Asia/Riyadh", inferTimeZoneId(21.4225, 39.8262, "SA"))
        assertEquals("Europe/Istanbul", inferTimeZoneId(41.02, 29.01, null))
    }

    @Test
    fun cityDisplayTitleAndPrayerIndexFallbackBehaveCleanly() {
        val noCountry = CityOption("İstanbul", "", "", 41.0, 28.9)
        val withCountry = CityOption("London", "", "UK", 51.5, -0.1, isTurkishProvince = false)
        val withRegion = CityOption("Kadıköy", "İstanbul", "Türkiye", 40.99, 29.02)

        assertEquals("İstanbul", noCountry.displayTitle)
        assertEquals("London, UK", withCountry.displayTitle)
        assertEquals("Kadıköy, İstanbul", withRegion.displayTitle)

        assertEquals(PrayerName.IMSAK, PrayerName.fromIndex(-1))
        assertEquals(PrayerName.AKSAM, PrayerName.fromIndex(4))
        assertEquals(PrayerName.IMSAK, PrayerName.fromIndex(99))
    }

    @Test
    fun duaAndDhikrCatalogEntriesHaveUniqueIdsAndContent() {
        val dhikrIds = DuaZikirCatalog.dhikrPresets.map { it.id }
        val duaIds = DuaZikirCatalog.dailyDuas.map { it.id }
        assertEquals(dhikrIds.distinct().size, dhikrIds.size)
        assertEquals(duaIds.distinct().size, duaIds.size)
        assertTrue(DuaZikirCatalog.dailyDuas.all { it.arabicText.isNotBlank() && it.meaningTr.isNotBlank() })
    }

    @Test
    fun mosqueRepositoryCachesWithinTtlAndRespectsForceRefresh() = runTest {
        var nowMillis = 1_000_000L
        var networkCalls = 0
        val fakeApi = object : OverpassApi {
            override suspend fun queryNearbyMosques(url: String, query: String): OverpassResponse {
                networkCalls++
                return OverpassResponse(
                    elements = listOf(
                        OverpassElementDto(
                            type = "node",
                            id = networkCalls.toLong(),
                            lat = 41.010,
                            lon = 28.980,
                            tags = mapOf("name:tr" to "Merkez Camii #$networkCalls")
                        )
                    )
                )
            }
        }
        val repo = MosqueRepository(fakeApi) { nowMillis }

        val first = repo.fetchNearbyMosques(41.0082, 28.9784, 3500).getOrThrow()
        assertEquals(1, networkCalls)
        assertEquals("Merkez Camii #1", first.first().name)
        assertNotNull(repo.getCachedMosques(41.0082, 28.9784, 3500))

        nowMillis += 5 * 60 * 1000L
        val cached = repo.fetchNearbyMosques(41.0082, 28.9784, 3500).getOrThrow()
        assertEquals(1, networkCalls)
        assertEquals("Merkez Camii #1", cached.first().name)

        val forced = repo.fetchNearbyMosques(41.0082, 28.9784, 3500, forceRefresh = true).getOrThrow()
        assertEquals(2, networkCalls)
        assertEquals("Merkez Camii #2", forced.first().name)

        nowMillis += 11 * 60 * 1000L
        assertNull(repo.getCachedMosques(41.0082, 28.9784, 3500))
        val expiredFetch = repo.fetchNearbyMosques(41.0082, 28.9784, 3500).getOrThrow()
        assertEquals(3, networkCalls)
        assertEquals("Merkez Camii #3", expiredFetch.first().name)
    }

    @Test
    fun popularCitiesAreUniqueAndSubsetOfAllCities() {
        val popular = CityCatalog.popularCities
        assertEquals(8, popular.size)
        assertEquals(popular.map { it.name }.distinct().size, popular.size)
        assertTrue(popular.all { city -> CityCatalog.allCities.contains(city) })
    }

    @Test
    fun prayerTimesRepositoryDetectsPartialCacheSkipsFreshAndCoalescesConcurrentCalls() = runTest {
        var nowMillis = 10_000_000L
        var apiCalls = 0
        val istanbul = CityCatalog.allCities.first { it.name == "İstanbul" }

        val fakeDao = FakePrayerTimesDao()

        val fakeApi = object : AlAdhanApi {
            override suspend fun getMonthlyCalendar(
                year: Int,
                month: Int,
                latitude: Double,
                longitude: Double,
                method: Int
            ): AlAdhanCalendarResponse {
                apiCalls++
                delay(25)
                val dayCount = 28
                val items = (1..dayCount).map { day ->
                    AlAdhanDayDto(
                        timings = AlAdhanTimingsDto(
                            fajr = "6:5 (+03)",
                            sunrise = "07:45 (+03)",
                            dhuhr = "13:18 (+03)",
                            asr = "16:12 (+03)",
                            maghrib = "18:41 (+03)",
                            isha = "20:03 (+03)"
                        ),
                        date = AlAdhanDateDto(
                            gregorian = AlAdhanGregorianDto(
                                day = day.toString().padStart(2, '0'),
                                month = AlAdhanMonthNumDto(month),
                                year = year.toString()
                            ),
                            hijri = AlAdhanHijriDto(
                                day = day.toString().padStart(2, '0'),
                                month = AlAdhanMonthNumDto(8),
                                year = "1447"
                            )
                        )
                    )
                }
                return AlAdhanCalendarResponse(code = 200, status = "OK", data = items)
            }
        }

        val repo = PrayerTimesRepository(fakeApi, fakeDao) { nowMillis }
        val key = repo.locationKey(istanbul)

        coroutineScope {
            repeat(3) {
                launch { repo.refreshMonthIfNeeded(istanbul, 2026, 2) }
            }
        }
        assertEquals(1, apiCalls)
        assertEquals(28, fakeDao.getMonth(key, 2026, 2).size)

        nowMillis += 2 * 24 * 60 * 60 * 1000L
        repo.refreshMonthIfNeeded(istanbul, 2026, 2)
        assertEquals(1, apiCalls)

        fakeDao.rows.value = fakeDao.rows.value.filterValues { it.dayOfMonth <= 10 }
        repo.refreshMonthIfNeeded(istanbul, 2026, 2)
        assertEquals(2, apiCalls)
        assertEquals(28, fakeDao.getMonth(key, 2026, 2).size)

        nowMillis += 8 * 24 * 60 * 60 * 1000L
        repo.refreshMonthIfNeeded(istanbul, 2026, 2)
        assertEquals(3, apiCalls)
        assertEquals("06:05", fakeDao.getMonth(key, 2026, 2).first().imsak)

        repo.refreshMonthIfNeeded(istanbul, 2026, 12)
        repo.refreshMonthIfNeeded(istanbul, 2027, 1)
        val combined = repo.observeMonthAndNext(istanbul, 2026, 12).first()
        assertTrue(combined.any { it.year == 2026 && it.month == 12 })
        assertTrue(combined.any { it.year == 2027 && it.month == 1 })
    }

    @Test
    fun zikirRepositoryIsAtomicUnderConcurrentTapsAndPreservesFreeTarget() = runTest {
        val fakeDao = object : ZikirDao {
            val map = MutableStateFlow<Map<String, ZikirSessionEntity>>(emptyMap())

            override fun observeAll(): Flow<List<ZikirSessionEntity>> = map.map { it.values.toList() }

            override suspend fun getById(dhikrId: String): ZikirSessionEntity? {
                delay(2)
                return map.value[dhikrId]
            }

            override suspend fun upsert(record: ZikirSessionEntity) {
                delay(2)
                val updated = map.value.toMutableMap()
                updated[record.dhikrId] = record
                map.value = updated
            }

            override suspend fun deleteById(dhikrId: String) {
                map.value = map.value - dhikrId
            }
        }

        val repo = ZikirRepository(fakeDao)
        var milestoneHits = 0

        coroutineScope {
            repeat(50) {
                launch {
                    if (repo.increment("subhanallah", 33)) {
                        milestoneHits++
                    }
                }
            }
        }

        val session = fakeDao.getById("subhanallah")
        assertNotNull(session)
        assertEquals(50, session?.currentCount)
        assertEquals(50L, session?.lifetimeCount)
        assertEquals(1, milestoneHits)

        repo.resetCurrent("custom_free", 0)
        val reachedOnFree = repo.increment("custom_free", 0)
        assertEquals(false, reachedOnFree)
        assertEquals(0, fakeDao.getById("custom_free")?.targetCount)
        assertEquals(1, fakeDao.getById("custom_free")?.currentCount)

        repo.decrement("custom_free")
        repo.decrement("custom_free")
        assertEquals(0, fakeDao.getById("custom_free")?.currentCount)
    }

    @Test
    fun weekdayFullReturnsCompleteNamesWithoutAbbreviations() {
        val trFull = (1..7).map { TurkishStrings.weekdayFull(it) }
        assertEquals(
            listOf("Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi", "Pazar"),
            trFull
        )
        val enFull = (1..7).map { EnglishStrings.weekdayFull(it) }
        assertEquals(
            listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"),
            enFull
        )
    }

    @Test
    fun calendarClampingPreventsGoingBackwardPastCurrentMonth() {
        assertEquals(2026 to 12, clampYearMonthToMinimum(2026, 11, 2026, 12))
        assertEquals(2026 to 12, clampYearMonthToMinimum(2025, 12, 2026, 12))
        assertEquals(2026 to 12, clampYearMonthToMinimum(2026, 12, 2026, 12))
        assertEquals(2027 to 1, clampYearMonthToMinimum(2027, 1, 2026, 12))
    }

    @Test
    fun compassAzimuthAppliesDeclinationHandlesTiltAndSmoothsAcrossNorth() {
        val flatNorth = floatArrayOf(
            1f, 0f, 0f,
            0f, 1f, 0f,
            0f, 0f, 1f
        )
        assertEquals(6f, extractTrueAzimuthDegrees(flatNorth, 6f), 0.01f)

        val uprightEast = floatArrayOf(
            0f, 0f, -1f,
            -1f, 0f, 0f,
            0f, 1f, 0f
        )
        assertEquals(95f, extractTrueAzimuthDegrees(uprightEast, 5f), 0.01f)

        val pitch60 = Math.toRadians(60.0)
        val roll35 = Math.toRadians(35.0)
        val cp = kotlin.math.cos(pitch60).toFloat()
        val sp = kotlin.math.sin(pitch60).toFloat()
        val cr = kotlin.math.cos(roll35).toFloat()
        val sr = kotlin.math.sin(roll35).toFloat()
        val tiltedReadingRolledNorth = floatArrayOf(
            cr, 0f, sr,
            sp * sr, cp, -sp * cr,
            -cp * sr, sp, cp * cr
        )
        val (tiltedDeg, tiltedUpright) = extractTrueAzimuthWithMode(tiltedReadingRolledNorth, 0f, currentlyUpright = false)
        assertEquals(0f, tiltedDeg, 0.05f)
        assertEquals(false, tiltedUpright)

        val pitch85 = Math.toRadians(85.0)
        val cp85 = kotlin.math.cos(pitch85).toFloat()
        val sp85 = kotlin.math.sin(pitch85).toFloat()
        val steepWristRolledNorth = floatArrayOf(
            cr, sr, 0f,
            -cp85 * sr, cp85 * cr, -sp85,
            -sp85 * sr, sp85 * cr, cp85
        )
        assertEquals(0f, extractTrueAzimuthDegrees(steepWristRolledNorth, 0f), 0.05f)

        val flatBookRolledNorth = floatArrayOf(
            cr, 0f, sr,
            0f, 1f, 0f,
            -sr, 0f, cr
        )
        assertEquals(0f, extractTrueAzimuthDegrees(flatBookRolledNorth, 0f), 0.05f)

        val tilt105 = Math.toRadians(105.0)
        val ct = kotlin.math.cos(tilt105).toFloat()
        val st = kotlin.math.sin(tilt105).toFloat()
        val pastVerticalEast = floatArrayOf(
            0f, st, -ct,
            -1f, 0f, 0f,
            0f, ct, st
        )
        assertEquals(90f, extractTrueAzimuthDegrees(pastVerticalEast, 0f), 0.05f)

        val (nextSmoothed, nextContinuous) = smoothCompassStep(
            currentSmoothed = 355f,
            currentContinuous = 355f,
            targetDeg = 5f,
            alpha = 0.25f
        )
        assertEquals(357.5f, nextSmoothed, 0.01f)
        assertEquals(357.5f, nextContinuous, 0.01f)

        val (wrapSmoothed, wrapContinuous) = smoothCompassStep(
            currentSmoothed = nextSmoothed,
            currentContinuous = nextContinuous,
            targetDeg = 10f,
            alpha = 0.4f
        )
        assertEquals(2.5f, wrapSmoothed, 0.01f)
        assertEquals(362.5f, wrapContinuous, 0.01f)

        val pitch45 = Math.toRadians(45.0)
        val cp45 = kotlin.math.cos(pitch45).toFloat()
        val sp45 = kotlin.math.sin(pitch45).toFloat()
        val boundary45Mat = floatArrayOf(
            1f, 0f, 0f,
            0f, cp45, -sp45,
            0f, sp45, cp45
        )
        val (_, staysFlat) = extractTrueAzimuthWithMode(boundary45Mat, 0f, currentlyUpright = false)
        val (_, exitsToFlatAt45) = extractTrueAzimuthWithMode(boundary45Mat, 0f, currentlyUpright = true)
        assertEquals(false, staysFlat)
        assertEquals(false, exitsToFlatAt45)

        val (uprightDeg, entersUpright) = extractTrueAzimuthWithMode(uprightEast, 0f, currentlyUpright = false)
        assertEquals(90f, uprightDeg, 0.01f)
        assertEquals(true, entersUpright)

        val (flatDeg, exitsToFlat) = extractTrueAzimuthWithMode(flatNorth, 0f, currentlyUpright = true)
        assertEquals(0f, flatDeg, 0.01f)
        assertEquals(false, exitsToFlat)

        val sideRoll85 = Math.toRadians(85.0)
        val c85 = kotlin.math.cos(sideRoll85).toFloat()
        val s85 = kotlin.math.sin(sideRoll85).toFloat()
        val flatSideEdgeNorth = floatArrayOf(
            c85, 0f, s85,
            0f, 1f, 0f,
            -s85, 0f, c85
        )
        val (sideDeg, sideUpright) = extractTrueAzimuthWithMode(flatSideEdgeNorth, 0f, currentlyUpright = false)
        assertEquals(0f, sideDeg, 0.01f)
        assertEquals(false, sideUpright)

        val sidewaysEdge = floatArrayOf(
            0f, 0f, 0f,
            0f, 0f, 0f,
            1f, 0f, 0f
        )
        val (edgeDeg, edgeMode) = extractTrueAzimuthWithMode(sidewaysEdge, 0f, currentlyUpright = true)
        assertTrue(edgeDeg.isNaN())
        assertEquals(true, edgeMode)
    }

    @Test
    fun qiblaAlignmentHysteresisPreventsBoundaryJitter() {
        assertEquals(false, computeQiblaAlignment(4.5f, wasAligned = false))
        assertEquals(true, computeQiblaAlignment(-3.5f, wasAligned = false))
        assertEquals(true, computeQiblaAlignment(2.0f, wasAligned = false))

        assertEquals(true, computeQiblaAlignment(5.5f, wasAligned = true))
        assertEquals(true, computeQiblaAlignment(-6.5f, wasAligned = true))
        assertEquals(false, computeQiblaAlignment(6.6f, wasAligned = true))
    }

    @Test
    fun mosqueRepositorySelectsLocalizedNamesAndDeduplicatesWithin60Meters() = runTest {
        val fakeApi = object : OverpassApi {
            override suspend fun queryNearbyMosques(url: String, query: String): OverpassResponse {
                return OverpassResponse(
                    elements = listOf(
                        OverpassElementDto(
                            type = "node",
                            id = 1L,
                            lat = 41.0084,
                            lon = 28.9786,
                            tags = mapOf("name:tr" to "Sultanahmet Camii", "name:en" to "Blue Mosque")
                        ),
                        OverpassElementDto(
                            type = "way",
                            id = 2L,
                            lat = 41.0085,
                            lon = 28.9787,
                            tags = mapOf("name:tr" to "Sultanahmet Camii", "name:en" to "Blue Mosque")
                        ),
                        OverpassElementDto(
                            type = "node",
                            id = 3L,
                            lat = 41.0150,
                            lon = 28.9850,
                            tags = mapOf("alt_name" to "Tarihi Mescit")
                        )
                    )
                )
            }
        }
        val repo = MosqueRepository(fakeApi) { 1_000_000L }

        val trMosques = repo.fetchNearbyMosques(41.0082, 28.9784, 3500, languageCode = "tr").getOrThrow()
        assertEquals(2, trMosques.size)
        assertEquals("Sultanahmet Camii", trMosques[0].name)
        assertEquals("Tarihi Mescit", trMosques[1].name)

        val enMosques = repo.fetchNearbyMosques(41.0082, 28.9784, 3500, languageCode = "en").getOrThrow()
        assertEquals(2, enMosques.size)
        assertEquals("Blue Mosque", enMosques[0].name)
        assertEquals("Tarihi Mescit", enMosques[1].name)
    }

    @Test
    fun clockParserAndWidgetNextPrayerRolloverHandleBoundaryCleanly() {
        assertEquals(5 to 42, parseHhMmOrNull("05:42"))
        assertEquals(18 to 9, parseHhMmOrNull(" 18:09 (+03) "))
        assertNull(parseHhMmOrNull("25:10"))
        assertNull(parseHhMmOrNull("12:65"))
        assertNull(parseHhMmOrNull("invalid"))

        val today = AstronomicalPrayerCalculator.calculateDay(2026, 12, 18, 41.0082, 28.9784, 3.0, "İstanbul")
        val tomorrow = AstronomicalPrayerCalculator.calculateDay(2026, 12, 19, 41.0082, 28.9784, 3.0, "İstanbul")

        val midday = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 18, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val infoMidday = computeNextWidgetInfo(today, tomorrow, midday)
        assertEquals(PrayerName.OGLE, infoMidday.nextPrayer)
        assertEquals(false, infoMidday.isTomorrowNext)
        assertEquals(today.ogle, infoMidday.nextTimeText)

        val lateNight = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 18, 23, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val infoNight = computeNextWidgetInfo(today, tomorrow, lateNight)
        assertEquals(PrayerName.IMSAK, infoNight.nextPrayer)
        assertEquals(true, infoNight.isTomorrowNext)
        assertEquals(tomorrow.imsak, infoNight.nextTimeText)
        assertTrue(infoNight.targetMillis > lateNight)

        val suffixedToday = today.copy(ogle = "${today.ogle} (+03)")
        val infoSuffixed = computeNextWidgetInfo(suffixedToday, tomorrow, midday)
        assertEquals(PrayerName.OGLE, infoSuffixed.nextPrayer)
        assertEquals(infoMidday.targetMillis, infoSuffixed.targetMillis)

        assertEquals(PrayerName.GUNES, computeCurrentPrayer(infoMidday))
        assertEquals(PrayerName.YATSI, computeCurrentPrayer(infoNight))
        val preFajr = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 18, 3, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val infoPreFajr = computeNextWidgetInfo(today, tomorrow, preFajr)
        assertEquals(PrayerName.IMSAK, infoPreFajr.nextPrayer)
        assertEquals(false, infoPreFajr.isTomorrowNext)
        assertEquals(PrayerName.YATSI, computeCurrentPrayer(infoPreFajr))
    }

    @Test
    fun vernalEquinoxPrayerTimesStayValidAndSmoothAcrossZeroRightAscension() {
        val days = (19..22).map { day ->
            AstronomicalPrayerCalculator.calculateDay(
                year = 2026,
                month = 3,
                day = day,
                latitude = 41.0082,
                longitude = 28.9784,
                timeZoneOffsetHours = 3.0,
                locationLabel = "İstanbul"
            )
        }
        days.forEach { d ->
            val times = listOf(d.imsak, d.gunes, d.ogle, d.ikindi, d.aksam, d.yatsi)
            times.forEach { t ->
                assertTrue("Expected HH:mm format for $t", t.matches(Regex("\\d{2}:\\d{2}")))
            }
            assertTrue(d.imsak < d.gunes)
            assertTrue(d.gunes < d.ogle)
            assertTrue(d.ogle < d.ikindi)
            assertTrue(d.ikindi < d.aksam)
            assertTrue(d.aksam < d.yatsi)
        }
        val dhuhrMinutes = days.map { d ->
            val (h, m) = parseHhMmOrNull(d.ogle)!!
            h * 60 + m
        }
        dhuhrMinutes.zipWithNext().forEach { (prev, next) ->
            assertTrue("Expected smooth dhuhr shift, got $prev -> $next", kotlin.math.abs(next - prev) <= 3)
        }
        assertTrue("Expected dhuhr near 13:10 in İstanbul, got ${days[1].ogle}", dhuhrMinutes[1] in (12 * 60 + 55)..(13 * 60 + 25))
    }

    @Test
    fun shortSurahsIncludesAllRequestedAndFollowsRevelationOrder() {
        val surahs = IslamicContentCatalog.shortSurahs
        val expectedIds = setOf(
            "fatiha",
            "insirah",
            "asr",
            "kevser",
            "kafirun",
            "fil",
            "felak",
            "nas",
            "ihlas",
            "yasin",
            "kehf",
            "ayetel_kursi",
            "fetih",
            "nasr"
        )
        assertEquals(expectedIds, surahs.map { it.id }.toSet())
        val orders = surahs.map { it.revelationOrder }
        orders.zipWithNext().forEach { (prev, next) ->
            assertTrue("Expected strictly ascending revelation order, got $prev -> $next", prev < next)
        }
    }

    @Test
    fun mosqueRepositoryKeepsDistinctSameNameMosquesInOppositeDirections() = kotlinx.coroutines.runBlocking {
        val fakeApi = object : OverpassApi {
            override suspend fun queryNearbyMosques(url: String, query: String): OverpassResponse {
                return OverpassResponse(
                    elements = listOf(
                        OverpassElementDto(
                            type = "node",
                            id = 1L,
                            lat = 41.0122,
                            lon = 28.9784,
                            tags = mapOf("name" to "Yeni Camii")
                        ),
                        OverpassElementDto(
                            type = "node",
                            id = 2L,
                            lat = 41.0042,
                            lon = 28.9784,
                            tags = mapOf("name" to "Yeni Camii")
                        ),
                        OverpassElementDto(
                            type = "way",
                            id = 3L,
                            lat = 41.01225,
                            lon = 28.97845,
                            tags = mapOf("name" to "Yeni Camii")
                        )
                    )
                )
            }
        }
        val repo = MosqueRepository(fakeApi)
        val result = repo.fetchNearbyMosques(41.0082, 28.9784, radiusMeters = 3500, forceRefresh = true)
        assertTrue(result.isSuccess)
        assertEquals(2, result.getOrThrow().size)
    }

    @Test
    fun mosqueRepositoryFailsOverWhenFirstMirrorThrows() = runTest {
        val attemptedUrls = mutableListOf<String>()
        val fakeApi = object : OverpassApi {
            override suspend fun queryNearbyMosques(url: String, query: String): OverpassResponse {
                attemptedUrls.add(url)
                if (attemptedUrls.size == 1) {
                    throw RuntimeException("HTML error from broken mirror")
                }
                return OverpassResponse(
                    elements = listOf(
                        OverpassElementDto(
                            type = "node",
                            id = 42L,
                            lat = 41.009,
                            lon = 28.979,
                            tags = mapOf("name" to "Ayasofya Camii")
                        )
                    )
                )
            }
        }
        val repo = MosqueRepository(fakeApi) { 2_000_000L }
        val result = repo.fetchNearbyMosques(41.0082, 28.9784, radiusMeters = 3500)
        assertTrue(result.isSuccess)
        assertEquals(2, attemptedUrls.size)
        assertEquals("https://overpass.openstreetmap.fr/api/interpreter", attemptedUrls[0])
        assertEquals("Ayasofya Camii", result.getOrThrow().single().name)
    }

    @Test
    fun regaibKandiliMatchesFirstThursdayOfRecep() {
        val cases = listOf(
            Triple(2025, 1, 2) to 4,
            Triple(2025, 12, 25) to 4,
            Triple(2026, 12, 10) to 4
        )
        cases.forEach { (ymd, isoDow) ->
            val (_, hm, hd) = AstronomicalPrayerCalculator.gregorianToHijri(ymd.first, ymd.second, ymd.third)
            assertTrue(IslamicContentCatalog.isRegaibDay(hm, hd, isoDow))
            assertTrue(!IslamicContentCatalog.isRegaibDay(hm, hd, 5))
        }
    }

    @Test
    fun offlineCalculatorUsesCityTimeZoneAndHighLatitudeFallback() {
        val london = CityCatalog.worldCities.first { it.name == "Londra" }
        val ny = CityCatalog.worldCities.first { it.name == "New York" }
        val londonDay = AstronomicalPrayerCalculator.calculateDay(
            year = 2026,
            month = 6,
            day = 21,
            latitude = london.latitude,
            longitude = london.longitude,
            locationLabel = london.name,
            timeZoneId = london.timeZoneId
        )
        val nyDay = AstronomicalPrayerCalculator.calculateDay(
            year = 2026,
            month = 6,
            day = 21,
            latitude = ny.latitude,
            longitude = ny.longitude,
            locationLabel = ny.name,
            timeZoneId = ny.timeZoneId
        )
        val (londonDhuhrH, _) = parseHhMmOrNull(londonDay.ogle)!!
        val (nyDhuhrH, _) = parseHhMmOrNull(nyDay.ogle)!!
        assertTrue(londonDhuhrH in 12..14)
        assertTrue(nyDhuhrH in 12..14)

        val tromsoDay = AstronomicalPrayerCalculator.calculateDay(
            year = 2026,
            month = 6,
            day = 21,
            latitude = 69.65,
            longitude = 18.96,
            timeZoneOffsetHours = 2.0,
            locationLabel = "Tromsø"
        )
        assertTrue(tromsoDay.imsak != tromsoDay.aksam)
        assertTrue(parseHhMmOrNull(tromsoDay.imsak) != null)
        assertTrue(parseHhMmOrNull(tromsoDay.yatsi) != null)
    }

    @Test
    fun observeMonthFillsMissingDaysAndSkipsMalformedApiTimes() = runTest {
        val istanbul = CityCatalog.defaultCity
        val fakeDao = FakePrayerTimesDao()

        val fakeApi = object : AlAdhanApi {
            override suspend fun getMonthlyCalendar(
                year: Int,
                month: Int,
                latitude: Double,
                longitude: Double,
                method: Int
            ): AlAdhanCalendarResponse {
                val valid = AlAdhanDayDto(
                    timings = AlAdhanTimingsDto("05:10", "06:40", "13:05", "16:20", "19:10", "20:35"),
                    date = AlAdhanDateDto(
                        gregorian = AlAdhanGregorianDto("01", AlAdhanMonthNumDto(month), year.toString()),
                        hijri = AlAdhanHijriDto("01", AlAdhanMonthNumDto(8), "1447")
                    )
                )
                val bad = AlAdhanDayDto(
                    timings = AlAdhanTimingsDto("--:--", "06:40", "13:05", "16:20", "19:10", "20:35"),
                    date = AlAdhanDateDto(
                        gregorian = AlAdhanGregorianDto("02", AlAdhanMonthNumDto(month), year.toString()),
                        hijri = AlAdhanHijriDto("02", AlAdhanMonthNumDto(8), "1447")
                    )
                )
                val invalidDate = AlAdhanDayDto(
                    timings = AlAdhanTimingsDto("05:10", "06:40", "13:05", "16:20", "19:10", "20:35"),
                    date = AlAdhanDateDto(
                        gregorian = AlAdhanGregorianDto("31", AlAdhanMonthNumDto(2), year.toString()),
                        hijri = AlAdhanHijriDto("03", AlAdhanMonthNumDto(8), "1447")
                    )
                )
                return AlAdhanCalendarResponse(code = 200, status = "OK", data = listOf(valid, bad, invalidDate))
            }
        }

        val repo = PrayerTimesRepository(fakeApi, fakeDao) { 10_000_000L }
        repo.refreshMonthIfNeeded(istanbul, 2026, 2)
        val cached = fakeDao.getMonth(repo.locationKey(istanbul), 2026, 2)
        assertEquals(1, cached.size)
        val observed = repo.observeMonth(istanbul, 2026, 2).first()
        assertEquals(28, observed.size)
        assertEquals("05:10", observed.first().imsak)
    }

    @Test
    fun calculationMethodsDifferAppropriatelyAndUmmAlQuraUses90MinIsha() {
        val diyanet = AstronomicalPrayerCalculator.calculateDay(
            year = 2026,
            month = 6,
            day = 21,
            latitude = 21.4225,
            longitude = 39.8262,
            timeZoneOffsetHours = 3.0,
            locationLabel = "Mekke",
            method = CalculationMethod.DIYANET
        )
        val ummAlQura = AstronomicalPrayerCalculator.calculateDay(
            year = 2026,
            month = 6,
            day = 21,
            latitude = 21.4225,
            longitude = 39.8262,
            timeZoneOffsetHours = 3.0,
            locationLabel = "Mekke",
            method = CalculationMethod.UMM_AL_QURA
        )
        val isna = AstronomicalPrayerCalculator.calculateDay(
            year = 2026,
            month = 6,
            day = 21,
            latitude = 40.7128,
            longitude = -74.0060,
            timeZoneOffsetHours = -4.0,
            locationLabel = "New York",
            method = CalculationMethod.ISNA
        )
        val mwl = AstronomicalPrayerCalculator.calculateDay(
            year = 2026,
            month = 6,
            day = 21,
            latitude = 40.7128,
            longitude = -74.0060,
            timeZoneOffsetHours = -4.0,
            locationLabel = "New York",
            method = CalculationMethod.MWL
        )

        val (magH, magM) = parseHhMmOrNull(ummAlQura.aksam)!!
        val (ishaH, ishaM) = parseHhMmOrNull(ummAlQura.yatsi)!!
        val diffMins = ((ishaH * 60 + ishaM) - (magH * 60 + magM) + 1440) % 1440
        assertEquals(90, diffMins)
        assertTrue(diyanet.ogle != ummAlQura.ogle)
        assertTrue(isna.imsak != mwl.imsak)
        assertEquals(CalculationMethod.UMM_AL_QURA, CalculationMethod.fromApiId(4))
        assertEquals(CalculationMethod.DIYANET, CalculationMethod.fromApiId(999))
    }

    @Test
    fun repositorySeparatesMethodCachesAndReportsOfflineSyncFailure() = runTest {
        val istanbul = CityCatalog.defaultCity
        val requestedMethods = mutableListOf<Int>()
        var shouldFail = true

        val fakeDao = FakePrayerTimesDao()

        val fakeApi = object : AlAdhanApi {
            override suspend fun getMonthlyCalendar(
                year: Int,
                month: Int,
                latitude: Double,
                longitude: Double,
                method: Int
            ): AlAdhanCalendarResponse {
                requestedMethods.add(method)
                if (shouldFail) throw RuntimeException("network down")
                val valid = AlAdhanDayDto(
                    timings = AlAdhanTimingsDto("05:12", "06:42", "13:07", "16:22", "19:12", "20:37"),
                    date = AlAdhanDateDto(
                        gregorian = AlAdhanGregorianDto("01", AlAdhanMonthNumDto(month), year.toString()),
                        hijri = AlAdhanHijriDto("01", AlAdhanMonthNumDto(8), "1447")
                    )
                )
                return AlAdhanCalendarResponse(code = 200, status = "OK", data = listOf(valid))
            }
        }

        val repo = PrayerTimesRepository(fakeApi, fakeDao) { 10_000_000L }
        assertTrue(repo.locationKey(istanbul, CalculationMethod.DIYANET) != repo.locationKey(istanbul, CalculationMethod.ISNA))

        repo.refreshMonthIfNeeded(istanbul, 2026, 2, method = CalculationMethod.ISNA)
        assertEquals(true, repo.offlineSyncFailedFlow.value)
        assertEquals(listOf(2), requestedMethods)

        shouldFail = false
        repo.refreshMonthIfNeeded(istanbul, 2026, 2, method = CalculationMethod.ISNA)
        assertEquals(false, repo.offlineSyncFailedFlow.value)
        assertEquals(listOf(2, 2), requestedMethods)
        assertEquals(1, fakeDao.getMonth(repo.locationKey(istanbul, CalculationMethod.ISNA), 2026, 2).size)
        assertEquals(0, fakeDao.getMonth(repo.locationKey(istanbul, CalculationMethod.DIYANET), 2026, 2).size)
    }

    @Test
    fun multiSelectLeadTimesParseAndScheduleChronologically() {
        assertEquals(setOf(0, 15), parseLeadMinutesSet("30, 0, 15, 15"))
        assertEquals(setOf(0), parseLeadMinutesSet("  , invalid"))
        assertEquals(setOf(0, 15), parseLeadMinutesSet("-5, 999"))

        val today = AstronomicalPrayerCalculator.calculateDay(2026, 12, 28, 41.0082, 28.9784, 3.0, "İstanbul")
        val tomorrow = AstronomicalPrayerCalculator.calculateDay(2026, 12, 29, 41.0082, 28.9784, 3.0, "İstanbul")
        val zone = ZoneId.of("Europe/Istanbul")
        val (dhuhrH, dhuhrM) = parseHhMmOrNull(today.ogle)!!
        val dhuhrZdt = LocalDateTime.of(2026, 12, 28, dhuhrH, dhuhrM).atZone(zone)
        val alerts = PrayerName.entries.associateWith { prayer ->
            PrayerAlertConfig(
                prayer = prayer,
                enabled = prayer == PrayerName.OGLE,
                leadMinutesSet = setOf(0, 15)
            )
        }

        val beforeLead = findNextPrayerAlertCandidate(
            alertConfigs = alerts,
            todayTimes = today,
            tomorrowTimes = tomorrow,
            zone = zone,
            nowMillis = dhuhrZdt.minusMinutes(20).toInstant().toEpochMilli()
        )
        assertNotNull(beforeLead)
        assertEquals(PrayerName.OGLE, beforeLead?.prayer)
        assertEquals(15, beforeLead?.leadMinutes)

        val afterLeadBeforeExact = findNextPrayerAlertCandidate(
            alertConfigs = alerts,
            todayTimes = today,
            tomorrowTimes = tomorrow,
            zone = zone,
            nowMillis = dhuhrZdt.minusMinutes(10).toInstant().toEpochMilli()
        )
        assertNotNull(afterLeadBeforeExact)
        assertEquals(PrayerName.OGLE, afterLeadBeforeExact?.prayer)
        assertEquals(0, afterLeadBeforeExact?.leadMinutes)
    }

    @Test
    fun hourlySpokenTimeFormatsTurkishAndEnglishAndSchedulesTopOfHour() {
        assertEquals("İyi geceler efendim, saat gece yarısı", formatSpokenTime(0, 0, AppLanguage.TR))
        assertEquals("Günaydın efendim, saat dokuz", formatSpokenTime(9, 0, AppLanguage.TR))
        assertEquals("Günaydın efendim, saat on", formatSpokenTime(10, 0, AppLanguage.TR))
        assertEquals("Efendim, saat on dört", formatSpokenTime(14, 0, AppLanguage.TR))
        assertEquals("Günaydın efendim, saat dokuz sıfır beş", formatSpokenTime(9, 5, AppLanguage.TR))
        assertEquals("Efendim, saat on üç on sekiz", formatSpokenTime(13, 18, AppLanguage.TR))
        assertEquals("Efendim, saat on altı yirmi beş", formatSpokenTime(16, 25, AppLanguage.TR))

        assertEquals("Good night, it is 12 midnight", formatSpokenTime(0, 0, AppLanguage.EN))
        assertEquals("Good morning, it is 9 o'clock AM", formatSpokenTime(9, 0, AppLanguage.EN))
        assertEquals("It is 12 noon", formatSpokenTime(12, 0, AppLanguage.EN))
        assertEquals("It is 2 o'clock PM", formatSpokenTime(14, 0, AppLanguage.EN))
        assertEquals("Good morning, it is 9 oh 5 AM", formatSpokenTime(9, 5, AppLanguage.EN))
        assertEquals("It is 4 25 PM", formatSpokenTime(16, 25, AppLanguage.EN))

        val zone = ZoneId.of("Europe/Istanbul")
        val nowMillis = LocalDateTime.of(2026, 12, 28, 14, 37, 42).atZone(zone).toInstant().toEpochMilli()
        val expectedMillis = LocalDateTime.of(2026, 12, 28, 15, 0, 0).atZone(zone).toInstant().toEpochMilli()
        assertEquals(expectedMillis, nextTopOfHourMillis(nowMillis, zone))

        val lateNight = LocalDateTime.of(2026, 12, 28, 23, 45, 0).atZone(zone).toInstant().toEpochMilli()
        val midnight = LocalDateTime.of(2026, 12, 29, 0, 0, 0).atZone(zone).toInstant().toEpochMilli()
        assertEquals(midnight, nextTopOfHourMillis(lateNight, zone))

        val afterMidnight = LocalDateTime.of(2026, 12, 29, 0, 15, 0).atZone(zone).toInstant().toEpochMilli()
        val nineAm = LocalDateTime.of(2026, 12, 29, 9, 0, 0).atZone(zone).toInstant().toEpochMilli()
        assertEquals(nineAm, nextTopOfHourMillis(afterMidnight, zone))

        assertEquals(
            java.time.LocalTime.of(0, 0),
            com.example.notifications.effectiveHourlyChimeTime(java.time.LocalTime.of(23, 59))
        )
        assertEquals(
            java.time.LocalTime.of(9, 0),
            com.example.notifications.effectiveHourlyChimeTime(java.time.LocalTime.of(8, 59))
        )
        assertEquals(
            java.time.LocalTime.of(0, 0),
            com.example.notifications.effectiveHourlyChimeTime(java.time.LocalTime.of(0, 2))
        )
    }

    @Test
    fun prayerReminderSpeechMatches15MinuteRuleAndOrientationDetectsBothLandscapeSides() {
        assertEquals(
            "Akşam namazı için son 15 dakika kaldı efendim.",
            formatPrayerReminderSpeech(PrayerName.YATSI, 15, AppLanguage.TR)
        )
        assertEquals(
            "İkindi namazı için son 15 dakika kaldı efendim.",
            formatPrayerReminderSpeech(PrayerName.AKSAM, 15, AppLanguage.TR)
        )
        assertEquals(
            "Sabah namazı için son 15 dakika kaldı efendim.",
            formatPrayerReminderSpeech(PrayerName.GUNES, 15, AppLanguage.TR)
        )
        assertEquals(
            "Yatsı namazı için son 15 dakika kaldı efendim.",
            formatPrayerReminderSpeech(PrayerName.IMSAK, 15, AppLanguage.TR)
        )
        assertEquals(
            "15 minutes remaining for Maghrib prayer.",
            formatPrayerReminderSpeech(PrayerName.YATSI, 15, AppLanguage.EN)
        )
        assertNull(formatPrayerReminderSpeech(PrayerName.YATSI, 0, AppLanguage.TR))

        assertEquals(
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,
            resolvePhysicalLandscapeOrientation(270, null)
        )
        assertEquals(
            ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE,
            resolvePhysicalLandscapeOrientation(90, null)
        )
        assertEquals(
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,
            resolvePhysicalLandscapeOrientation(220, ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE)
        )
        assertNull(
            resolvePhysicalLandscapeOrientation(0, ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE)
        )
        assertNull(
            resolvePhysicalLandscapeOrientation(355, ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE)
        )
        assertEquals(
            ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE,
            resolvePhysicalLandscapeOrientation(-1, ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE)
        )
        assertEquals(
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,
            com.example.ui.screens.resolvePhysicalLandscapeFromAccel(9.8f, 0f, 0f, null)
        )
        assertEquals(
            ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE,
            com.example.ui.screens.resolvePhysicalLandscapeFromAccel(-9.8f, 0f, 0f, null)
        )
        assertNull(
            com.example.ui.screens.resolvePhysicalLandscapeFromAccel(4.0f, 0f, 8.9f, null)
        )
        assertNull(
            com.example.ui.screens.resolvePhysicalLandscapeFromAccel(6.0f, 6.0f, 0f, null)
        )
        assertNull(
            com.example.ui.screens.resolvePhysicalLandscapeFromAccel(0f, 9.8f, 0f, ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE)
        )
    }

    @Test
    fun updateCheckerParsesVersionsAndValidatesGithubUrls() {
        assertEquals(
            "owner/vakit-android",
            com.example.updates.sanitizeGithubRepo("https://github.com/owner/vakit-android.git")
        )
        assertEquals(
            "owner/vakit",
            com.example.updates.sanitizeGithubRepo("  owner/vakit/  ")
        )
        assertNull(com.example.updates.sanitizeGithubRepo("not-a-repo"))
        assertNull(com.example.updates.sanitizeGithubRepo("https://evil.com/a/b"))

        val parsed = com.example.updates.parseReleaseVersion(
            tagName = "v44.0",
            releaseName = "Vakit v44.0 (Build 44)",
            assetName = "vakit-v44.0-build44.apk"
        )
        assertEquals(listOf(44, 0), parsed.parts)
        assertEquals(44, parsed.buildCode)
        assertTrue(com.example.updates.isRemoteNewer("43.0", 43, parsed))
        assertFalse(com.example.updates.isRemoteNewer("44.0", 44, parsed))
        assertFalse(com.example.updates.isRemoteNewer("45.0", 45, parsed))

        val semverOnly = com.example.updates.parseReleaseVersion(tagName = "v43.2")
        assertTrue(com.example.updates.isRemoteNewer("43.1", 43, semverOnly))
        assertFalse(com.example.updates.isRemoteNewer("43.2", 43, semverOnly))

        assertTrue(com.example.updates.isAllowedGithubHttpsUrl("https://github.com/owner/repo/releases/download/v44.0/app.apk"))
        assertTrue(com.example.updates.isAllowedGithubHttpsUrl("https://objects.githubusercontent.com/abc"))
        assertFalse(com.example.updates.isAllowedGithubHttpsUrl("http://github.com/owner/repo/releases"))
        assertFalse(com.example.updates.isAllowedGithubHttpsUrl("https://evil.example.com/app.apk"))
    }

    @Test
    fun islamicFridayWindowFollowsMaghribToMaghribBoundaries() {
        val thuDate = "2027-01-07"
        val friDate = "2027-01-08"
        val wedDate = "2027-01-06"
        val satDate = "2027-01-09"

        val wedAfterMaghrib = com.example.domain.isAfterMaghribToday(PrayerName.AKSAM, false)
        assertFalse(com.example.domain.isIslamicFridayActive(3, wedAfterMaghrib))
        assertNull(com.example.domain.islamicFridayChecklistKey(wedDate, 3, wedAfterMaghrib))

        val thuPreFajr = com.example.domain.isAfterMaghribToday(PrayerName.YATSI, false)
        assertFalse(thuPreFajr)
        assertFalse(com.example.domain.isIslamicFridayActive(4, thuPreFajr))
        assertNull(com.example.domain.islamicFridayChecklistKey(thuDate, 4, thuPreFajr))

        val thuAfternoon = com.example.domain.isAfterMaghribToday(PrayerName.IKINDI, false)
        assertFalse(com.example.domain.isIslamicFridayActive(4, thuAfternoon))
        assertNull(com.example.domain.islamicFridayChecklistKey(thuDate, 4, thuAfternoon))

        val thuMaghrib = com.example.domain.isAfterMaghribToday(PrayerName.AKSAM, false)
        assertTrue(thuMaghrib)
        assertTrue(com.example.domain.isIslamicFridayActive(4, thuMaghrib))
        assertEquals(friDate, com.example.domain.islamicFridayChecklistKey(thuDate, 4, thuMaghrib))

        val thuIsha = com.example.domain.isAfterMaghribToday(PrayerName.YATSI, true)
        assertTrue(thuIsha)
        assertTrue(com.example.domain.isIslamicFridayActive(4, thuIsha))
        assertEquals(friDate, com.example.domain.islamicFridayChecklistKey(thuDate, 4, thuIsha))

        val friPreFajr = com.example.domain.isAfterMaghribToday(PrayerName.YATSI, false)
        assertFalse(friPreFajr)
        assertTrue(com.example.domain.isIslamicFridayActive(5, friPreFajr))
        assertEquals(friDate, com.example.domain.islamicFridayChecklistKey(friDate, 5, friPreFajr))

        val friAfternoon = com.example.domain.isAfterMaghribToday(PrayerName.OGLE, false)
        assertTrue(com.example.domain.isIslamicFridayActive(5, friAfternoon))
        assertEquals(friDate, com.example.domain.islamicFridayChecklistKey(friDate, 5, friAfternoon))

        val friMaghrib = com.example.domain.isAfterMaghribToday(PrayerName.AKSAM, false)
        assertTrue(friMaghrib)
        assertFalse(com.example.domain.isIslamicFridayActive(5, friMaghrib))
        assertNull(com.example.domain.islamicFridayChecklistKey(friDate, 5, friMaghrib))

        val friIsha = com.example.domain.isAfterMaghribToday(PrayerName.YATSI, true)
        assertTrue(friIsha)
        assertFalse(com.example.domain.isIslamicFridayActive(5, friIsha))
        assertNull(com.example.domain.islamicFridayChecklistKey(friDate, 5, friIsha))

        val satMorning = com.example.domain.isAfterMaghribToday(PrayerName.IMSAK, false)
        assertFalse(com.example.domain.isIslamicFridayActive(6, satMorning))
        assertNull(com.example.domain.islamicFridayChecklistKey(satDate, 6, satMorning))
    }

    private class FakePrayerTimesDao : PrayerTimesDao {
        val rows = MutableStateFlow<Map<String, CachedPrayerDayEntity>>(emptyMap())

        override fun observeMonth(locationKey: String, year: Int, month: Int): Flow<List<CachedPrayerDayEntity>> =
            rows.map { map ->
                map.values
                    .filter { it.locationKey == locationKey && it.year == year && it.month == month }
                    .sortedBy { it.dayOfMonth }
            }

        override suspend fun getMonth(locationKey: String, year: Int, month: Int): List<CachedPrayerDayEntity> =
            rows.value.values
                .filter { it.locationKey == locationKey && it.year == year && it.month == month }
                .sortedBy { it.dayOfMonth }

        override suspend fun insertAll(days: List<CachedPrayerDayEntity>) {
            val updated = rows.value.toMutableMap()
            days.forEach { updated[it.id] = it }
            rows.value = updated
        }

        override suspend fun deleteBeforeDate(cutoffDateKey: String) {
            rows.value = rows.value.filterValues { it.dateKey >= cutoffDateKey }
        }
    }
}
