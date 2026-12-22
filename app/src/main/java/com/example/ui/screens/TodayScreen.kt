package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.LocalAppStrings
import com.example.model.AppLanguage
import com.example.model.PrayerName
import com.example.ui.components.IslamicStarOrnament
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldLight
import com.example.ui.viewmodel.HomeUiState

@Composable
fun TodayScreen(
    state: HomeUiState,
    onOpenCityPicker: () -> Unit,
    onTogglePrayerAlert: (PrayerName) -> Unit,
    onOpenQibla: () -> Unit,
    onOpenWorship: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFridayMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val countdown = state.countdown ?: return
    val prefs = state.preferences

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isWide = maxWidth >= 680.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            val isThursday = countdown.todayTimes.weekdayIndex == 4
            val isFriday = countdown.todayTimes.weekdayIndex == 5
            val methodSummary = if (prefs.selectedCity.region.isNotBlank() && prefs.selectedCity.region != prefs.selectedCity.name) {
                "${prefs.selectedCity.region} · ${strings.sourceLabel(countdown.todayTimes.source, prefs.calculationMethod)}"
            } else {
                strings.sourceLabel(countdown.todayTimes.source, prefs.calculationMethod)
            }

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        HeroCountdownCard(
                            countdown = countdown,
                            cityName = prefs.selectedCity.name,
                            isGps = prefs.isGpsLocation,
                            methodLabel = methodSummary,
                            isOfflineSyncFailed = state.isOfflineSyncFailed,
                            onOpenCityPicker = onOpenCityPicker,
                            onOpenQibla = onOpenQibla,
                            onOpenSettings = onOpenSettings
                        )
                        if (isThursday || isFriday) {
                            Spacer(modifier = Modifier.height(12.dp))
                            FridayBannerCard(
                                isFridayToday = isFriday,
                                isTr = prefs.language == AppLanguage.TR,
                                onClick = onOpenFridayMode
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        DailyDuaHighlightCard(
                            countdown = countdown,
                            onOpenWorship = onOpenWorship
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        PrayerTimesListSection(
                            countdown = countdown,
                            alertEnabledMap = prefs.alertConfigs.mapValues { it.value.enabled },
                            onTogglePrayerAlert = onTogglePrayerAlert
                        )
                    }
                }
            } else {
                HeroCountdownCard(
                    countdown = countdown,
                    cityName = prefs.selectedCity.name,
                    isGps = prefs.isGpsLocation,
                    methodLabel = methodSummary,
                    isOfflineSyncFailed = state.isOfflineSyncFailed,
                    onOpenCityPicker = onOpenCityPicker,
                    onOpenQibla = onOpenQibla,
                    onOpenSettings = onOpenSettings
                )
                if (isThursday || isFriday) {
                    Spacer(modifier = Modifier.height(12.dp))
                    FridayBannerCard(
                        isFridayToday = isFriday,
                        isTr = prefs.language == AppLanguage.TR,
                        onClick = onOpenFridayMode
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                PrayerTimesListSection(
                    countdown = countdown,
                    alertEnabledMap = prefs.alertConfigs.mapValues { it.value.enabled },
                    onTogglePrayerAlert = onTogglePrayerAlert
                )
                Spacer(modifier = Modifier.height(16.dp))
                DailyDuaHighlightCard(
                    countdown = countdown,
                    onOpenWorship = onOpenWorship
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun FridayBannerCard(
    isFridayToday: Boolean,
    isTr: Boolean,
    onClick: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("friday_mode_banner")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(EmeraldDark, EmeraldPrimary)))
        ) {
            IslamicStarOrnament(
                color = GoldLight.copy(alpha = 0.14f),
                modifier = Modifier
                    .size(84.dp)
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp)
            )
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(BurnishedGold.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Mosque, contentDescription = null, tint = GoldLight)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isFridayToday) {
                            if (isTr) "Hayırlı Cumalar" else "Blessed Jumu'ah"
                        } else {
                            if (isTr) "Yarın Cuma" else "Tomorrow is Jumu'ah"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = if (isTr) "Kehf'i oku, sünnetlere hazırlan" else "Recite Al-Kahf & prepare for Jumu'ah",
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldLight
                    )
                }
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = Color.White)
            }
        }
    }
}
