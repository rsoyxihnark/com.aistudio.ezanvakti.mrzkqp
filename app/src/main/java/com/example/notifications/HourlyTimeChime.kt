package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.VakitApplication
import com.example.domain.debugWarn
import com.example.domain.vakitBackgroundScope
import com.example.model.AppLanguage
import com.example.model.PrayerName
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

private fun turkishNumber(value: Int): String {
    val units = arrayOf("", "bir", "iki", "üç", "dört", "beş", "altı", "yedi", "sekiz", "dokuz")
    val tens = arrayOf("", "on", "yirmi", "otuz", "kırk", "elli")
    return when {
        value <= 0 -> "sıfır"
        value < 10 -> units[value]
        else -> {
            val t = tens[value / 10]
            val u = units[value % 10]
            if (u.isEmpty()) t else "$t $u"
        }
    }
}

internal fun formatSpokenTime(hour24: Int, minute: Int, language: AppLanguage): String {
    val h = hour24.coerceIn(0, 23)
    val m = minute.coerceIn(0, 59)
    return when (language) {
        AppLanguage.TR -> {
            val hWord = turkishNumber(h)
            when {
                h == 0 && m == 0 -> "İyi geceler efendim, saat gece yarısı"
                h == 9 || h == 10 -> when {
                    m == 0 -> "Günaydın efendim, saat $hWord"
                    m < 10 -> "Günaydın efendim, saat $hWord sıfır ${turkishNumber(m)}"
                    else -> "Günaydın efendim, saat $hWord ${turkishNumber(m)}"
                }
                m == 0 -> "Efendim, saat $hWord"
                m < 10 -> "Efendim, saat $hWord sıfır ${turkishNumber(m)}"
                else -> "Efendim, saat $hWord ${turkishNumber(m)}"
            }
        }
        AppLanguage.EN -> {
            val hour12 = when {
                h == 0 -> 12
                h > 12 -> h - 12
                else -> h
            }
            val period = if (h < 12) "AM" else "PM"
            when {
                h == 0 && m == 0 -> "Good night, it is 12 midnight"
                h == 12 && m == 0 -> "It is 12 noon"
                h == 9 || h == 10 -> when {
                    m == 0 -> "Good morning, it is $hour12 o'clock $period"
                    m < 10 -> "Good morning, it is $hour12 oh $m $period"
                    else -> "Good morning, it is $hour12 $m $period"
                }
                m == 0 -> "It is $hour12 o'clock $period"
                m < 10 -> "It is $hour12 oh $m $period"
                else -> "It is $hour12 $m $period"
            }
        }
    }
}

internal fun formatPrayerReminderSpeech(
    prayer: PrayerName,
    leadMinutes: Int,
    language: AppLanguage
): String? {
    if (leadMinutes != 15) return null
    return when (language) {
        AppLanguage.TR -> when (prayer) {
            PrayerName.GUNES -> "Sabah namazı için son 15 dakika kaldı efendim."
            PrayerName.OGLE -> "Öğle vaktine 15 dakika kaldı efendim."
            PrayerName.IKINDI -> "Öğle namazı için son 15 dakika kaldı efendim."
            PrayerName.AKSAM -> "İkindi namazı için son 15 dakika kaldı efendim."
            PrayerName.YATSI -> "Akşam namazı için son 15 dakika kaldı efendim."
            PrayerName.IMSAK -> "Yatsı namazı için son 15 dakika kaldı efendim."
        }
        AppLanguage.EN -> when (prayer) {
            PrayerName.GUNES -> "15 minutes remaining for Fajr prayer."
            PrayerName.OGLE -> "15 minutes until Dhuhr prayer."
            PrayerName.IKINDI -> "15 minutes remaining for Dhuhr prayer."
            PrayerName.AKSAM -> "15 minutes remaining for Asr prayer."
            PrayerName.YATSI -> "15 minutes remaining for Maghrib prayer."
            PrayerName.IMSAK -> "15 minutes remaining for Isha prayer."
        }
    }
}

internal fun isHourlyChimeAllowed(hour24: Int): Boolean =
    hour24 == 0 || hour24 in 9..23

internal fun effectiveHourlyChimeTime(now: LocalTime): LocalTime = when {
    now.minute >= 55 -> now.plusHours(1).withMinute(0).withSecond(0).withNano(0)
    now.minute <= 5 -> now.withMinute(0).withSecond(0).withNano(0)
    else -> now
}

internal fun nextTopOfHourMillis(nowMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
    val next = Instant.ofEpochMilli(nowMillis)
        .atZone(zone)
        .plusHours(1)
        .withMinute(0)
        .withSecond(0)
        .withNano(0)
    val adjusted = if (isHourlyChimeAllowed(next.hour)) {
        next
    } else {
        next.withHour(9)
    }
    return adjusted.toInstant().toEpochMilli()
}

object HourlyTimeSpeaker {

    private val mainHandler = Handler(Looper.getMainLooper())

