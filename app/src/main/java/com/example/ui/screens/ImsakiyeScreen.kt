package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.parseHhMmOrNull
import com.example.domain.resolveCityZoneId
import com.example.localization.AppStrings
import com.example.localization.LocalAppStrings
import com.example.model.DailyPrayerTimes
import com.example.model.PrayerName
import com.example.ui.viewmodel.CalendarUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.format.DateTimeFormatter

@Composable
fun ImsakiyeScreen(
    state: CalendarUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val haptics = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val lifecycleOwner = LocalLifecycleOwner.current
    var clockTick by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) clockTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            clockTick++
        }
    }

    val clockSnapshot = remember(clockTick, state.city.timeZoneId) {
        val now = Instant.now().atZone(resolveCityZoneId(state.city.timeZoneId))
        val key = now.toLocalDate().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val mins = now.hour * 60 + now.minute
        ClockSnapshot(
            year = now.year,
            month = now.monthValue,
            todayKey = key,
            nowMinutes = mins
        )
    }
    val currentYear = clockSnapshot.year
    val currentMonth = clockSnapshot.month
    val todayKey = clockSnapshot.todayKey
    val nowMinutes = clockSnapshot.nowMinutes
    val visibleDays = remember(state.days, todayKey) {
        state.days.filter { it.dateKey >= todayKey }
    }
    val canGoPrev = state.year > currentYear || (state.year == currentYear && state.month > currentMonth)
    val isCurrentMonth = state.year == currentYear && state.month == currentMonth
    val todayIndex = remember(visibleDays, todayKey) { visibleDays.indexOfFirst { it.dateKey == todayKey } }
    val showJumpButton by remember(isCurrentMonth, todayIndex) {
        derivedStateOf {
            !isCurrentMonth || (todayIndex >= 0 && listState.layoutInfo.visibleItemsInfo.none { it.index == todayIndex })
        }
    }

    var lastAutoScrolledYm by rememberSaveable { mutableStateOf("${state.year}_${state.month}") }
    LaunchedEffect(state.year, state.month) {
        val currentYm = "${state.year}_${state.month}"
        if (currentYm != lastAutoScrolledYm) {
            lastAutoScrolledYm = currentYm
            if (todayIndex >= 0) {
                listState.animateScrollToItem(todayIndex)
            } else if (visibleDays.isNotEmpty()) {
                listState.scrollToItem(0)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.imsakiyeTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${state.city.name} · ${strings.imsakiyeSubtitle}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(
                visible = showJumpButton,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                FilledTonalButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onJumpToToday()
                        scope.launch {
                            val idx = visibleDays.indexOfFirst { it.dateKey == todayKey }
                            if (idx >= 0) listState.animateScrollToItem(idx)
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("calendar_jump_today")
                ) {
                    Icon(Icons.Rounded.Today, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.jumpToToday, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPreviousMonth()
                    },
                    enabled = canGoPrev,
                    modifier = Modifier.testTag("calendar_prev_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = strings.previousMonthLabel
                    )
                }

                val hijriSource = if (visibleDays.isNotEmpty()) visibleDays else state.days
                val hijriRangeText = remember(hijriSource, strings) {
                    if (hijriSource.isEmpty()) {
                        ""
                    } else {
                        val firstHijri = hijriSource.first()
                        val lastHijri = hijriSource.last()
                        when {
                            firstHijri.hijriMonth == lastHijri.hijriMonth -> {
                                "${strings.hijriMonthName(firstHijri.hijriMonth)} ${firstHijri.hijriYear}"
                            }
                            firstHijri.hijriYear == lastHijri.hijriYear -> {
                                "${strings.hijriMonthName(firstHijri.hijriMonth)} - ${strings.hijriMonthName(lastHijri.hijriMonth)} ${lastHijri.hijriYear}"
                            }
                            else -> {
                                "${strings.hijriMonthName(firstHijri.hijriMonth)} ${firstHijri.hijriYear} - ${strings.hijriMonthName(lastHijri.hijriMonth)} ${lastHijri.hijriYear}"
                            }
                        }
                    }
                }
                AnimatedContent(
                    targetState = Triple(state.year, state.month, hijriRangeText),
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    label = "imsakiye_month_header",
                    modifier = Modifier.weight(1f)
                ) { (displayYear, displayMonth, displayHijriRange) ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${strings.gregorianMonthName(displayMonth)} $displayYear",
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (displayHijriRange.isNotEmpty()) {
                            Text(
                                text = displayHijriRange,
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.tertiary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNextMonth()
                    },
                    modifier = Modifier.testTag("calendar_next_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = strings.nextMonthLabel
                    )
                }
            }
        }

        if (state.isRefreshing) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.dateHeader,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(2.3f)
                )
                PrayerName.entries.forEach { prayer ->
                    Text(
                        text = strings.shortPrayerHeader(prayer),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("imsakiye_list")
        ) {
            items(visibleDays, key = { it.dateKey }) { day ->
                val isToday = day.dateKey == todayKey
                val specialTag = specialDayLabel(day, strings)
                ImsakiyeDayRow(
                    day = day,
                    isToday = isToday,
                    nowMinutes = nowMinutes,
                    specialTag = specialTag
                )
            }
        }
    }
}

private data class ClockSnapshot(
    val year: Int,
    val month: Int,
    val todayKey: String,
    val nowMinutes: Int
)

@Composable
private fun ImsakiyeDayRow(
    day: DailyPrayerTimes,
    isToday: Boolean,
    nowMinutes: Int,
    specialTag: String?
) {
    val strings = LocalAppStrings.current
    val bgColor = when {
        isToday -> MaterialTheme.colorScheme.primaryContainer
        day.dayOfMonth % 2 == 0 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f)
        else -> MaterialTheme.colorScheme.surface
    }
    val border = when {
        isToday -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary)
        specialTag != null -> BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f))
        else -> BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = border,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("imsakiye_row_${day.dayOfMonth}")
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(2.3f)) {
                    Text(
                        text = "${day.dayOfMonth} ${strings.gregorianMonthName(day.month)}",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 12.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val isFriday = day.weekdayIndex == 5
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isFriday) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.tertiary)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = strings.weekdayFull(day.weekdayIndex),
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.5.sp),
                            fontWeight = if (isToday || isFriday) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            color = when {
                                isToday -> MaterialTheme.colorScheme.primary
                                isFriday -> MaterialTheme.colorScheme.tertiary
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                    Text(
                        text = "${day.hijriDay} ${strings.shortHijriMonthName(day.hijriMonth)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        color = if (isToday) MaterialTheme.colorScheme.primary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val timesList = remember(day) {
                    listOf(
                        day.imsak,
                        day.gunes,
                        day.ogle,
                        day.ikindi,
                        day.aksam,
                        day.yatsi
                    )
                }
                val nextPrayerIndex = remember(timesList, isToday, nowMinutes) {
                    if (isToday) {
                        timesList.indexOfFirst { time ->
                            val (h, m) = parseHhMmOrNull(time) ?: return@indexOfFirst false
                            (h * 60 + m) > nowMinutes
                        }
                    } else {
                        -1
                    }
                }
                timesList.forEachIndexed { idx, time ->
                    val isUpcomingSlot = isToday && idx == nextPrayerIndex
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (isUpcomingSlot) MaterialTheme.colorScheme.primary
                                else androidx.compose.ui.graphics.Color.Transparent
                            )
                            .padding(vertical = if (isUpcomingSlot) 3.dp else 0.dp)
                    ) {
                        Text(
                            text = time,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum",
                                fontSize = 10.5.sp
                            ),
                            fontWeight = if (isToday || isUpcomingSlot) FontWeight.Bold else FontWeight.Normal,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            color = when {
                                isUpcomingSlot -> MaterialTheme.colorScheme.onPrimary
                                isToday -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }

            if (isToday || specialTag != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (isToday) {
                        SmallBadge(
                            text = strings.todayBadge,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    if (specialTag != null) {
                        SmallBadge(
                            text = specialTag,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallBadge(
    text: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = contentColor,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

private fun specialDayLabel(day: DailyPrayerTimes, strings: AppStrings): String? {
    val hm = day.hijriMonth
    val hd = day.hijriDay
    val isTr = strings.language == com.example.model.AppLanguage.TR
    return when {
        hm == 9 && hd == 27 -> if (isTr) "Kadir Gecesi" else "Laylat al-Qadr"
        hm == 9 -> strings.specialDayRamadan
        hm == 10 && hd in 1..3 -> strings.specialDayEid
        hm == 12 && hd == 9 -> if (isTr) "Arefe Günü" else "Day of Arafah"
        hm == 12 && hd in 10..13 -> strings.specialDayEid
        hm == 1 && hd == 1 -> if (isTr) "Hicri Yılbaşı" else "Hijri New Year"
        hm == 1 && hd == 10 -> if (isTr) "Aşure Günü" else "Day of Ashura"
        hm == 3 && hd == 12 -> if (isTr) "Mevlid Kandili" else "Mawlid al-Nabi"
        com.example.domain.IslamicContentCatalog.isRegaibDay(hm, hd, day.weekdayIndex) -> if (isTr) "Regaib Kandili" else "Laylat al-Raghaib"
        hm == 7 && hd == 27 -> if (isTr) "Miraç Kandili" else "Isra & Mi'raj"
        hm == 8 && hd == 15 -> if (isTr) "Berat Kandili" else "Laylat al-Bara'at"
        else -> null
    }
}
