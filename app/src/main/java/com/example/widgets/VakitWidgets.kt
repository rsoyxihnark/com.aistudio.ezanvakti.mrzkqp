package com.example.widgets

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.appwidget.AppWidgetProviderInfo
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.text.SpannableString
import android.text.Spanned
import android.text.style.StyleSpan
import android.util.TypedValue
import android.widget.RemoteViews
import com.example.BuildConfig
import com.example.MainActivity
import com.example.R
import com.example.VakitApplication
import com.example.data.local.UserPreferences
import com.example.domain.AstronomicalPrayerCalculator
import com.example.domain.cityLocalDate
import com.example.domain.debugWarn
import com.example.domain.parseHhMmOrNull
import com.example.domain.resolveCityZoneId
import com.example.domain.vakitBackgroundScope
import com.example.localization.AppStrings
import com.example.localization.stringsFor
import com.example.model.AppLanguage
import com.example.model.DailyPrayerTimes
import com.example.model.PrayerName
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalTime
import java.util.Locale

private const val COLOR_CURRENT_ORANGE = 0xFFFFA726.toInt()
private const val COLOR_ROW_NAME = 0xFFDCECE5.toInt()
private const val COLOR_ROW_TIME = 0xFFFFFFFF.toInt()
private const val WIDGET_PREVIEW_PREFS = "vakit_widget_previews"
private const val KEY_LAST_PREVIEW_VERSION = "last_preview_version"
private const val PREVIEW_LAYOUT_REVISION = 2

class VakitCompactWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        vakitBackgroundScope.launch {
            try {
                VakitWidgetUpdater.updateProvider(context, appWidgetManager, appWidgetIds, WidgetSize.SIZE_2X1)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                debugWarn("VakitWidget2x1", "Widget update failed", e)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle?
    ) {
        val pending = goAsync()
        vakitBackgroundScope.launch {
            try {
                VakitWidgetUpdater.updateProvider(context, appWidgetManager, intArrayOf(appWidgetId), WidgetSize.SIZE_2X1)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                debugWarn("VakitWidget2x1", "Widget resize update failed", e)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onDisabled(context: Context) {
        VakitWidgetUpdater.cancelRolloverIfNoWidgets(context)
    }
}

class VakitSquareWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        vakitBackgroundScope.launch {
            try {
                VakitWidgetUpdater.updateProvider(context, appWidgetManager, appWidgetIds, WidgetSize.SIZE_2X2)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                debugWarn("VakitWidget2x2", "Widget update failed", e)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle?
    ) {
        val pending = goAsync()
        vakitBackgroundScope.launch {
            try {
                VakitWidgetUpdater.updateProvider(context, appWidgetManager, intArrayOf(appWidgetId), WidgetSize.SIZE_2X2)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                debugWarn("VakitWidget2x2", "Widget resize update failed", e)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onDisabled(context: Context) {
        VakitWidgetUpdater.cancelRolloverIfNoWidgets(context)
    }
}

class VakitDailyWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        vakitBackgroundScope.launch {
            try {
                VakitWidgetUpdater.updateProvider(context, appWidgetManager, appWidgetIds, WidgetSize.SIZE_4X2)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                debugWarn("VakitWidget4x2", "Widget update failed", e)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle?
    ) {
        val pending = goAsync()
        vakitBackgroundScope.launch {
            try {
                VakitWidgetUpdater.updateProvider(context, appWidgetManager, intArrayOf(appWidgetId), WidgetSize.SIZE_4X2)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                debugWarn("VakitWidget4x2", "Widget resize update failed", e)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onDisabled(context: Context) {
        VakitWidgetUpdater.cancelRolloverIfNoWidgets(context)
    }
}

class VakitWidgetRolloverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pending = goAsync()
        vakitBackgroundScope.launch {
            try {
                VakitWidgetUpdater.refreshAllWidgetsSync(context)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                debugWarn("VakitWidgetRollover", "Rollover refresh failed", e)
            } finally {
                pending.finish()
            }
        }
    }
}

enum class WidgetSize {
    SIZE_2X1, SIZE_2X2, SIZE_4X2
}

object VakitWidgetUpdater {

    private const val REQUEST_CODE_WIDGET_ROLLOVER = 5201

    fun updateAllWidgets(context: Context) {
        vakitBackgroundScope.launch {
            try {
                refreshAllWidgetsSync(context)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                debugWarn("VakitWidgetUpdater", "Bulk widget refresh failed", e)
            }
        }
    }

    suspend fun publishWidgetPreviewsIfSupported(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        val prefsStore = context.getSharedPreferences(WIDGET_PREVIEW_PREFS, Context.MODE_PRIVATE)
        val previewVersion = BuildConfig.VERSION_CODE * 100 + PREVIEW_LAYOUT_REVISION
        if (prefsStore.getInt(KEY_LAST_PREVIEW_VERSION, -1) == previewVersion) return
        val manager = AppWidgetManager.getInstance(context) ?: return
        val payload = runCatching { loadWidgetPayload(context) }.getOrNull()
        val strings = stringsFor(payload?.prefs?.language ?: AppLanguage.TR)
        val ok2x1 = runCatching {
            val preview = buildStaticPreviewViews(context, WidgetSize.SIZE_2X1, strings, payload?.today, payload?.nextInfo, payload?.nowMillis)
            manager.setWidgetPreview(
                ComponentName(context, VakitCompactWidgetProvider::class.java),
                AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN,
                preview
            )
        }.getOrDefault(false)
        val ok2x2 = runCatching {
            val preview = buildStaticPreviewViews(context, WidgetSize.SIZE_2X2, strings, payload?.today, payload?.nextInfo, payload?.nowMillis)
            manager.setWidgetPreview(
                ComponentName(context, VakitSquareWidgetProvider::class.java),
                AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN,
                preview
            )
        }.getOrDefault(false)
        val ok4x2 = runCatching {
            val preview = buildStaticPreviewViews(context, WidgetSize.SIZE_4X2, strings, payload?.today, payload?.nextInfo, payload?.nowMillis)
            manager.setWidgetPreview(
                ComponentName(context, VakitDailyWidgetProvider::class.java),
                AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN,
                preview
            )
        }.getOrDefault(false)
        if (ok2x1 && ok2x2 && ok4x2) {
            prefsStore.edit().putInt(KEY_LAST_PREVIEW_VERSION, previewVersion).apply()
        }
    }

    private data class WidgetPayload(
        val prefs: UserPreferences,
        val today: DailyPrayerTimes,
        val nowMillis: Long,
        val nextInfo: NextWidgetInfo
    )

    internal suspend fun refreshAllWidgetsSync(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids2x1 = manager.getAppWidgetIds(ComponentName(context, VakitCompactWidgetProvider::class.java))
        val ids2x2 = manager.getAppWidgetIds(ComponentName(context, VakitSquareWidgetProvider::class.java))
        val ids4x2 = manager.getAppWidgetIds(ComponentName(context, VakitDailyWidgetProvider::class.java))

        if (ids2x1.isEmpty() && ids2x2.isEmpty() && ids4x2.isEmpty()) {
            cancelRolloverAlarm(context)
            return
        }

        val payload = loadWidgetPayload(context)
        if (ids2x1.isNotEmpty()) updateProvider(context, manager, ids2x1, WidgetSize.SIZE_2X1, payload, scheduleAlarm = false)
        if (ids2x2.isNotEmpty()) updateProvider(context, manager, ids2x2, WidgetSize.SIZE_2X2, payload, scheduleAlarm = false)
        if (ids4x2.isNotEmpty()) updateProvider(context, manager, ids4x2, WidgetSize.SIZE_4X2, payload, scheduleAlarm = false)
        val nextRollover = if (payload.nextInfo.targetMillis <= payload.nowMillis) {
            payload.nowMillis + 5_000L
        } else {
            payload.nextInfo.targetMillis + 1_000L
        }
        scheduleRolloverAlarm(context, nextRollover)
    }

    fun cancelRolloverIfNoWidgets(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val hasAny = manager.getAppWidgetIds(ComponentName(context, VakitCompactWidgetProvider::class.java)).isNotEmpty() ||
            manager.getAppWidgetIds(ComponentName(context, VakitSquareWidgetProvider::class.java)).isNotEmpty() ||
            manager.getAppWidgetIds(ComponentName(context, VakitDailyWidgetProvider::class.java)).isNotEmpty()
        if (!hasAny) {
            cancelRolloverAlarm(context)
        }
    }

    fun canRequestPinWidget(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val manager = context.getSystemService(AppWidgetManager::class.java) ?: return false
        return manager.isRequestPinAppWidgetSupported
    }

    fun requestPinWidget(
        context: Context,
        size: WidgetSize,
        todayTimes: DailyPrayerTimes? = null,
        timeZoneId: String? = null,
        language: AppLanguage = AppLanguage.TR
    ): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val manager = context.getSystemService(AppWidgetManager::class.java) ?: return false
        if (!manager.isRequestPinAppWidgetSupported) return false
        val providerClass = when (size) {
            WidgetSize.SIZE_2X1 -> VakitCompactWidgetProvider::class.java
            WidgetSize.SIZE_2X2 -> VakitSquareWidgetProvider::class.java
            WidgetSize.SIZE_4X2 -> VakitDailyWidgetProvider::class.java
        }
        val nowMillis = System.currentTimeMillis()
        val nextInfo = todayTimes?.let { computeNextWidgetInfo(it, it, nowMillis, timeZoneId) }
        val previewViews = buildStaticPreviewViews(
            context = context,
            size = size,
            strings = stringsFor(language),
            today = todayTimes,
            nextInfo = nextInfo,
            nowMillis = nowMillis
        )
        val extras = Bundle().apply {
            putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW, previewViews)
        }
        return runCatching {
            manager.requestPinAppWidget(ComponentName(context, providerClass), extras, null)
        }.getOrElse {
            runCatching {
                manager.requestPinAppWidget(ComponentName(context, providerClass), null, null)
            }.getOrDefault(false)
        }
    }

    private fun buildStaticPreviewViews(
        context: Context,
        size: WidgetSize,
        strings: AppStrings,
        today: DailyPrayerTimes?,
        nextInfo: NextWidgetInfo?,
        nowMillis: Long?
    ): RemoteViews {
        val isTr = strings.language == AppLanguage.TR
        val city = today?.locationLabel ?: "İstanbul"
        val nextPrayer = nextInfo?.nextPrayer ?: PrayerName.IMSAK
        val nextTime = nextInfo?.nextTimeText ?: "06:52"
        val currentPrayer = if (nextInfo != null) computeCurrentPrayer(nextInfo) else PrayerName.YATSI
        val nextLabel = if (isTr) dativePrayerNameTr(nextPrayer) else strings.prayerName(nextPrayer)
        val remainingText = if (nextInfo != null && nowMillis != null && nextInfo.targetMillis > nowMillis) {
            val totalSec = (nextInfo.targetMillis - nowMillis) / 1000L
            val h = totalSec / 3600L
            val m = (totalSec % 3600L) / 60L
            val s = totalSec % 60L
            String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
        } else {
            "04:12:08"
        }
        val shortRemaining = remainingText.take(5)

        return when (size) {
            WidgetSize.SIZE_2X1 -> RemoteViews(context.packageName, R.layout.widget_preview_2x1).apply {
                setTextViewText(R.id.widget_preview_2x1_label, strings.nextPrayerLabel)
                setTextViewText(R.id.widget_preview_2x1_prayer, strings.prayerName(nextPrayer))
                setTextViewText(R.id.widget_preview_2x1_countdown, shortRemaining)
                setTextViewText(R.id.widget_preview_2x1_time, nextTime)
            }
            WidgetSize.SIZE_2X2 -> RemoteViews(context.packageName, R.layout.widget_preview_2x2).apply {
                setTextViewText(R.id.widget_preview_2x2_city, city)
                setTextViewText(R.id.widget_preview_2x2_label, strings.nextPrayerLabel)
                setTextViewText(R.id.widget_preview_2x2_prayer, nextLabel)
                setTextViewText(R.id.widget_preview_2x2_countdown, remainingText)
                setTextViewText(R.id.widget_preview_2x2_time, nextTime)
            }
            WidgetSize.SIZE_4X2 -> RemoteViews(context.packageName, R.layout.widget_preview_4x2).apply {
                val dateLabel = if (today != null) {
                    "${today.dayOfMonth} ${strings.gregorianMonthName(today.month)} ${strings.weekdayFull(today.weekdayIndex)}"
                } else {
                    if (isTr) "26 Aralık Cumartesi" else "26 Dec Saturday"
                }
                setTextViewText(R.id.widget_preview_4x2_date, dateLabel)
                setTextViewText(R.id.widget_preview_4x2_city, city)
                setTextViewText(R.id.widget_preview_4x2_next_label, nextLabel)
                setTextViewText(R.id.widget_preview_4x2_countdown, remainingText)

                val nameIds = intArrayOf(
                    R.id.widget_preview_row_name_0, R.id.widget_preview_row_name_1, R.id.widget_preview_row_name_2,
                    R.id.widget_preview_row_name_3, R.id.widget_preview_row_name_4, R.id.widget_preview_row_name_5
                )
                val timeIds = intArrayOf(
                    R.id.widget_preview_row_time_0, R.id.widget_preview_row_time_1, R.id.widget_preview_row_time_2,
                    R.id.widget_preview_row_time_3, R.id.widget_preview_row_time_4, R.id.widget_preview_row_time_5
                )
                val fallbackTimes = listOf("06:52", "08:20", "13:17", "15:43", "18:04", "19:27")
                PrayerName.entries.forEachIndexed { idx, p ->
                    val isCurrent = p == currentPrayer
                    val pName = strings.prayerName(p)
                    val pTime = today?.timeFor(p) ?: fallbackTimes[idx]
                    setTextViewText(nameIds[idx], if (isCurrent) boldText(pName) else pName)
                    setTextViewText(timeIds[idx], if (isCurrent) boldText(pTime) else pTime)
                    setTextColor(nameIds[idx], if (isCurrent) COLOR_CURRENT_ORANGE else COLOR_ROW_NAME)
                    setTextColor(timeIds[idx], if (isCurrent) COLOR_CURRENT_ORANGE else COLOR_ROW_TIME)
                }
            }
        }
    }

    private fun boldText(value: String): SpannableString = SpannableString(value).apply {
        setSpan(StyleSpan(Typeface.BOLD), 0, value.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }

    private suspend fun loadWidgetPayload(context: Context): WidgetPayload {
        val app = context.applicationContext as? VakitApplication
        val prefs = app?.container?.settingsDataStore?.preferencesFlow?.first() ?: UserPreferences()
        val (today, tomorrow) = if (app != null) {
            app.container.prayerTimesRepository.getTodayAndTomorrow(prefs.selectedCity, prefs.calculationMethod)
        } else {
            val todayDate = cityLocalDate(prefs.selectedCity.timeZoneId)
            val tomorrowDate = todayDate.plusDays(1)
            val t1 = AstronomicalPrayerCalculator.calculateDay(
                year = todayDate.year,
                month = todayDate.monthValue,
                day = todayDate.dayOfMonth,
                latitude = prefs.selectedCity.latitude,
                longitude = prefs.selectedCity.longitude,
                locationLabel = prefs.selectedCity.name,
                timeZoneId = prefs.selectedCity.timeZoneId,
                method = prefs.calculationMethod
            )
            val t2 = AstronomicalPrayerCalculator.calculateDay(
                year = tomorrowDate.year,
                month = tomorrowDate.monthValue,
                day = tomorrowDate.dayOfMonth,
                latitude = prefs.selectedCity.latitude,
                longitude = prefs.selectedCity.longitude,
                locationLabel = prefs.selectedCity.name,
                timeZoneId = prefs.selectedCity.timeZoneId,
                method = prefs.calculationMethod
            )
            t1 to t2
        }
        val nowMillis = System.currentTimeMillis()
        return WidgetPayload(
            prefs = prefs,
            today = today,
            nowMillis = nowMillis,
            nextInfo = computeNextWidgetInfo(today, tomorrow, nowMillis, prefs.selectedCity.timeZoneId)
        )
    }

    internal suspend fun updateProvider(
        context: Context,
        manager: AppWidgetManager,
        widgetIds: IntArray,
        size: WidgetSize
    ) {
        if (widgetIds.isEmpty()) return
        updateProvider(context, manager, widgetIds, size, loadWidgetPayload(context), scheduleAlarm = true)
    }

    private fun updateProvider(
        context: Context,
        manager: AppWidgetManager,
        widgetIds: IntArray,
        size: WidgetSize,
        payload: WidgetPayload,
        scheduleAlarm: Boolean
    ) {
        if (widgetIds.isEmpty()) return
        val prefs = payload.prefs
        val today = payload.today
        val nextInfo = payload.nextInfo
        val currentPrayer = computeCurrentPrayer(nextInfo)
        val strings = stringsFor(prefs.language)
        val nextPrayerTitle = strings.prayerName(nextInfo.nextPrayer)
        val nextDativeTitle = if (prefs.language == AppLanguage.TR) {
            dativePrayerNameTr(nextInfo.nextPrayer)
        } else {
            nextPrayerTitle
        }
        val isOverdue = nextInfo.targetMillis <= payload.nowMillis
        val remainingMillis = (nextInfo.targetMillis - payload.nowMillis).coerceAtLeast(1_000L)
        val elapsedBase = SystemClock.elapsedRealtime() + remainingMillis

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val launchPi = PendingIntent.getActivity(
            context,
            size.ordinal + 5100,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        fun RemoteViews.bindCountdown(viewId: Int) {
            if (isOverdue) {
                setChronometer(viewId, SystemClock.elapsedRealtime(), "00:00", false)
            } else {
                setChronometer(viewId, elapsedBase, "%s", true)
                setChronometerCountDown(viewId, true)
            }
        }

        widgetIds.forEach { widgetId ->
            val options = runCatching { manager.getAppWidgetOptions(widgetId) }.getOrNull()
            val minWidthDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
            val views = when (size) {
                WidgetSize.SIZE_2X1 -> RemoteViews(context.packageName, R.layout.widget_vakit_2x1).apply {
                    setOnClickPendingIntent(R.id.widget_root_2x1, launchPi)
                    setTextViewText(R.id.widget_2x1_label, strings.nextPrayerLabel)
                    setTextViewText(R.id.widget_2x1_prayer, nextPrayerTitle)
                    setTextViewText(R.id.widget_2x1_time, nextInfo.nextTimeText)
                    bindCountdown(R.id.widget_2x1_countdown)
                }
                WidgetSize.SIZE_2X2 -> RemoteViews(context.packageName, R.layout.widget_vakit_2x2).apply {
                    setOnClickPendingIntent(R.id.widget_root_2x2, launchPi)
                    setTextViewText(R.id.widget_2x2_city, prefs.selectedCity.name)
                    setTextViewText(R.id.widget_2x2_label, strings.nextPrayerLabel)
                    setTextViewText(R.id.widget_2x2_prayer, nextDativeTitle)
                    setTextViewText(R.id.widget_2x2_time, nextInfo.nextTimeText)
                    bindCountdown(R.id.widget_2x2_countdown)
                    val countdownSp = if (minWidthDp in 1..120) 18f else if (minWidthDp >= 200) 26f else 22f
                    setTextViewTextSize(R.id.widget_2x2_countdown, TypedValue.COMPLEX_UNIT_SP, countdownSp)
                }
                WidgetSize.SIZE_4X2 -> RemoteViews(context.packageName, R.layout.widget_vakit_4x2).apply {
                    setOnClickPendingIntent(R.id.widget_root_4x2, launchPi)
                    setTextViewText(
                        R.id.widget_4x2_date,
                        "${today.dayOfMonth} ${strings.gregorianMonthName(today.month)} ${strings.weekdayFull(today.weekdayIndex)}"
                    )
                    setTextViewText(R.id.widget_4x2_city, prefs.selectedCity.name)
                    setTextViewText(R.id.widget_4x2_next_label, nextDativeTitle)
                    bindCountdown(R.id.widget_4x2_countdown)

                    val isNarrow = minWidthDp in 1..195
                    val isWide = minWidthDp >= 275
                    val dateSp = when { isNarrow -> 11.5f; isWide -> 13.5f; else -> 12.5f }
                    val citySp = when { isNarrow -> 10.5f; isWide -> 12f; else -> 11f }
                    val nextSp = when { isNarrow -> 12f; isWide -> 14f; else -> 13f }
                    val countdownSp = when { isNarrow -> 16.5f; isWide -> 22f; else -> 20f }
                    val rowSp = when { isNarrow -> 11f; isWide -> 13f; else -> 12f }

                    setTextViewTextSize(R.id.widget_4x2_date, TypedValue.COMPLEX_UNIT_SP, dateSp)
                    setTextViewTextSize(R.id.widget_4x2_city, TypedValue.COMPLEX_UNIT_SP, citySp)
                    setTextViewTextSize(R.id.widget_4x2_next_label, TypedValue.COMPLEX_UNIT_SP, nextSp)
                    setTextViewTextSize(R.id.widget_4x2_countdown, TypedValue.COMPLEX_UNIT_SP, countdownSp)

                    val nameIds = intArrayOf(
                        R.id.widget_row_name_0, R.id.widget_row_name_1, R.id.widget_row_name_2,
                        R.id.widget_row_name_3, R.id.widget_row_name_4, R.id.widget_row_name_5
                    )
                    val timeIds = intArrayOf(
                        R.id.widget_row_time_0, R.id.widget_row_time_1, R.id.widget_row_time_2,
                        R.id.widget_row_time_3, R.id.widget_row_time_4, R.id.widget_row_time_5
                    )
                    PrayerName.entries.forEachIndexed { idx, p ->
                        val isCurrent = p == currentPrayer
                        val pName = strings.prayerName(p)
                        val pTime = today.timeFor(p)
                        setTextViewText(nameIds[idx], if (isCurrent) boldText(pName) else pName)
                        setTextViewText(timeIds[idx], if (isCurrent) boldText(pTime) else pTime)
                        setTextColor(nameIds[idx], if (isCurrent) COLOR_CURRENT_ORANGE else COLOR_ROW_NAME)
                        setTextColor(timeIds[idx], if (isCurrent) COLOR_CURRENT_ORANGE else COLOR_ROW_TIME)
                        setTextViewTextSize(nameIds[idx], TypedValue.COMPLEX_UNIT_SP, rowSp)
                        setTextViewTextSize(timeIds[idx], TypedValue.COMPLEX_UNIT_SP, rowSp)
                    }
                }
            }
            manager.updateAppWidget(widgetId, views)
        }

        if (scheduleAlarm) {
            val nextRollover = if (isOverdue) payload.nowMillis + 5_000L else nextInfo.targetMillis + 1_000L
            scheduleRolloverAlarm(context, nextRollover)
        }
    }

    private fun scheduleRolloverAlarm(context: Context, triggerAtMillis: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = rolloverPendingIntent(context)
        alarmManager.cancel(pi)
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (canExact) {
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    private fun cancelRolloverAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(rolloverPendingIntent(context))
    }

    private fun rolloverPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, VakitWidgetRolloverReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_WIDGET_ROLLOVER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun dativePrayerNameTr(prayer: PrayerName): String = when (prayer) {
        PrayerName.IMSAK -> "İmsağa"
        PrayerName.GUNES -> "Güneşe"
        PrayerName.OGLE -> "Öğleye"
        PrayerName.IKINDI -> "İkindiye"
        PrayerName.AKSAM -> "Akşama"
        PrayerName.YATSI -> "Yatsıya"
    }
}

internal data class NextWidgetInfo(
    val nextPrayer: PrayerName,
    val nextTimeText: String,
    val targetMillis: Long,
    val isTomorrowNext: Boolean
)

internal fun computeCurrentPrayer(nextInfo: NextWidgetInfo): PrayerName {
    return if (nextInfo.isTomorrowNext || nextInfo.nextPrayer == PrayerName.IMSAK) {
        PrayerName.YATSI
    } else {
        PrayerName.entries[nextInfo.nextPrayer.ordinal - 1]
    }
}

internal fun computeNextWidgetInfo(
    today: DailyPrayerTimes,
    tomorrow: DailyPrayerTimes,
    nowMillis: Long,
    timeZoneId: String? = null
): NextWidgetInfo {
    val zone = resolveCityZoneId(timeZoneId)
    val baseDate = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()

    fun millisForOrNull(hhmm: String, dayOffset: Long): Long? {
        val (hh, mm) = parseHhMmOrNull(hhmm) ?: return null
        return baseDate.plusDays(dayOffset)
            .atTime(LocalTime.of(hh, mm))
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
    }

    for (prayer in PrayerName.entries) {
        val timeText = today.timeFor(prayer)
        val targetMillis = millisForOrNull(timeText, 0L) ?: continue
        if (targetMillis > nowMillis) {
            return NextWidgetInfo(
                nextPrayer = prayer,
                nextTimeText = timeText,
                targetMillis = targetMillis,
                isTomorrowNext = false
            )
        }
    }
    val tomorrowTarget = millisForOrNull(tomorrow.imsak, 1L) ?: (nowMillis + 3_600_000L)
    return NextWidgetInfo(
        nextPrayer = PrayerName.IMSAK,
        nextTimeText = tomorrow.imsak,
        targetMillis = tomorrowTarget,
        isTomorrowNext = true
    )
}
