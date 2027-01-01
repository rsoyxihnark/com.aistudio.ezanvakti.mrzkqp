package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.VakitApplication
import com.example.domain.debugWarn
import com.example.domain.parseHhMmOrNull
import com.example.domain.resolveCityZoneId
import com.example.domain.vakitBackgroundScope
import com.example.localization.stringsFor
import com.example.model.AppLanguage
import com.example.model.DailyPrayerTimes
import com.example.model.NotificationSoundMode
import com.example.model.PrayerAlertConfig
import com.example.model.PrayerName
import com.example.widgets.VakitWidgetUpdater
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

internal data class ScheduledAlertCandidate(
    val triggerMillis: Long,
    val triggerZonedDateTime: ZonedDateTime,
    val prayer: PrayerName,
    val timeText: String,
    val leadMinutes: Int
)

internal fun findNextPrayerAlertCandidate(
    alertConfigs: Map<PrayerName, PrayerAlertConfig>,
    todayTimes: DailyPrayerTimes,
    tomorrowTimes: DailyPrayerTimes,
    zone: ZoneId,
    nowMillis: Long,
    minLeadBufferMillis: Long = 1_000L
): ScheduledAlertCandidate? {
    val baseDate = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    var best: ScheduledAlertCandidate? = null

    for (offset in 0L..1L) {
        val targetDate = baseDate.plusDays(offset)
        val dayTimes = if (offset == 0L) todayTimes else tomorrowTimes
        for (prayer in PrayerName.entries) {
            val cfg = alertConfigs[prayer] ?: continue
            if (!cfg.enabled) continue
            val hhmm = dayTimes.timeFor(prayer)
            val (hh, mm) = parseHhMmOrNull(hhmm) ?: continue
            val prayerZdt = targetDate.atTime(LocalTime.of(hh, mm)).atZone(zone)
            for (leadMins in cfg.leadMinutesSet) {
                val safeLead = leadMins.coerceIn(0, 120)
                val triggerZdt = prayerZdt.minusMinutes(safeLead.toLong())
                val triggerMillis = triggerZdt.toInstant().toEpochMilli()
                if (triggerMillis > nowMillis + minLeadBufferMillis && (best == null || triggerMillis < best.triggerMillis)) {
                    best = ScheduledAlertCandidate(
                        triggerMillis = triggerMillis,
                        triggerZonedDateTime = triggerZdt,
                        prayer = prayer,
                        timeText = hhmm,
                        leadMinutes = safeLead
                    )
                }
            }
        }
    }
    return best
}

object PrayerNotificationHelper {

    const val CHANNEL_ADHAN = "vakit_adhan_chime"
    const val CHANNEL_GENTLE = "vakit_gentle_tone"
    const val CHANNEL_SILENT = "vakit_silent"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val notifSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val adhanChannel = NotificationChannel(
            CHANNEL_ADHAN,
            context.getString(R.string.notification_channel_adhan_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_channel_adhan_desc)
            setSound(alarmSound, audioAttrs)
            enableVibration(true)
        }

        val gentleChannel = NotificationChannel(
            CHANNEL_GENTLE,
            context.getString(R.string.notification_channel_gentle_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notification_channel_gentle_desc)
            setSound(notifSound, audioAttrs)
            enableVibration(true)
        }

        val silentChannel = NotificationChannel(
            CHANNEL_SILENT,
            context.getString(R.string.notification_channel_silent_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notification_channel_silent_desc)
            setSound(null, null)
            enableVibration(false)
        }

        manager.createNotificationChannel(adhanChannel)
        manager.createNotificationChannel(gentleChannel)
        manager.createNotificationChannel(silentChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun showPrayerNotification(
        context: Context,
        prayer: PrayerName,
        timeText: String,
        cityName: String,
        leadMinutes: Int,
        language: AppLanguage,
        soundMode: NotificationSoundMode
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val strings = stringsFor(language)
        val prayerLabel = strings.prayerName(prayer)
        val title = if (leadMinutes == 15) {
            val endingName = when (prayer) {
                PrayerName.GUNES -> if (language == AppLanguage.TR) "Sabah Namazı" else "Fajr"
                PrayerName.IKINDI -> strings.prayerName(PrayerName.OGLE)
                PrayerName.AKSAM -> strings.prayerName(PrayerName.IKINDI)
                PrayerName.YATSI -> strings.prayerName(PrayerName.AKSAM)
                PrayerName.IMSAK -> strings.prayerName(PrayerName.YATSI)
                PrayerName.OGLE -> null
            }
            if (endingName != null) {
                if (language == AppLanguage.TR) "$endingName Bitiyor (15 dk)" else "$endingName Ending (15 min)"
            } else {
                if (language == AppLanguage.TR) "$prayerLabel Vaktine 15 Dakika" else "15 min until $prayerLabel"
            }
        } else if (leadMinutes > 0) {
            if (language == AppLanguage.TR) {
                "$prayerLabel Vaktine $leadMinutes Dakika"
            } else {
                "$leadMinutes min until $prayerLabel"
            }
        } else {
            if (language == AppLanguage.TR) {
                "$prayerLabel Vakti ($timeText)"
            } else {
                "$prayerLabel Time ($timeText)"
            }
        }

        val body = if (leadMinutes == 15) {
            val spokenLine = formatPrayerReminderSpeech(prayer, leadMinutes, language)
            if (spokenLine != null) "$cityName · $spokenLine"
            else if (language == AppLanguage.TR) "$cityName için $prayerLabel vakti: $timeText"
            else "$prayerLabel time in $cityName: $timeText"
        } else if (language == AppLanguage.TR) {
            "$cityName için $prayerLabel vakti: $timeText"
        } else {
            "$prayerLabel time in $cityName: $timeText"
        }

        val channelId = when (soundMode) {
            NotificationSoundMode.ADHAN_CHIME -> CHANNEL_ADHAN
            NotificationSoundMode.GENTLE_TONE -> CHANNEL_GENTLE
            NotificationSoundMode.SILENT -> CHANNEL_SILENT
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            prayer.index,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isSilent = soundMode == NotificationSoundMode.SILENT
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_vakit)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setColor(ContextCompat.getColor(context, R.color.vakit_notification_accent))
            .setPriority(if (isSilent) NotificationCompat.PRIORITY_LOW else NotificationCompat.PRIORITY_HIGH)
            .setSilent(isSilent)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        try {
            val notificationId = 1000 + prayer.index * 100 + leadMinutes.coerceIn(0, 99)
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
        }
    }
}

class PrayerAlarmScheduler(private val context: Context) {

