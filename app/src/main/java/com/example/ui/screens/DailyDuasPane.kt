package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.sharePlainText
import com.example.localization.LocalAppStrings
import com.example.localization.normalizeTurkishSearch
import com.example.model.AppLanguage
import com.example.model.DuaItem

@Composable
internal fun DailyDuasPane(
    duas: List<DuaItem>,
    favoriteDuaIds: Set<String>,
    onToggleFavoriteDua: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val isTr = strings.language == AppLanguage.TR
    var selectedCategory by rememberSaveable(isTr) { mutableStateOf<String?>(null) }
    var showFavoritesOnly by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val indexedDuas = remember(duas, isTr) {
        duas.map { dua ->
            val category = if (isTr) dua.categoryTr else dua.categoryEn
            val searchBlob = buildString {
                append((if (isTr) dua.titleTr else dua.titleEn).normalizeTurkishSearch())
                append(' ')
                append((if (isTr) dua.meaningTr else dua.meaningEn).normalizeTurkishSearch())
                append(' ')
                append(dua.transliteration.normalizeTurkishSearch())
            }
            IndexedDua(dua = dua, category = category, searchBlob = searchBlob)
        }
    }
    val categories = remember(indexedDuas) {
        indexedDuas.map { it.category }.distinct()
    }
    val filteredDuas = remember(indexedDuas, selectedCategory, showFavoritesOnly, searchQuery, favoriteDuaIds) {
        val q = searchQuery.normalizeTurkishSearch()
        indexedDuas.filter { item ->
            val favMatch = !showFavoritesOnly || favoriteDuaIds.contains(item.dua.id)
            val catMatch = selectedCategory == null || item.category == selectedCategory
            val queryMatch = q.isEmpty() || item.searchBlob.contains(q)
            favMatch && catMatch && queryMatch
        }.map { it.dua }.sortedByDescending { favoriteDuaIds.contains(it.id) }
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                placeholder = { Text(strings.searchDuaPlaceholder) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.close)
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("dua_search_input")
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = "${filteredDuas.size}/${duas.size}",
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedCategory == null && !showFavoritesOnly,
                onClick = {
                    if (selectedCategory != null || showFavoritesOnly) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedCategory = null
                        showFavoritesOnly = false
                    }
                },
                label = { Text(strings.allCategories) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
            if (favoriteDuaIds.isNotEmpty() || showFavoritesOnly) {
                FilterChip(
                    selected = showFavoritesOnly,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showFavoritesOnly = !showFavoritesOnly
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = if (showFavoritesOnly) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(strings.favoritesFilter) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dua_favorites_chip")
                )
            }
            categories.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedCategory = if (selectedCategory == cat) null else cat
                    },
                    label = { Text(cat) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (filteredDuas.isEmpty()) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = strings.noDuaMatch,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            searchQuery = ""
                            selectedCategory = null
                            showFavoritesOnly = false
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(strings.clearSearch)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("daily_duas_list"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(filteredDuas, key = { it.id }) { dua ->
                    val isFav = favoriteDuaIds.contains(dua.id)
                    val borderColor by animateColorAsState(
                        targetValue = if (isFav) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant,
                        animationSpec = tween(durationMillis = 220),
                        label = "dua_border_${dua.id}"
                    )
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            width = if (isFav) 1.25.dp else 1.dp,
                            color = borderColor
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = if (isTr) dua.categoryTr else dua.categoryEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = dua.reference,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    IconButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleFavoriteDua(dua.id)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                            contentDescription = strings.favoriteLabel,
                                            tint = if (isFav) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            val title = if (isTr) dua.titleTr else dua.titleEn
                                            val meaning = if (isTr) dua.meaningTr else dua.meaningEn
                                            val shareText = "$title\n\n${dua.arabicText}\n\n${dua.transliteration}\n\n$meaning (${dua.reference})"
                                            sharePlainText(context, strings.shareDua, shareText)
                                        }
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
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (isTr) dua.titleTr else dua.titleEn,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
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
                        }
                    }
                }
            }
        }
    }
}

private data class IndexedDua(
    val dua: DuaItem,
    val category: String,
    val searchBlob: String
)
