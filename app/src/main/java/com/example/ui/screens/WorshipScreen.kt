package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.LocalAppStrings
import com.example.model.AppLanguage
import com.example.ui.viewmodel.WorshipUiState

@Composable
fun WorshipScreen(
    state: WorshipUiState,
    onSelectPreset: (String) -> Unit,
    onAddCustomDhikr: (String, Int) -> Unit,
    onToggleFavoriteDhikr: (String) -> Unit,
    onToggleFavoriteDua: (String) -> Unit,
    onChangeHadithFontScale: (Float) -> Unit,
    onIncrement: (onTargetReached: () -> Unit) -> Unit,
    onDecrement: () -> Unit,
    onReset: () -> Unit,
    onSetTarget: (Int) -> Unit,
    onDeleteCustomDhikr: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val haptics = LocalHapticFeedback.current
    val isTr = strings.language == AppLanguage.TR
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }

    var pendingDeleteDhikrId by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp)
    ) {
        Text(
            text = strings.worshipTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(6.dp))

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("worship_tabs")
        ) {
            SegmentedButton(
                selected = selectedTab == 0,
                onClick = {
                    if (selectedTab != 0) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedTab = 0
                    }
                },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                modifier = Modifier.testTag("tab_zikirmatik")
            ) {
                Text(strings.zikirmatikTab, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            SegmentedButton(
                selected = selectedTab == 1,
                onClick = {
                    if (selectedTab != 1) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedTab = 1
                    }
                },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                icon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null) },
                modifier = Modifier.testTag("tab_daily_duas")
            ) {
                Text(strings.duasTab, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            SegmentedButton(
                selected = selectedTab == 2,
                onClick = {
                    if (selectedTab != 2) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedTab = 2
                    }
                },
                shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                icon = { Icon(Icons.Rounded.FormatQuote, contentDescription = null) },
                modifier = Modifier.testTag("tab_hadith")
            ) {
                Text(if (isTr) "Hadis" else "Hadith", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(120))
            },
            label = "worship_tab_content",
            modifier = Modifier.weight(1f)
        ) { tab ->
            when (tab) {
                0 -> ZikirmatikPane(
                    state = state,
                    onSelectPreset = onSelectPreset,
                    onToggleFavoriteDhikr = onToggleFavoriteDhikr,
                    onDeleteCustomDhikr = { pendingDeleteDhikrId = it },
                    onOpenAddDialog = { showAddDialog = true },
                    onIncrement = onIncrement,
                    onDecrement = onDecrement,
                    onReset = onReset,
                    onSetTarget = onSetTarget,
                    modifier = Modifier.fillMaxSize()
                )
                1 -> DailyDuasPane(
                    duas = state.duas,
                    favoriteDuaIds = state.trackerState.favoriteDuaIds,
                    onToggleFavoriteDua = onToggleFavoriteDua,
                    modifier = Modifier.fillMaxSize()
                )
                else -> HadithScreen(
                    fontScale = state.trackerState.hadithFontScale,
                    onChangeFontScale = onChangeHadithFontScale,
                    showHeader = false,
                    horizontalPadding = 0.dp,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    pendingDeleteDhikrId?.let { dhikrId ->
        val presetName = state.presets.firstOrNull { it.id == dhikrId }?.let {
            if (isTr) it.titleTr else it.titleEn
        } ?: ""
        AlertDialog(
            onDismissRequest = { pendingDeleteDhikrId = null },
            title = { Text(if (isTr) "Zikri Sil" else "Delete Dhikr") },
            text = {
                Text(
                    if (isTr) "\"$presetName\" zikrini ve sayacını silmek istediğinize emin misiniz?"
                    else "Are you sure you want to delete \"$presetName\" and its counter?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCustomDhikr(dhikrId)
                        pendingDeleteDhikrId = null
                    },
                    modifier = Modifier.testTag("confirm_delete_dhikr_button")
                ) {
                    Text(if (isTr) "Sil" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteDhikrId = null }) {
                    Text(if (isTr) "Vazgeç" else "Cancel")
                }
            }
        )
    }

    if (showAddDialog) {
        var titleText by rememberSaveable { mutableStateOf("") }
        var targetText by rememberSaveable { mutableStateOf("33") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(if (isTr) "Özel Zikir Ekle" else "Add Custom Dhikr") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = titleText,
                        onValueChange = { titleText = it },
                        label = { Text(if (isTr) "Zikir Adı" else "Dhikr Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { targetText = it.filter { ch -> ch.isDigit() }.take(5) },
                        label = { Text(strings.targetLabel) },
                        placeholder = { Text("0 = ${strings.freeTarget}") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = titleText.isNotBlank(),
                    onClick = {
                        val t = (targetText.toIntOrNull() ?: 33).coerceAtLeast(0)
                        if (titleText.isNotBlank()) {
                            onAddCustomDhikr(titleText.trim(), t)
                            showAddDialog = false
                        }
                    }
                ) {
                    Text(if (isTr) "Ekle" else "Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(strings.close)
                }
            }
        )
    }
}
