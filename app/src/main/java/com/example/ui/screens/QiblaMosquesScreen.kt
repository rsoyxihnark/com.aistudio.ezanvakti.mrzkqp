package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.LocalAppStrings
import com.example.ui.viewmodel.QiblaMosqueState

@Composable
fun QiblaMosquesScreen(
    state: QiblaMosqueState,
    onSelectRadius: (Int) -> Unit,
    onRefreshMosques: () -> Unit,
    onEnsureMosquesLoaded: () -> Unit = {},
    initialTab: Int? = null,
    onClearInitialTab: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val haptics = LocalHapticFeedback.current
    var selectedTab by rememberSaveable { mutableIntStateOf(initialTab ?: 0) }

    LaunchedEffect(initialTab) {
        if (initialTab != null) {
            selectedTab = initialTab
            onClearInitialTab()
        }
    }

    LaunchedEffect(selectedTab) {
        if (selectedTab == 1) {
            onEnsureMosquesLoaded()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp)
    ) {
        Text(
            text = strings.qiblaTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = state.city.displayTitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(8.dp))

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("qibla_mosque_tabs")
        ) {
            SegmentedButton(
                selected = selectedTab == 0,
                onClick = {
                    if (selectedTab != 0) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedTab = 0
                    }
                },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                icon = { Icon(Icons.Rounded.Explore, contentDescription = null) },
                modifier = Modifier.testTag("tab_qibla_compass")
            ) {
                Text(strings.qiblaTabCompass, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            SegmentedButton(
                selected = selectedTab == 1,
                onClick = {
                    if (selectedTab != 1) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedTab = 1
                    }
                },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                icon = { Icon(Icons.Rounded.Mosque, contentDescription = null) },
                modifier = Modifier.testTag("tab_nearby_mosques")
            ) {
                Text(strings.qiblaTabMosques, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
            label = "qibla_mosque_tab",
            modifier = Modifier.weight(1f)
        ) { tab ->
            if (tab == 0) {
                QiblaCompassPane(
                    qiblaBearing = state.qiblaBearingDegrees,
                    city = state.city,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                NearbyMosquesPane(
                    mosquesState = state.mosquesState,
                    selectedRadiusMeters = state.searchRadiusMeters,
                    onSelectRadius = onSelectRadius,
                    onRefresh = onRefreshMosques,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
