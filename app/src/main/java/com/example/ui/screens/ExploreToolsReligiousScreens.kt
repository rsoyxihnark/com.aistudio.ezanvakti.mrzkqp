package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.WorshipTrackerState
import com.example.domain.IslamicContentCatalog
import com.example.domain.parseHhMmOrNull
import com.example.localization.LocalAppStrings
import com.example.model.AppLanguage
import com.example.model.DailyPrayerTimes
import com.example.ui.components.IslamicStarOrnament
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldLight
import com.example.ui.theme.RamadanGradientStart

@Composable
fun ReligiousDaysView(
    timeZoneId: String? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isTr = strings.language == AppLanguage.TR
    val lifecycleOwner = LocalLifecycleOwner.current
    var todayKey by remember(timeZoneId) {
        mutableLongStateOf(
            runCatching {
                val zone = if (timeZoneId.isNullOrBlank()) java.time.ZoneId.systemDefault() else java.time.ZoneId.of(timeZoneId)
                java.time.LocalDate.now(zone).toEpochDay()
            }.getOrDefault(java.time.LocalDate.now().toEpochDay())
        )
    }
    DisposableEffect(lifecycleOwner, timeZoneId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                todayKey = runCatching {
                    val zone = if (timeZoneId.isNullOrBlank()) java.time.ZoneId.systemDefault() else java.time.ZoneId.of(timeZoneId)
                    java.time.LocalDate.now(zone).toEpochDay()
                }.getOrDefault(java.time.LocalDate.now().toEpochDay())
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val events = remember(strings.language, timeZoneId, todayKey) {
        IslamicContentCatalog.upcomingReligiousDays(strings, timeZoneId)
    }
    val nextEvent = events.firstOrNull()
    val remainingEvents = if (events.size > 1) events.drop(1) else emptyList()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        if (nextEvent != null) {
            item(key = "next_holy_day_hero") {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(EmeraldDark, EmeraldPrimary)))
                    ) {
                        IslamicStarOrnament(
                            color = GoldLight.copy(alpha = 0.14f),
                            modifier = Modifier
                                .size(110.dp)
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isTr) "En Yakın Mübarek Gün" else "Next Holy Day",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = GoldLight
                                )
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (nextEvent.daysRemaining == 0) BurnishedGold else BurnishedGold.copy(alpha = 0.28f),
                                    border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.6f))
                                ) {
                                    val badge = when {
                                        nextEvent.daysRemaining == 0 -> strings.todayBadge
                                        isTr -> "${nextEvent.daysRemaining} gün kaldı"
                                        else -> "${nextEvent.daysRemaining} days left"
                                    }
                                    Text(
                                        text = badge,
                                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = if (nextEvent.daysRemaining == 0) Color.White else GoldLight,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (isTr) nextEvent.titleTr else nextEvent.titleEn,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${nextEvent.gregorianDateText} · ${nextEvent.hijriLabel}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }
                }
            }
        }

        items(remainingEvents, key = { it.id }) { ev ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.tertiaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Event,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isTr) ev.titleTr else ev.titleEn,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${ev.gregorianDateText} · ${ev.hijriLabel}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (ev.daysRemaining <= 7) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer
                    ) {
                        val badge = when {
                            ev.daysRemaining == 0 -> strings.todayBadge
                            isTr -> "${ev.daysRemaining} gün"
                            else -> "${ev.daysRemaining}d"
                        }
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = if (ev.daysRemaining <= 7) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FridayModeView(
    tracker: WorshipTrackerState,
    fridayKey: String?,
    onToggleTask: (String, String) -> Unit,
    onOpenSalavatZikir: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val haptics = LocalHapticFeedback.current
    val isTr = strings.language == AppLanguage.TR
    if (fridayKey == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = if (isTr) "Cuma vakti şu an aktif değil" else "Jumu'ah time is not active",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isTr) {
                            "Cuma duyurusu ve sünnet listesi perşembe akşam ezanından cuma akşam ezanına kadar açıktır."
                        } else {
                            "The Jumu'ah greeting and checklist are active from Thursday Maghrib until Friday Maghrib."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        return
    }
    val completed = if (tracker.fridayDateKey == fridayKey) tracker.fridayChecklistIds else emptySet()

    val sunnahTasks = remember(isTr) {
        listOf(
            "kehf" to (if (isTr) "Kehf Suresi oku" else "Read Surah Al-Kahf"),
            "gusul" to (if (isTr) "Gusül abdesti al & temiz giyin" else "Take Ghusl & wear clean attire"),
            "salavat" to (if (isTr) "Salavat-ı Şerife getir" else "Send Salawat upon the Prophet"),
            "early" to (if (isTr) "Cuma namazına erken git" else "Arrive early for Jumu'ah prayer"),
            "dua" to (if (isTr) "İcabet saatinde dua et" else "Make Dua during the blessed hour")
        )
    }

    val animatedProgress by animateFloatAsState(
        targetValue = completed.size / sunnahTasks.size.toFloat(),
        label = "friday_sunnah_progress"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(EmeraldDark, EmeraldPrimary)))
            ) {
                IslamicStarOrnament(
                    color = GoldLight.copy(alpha = 0.14f),
                    modifier = Modifier
                        .size(100.dp)
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                )
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isTr) "Cuma Sünnetleri" else "Jumu'ah Checklist",
                            style = MaterialTheme.typography.headlineMedium,
                            color = GoldLight,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "${completed.size}/${sunnahTasks.size}",
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = GoldLight,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isTr) "Kehf'i oku, salavatı artır, sünnetlere hazırlan." else "Recite Al-Kahf, increase Salawat, prepare for Jumu'ah.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        color = GoldLight,
                        trackColor = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        sunnahTasks.forEach { (id, title) ->
            val checked = completed.contains(id)
            val rowBg by animateColorAsState(
                targetValue = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface,
                animationSpec = tween(200),
                label = "friday_task_bg_$id"
            )
            val rowBorder by animateColorAsState(
                targetValue = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                animationSpec = tween(200),
                label = "friday_task_border_$id"
            )
            Surface(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleTask(fridayKey, id)
                },
                shape = RoundedCornerShape(16.dp),
                color = rowBg,
                border = BorderStroke(1.dp, rowBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { role = Role.Checkbox }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = checked, onCheckedChange = null)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Button(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenSalavatZikir()
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (isTr) "Salavat Zikirmatiğini Aç" else "Open Salawat Tasbih")
        }
    }
}