    fun speakCurrentTime(
        context: Context,
        language: AppLanguage,
        time: LocalTime = LocalTime.now(),
        onComplete: () -> Unit = {}
    ) {
        val phrase = formatSpokenTime(time.hour, time.minute, language)
        speakText(context.applicationContext, phrase, language, onComplete)
    }

    fun speakText(
        appContext: Context,
        text: String,
        language: AppLanguage,
        onComplete: () -> Unit = {}
    ) {
        val finished = AtomicBoolean(false)
        var ttsRef: TextToSpeech? = null
        lateinit var timeoutRunnable: Runnable

        fun finish() {
            if (!finished.compareAndSet(false, true)) return
            mainHandler.removeCallbacks(timeoutRunnable)
            mainHandler.post {
                try {
                    ttsRef?.stop()
                    ttsRef?.shutdown()
                } catch (_: Exception) {
                }
                ttsRef = null
                onComplete()
            }
        }

        timeoutRunnable = Runnable { finish() }
        mainHandler.postDelayed(timeoutRunnable, 8_000L)

        mainHandler.post {
            try {
                ttsRef = TextToSpeech(appContext) { status ->
                    val tts = ttsRef
                    if (status != TextToSpeech.SUCCESS || tts == null || finished.get()) {
                        finish()
                        return@TextToSpeech
                    }
                    try {
                        val preferred = if (language == AppLanguage.TR) {
                            Locale.forLanguageTag("tr-TR")
                        } else {
                            Locale.US
                        }
                        val fallback = if (language == AppLanguage.TR) {
                            Locale.forLanguageTag("tr")
                        } else {
                            Locale.ENGLISH
                        }
                        val availability = tts.isLanguageAvailable(preferred)
                        when {
                            availability >= TextToSpeech.LANG_AVAILABLE -> tts.language = preferred
                            tts.isLanguageAvailable(fallback) >= TextToSpeech.LANG_AVAILABLE -> tts.language = fallback
                        }
                        val targetLangCode = if (language == AppLanguage.TR) "tr" else "en"
                        runCatching {
                            val bestVoice = tts.voices
                                ?.asSequence()
                                ?.filter {
                                    it.locale?.language.equals(targetLangCode, ignoreCase = true) &&
                                        !it.isNetworkConnectionRequired &&
                                        it.quality >= Voice.QUALITY_NORMAL
                                }
                                ?.sortedWith(
                                    compareByDescending<Voice> { it.quality }
                                        .thenBy { it.latency }
                                )
                                ?.firstOrNull()
                            if (bestVoice != null && bestVoice.quality >= Voice.QUALITY_HIGH) {
                                tts.voice = bestVoice
                            }
                        }
                        tts.setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                        tts.setSpeechRate(0.88f)
                        tts.setPitch(0.95f)
                        val utteranceId = "vakit_hourly_chime_${System.currentTimeMillis()}"
                        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(id: String?) = Unit
                            override fun onDone(id: String?) = finish()
                            @Deprecated("Deprecated in Java")
                            override fun onError(id: String?) = finish()
                            override fun onError(id: String?, errorCode: Int) = finish()
                        })
                        val result = tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
                        if (result != TextToSpeech.SUCCESS) {
                            finish()
                        }
                    } catch (e: Exception) {
                        debugWarn("HourlyTimeSpeaker", "TTS playback failed", e)
                        finish()
                    }
                }
            } catch (e: Exception) {
                debugWarn("HourlyTimeSpeaker", "TTS init failed", e)
                finish()
            }
        }
    }
}

object HourlyTimeChimeScheduler {

    private const val REQUEST_CODE_HOURLY_CHIME = 4050

    suspend fun scheduleIfEnabled(app: VakitApplication) {
        val prefs = app.container.settingsDataStore.preferencesFlow.first()
        if (prefs.hourlyTimeAnnouncementEnabled) {
            scheduleNext(app)
        } else {
            cancel(app)
        }
    }

    fun scheduleNext(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildPendingIntent(context)
        alarmManager.cancel(pendingIntent)

        val triggerMillis = nextTopOfHourMillis(System.currentTimeMillis())
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (canExact) {
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
            }
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
        }
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildPendingIntent(context))
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, HourlyTimeChimeReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_HOURLY_CHIME,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class HourlyTimeChimeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val finishCalled = AtomicBoolean(false)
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
                if (!prefs.hourlyTimeAnnouncementEnabled) {
                    HourlyTimeChimeScheduler.cancel(context)
                    safeFinish()
                    return@launch
                }
                HourlyTimeChimeScheduler.scheduleNext(context)
                val chimeTime = effectiveHourlyChimeTime(LocalTime.now())
                if (!isHourlyChimeAllowed(chimeTime.hour)) {
                    safeFinish()
                    return@launch
                }
                HourlyTimeSpeaker.speakCurrentTime(
                    context = context,
                    language = prefs.language,
                    time = chimeTime,
                    onComplete = { safeFinish() }
                )
            } catch (ce: CancellationException) {
                safeFinish()
                throw ce
            } catch (e: Exception) {
                debugWarn("HourlyTimeChimeReceiver", "Hourly announcement failed", e)
                safeFinish()
            }
        }
    }
}
