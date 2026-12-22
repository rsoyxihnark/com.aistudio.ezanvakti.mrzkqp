package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.IslamicContentCatalog
import com.example.domain.sharePlainText
import com.example.localization.LocalAppStrings
import com.example.localization.normalizeTurkishSearch
import com.example.model.AppLanguage
import com.example.domain.HadithItem
import com.example.ui.components.IslamicStarOrnament
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldLight
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun HadithScreen(
    fontScale: Float,
    onChangeFontScale: (Float) -> Unit,
    onBack: (() -> Unit)? = null,
    showHeader: Boolean = true,
    horizontalPadding: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val isTr = strings.language == AppLanguage.TR

    val lifecycleOwner = LocalLifecycleOwner.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCollection by rememberSaveable { mutableStateOf<String?>(null) }

    var dayOfYear by remember { mutableIntStateOf(LocalDate.now().dayOfYear) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                dayOfYear = LocalDate.now().dayOfYear
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val dailyHadith = remember(dayOfYear) { IslamicContentCatalog.dailyHadith(dayOfYear) }
    val collections = remember { IslamicContentCatalog.hadiths.map { it.collection }.distinct() }

    val indexedHadiths = remember(isTr) {
        IslamicContentCatalog.hadiths.map { item ->
            val blob = buildString {
                append((if (isTr) item.textTr else item.textEn).normalizeTurkishSearch())
                append(' ')
                append(item.narrator.normalizeTurkishSearch())
                append(' ')
                append(item.collection.normalizeTurkishSearch())
            }
            IndexedHadith(item = item, searchBlob = blob)
        }
    }
    val filtered = remember(indexedHadiths, searchQuery, selectedCollection) {
        val q = searchQuery.normalizeTurkishSearch()
        indexedHadiths.filter { indexed ->
            val colMatch = selectedCollection == null || indexed.item.collection == selectedCollection
            val qMatch = q.isEmpty() || indexed.searchBlob.contains(q)
            colMatch && qMatch
        }.map { it.item }
    }

    val shareHadith: (String) -> Unit = { payload ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        sharePlainText(context, strings.shareHadithTitle, payload)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = horizontalPadding, vertical = if (showHeader) 12.dp else 0.dp)
    ) {
        if (showHeader) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("hadith_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.close)
                    }
                }
                Text(
                    text = if (isTr) "Hadis-i Şerifler" else "Hadith Collections",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            singleLine = true,
            placeholder = {
                Text(if (isTr) "Hadis ara (Buhari, Müslim, Tirmizi...)" else "Search hadith (Bukhari, Muslim...)")
            },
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
                .fillMaxWidth()
                .testTag("hadith_search_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "daily_hadith_hero") {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.35f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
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
                                .padding(top = 8.dp, end = 8.dp)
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FormatQuote,
                                        contentDescription = null,
                                        tint = GoldLight,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isTr) "Günün Hadisi" else "Hadith of the Day",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = GoldLight
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val body = if (isTr) dailyHadith.textTr else dailyHadith.textEn
                                        shareHadith("${dailyHadith.arabic}\n\n\"$body\"\n\n${dailyHadith.narrator} · ${dailyHadith.reference}")
                                    },
                                    modifier = Modifier.testTag("hadith_daily_share_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = strings.shareLabel,
                                        tint = Color.White
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = dailyHadith.arabic,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = (22 * fontScale).sp,
                                    lineHeight = (32 * fontScale).sp
                                ),
                                color = GoldLight,
                                textAlign = TextAlign.End,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "\"${if (isTr) dailyHadith.textTr else dailyHadith.textEn}\"",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = (16 * fontScale).sp,
                                    lineHeight = (24 * fontScale).sp
                                ),
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "${dailyHadith.narrator} · ${dailyHadith.reference}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            item(key = "collections_and_font") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCollection == null,
                            onClick = {
                                if (selectedCollection != null) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedCollection = null
                                }
                            },
                            label = { Text(strings.allCategories) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        collections.forEach { col ->
                            FilterChip(
                                selected = selectedCollection == col,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedCollection = if (selectedCollection == col) null else col
                                },
                                label = { Text(col) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${filtered.size}/${IslamicContentCatalog.hadiths.size}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val next = (((fontScale - 0.1f).coerceIn(0.8f, 1.4f)) * 10f).roundToInt() / 10f
                                        onChangeFontScale(next)
                                    },
                                    enabled = fontScale > 0.81f,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .widthIn(min = 48.dp)
                                        .heightIn(min = 48.dp)
                                        .testTag("hadith_font_dec")
                                ) {
                                    Text("A-")
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onChangeFontScale(1.0f)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.Transparent,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("hadith_font_reset")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    ) {
                                        Text(
                                            text = "${(fontScale * 100).roundToInt()}%",
                                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                OutlinedButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val next = (((fontScale + 0.1f).coerceIn(0.8f, 1.4f)) * 10f).roundToInt() / 10f
                                        onChangeFontScale(next)
                                    },
                                    enabled = fontScale < 1.35f,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .widthIn(min = 48.dp)
                                        .heightIn(min = 48.dp)
                                        .testTag("hadith_font_inc")
                                ) {
                                    Text("A+")
                                }
                            }
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item(key = "hadith_empty_state") {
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
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (isTr) "Aradığınız kriterlere uygun hadis bulunamadı." else "No hadiths match your search.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = {
                                    searchQuery = ""
                                    selectedCollection = null
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(strings.clearSearch)
                            }
                        }
                    }
                }
            } else {
            items(filtered, key = { it.id }) { item ->
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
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
                                    text = item.collection,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    val body = if (isTr) item.textTr else item.textEn
                                    shareHadith("${item.arabic}\n\n\"$body\"\n\n${item.narrator} · ${item.reference}")
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = strings.shareLabel,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = item.arabic,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = (20 * fontScale).sp,
                                    lineHeight = (32 * fontScale).sp
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.End,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (isTr) item.textTr else item.textEn,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = (15 * fontScale).sp,
                                lineHeight = (22 * fontScale).sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${item.narrator} · ${item.reference}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            }
        }
    }
}

private data class IndexedHadith(
    val item: HadithItem,
    val searchBlob: String
)
