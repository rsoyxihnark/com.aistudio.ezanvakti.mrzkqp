package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.parseHhMmOrNull
import com.example.domain.sharePlainText
import com.example.localization.LocalAppStrings
import com.example.model.AppLanguage
import com.example.model.PrayerName
import com.example.ui.viewmodel.CountdownState

@Composable
internal fun PrayerTimesListSection(
    countdown: CountdownState,
    alertEnabledMap: Map<PrayerName, Boolean>,
    onTogglePrayerAlert: (PrayerName) -> Unit
) {
    val strings = LocalAppStrings.current
    val times = countdown.todayTimes
    val nextBadgeText = when {
        countdown.hoursRemaining > 0 ->
            "${countdown.hoursRemaining}${strings.hoursShort} ${countdown.minutesRemaining}${strings.minutesShort}"
        countdown.minutesRemaining > 0 ->
            "${countdown.minutesRemaining}${strings.minutesShort}"
        else ->
            "${countdown.secondsRemaining}${strings.secondsShort}"
    }

    val daylightText = remember(times.gunes, times.aksam, strings) {
        val g = parseHhMmOrNull(times.gunes)?.let { it.first * 60 + it.second }
        val a = parseHhMmOrNull(times.aksam)?.let { it.first * 60 + it.second }
        if (g != null && a != null && a > g) {
            val diff = a - g
            strings.daylightFormat(diff / 60, diff % 60)
        } else null
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.dailyPrayerTimesTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (daylightText != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = daylightText,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
        PrayerName.entries.forEach { prayer ->
            val isNext = !countdown.isAfterYatsiToday && prayer == countdown.nextPrayer
            val isCurrent = when {
                countdown.isBeforeImsakToday -> false
                countdown.isAfterYatsiToday -> prayer == PrayerName.YATSI
                else -> prayer == countdown.currentPrayer && !isNext
            }
            val isPast = when {
                countdown.isBeforeImsakToday -> false
                countdown.isAfterYatsiToday -> prayer != PrayerName.YATSI
                else -> prayer.index < countdown.nextPrayer.index && !isCurrent
            }
            val alertEnabled = alertEnabledMap[prayer] ?: false

            PrayerRowCard(
                prayer = prayer,
                timeText = times.timeFor(prayer),
                isNext = isNext,
                nextRemainingChip = if (isNext) nextBadgeText else null,
                progressFraction = if (isNext) countdown.progressFraction else null,
                isCurrent = isCurrent,
                isPast = isPast,
                alertEnabled = alertEnabled,
                onToggleAlert = { onTogglePrayerAlert(prayer) }
            )
        }
    }
}

@Composable
private fun PrayerRowCard(
    prayer: PrayerName,
    timeText: String,
    isNext: Boolean,
    nextRemainingChip: String?,
    progressFraction: Float?,
    isCurrent: Boolean,
    isPast: Boolean,
    alertEnabled: Boolean,
    onToggleAlert: () -> Unit
) {
    val strings = LocalAppStrings.current
    val haptics = LocalHapticFeedback.current
    val containerColor by animateColorAsState(
        targetValue = when {
            isNext -> MaterialTheme.colorScheme.primaryContainer
            isCurrent -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f)
            else -> MaterialTheme.colorScheme.surface
        },
        label = "prayer_row_bg"
    )
    val alertTint by animateColorAsState(
        targetValue = if (alertEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
        label = "prayer_alert_tint"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isNext -> MaterialTheme.colorScheme.tertiary
            isCurrent -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        label = "prayer_row_border"
    )
    val borderStroke = BorderStroke(if (isNext) 1.5.dp else 1.dp, borderColor)

    val contentAlpha = if (isPast && !isCurrent) 0.58f else 1f

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = borderStroke,
        tonalElevation = if (isNext) 3.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prayer_row_${prayer.name.lowercase()}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = if (isNext) 6.dp else 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
                    .alpha(contentAlpha),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isNext) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.tertiary)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (isNext || isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            else MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconForPrayer(prayer),
                        contentDescription = null,
                        tint = if (isNext || isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.prayerName(prayer),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (isNext || isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isNext) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                    )
                    if (isNext) {
                        Text(
                            text = strings.nextPrayerLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    } else if (isCurrent) {
                        val pulseTransition = rememberInfiniteTransition(label = "current_dot_pulse")
                        val dotAlpha by pulseTransition.animateFloat(
                            initialValue = 0.35f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1200),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "dot_alpha"
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = dotAlpha))
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.currentWindowLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                if (nextRemainingChip != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(
                            text = nextRemainingChip,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = timeText,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = if (isNext || isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.width(4.dp))

                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleAlert()
                    },
                    modifier = Modifier.testTag("prayer_alert_toggle_${prayer.name.lowercase()}")
                ) {
                    Icon(
                        imageVector = if (alertEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                        contentDescription = strings.notificationsSection,
                        tint = alertTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (isNext && progressFraction != null) {
                val smoothFraction by animateFloatAsState(
                    targetValue = progressFraction.coerceIn(0.02f, 1f),
                    animationSpec = tween(durationMillis = 500),
                    label = "next_row_progress"
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.08f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(smoothFraction)
                            .height(3.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
                                )
                            )
                    )
                }
            }
        }
    }
}

@Composable
internal fun DailyDuaHighlightCard(
    countdown: CountdownState,
    onOpenWorship: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val dua = countdown.dailyDua
    val isTr = strings.language == AppLanguage.TR

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_dua_card")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.dailyDuaHeader,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.tertiary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = dua.reference,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val title = if (isTr) dua.titleTr else dua.titleEn
                            val meaning = if (isTr) dua.meaningTr else dua.meaningEn
                            val shareText = "$title\n\n${dua.arabicText}\n\n${dua.transliteration}\n\n$meaning (${dua.reference})"
                            sharePlainText(context, strings.shareDua, shareText)
                        },
                        modifier = Modifier.testTag("share_daily_dua_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = strings.shareDua,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Text(
                text = if (isTr) dua.titleTr else dua.titleEn,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = dua.arabicText,
                    style = MaterialTheme.typography.titleLarge.copy(lineHeight = 34.sp),
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = dua.transliteration,
                style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isTr) dua.meaningTr else dua.meaningEn,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))
            TextButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenWorship()
                },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                modifier = Modifier
                    .align(Alignment.End)
                    .minimumInteractiveComponentSize()
                    .testTag("open_worship_cta")
            ) {
                Text(
                    text = strings.openWorshipHub,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

private fun iconForPrayer(prayer: PrayerName): ImageVector = when (prayer) {
    PrayerName.IMSAK -> Icons.Rounded.NightsStay
    PrayerName.GUNES -> Icons.Rounded.WbTwilight
    PrayerName.OGLE -> Icons.Rounded.WbSunny
    PrayerName.IKINDI -> Icons.Rounded.LightMode
    PrayerName.AKSAM -> Icons.Rounded.Bedtime
    PrayerName.YATSI -> Icons.Rounded.DarkMode
}
