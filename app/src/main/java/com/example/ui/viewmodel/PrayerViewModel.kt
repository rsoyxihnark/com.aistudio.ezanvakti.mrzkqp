package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.VakitApplication
import com.example.data.local.UserPreferences
import com.example.domain.AstronomicalPrayerCalculator
import com.example.domain.CityCatalog
import com.example.domain.DuaZikirCatalog
import com.example.domain.cityLocalDate
import com.example.domain.parseHhMmOrNull
import com.example.domain.resolveCityZoneId
import com.example.model.AppLanguage
import com.example.model.CalculationMethod
import com.example.model.CityOption
import com.example.model.DailyPrayerTimes
import com.example.model.DuaItem
import com.example.model.FlipClockDisplayMode
import com.example.model.FlipClockSize
import com.example.model.FlipClockTheme
import com.example.model.NotificationSoundMode
import com.example.model.PrayerName
import com.example.notifications.HourlyTimeChimeScheduler
import com.example.notifications.HourlyTimeSpeaker
import com.example.notifications.PrayerNotificationHelper
import com.example.notifications.findNextPrayerAlertCandidate
import com.example.ui.theme.ThemeMode
import com.example.widgets.VakitWidgetUpdater
import com.example.widgets.computeNextWidgetInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class GpsFeedbackType {
    PERMISSION_DENIED,
    LOCATION_UNAVAILABLE
}

data class NextAlertSummary(
    val prayer: PrayerName,
    val triggerTimeText: String,
    val leadMinutes: Int
)

data class CountdownState(
    val todayTimes: DailyPrayerTimes,
    val currentPrayer: PrayerName,
    val nextPrayer: PrayerName,
    val nextPrayerTime: String,
    val isAfterYatsiToday: Boolean,
    val isBeforeImsakToday: Boolean,
    val hoursRemaining: Int,
    val minutesRemaining: Int,
    val secondsRemaining: Int,
    val progressFraction: Float,
    val qiblaBearingDegrees: Double,
    val dailyDua: DuaItem,
    val nextAlert: NextAlertSummary?
) {
    val isAfterMaghribToday: Boolean
        get() = com.example.domain.isAfterMaghribToday(currentPrayer, isAfterYatsiToday)

    val isIslamicFriday: Boolean
        get() = com.example.domain.isIslamicFridayActive(todayTimes.weekdayIndex, isAfterMaghribToday)

    val fridayChecklistKey: String?
        get() = com.example.domain.islamicFridayChecklistKey(
            dateKey = todayTimes.dateKey,
            weekdayIndex = todayTimes.weekdayIndex,
            isAfterMaghribToday = isAfterMaghribToday
        )
}

data class GpsUiState(
    val isLocating: Boolean = false,
    val feedback: GpsFeedbackType? = null
)

data class HomeUiState(
    val preferences: UserPreferences = UserPreferences(),
    val countdown: CountdownState? = null,
    val isLocatingGps: Boolean = false,
    val gpsFeedback: GpsFeedbackType? = null,
    val isOfflineSyncFailed: Boolean = false
)

data class CalendarUiState(
    val year: Int,
    val month: Int,
    val days: List<DailyPrayerTimes> = emptyList(),
    val city: CityOption = CityCatalog.defaultCity,
    val isRefreshing: Boolean = false
)

private data class HomeStatusSnapshot(
    val isLocatingGps: Boolean,
    val gpsFeedback: GpsFeedbackType?,
    val isOfflineSyncFailed: Boolean
)

class PrayerViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as VakitApplication
    private val settingsStore = app.container.settingsDataStore
    private val prayerRepo = app.container.prayerTimesRepository
    private val locationHelper = app.container.locationHelper
    private val alarmScheduler = app.container.alarmScheduler

    private val isLocatingGps = MutableStateFlow(false)
    private val gpsFeedback = MutableStateFlow<GpsFeedbackType?>(null)

    private val initialDate = LocalDate.now()
    private val displayedYearMonth = MutableStateFlow(initialDate.year to initialDate.monthValue)
    private val isRefreshingCalendar = MutableStateFlow(false)
    private var calendarRefreshJob: Job? = null
    private var isInitialResume = true

    val preferencesFlow: StateFlow<UserPreferences> = settingsStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    private val nowMillisFlow: StateFlow<Long> = flow {
        while (true) {
            val now = System.currentTimeMillis()
            emit(now)
            val sleepMs = (1000L - (now % 1000L)).coerceIn(50L, 1000L)
            delay(sleepMs)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), System.currentTimeMillis())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val currentMonthKeyFlow = settingsStore.preferencesFlow
        .map { it.selectedCity.timeZoneId }
        .distinctUntilChanged()
        .flatMapLatest { tzId ->
            flow {
                val zone = resolveCityZoneId(tzId)
                while (true) {
                    val now = Instant.now().atZone(zone)
                    emit(now.year to now.monthValue)
                    val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(zone).plusSeconds(1)
                    val sleepMs = Duration.between(now, nextMidnight).toMillis()
                        .coerceIn(60_000L, 12 * 60 * 60_000L)
                    delay(sleepMs)
                }
            }
        }.distinctUntilChanged()

    val gpsUiState: StateFlow<GpsUiState> = combine(isLocatingGps, gpsFeedback) { locating, feedback ->
        GpsUiState(isLocating = locating, feedback = feedback)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GpsUiState())

    private val homeStatusFlow = combine(
        isLocatingGps,
        gpsFeedback,
        prayerRepo.offlineSyncFailedFlow
    ) { locating, feedback, syncFailed ->
        HomeStatusSnapshot(
            isLocatingGps = locating,
            gpsFeedback = feedback,
            isOfflineSyncFailed = syncFailed
        )
    }

    private val prayerLocationMethodFlow = settingsStore.preferencesFlow.distinctUntilChanged { a, b ->
        a.selectedCity.latitude == b.selectedCity.latitude &&
            a.selectedCity.longitude == b.selectedCity.longitude &&
            a.selectedCity.name == b.selectedCity.name &&
            a.selectedCity.timeZoneId == b.selectedCity.timeZoneId &&
            a.calculationMethod == b.calculationMethod
    }.map { it.selectedCity to it.calculationMethod }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val currentMonthTimesFlow = combine(
        prayerLocationMethodFlow,
        currentMonthKeyFlow
    ) { (city, method), ym -> Triple(city, method, ym) }
        .flatMapLatest { (city, method, ym) ->
            prayerRepo.observeMonthAndNext(city, ym.first, ym.second, method)
        }
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5000), replay = 1)

    val homeUiState: StateFlow<HomeUiState> = combine(
        settingsStore.preferencesFlow,
        currentMonthTimesFlow,
        nowMillisFlow,
        homeStatusFlow
    ) { prefs, monthDays, nowMillis, status ->
        val countdown = computeCountdown(prefs, monthDays, nowMillis)
        HomeUiState(
            preferences = prefs,
            countdown = countdown,
            isLocatingGps = status.isLocatingGps,
            gpsFeedback = status.gpsFeedback,
            isOfflineSyncFailed = status.isOfflineSyncFailed
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val calendarUiState: StateFlow<CalendarUiState> = combine(
        prayerLocationMethodFlow,
        displayedYearMonth
    ) { (city, method), ym -> Triple(city, method, ym) }
        .distinctUntilChanged()
        .flatMapLatest { (city, method, ym) ->
            combine(
                prayerRepo.observeMonth(city, ym.first, ym.second, method),
                isRefreshingCalendar
            ) { days, refreshing ->
                CalendarUiState(
                    year = ym.first,
                    month = ym.second,
                    days = days,
                    city = city,
                    isRefreshing = refreshing
                )
            }
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            CalendarUiState(initialDate.year, initialDate.monthValue)
        )

    private val minuteTickerFlow = nowMillisFlow
        .distinctUntilChanged { a, b -> (a / 60_000L) == (b / 60_000L) }

    val todayTimesFlow: StateFlow<DailyPrayerTimes?> = combine(
        prayerLocationMethodFlow,
        currentMonthTimesFlow,
        minuteTickerFlow
    ) { (city, method), monthDays, nowMillis ->
        val date = cityLocalDate(city.timeZoneId, nowMillis)
        resolveDayTimes(monthDays, date, city, method)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val nextAlertFlow: StateFlow<NextAlertSummary?> = combine(
        settingsStore.preferencesFlow,
        currentMonthTimesFlow,
        minuteTickerFlow
    ) { prefs, monthDays, nowMillis ->
        val city = prefs.selectedCity
        val today = cityLocalDate(city.timeZoneId, nowMillis)
        val method = prefs.calculationMethod
        val todayTimes = resolveDayTimes(monthDays, today, city, method)
        val tomorrowTimes = resolveDayTimes(monthDays, today.plusDays(1), city, method)
        findNextAlert(prefs, todayTimes, tomorrowTimes, nowMillis)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        viewModelScope.launch {
            settingsStore.ensureYatsi15DefaultMigrated()
            combine(
                prayerLocationMethodFlow,
                currentMonthKeyFlow
            ) { (city, method), _ -> city to method }
                .collect { (city, method) ->
                    refreshActiveMonths(city, method, cityLocalDate(city.timeZoneId))
                    alarmScheduler.scheduleNextAlarm(app)
                    HourlyTimeChimeScheduler.scheduleIfEnabled(app)
                    VakitWidgetUpdater.updateAllWidgets(app)
                }
        }
    }

    private suspend fun refreshActiveMonths(
        city: CityOption,
        method: CalculationMethod,
        today: LocalDate
    ) {
        prayerRepo.refreshMonthIfNeeded(city, today.year, today.monthValue, method = method)
        val nextMonth = if (today.dayOfMonth >= 25) YearMonth.from(today).plusMonths(1) else null
        if (nextMonth != null) {
            prayerRepo.refreshMonthIfNeeded(city, nextMonth.year, nextMonth.monthValue, method = method)
        }
        val (dispY, dispM) = displayedYearMonth.value
        val alreadyRefreshedCurrent = dispY == today.year && dispM == today.monthValue
        val alreadyRefreshedNext = nextMonth != null && dispY == nextMonth.year && dispM == nextMonth.monthValue
        if (!alreadyRefreshedCurrent && !alreadyRefreshedNext) {
            prayerRepo.refreshMonthIfNeeded(city, dispY, dispM, method = method)
        }
    }

    fun onAppResumed() {
        if (isInitialResume) {
            isInitialResume = false
            return
        }
        viewModelScope.launch {
            val prefs = settingsStore.preferencesFlow.first()
            refreshActiveMonths(
                prefs.selectedCity,
                prefs.calculationMethod,
                cityLocalDate(prefs.selectedCity.timeZoneId)
            )
            alarmScheduler.scheduleNextAlarm(app)
            HourlyTimeChimeScheduler.scheduleIfEnabled(app)
            VakitWidgetUpdater.updateAllWidgets(app)
        }
    }

    fun selectCity(city: CityOption) {
        gpsFeedback.value = null
        viewModelScope.launch {
            settingsStore.updateLocation(city, isGps = false)
        }
    }

    fun fetchGpsLocation(onResolved: (String) -> Unit = {}) {
        viewModelScope.launch {
            isLocatingGps.value = true
            gpsFeedback.value = null
            val languageCode = settingsStore.preferencesFlow.first().language.code
            val result = locationHelper.fetchCurrentCity(languageCode, forceFresh = true)
            result.onSuccess { city ->
                settingsStore.updateLocation(city, isGps = true)
                onResolved(city.name)
            }.onFailure { err ->
                gpsFeedback.value = if (err is SecurityException) {
                    GpsFeedbackType.PERMISSION_DENIED
                } else {
                    GpsFeedbackType.LOCATION_UNAVAILABLE
                }
            }
            isLocatingGps.value = false
        }
    }

    fun reportLocationPermissionDenied() {
        gpsFeedback.value = GpsFeedbackType.PERMISSION_DENIED
    }

    fun clearGpsFeedback() {
        gpsFeedback.value = null
    }

    fun changeCalendarMonth(delta: Int) {
        val (curY, curM) = displayedYearMonth.value
        val shifted = YearMonth.of(curY, curM).plusMonths(delta.toLong())
        val now = cityLocalDate(preferencesFlow.value.selectedCity.timeZoneId)
        val (clampedY, clampedM) = clampYearMonthToMinimum(
            year = shifted.year,
            month = shifted.monthValue,
            minYear = now.year,
            minMonth = now.monthValue
        )
        if (clampedY == curY && clampedM == curM) return
        setCalendarMonth(clampedY, clampedM)
    }

    fun jumpCalendarToToday() {
        val today = cityLocalDate(preferencesFlow.value.selectedCity.timeZoneId)
        setCalendarMonth(today.year, today.monthValue)
    }

    private var calendarRefreshToken = 0

    private fun setCalendarMonth(year: Int, month: Int) {
        val now = cityLocalDate(preferencesFlow.value.selectedCity.timeZoneId)
        val (clampedY, clampedM) = clampYearMonthToMinimum(
            year = year,
            month = month,
            minYear = now.year,
            minMonth = now.monthValue
        )
        displayedYearMonth.value = clampedY to clampedM
        calendarRefreshJob?.cancel()
        val token = ++calendarRefreshToken
        calendarRefreshJob = viewModelScope.launch {
            isRefreshingCalendar.value = true
            try {
                val prefs = settingsStore.preferencesFlow.first()
                prayerRepo.refreshMonthIfNeeded(
                    prefs.selectedCity,
                    clampedY,
                    clampedM,
                    method = prefs.calculationMethod
                )
            } finally {
                if (calendarRefreshToken == token) {
                    isRefreshingCalendar.value = false
                }
            }
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            settingsStore.updateLanguage(language)
            VakitWidgetUpdater.updateAllWidgets(app)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsStore.updateThemeMode(mode)
        }
    }

    fun setSoundMode(mode: NotificationSoundMode) {
        viewModelScope.launch {
            settingsStore.updateSoundMode(mode)
            alarmScheduler.scheduleNextAlarm(app)
        }
    }

    fun setCalculationMethod(method: CalculationMethod) {
        viewModelScope.launch {
            settingsStore.updateCalculationMethod(method)
        }
    }

    fun updatePrayerAlert(prayer: PrayerName, enabled: Boolean, leadMinutesSet: Set<Int>) {
        viewModelScope.launch {
            settingsStore.updatePrayerAlert(prayer, enabled, leadMinutesSet)
            alarmScheduler.scheduleNextAlarm(app)
        }
    }

    fun setHourlyTimeAnnouncement(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.updateHourlyTimeAnnouncement(enabled)
            if (enabled) {
                HourlyTimeChimeScheduler.scheduleNext(app)
            } else {
                HourlyTimeChimeScheduler.cancel(app)
            }
        }
    }

    fun testHourlyTimeAnnouncement() {
        viewModelScope.launch {
            val prefs = settingsStore.preferencesFlow.first()
            HourlyTimeSpeaker.speakCurrentTime(app, prefs.language)
        }
    }

    fun setClockMode(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.updateClockMode(enabled)
        }
    }

    fun setClockModeDisplay(mode: FlipClockDisplayMode) {
        viewModelScope.launch {
            settingsStore.updateClockModeDisplay(mode)
        }
    }

    fun setClockModeTheme(theme: FlipClockTheme) {
        viewModelScope.launch {
            settingsStore.updateClockModeTheme(theme)
        }
    }

    fun setClockModeSize(size: FlipClockSize) {
        viewModelScope.launch {
            settingsStore.updateClockModeSize(size)
        }
    }

    fun setGithubUpdateRepo(repo: String) {
        viewModelScope.launch {
            settingsStore.updateGithubUpdateRepo(repo)
        }
    }

    fun sendTestNotification() {
        viewModelScope.launch {
            val prefs = settingsStore.preferencesFlow.first()
            val (today, tomorrow) = prayerRepo.getTodayAndTomorrow(prefs.selectedCity, prefs.calculationMethod)
            val nextInfo = computeNextWidgetInfo(
                today,
                tomorrow,
                System.currentTimeMillis(),
                prefs.selectedCity.timeZoneId
            )
            PrayerNotificationHelper.showPrayerNotification(
                context = app,
                prayer = nextInfo.nextPrayer,
                timeText = nextInfo.nextTimeText,
                cityName = prefs.selectedCity.name,
                leadMinutes = 0,
                language = prefs.language,
                soundMode = prefs.soundMode
            )
        }
    }

    private data class CountdownWindow(
        val prefs: UserPreferences,
        val monthDays: List<DailyPrayerTimes>,
        val dayKey: Long,
        val tzOffsetSeconds: Int,
        val todayTimes: DailyPrayerTimes,
        val currentPrayer: PrayerName,
        val nextPrayer: PrayerName,
        val nextPrayerTime: String,
        val isAfterYatsiToday: Boolean,
        val isBeforeImsakToday: Boolean,
        val prevMillis: Long,
        val nextMillis: Long,
        val qiblaBearingDegrees: Double,
        val dailyDua: DuaItem,
        val nextAlert: NextAlertSummary?,
        val nextAlertTriggerMillis: Long
    )

    private var cachedWindow: CountdownWindow? = null

    private fun computeCountdown(
        prefs: UserPreferences,
        monthDays: List<DailyPrayerTimes>,
        nowMillis: Long
    ): CountdownState {
        val existing = cachedWindow
        val zone = resolveCityZoneId(prefs.selectedCity.timeZoneId)
        val zonedNow = Instant.ofEpochMilli(nowMillis).atZone(zone)
        val tzOffsetSeconds = zonedNow.offset.totalSeconds
        val localDayKey = zonedNow.toLocalDate().toEpochDay()
        val window = if (
            existing != null &&
            existing.prefs == prefs &&
            existing.monthDays === monthDays &&
            existing.dayKey == localDayKey &&
            existing.tzOffsetSeconds == tzOffsetSeconds &&
            nowMillis >= existing.prevMillis &&
            nowMillis < existing.nextMillis &&
            nowMillis + 1000L < existing.nextAlertTriggerMillis
        ) {
            existing
        } else {
            buildCountdownWindow(prefs, monthDays, nowMillis, localDayKey, tzOffsetSeconds, zone).also {
                cachedWindow = it
            }
        }

        val diffSeconds = ((window.nextMillis - nowMillis) / 1000L).coerceAtLeast(0L)
        val hours = (diffSeconds / 3600L).toInt()
        val minutes = ((diffSeconds % 3600L) / 60L).toInt()
        val seconds = (diffSeconds % 60L).toInt()

        val totalSpan = (window.nextMillis - window.prevMillis).coerceAtLeast(1L).toFloat()
        val elapsed = (nowMillis - window.prevMillis).coerceAtLeast(0L).toFloat()
        val progress = (elapsed / totalSpan).coerceIn(0f, 1f)

        return CountdownState(
            todayTimes = window.todayTimes,
            currentPrayer = window.currentPrayer,
            nextPrayer = window.nextPrayer,
            nextPrayerTime = window.nextPrayerTime,
            isAfterYatsiToday = window.isAfterYatsiToday,
            isBeforeImsakToday = window.isBeforeImsakToday,
            hoursRemaining = hours,
            minutesRemaining = minutes,
            secondsRemaining = seconds,
            progressFraction = progress,
            qiblaBearingDegrees = window.qiblaBearingDegrees,
            dailyDua = window.dailyDua,
            nextAlert = window.nextAlert
        )
    }

    private fun buildCountdownWindow(
        prefs: UserPreferences,
        monthDays: List<DailyPrayerTimes>,
        nowMillis: Long,
        dayKey: Long,
        tzOffsetSeconds: Int,
        zone: ZoneId
    ): CountdownWindow {
        val city = prefs.selectedCity
        val method = prefs.calculationMethod
        val today = LocalDate.ofEpochDay(dayKey)
        val tomorrow = today.plusDays(1)
        val yesterday = today.minusDays(1)

        val todayTimes = resolveDayTimes(monthDays, today, city, method)
        val tomorrowTimes = resolveDayTimes(monthDays, tomorrow, city, method)

        fun millisForOrNull(date: LocalDate, hhmm: String): Long? {
            val (hh, mm) = parseHhMmOrNull(hhmm) ?: return null
            return date.atTime(LocalTime.of(hh, mm)).atZone(zone).toInstant().toEpochMilli()
        }

        val prayerSlots = PrayerName.entries.mapNotNull { prayer ->
            millisForOrNull(today, todayTimes.timeFor(prayer))?.let { prayer to it }
        }

        val nextSlot = prayerSlots.firstOrNull { it.second > nowMillis }
        val isBeforeImsak = nextSlot?.first == PrayerName.IMSAK
        val isAfterYatsi = nextSlot == null

        val nextPrayer: PrayerName
        val nextMillis: Long
        val prevMillis: Long
        val currentPrayer: PrayerName
        val nextTimeText: String

        if (nextSlot != null) {
            val idx = nextSlot.first.index
            nextPrayer = nextSlot.first
            nextMillis = nextSlot.second
            prevMillis = prayerSlots.lastOrNull { it.first.index < idx }?.second ?: run {
                val yTimes = resolveDayTimes(monthDays, yesterday, city, method)
                millisForOrNull(yesterday, yTimes.yatsi) ?: (nowMillis - 3_600_000L)
            }
            currentPrayer = if (idx > 0) PrayerName.entries[idx - 1] else PrayerName.YATSI
            nextTimeText = todayTimes.timeFor(nextSlot.first)
        } else {
            nextPrayer = PrayerName.IMSAK
            nextMillis = millisForOrNull(tomorrow, tomorrowTimes.imsak) ?: (nowMillis + 3_600_000L)
            prevMillis = prayerSlots.lastOrNull()?.second ?: (nowMillis - 3_600_000L)
            currentPrayer = PrayerName.YATSI
            nextTimeText = tomorrowTimes.imsak
        }

        val duaIndex = (today.dayOfYear - 1).coerceAtLeast(0) % DuaZikirCatalog.dailyDuas.size
        val dailyDua = DuaZikirCatalog.dailyDuas[duaIndex]
        val qiblaBearing = AstronomicalPrayerCalculator.calculateQiblaBearing(city.latitude, city.longitude)
        val (nextAlert, nextAlertMillis) = findNextAlertWithMillis(prefs, todayTimes, tomorrowTimes, nowMillis)

        return CountdownWindow(
            prefs = prefs,
            monthDays = monthDays,
            dayKey = dayKey,
            tzOffsetSeconds = tzOffsetSeconds,
            todayTimes = todayTimes,
            currentPrayer = currentPrayer,
            nextPrayer = nextPrayer,
            nextPrayerTime = nextTimeText,
            isAfterYatsiToday = isAfterYatsi,
            isBeforeImsakToday = isBeforeImsak,
            prevMillis = prevMillis,
            nextMillis = nextMillis,
            qiblaBearingDegrees = qiblaBearing,
            dailyDua = dailyDua,
            nextAlert = nextAlert,
            nextAlertTriggerMillis = nextAlertMillis
        )
    }

    private fun findNextAlert(
        prefs: UserPreferences,
        todayTimes: DailyPrayerTimes,
        tomorrowTimes: DailyPrayerTimes,
        nowMillis: Long
    ): NextAlertSummary? = findNextAlertWithMillis(prefs, todayTimes, tomorrowTimes, nowMillis).first

    private fun findNextAlertWithMillis(
        prefs: UserPreferences,
        todayTimes: DailyPrayerTimes,
        tomorrowTimes: DailyPrayerTimes,
        nowMillis: Long
    ): Pair<NextAlertSummary?, Long> {
        val zone = resolveCityZoneId(prefs.selectedCity.timeZoneId)
        val candidate = findNextPrayerAlertCandidate(
            alertConfigs = prefs.alertConfigs,
            todayTimes = todayTimes,
            tomorrowTimes = tomorrowTimes,
            zone = zone,
            nowMillis = nowMillis,
            minLeadBufferMillis = 1_000L
        ) ?: return null to Long.MAX_VALUE
        val summary = NextAlertSummary(
            prayer = candidate.prayer,
            triggerTimeText = candidate.triggerZonedDateTime.format(TIME_FORMATTER),
            leadMinutes = candidate.leadMinutes
        )
        return summary to candidate.triggerMillis
    }

    private fun resolveDayTimes(
        monthDays: List<DailyPrayerTimes>,
        date: LocalDate,
        city: CityOption,
        method: CalculationMethod
    ): DailyPrayerTimes = monthDays.firstOrNull {
        it.year == date.year && it.month == date.monthValue && it.dayOfMonth == date.dayOfMonth
    } ?: AstronomicalPrayerCalculator.calculateDay(
        year = date.year,
        month = date.monthValue,
        day = date.dayOfMonth,
        latitude = city.latitude,
        longitude = city.longitude,
        locationLabel = city.name,
        timeZoneId = city.timeZoneId,
        method = method
    )

    companion object {
        private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    }
}

internal fun clampYearMonthToMinimum(
    year: Int,
    month: Int,
    minYear: Int,
    minMonth: Int
): Pair<Int, Int> {
    return if (year < minYear || (year == minYear && month < minMonth)) {
        minYear to minMonth
    } else {
        year to month
    }
}
