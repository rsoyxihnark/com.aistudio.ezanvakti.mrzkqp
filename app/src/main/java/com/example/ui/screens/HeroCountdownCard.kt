package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.LocalAppStrings
import com.example.model.PrayerName
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldLight
import com.example.ui.theme.HeroAksamBottom
import com.example.ui.theme.HeroAksamTop
import com.example.ui.theme.HeroImsakBottom
import com.example.ui.theme.HeroImsakTop
import com.example.ui.theme.HeroYatsiBottom
import com.example.ui.theme.HeroYatsiTop
import com.example.ui.viewmodel.CountdownState
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HeroCountdownCard(
    countdown: CountdownState,
    cityName: String,
    isGps: Boolean,
    methodLabel: String,
    isOfflineSyncFailed: Boolean = false,
    onOpenCityPicker: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val strings = LocalAppStrings.current
    val haptics = LocalHapticFeedback.current
    val times = countdown.todayTimes
    val animatedProgress by animateFloatAsState(
        targetValue = countdown.progressFraction,
        animationSpec = spring(stiffness = 200f),
        label = "solar_progress"
    )

    val isNightSky = countdown.currentPrayer == PrayerName.YATSI || countdown.currentPrayer == PrayerName.IMSAK

    val (heroTopColor, heroBottomColor) = when (countdown.currentPrayer) {
        PrayerName.IMSAK -> HeroImsakTop to HeroImsakBottom
        PrayerName.GUNES,
        PrayerName.OGLE,
        PrayerName.IKINDI -> EmeraldDark to EmeraldPrimary
        PrayerName.AKSAM -> HeroAksamTop to HeroAksamBottom
        PrayerName.YATSI -> HeroYatsiTop to HeroYatsiBottom
    }

    val gregorianDateText = "${times.dayOfMonth} ${strings.gregorianMonthName(times.month)} ${times.year} · ${strings.weekdayFull(times.weekdayIndex)}"
    val hijriDateText = "${times.hijriDay} ${strings.hijriMonthName(times.hijriMonth)} ${times.hijriYear}"
    val isFriday = countdown.isIslamicFriday

    Card(
        shape = RoundedCornerShape(28.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_countdown_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(colors = listOf(heroTopColor, heroBottomColor)))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenCityPicker()
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .weight(1f, fill = false)
                            .testTag("location_selector_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isGps) Icons.Rounded.MyLocation else Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = GoldLight,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = cityName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (isGps) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = GoldLight.copy(alpha = 0.22f)
                                ) {
                                    Text(
                                        text = strings.gpsActiveBadge,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = GoldLight,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = strings.selectLocationTitle,
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isFriday) {
                            Surface(
                                color = BurnishedGold.copy(alpha = 0.28f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = strings.fridayBlessingNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldLight,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenSettings()
                            },
                            modifier = Modifier.testTag("home_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = strings.settingsTitle,
                                tint = Color.White.copy(alpha = 0.90f),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = gregorianDateText,
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = Color.White.copy(alpha = 0.94f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = hijriDateText,
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = GoldLight,
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                val nextPrefix = if (countdown.isAfterYatsiToday) {
                    "${strings.nextPrayerLabel} (${strings.tomorrowLabel})"
                } else {
                    strings.nextPrayerLabel
                }
                Text(
                    text = "$nextPrefix: ${strings.prayerName(countdown.nextPrayer)} (${countdown.nextPrayerTime})",
                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    color = GoldLight,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    contentAlignment = Alignment.BottomCenter,
                    modifier = Modifier
                        .widthIn(max = 276.dp)
                        .fillMaxWidth()
                        .height(142.dp)
                ) {
                    Spacer(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithCache {
                                val strokePx = 6.5.dp.toPx()
                                val linePadding = 4.dp.toPx()
                                val lineStroke = 1.2.dp.toPx()
                                val endpointR = 3.dp.toPx()
                                val glowR = 15.dp.toPx()
                                val moonR = 6.5.dp.toPx()
                                val moonMaskR = 5.dp.toPx()
                                val moonShiftX = 2.6.dp.toPx()
                                val moonShiftY = 1.6.dp.toPx()
                                val sunR = 5.5.dp.toPx()

                                val arcRadius = minOf((size.width - strokePx * 2f) / 2f, size.height - strokePx * 2f)
                                val arcDiameter = arcRadius * 2f
                                val arcCenter = Offset(size.width / 2f, size.height - strokePx)
                                val topLeft = Offset(arcCenter.x - arcRadius, arcCenter.y - arcRadius)
                                val arcSize = Size(arcDiameter, arcDiameter)
                                val arcBrush = Brush.horizontalGradient(
                                    colors = listOf(GoldLight, BurnishedGold),
                                    startX = topLeft.x,
                                    endX = topLeft.x + arcDiameter
                                )
                                val glowBrush = Brush.radialGradient(
                                    colors = listOf(GoldLight.copy(alpha = 0.45f), Color.Transparent),
                                    center = Offset.Zero,
                                    radius = glowR
                                )
                                val trackStroke = Stroke(width = strokePx, cap = StrokeCap.Round)

                                onDrawBehind {
                                    val clampedProgress = animatedProgress.coerceIn(0.02f, 0.99f)
                                    drawLine(
                                        color = Color.White.copy(alpha = 0.16f),
                                        start = Offset(arcCenter.x - arcRadius - linePadding, arcCenter.y),
                                        end = Offset(arcCenter.x + arcRadius + linePadding, arcCenter.y),
                                        strokeWidth = lineStroke,
                                        cap = StrokeCap.Round
                                    )
                                    drawCircle(
                                        color = GoldLight.copy(alpha = 0.45f),
                                        radius = endpointR,
                                        center = Offset(arcCenter.x - arcRadius, arcCenter.y)
                                    )
                                    drawCircle(
                                        color = BurnishedGold.copy(alpha = 0.45f),
                                        radius = endpointR,
                                        center = Offset(arcCenter.x + arcRadius, arcCenter.y)
                                    )
                                    drawArc(
                                        color = Color.White.copy(alpha = 0.16f),
                                        startAngle = 180f,
                                        sweepAngle = 180f,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = trackStroke
                                    )
                                    drawArc(
                                        brush = arcBrush,
                                        startAngle = 180f,
                                        sweepAngle = 180f * clampedProgress,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = trackStroke
                                    )
                                    val angleRad = Math.toRadians(180.0 + 180.0 * clampedProgress)
                                    val orbPos = Offset(
                                        x = arcCenter.x + (arcRadius * cos(angleRad)).toFloat(),
                                        y = arcCenter.y + (arcRadius * sin(angleRad)).toFloat()
                                    )
                                    translate(left = orbPos.x, top = orbPos.y) {
                                        drawCircle(
                                            brush = glowBrush,
                                            radius = glowR,
                                            center = Offset.Zero
                                        )
                                    }
                                    if (isNightSky || countdown.currentPrayer == PrayerName.AKSAM) {
                                        drawCircle(
                                            color = GoldLight,
                                            radius = moonR,
                                            center = orbPos
                                        )
                                        drawCircle(
                                            color = lerp(heroTopColor, heroBottomColor, 0.30f),
                                            radius = moonMaskR,
                                            center = Offset(orbPos.x + moonShiftX, orbPos.y - moonShiftY)
                                        )
                                    } else {
                                        drawCircle(
                                            color = Color.White,
                                            radius = sunR,
                                            center = orbPos
                                        )
                                    }
                                }
                            }
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(bottom = 14.dp)
                    ) {
                        val countdownText = String.format(
                            Locale.US,
                            "%02d:%02d:%02d",
                            countdown.hoursRemaining,
                            countdown.minutesRemaining,
                            countdown.secondsRemaining
                        )
                        Text(
                            text = countdownText,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFeatureSettings = "tnum",
                                fontSize = 42.sp,
                                lineHeight = 44.sp
                            ),
                            color = Color.White,
                            modifier = Modifier.testTag("countdown_timer_text")
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${countdown.hoursRemaining} ${strings.hoursShort} ${countdown.minutesRemaining} ${strings.minutesShort} ${countdown.secondsRemaining} ${strings.secondsShort}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = Color.White.copy(alpha = 0.80f)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .widthIn(max = 276.dp)
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${strings.prayerName(PrayerName.GUNES)} ${times.gunes}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    Text(
                        text = "${strings.prayerName(PrayerName.AKSAM)} ${times.aksam}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.13f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .height(32.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 11.dp)
                        ) {
                            if (isOfflineSyncFailed) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudOff,
                                    contentDescription = strings.offlineFallbackLabel,
                                    tint = GoldLight,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = methodLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.90f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenQibla()
                            }
                            .testTag("hero_qibla_chip")
                    ) {
                        Surface(
                            color = BurnishedGold.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.45f)),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Explore,
                                    contentDescription = strings.qiblaAngleLabel,
                                    tint = GoldLight,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${((countdown.qiblaBearingDegrees.roundToInt() % 360) + 360) % 360}° ${strings.cardinalDirection(countdown.qiblaBearingDegrees)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = GoldLight,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    countdown.nextAlert?.let { alert ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.CenterVertically)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onOpenSettings)
                                .testTag("hero_next_alert_chip")
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = strings.nextAlertLabel,
                                        tint = GoldLight,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${strings.prayerName(alert.prayer)} · ${alert.triggerTimeText}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