    companion object {
        private const val REQUEST_CODE_NEXT_PRAYER = 4010
        const val EXTRA_PRAYER_INDEX = "extra_prayer_index"
        const val EXTRA_TIME_TEXT = "extra_time_text"
        const val EXTRA_CITY_NAME = "extra_city_name"
        const val EXTRA_LEAD_MINUTES = "extra_lead_minutes"
    }

    suspend fun scheduleNextAlarm(app: VakitApplication) {
        val prefs = app.container.settingsDataStore.preferencesFlow.first()
        val (today, tomorrow) = app.container.prayerTimesRepository.getTodayAndTomorrow(
            prefs.selectedCity,
            prefs.calculationMethod
        )

        val nowMillis = System.currentTimeMillis()
        val zone = resolveCityZoneId(prefs.selectedCity.timeZoneId)
        val next = findNextPrayerAlertCandidate(
            alertConfigs = prefs.alertConfigs,
            todayTimes = today,
            tomorrowTimes = tomorrow,
            zone = zone,
            nowMillis = nowMillis,
            minLeadBufferMillis = 5_000L
        )
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            if (next != null) {
                putExtra(EXTRA_PRAYER_INDEX, next.prayer.index)
                putExtra(EXTRA_TIME_TEXT, next.timeText)
                putExtra(EXTRA_CITY_NAME, prefs.selectedCity.name)
                putExtra(EXTRA_LEAD_MINUTES, next.leadMinutes)
            }
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_NEXT_PRAYER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.cancel(pendingIntent)
        if (next == null) return

        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (canExact) {
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.triggerMillis, pendingIntent)
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.triggerMillis, pendingIntent)
            }
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.triggerMillis, pendingIntent)
        }
    }
}

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prayerIdx = intent.getIntExtra(PrayerAlarmScheduler.EXTRA_PRAYER_INDEX, -1)
        if (prayerIdx < 0) return
        val prayer = PrayerName.fromIndex(prayerIdx)
        val timeText = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_TIME_TEXT) ?: ""
        val cityName = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_CITY_NAME) ?: ""
        val leadMinutes = intent.getIntExtra(PrayerAlarmScheduler.EXTRA_LEAD_MINUTES, 0)

        val pendingResult = goAsync()
        val finishCalled = java.util.concurrent.atomic.AtomicBoolean(false)
        fun safeFinish() {
            if (finishCalled.compareAndSet(false, true)) {
                pendingResult.finish()
            }
        }
        vakitBackgroundScope.launch {
            try {
                val app = context.applicationContext as? VakitApplication
                if (app == null) {
                    safeFinish()
                    return@launch
                }
                val prefs = app.container.settingsDataStore.preferencesFlow.first()
                PrayerNotificationHelper.showPrayerNotification(
                    context = context,
                    prayer = prayer,
                    timeText = timeText,
                    cityName = cityName,
                    leadMinutes = leadMinutes,
                    language = prefs.language,
                    soundMode = prefs.soundMode
                )
                app.container.alarmScheduler.scheduleNextAlarm(app)
                VakitWidgetUpdater.refreshAllWidgetsSync(context)

                val reminderSpeech = if (prefs.soundMode != NotificationSoundMode.SILENT) {
                    formatPrayerReminderSpeech(prayer, leadMinutes, prefs.language)
                } else {
                    null
                }
                if (reminderSpeech != null) {
                    HourlyTimeSpeaker.speakText(
                        appContext = context.applicationContext,
                        text = reminderSpeech,
                        language = prefs.language,
                        onComplete = { safeFinish() }
                    )
                } else {
                    safeFinish()
                }
            } catch (ce: CancellationException) {
                safeFinish()
                throw ce
            } catch (e: Exception) {
                debugWarn("PrayerAlarmReceiver", "Alarm handling failed", e)
                safeFinish()
            }
        }
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED &&
            action != Intent.ACTION_DATE_CHANGED
        ) return
        val pendingResult = goAsync()
        vakitBackgroundScope.launch {
            try {
                val app = context.applicationContext as? VakitApplication ?: return@launch
                app.container.alarmScheduler.scheduleNextAlarm(app)
                HourlyTimeChimeScheduler.scheduleIfEnabled(app)
                VakitWidgetUpdater.refreshAllWidgetsSync(context)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                debugWarn("BootCompletedReceiver", "Reschedule failed on $action", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
