package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.cityLocalTime
import com.example.domain.parseHhMmOrNull
import com.example.domain.sharePlainText
import com.example.localization.LocalAppStrings
import com.example.model.AppLanguage
import com.example.model.DailyPrayerTimes
import com.example.model.PrayerName
import com.example.ui.components.IslamicStarOrnament
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GreetingNightBottom
import com.example.ui.theme.GreetingNightTop
import com.example.ui.theme.GreetingPlumBottom
import com.example.ui.theme.GreetingPlumTop
import com.example.ui.theme.WidgetPreviewFrame
import com.example.ui.theme.WidgetPreviewInnerSurface
import com.example.ui.theme.WidgetPreviewSurface
import com.example.ui.theme.WidgetPreviewTextCity
import com.example.ui.theme.WidgetCurrentPrayerOrange
import com.example.ui.theme.WidgetPreviewTextCityAlt
import com.example.ui.theme.WidgetPreviewTextMuted
import com.example.ui.theme.WidgetPreviewTextPrimary
import com.example.ui.theme.WidgetPreviewTextSoft
import com.example.ui.theme.WidgetPreviewTextSubtle
import com.example.widgets.VakitWidgetUpdater
import com.example.widgets.WidgetSize
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun GreetingCardsView(modifier: Modifier = Modifier) {
    val isTr = LocalAppStrings.current.language == AppLanguage.TR
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val templates = remember(isTr) {
        if (isTr) listOf(
            "Hayırlı Cumalar" to "Gönlünüz huzurla, eviniz bereketle dolsun. Cumanız mübarek olsun.",
            "Hayırlı Kandiller" to "Bu mübarek gecede edilen tüm duaların kabul olması dileğiyle. Kandiliniz mübarek olsun.",
            "Hayırlı Ramazanlar" to "Rahmet ve mağfiret ayı Ramazan-ı Şerif'in kalplerimize esenlik getirmesini dilerim.",
            "Bayram Tebriği" to "Sevdiklerinizle sağlık ve huzur dolu nice güzel bayramlara. Bayramınız mübarek olsun."
        ) else listOf(
            "Jumu'ah Mubarak" to "May your Friday be filled with peace, light, and countless blessings.",
            "Blessed Night" to "May this sacred night bring tranquility, forgiveness, and answered prayers.",
            "Ramadan Mubarak" to "Wishing you and your family a blessed month of mercy, reflection, and peace.",
            "Eid Mubarak" to "May the joy and blessings of Eid fill your home and heart."
        )
    }
    var selectedIdx by rememberSaveable { mutableIntStateOf(0) }
    var styleIdx by rememberSaveable { mutableIntStateOf(0) }
    val active = templates[selectedIdx.coerceIn(0, templates.lastIndex)]
    val cardThemes = remember(isTr) {
        listOf(
            Triple(if (isTr) "Zümrüt" else "Emerald", EmeraldDark, EmeraldPrimary),
            Triple(if (isTr) "Gece" else "Night", GreetingNightTop, GreetingNightBottom),
            Triple(if (isTr) "Mürdüm" else "Plum", GreetingPlumTop, GreetingPlumBottom)
        )
    }
    val (_, topCol, bottomCol) = cardThemes[styleIdx.coerceIn(0, cardThemes.lastIndex)]
    val animatedTopCol by animateColorAsState(
        targetValue = topCol,
        animationSpec = tween(280),
        label = "greeting_top_color"
    )
    val animatedBottomCol by animateColorAsState(
        targetValue = bottomCol,
        animationSpec = tween(280),
        label = "greeting_bottom_color"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            templates.forEachIndexed { idx, (title, _) ->
                FilterChip(
                    selected = selectedIdx == idx,
                    onClick = {
                        if (selectedIdx != idx) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedIdx = idx
                        }
                    },
                    label = { Text(title) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isTr) "Tema:" else "Style:",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            cardThemes.forEachIndexed { idx, (label, _, _) ->
                FilterChip(
                    selected = styleIdx == idx,
                    onClick = {
                        if (styleIdx != idx) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            styleIdx = idx
                        }
                    },
                    label = { Text(label) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(animatedTopCol, animatedBottomCol)))
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        IslamicStarOrnament(
                            color = GoldLight.copy(alpha = 0.16f),
                            modifier = Modifier
                                .size(96.dp)
                                .align(Alignment.TopEnd)
                        )
                        AnimatedContent(
                            targetState = active,
                            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(140)) },
                            label = "greeting_card_copy"
                        ) { current ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = current.first,
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = GoldLight,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = current.second,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                sharePlainText(context, active.first, "${active.first}\n\n${active.second}")
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
        ) {
            Icon(Icons.Rounded.Share, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(LocalAppStrings.current.shareGreetingLabel)
        }
    }
}