@Composable
fun RamadanModeView(
    todayTimes: DailyPrayerTimes?,
    tracker: WorshipTrackerState,
    onAdjustFasting: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isTr = strings.language == AppLanguage.TR
    val isRamadan = todayTimes?.hijriMonth == 9

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(RamadanGradientStart, EmeraldDark)))
            ) {
                IslamicStarOrnament(
                    color = GoldLight.copy(alpha = 0.14f),
                    modifier = Modifier
                        .size(104.dp)
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                )
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = if (isRamadan) {
                            if (isTr) "Ramazan-ı Şerif (${todayTimes.hijriDay}. Gün)" else "Ramadan Day ${todayTimes.hijriDay}"
                        } else {
                            if (isTr) "Ramazan & Sahur/İftar Rehberi" else "Ramadan & Fasting Companion"
                        },
                        style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                        color = GoldLight
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (todayTimes != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.25f)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(if (isTr) "Sahur (İmsak)" else "Suhoor (Fajr)", style = MaterialTheme.typography.labelMedium, color = GoldLight)
                                    Text(
                                        text = todayTimes.imsak,
                                        style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                                        color = Color.White
                                    )
                                }
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.25f)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(if (isTr) "İftar (Akşam)" else "Iftar (Maghrib)", style = MaterialTheme.typography.labelMedium, color = GoldLight)
                                    Text(
                                        text = todayTimes.aksam,
                                        style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                                        color = Color.White
                                    )
                                }
                            }
                        }
                        val fastingDuration = remember(todayTimes.imsak, todayTimes.aksam, isTr) {
                            val s = parseHhMmOrNull(todayTimes.imsak)?.let { it.first * 60 + it.second }
                            val e = parseHhMmOrNull(todayTimes.aksam)?.let { it.first * 60 + it.second }
                            if (s != null && e != null && e > s) {
                                val diff = e - s
                                val dh = diff / 60
                                val dm = diff % 60
                                if (isTr) "Oruç Süresi: ${dh}s ${dm}dk" else "Fasting Window: ${dh}h ${dm}m"
                            } else null
                        }
                        if (fastingDuration != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = GoldLight.copy(alpha = 0.18f),
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Text(
                                    text = fastingDuration,
                                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                    color = GoldLight,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        FastingDebtView(tracker = tracker, onAdjustFasting = onAdjustFasting)
    }
}