@Composable
fun WidgetsGalleryView(
    todayTimes: DailyPrayerTimes? = null,
    timeZoneId: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val strings = LocalAppStrings.current
    val isTr = strings.language == AppLanguage.TR
    val canPin = remember(context) { VakitWidgetUpdater.canRequestPinWidget(context) }
    var minuteTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            minuteTick++
        }
    }
    val nowTime = remember(minuteTick, timeZoneId) { cityLocalTime(timeZoneId) }
    val nowMinutes = nowTime.hour * 60 + nowTime.minute

    val cards = remember(isTr) {
        listOf(
            Triple(WidgetSize.SIZE_2X1, "Vakit Mini", if (isTr) "Kompakt & boyutlandırılabilir: sıradaki vakit ve canlı geri sayım" else "Compact & resizable: next prayer & live countdown"),
            Triple(WidgetSize.SIZE_2X2, if (isTr) "Vakit Geri Sayım" else "Vakit Countdown", if (isTr) "Kare kart & boyutlandırılabilir: sıradaki vakit, saat ve şehir" else "Square & resizable: next prayer, time & city"),
            Triple(WidgetSize.SIZE_4X2, if (isTr) "Vakit Günlük" else "Vakit Daily", if (isTr) "3x2 / 4x2 boyutlandırılabilir: geri sayım ve tüm vakitler" else "Resizable 3x2 / 4x2: countdown & all 6 daily prayer times")
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isTr) {
                        "Ana ekranınıza basılı tutup Widget'lar menüsünden Vakit widget'larını ekleyebilir veya aşağıdaki düğmeleri kullanabilirsiniz."
                    } else {
                        "Long-press your home screen and open Widgets, or tap below to pin a Vakit widget directly."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        items(cards) { (size, title, desc) ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = WidgetPreviewFrame),
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                            Text(desc, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.78f))
                        }
                        if (canPin) {
                            Spacer(modifier = Modifier.width(8.dp))
                            FilledTonalButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    VakitWidgetUpdater.requestPinWidget(
                                        context = context,
                                        size = size,
                                        todayTimes = todayTimes,
                                        timeZoneId = timeZoneId,
                                        language = strings.language
                                    )
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(strings.pinLabel)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    WidgetVisualMockPreview(
                        size = size,
                        isTr = isTr,
                        todayTimes = todayTimes,
                        nowMinutes = nowMinutes
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetVisualMockPreview(
    size: WidgetSize,
    isTr: Boolean,
    todayTimes: DailyPrayerTimes?,
    nowMinutes: Int
) {
    val strings = LocalAppStrings.current
    val cityLabel = todayTimes?.locationLabel ?: strings.appTitle

    val (nextPrayer, nextTimeText, diffMinutes) = remember(todayTimes, nowMinutes) {
        val slots = PrayerName.entries.mapNotNull { prayer ->
            val t = todayTimes?.timeFor(prayer) ?: return@mapNotNull null
            val (hh, mm) = parseHhMmOrNull(t) ?: return@mapNotNull null
            Triple(prayer, t, hh * 60 + mm)
        }
        val upcoming = slots.firstOrNull { it.third > nowMinutes }
        if (upcoming != null) {
            Triple(upcoming.first, upcoming.second, (upcoming.third - nowMinutes).coerceAtLeast(1))
        } else {
            val fajr = slots.firstOrNull()
            val minsUntilFajr = if (fajr != null) (24 * 60 - nowMinutes + fajr.third).coerceAtLeast(1) else -1
            Triple(PrayerName.IMSAK, fajr?.second ?: "--:--", minsUntilFajr)
        }
    }

    val remainingText = remember(diffMinutes, isTr) {
        if (diffMinutes < 0) {
            "--:--"
        } else {
            val h = diffMinutes / 60
            val m = diffMinutes % 60
            if (isTr) String.format(Locale.US, "%02d:%02d sa", h, m) else String.format(Locale.US, "%02dh %02dm", h, m)
        }
    }
    val nextName = strings.prayerName(nextPrayer)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = WidgetPreviewSurface,
        border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        when (size) {
            WidgetSize.SIZE_2X1 -> Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(strings.nextPrayerLabel, style = MaterialTheme.typography.labelSmall, color = WidgetPreviewTextMuted)
                    Text(nextName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(remainingText, style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Bold, color = WidgetCurrentPrayerOrange)
                    Text(nextTimeText, style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), color = WidgetPreviewTextSoft)
                }
            }
            WidgetSize.SIZE_2X2 -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(cityLabel, style = MaterialTheme.typography.labelSmall, color = WidgetPreviewTextCity)
                Text(nextName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                Text(remainingText, style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Bold, color = WidgetCurrentPrayerOrange)
                Text(nextTimeText, style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"), color = WidgetPreviewTextSubtle)
            }
            WidgetSize.SIZE_4X2 -> {
                val currentPrayer = remember(nextPrayer, diffMinutes, todayTimes, nowMinutes) {
                    val lastPrayerMins = todayTimes?.let { parseHhMmOrNull(it.yatsi) }?.let { it.first * 60 + it.second }
                    if (lastPrayerMins != null && nowMinutes >= lastPrayerMins) {
                        PrayerName.YATSI
                    } else if (nextPrayer == PrayerName.IMSAK) {
                        PrayerName.YATSI
                    } else {
                        PrayerName.entries[nextPrayer.ordinal - 1]
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = WidgetPreviewInnerSurface,
                        modifier = Modifier.weight(0.92f)
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(cityLabel, style = MaterialTheme.typography.labelSmall, color = WidgetPreviewTextCityAlt, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(nextName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(remainingText, style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Bold, color = WidgetCurrentPrayerOrange, maxLines = 1)
                        }
                    }
                    Column(modifier = Modifier.weight(1.08f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        PrayerName.entries.forEach { prayer ->
                            val isCurrent = prayer == currentPrayer
                            val time = todayTimes?.timeFor(prayer) ?: "--:--"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = strings.prayerName(prayer),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isCurrent) WidgetCurrentPrayerOrange else WidgetPreviewTextPrimary
                                )
                                Text(
                                    text = time,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isCurrent) WidgetCurrentPrayerOrange else Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
