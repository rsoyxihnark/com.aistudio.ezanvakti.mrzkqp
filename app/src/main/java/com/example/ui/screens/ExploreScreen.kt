package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.time.format.DateTimeFormatter
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.WorshipTrackerState
import com.example.domain.cityLocalDate
import com.example.localization.LocalAppStrings
import com.example.model.AppLanguage
import com.example.model.DailyPrayerTimes
import com.example.model.KazaPrayerType
import com.example.model.PrayerName
import com.example.ui.components.IslamicStarOrnament
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldLight
import com.example.ui.theme.TileAmberOrange
import com.example.ui.theme.TileAntiqueBronze
import com.example.ui.theme.TileBronze
import com.example.ui.theme.TileCrimson
import com.example.ui.theme.TileEmerald
import com.example.ui.theme.TileForestGreen
import com.example.ui.theme.TileGoldOchre
import com.example.ui.theme.TileIndigo
import com.example.ui.theme.TileIndigoDeep
import com.example.ui.theme.TileJade
import com.example.ui.theme.TileLeafGreen
import com.example.ui.theme.TileOceanBlue
import com.example.ui.theme.TilePineTeal
import com.example.ui.theme.TilePlum
import com.example.ui.theme.TileRoyalPurple
import com.example.ui.theme.TileTealDeep
import com.example.ui.theme.TileViolet

enum class ExploreTool {
    FRIDAY_MODE,
    RAMADAN_MODE,
    RELIGIOUS_DAYS,
    PRAYER_TRACKER,
    KAZA_PRAYERS,
    PRAYER_GUIDE_FARZ,
    ESMA_UL_HUSNA,
    HADITH_COLLECTION,
    SHORT_SURAHS,
    ZAKAT_CALC,
    FASTING_DEBT,
    SADAQAH_TRACKER,
    SEERAH,
    GREETING_CARDS,
    WIDGETS_GALLERY
}

private data class ExploreTileSpec(
    val tool: ExploreTool?,
    val titleTr: String,
    val titleEn: String,
    val icon: ImageVector,
    val tint: Color,
    val badge: String? = null,
    val onAction: (() -> Unit)? = null
)

@Composable
fun ExploreScreen(
    todayTimes: DailyPrayerTimes?,
    fridayKey: String? = null,
    timeZoneId: String? = null,
    tracker: WorshipTrackerState,
    onOpenSettings: () -> Unit,
    onOpenImsakiye: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenMosques: () -> Unit = onOpenQibla,
    onOpenZikirmatik: () -> Unit,
    onOpenSalavatZikir: () -> Unit,
    onStartEsmaZikir: (String, String) -> Unit,
    onToggleDailyPrayer: (String, PrayerName) -> Unit,
    onMarkAllDailyPrayers: (String, List<PrayerName>) -> Unit = { _, _ -> },
    onAdjustKaza: (KazaPrayerType, Int) -> Unit,
    onAdjustFasting: (Int, Int) -> Unit,
    onAddSadaqah: (String, Double) -> Unit,
    onDeleteSadaqah: (String) -> Unit,
    onToggleFridayTask: (String, String) -> Unit,
    onChangeHadithFontScale: (Float) -> Unit,
    initialTool: ExploreTool? = null,
    onClearInitialTool: () -> Unit = {},
    onToolOpenChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val haptics = LocalHapticFeedback.current
    val isTr = strings.language == AppLanguage.TR
    var activeTool by rememberSaveable { mutableStateOf(initialTool) }
    var lastShownTool by remember { mutableStateOf(initialTool) }
    val gridListState = rememberLazyListState()
    val lifecycleOwner = LocalLifecycleOwner.current
    var fallbackTodayKey by remember(timeZoneId) {
        mutableStateOf(cityLocalDate(timeZoneId).format(DateTimeFormatter.ISO_LOCAL_DATE))
    }
    DisposableEffect(lifecycleOwner, timeZoneId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val latest = cityLocalDate(timeZoneId).format(DateTimeFormatter.ISO_LOCAL_DATE)
                if (fallbackTodayKey != latest) fallbackTodayKey = latest
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val todayKey = todayTimes?.dateKey ?: fallbackTodayKey

    LaunchedEffect(activeTool) {
        onToolOpenChanged(activeTool != null)
        if (activeTool != null) {
            lastShownTool = activeTool
        }
    }

    LaunchedEffect(initialTool, fridayKey, todayTimes) {
        if (initialTool != null) {
            if (initialTool == ExploreTool.FRIDAY_MODE && todayTimes != null && fridayKey == null) {
                activeTool = null
            } else {
                activeTool = initialTool
                lastShownTool = initialTool
            }
            onClearInitialTool()
        }
    }

    LaunchedEffect(activeTool, fridayKey, todayTimes) {
        if (activeTool == ExploreTool.FRIDAY_MODE && todayTimes != null && fridayKey == null) {
            activeTool = null
        }
    }

    BackHandler(enabled = activeTool != null) { activeTool = null }

    val todayLoggedCount = tracker.completedPrayersByDate[todayKey]?.size ?: 0
    val totalKazaCount = tracker.kazaCounts.values.sum()
    val isFridayActive = fridayKey != null
    val fridayCompletedCount = if (fridayKey != null && tracker.fridayDateKey == fridayKey) {
        tracker.fridayChecklistIds.size
    } else {
        0
    }

    val specialDaysTiles = remember(isFridayActive, fridayCompletedCount) {
        buildList {
            if (isFridayActive) {
                add(
                    ExploreTileSpec(
                        ExploreTool.FRIDAY_MODE,
                        "Cuma Modu",
                        "Friday Mode",
                        Icons.Rounded.Mosque,
                        TileEmerald,
                        badge = if (fridayCompletedCount > 0) "$fridayCompletedCount/5" else null
                    )
                )
            }
            add(ExploreTileSpec(ExploreTool.RAMADAN_MODE, "Ramazan Modu", "Ramadan Mode", Icons.Rounded.Bedtime, TileViolet))
            add(ExploreTileSpec(ExploreTool.RELIGIOUS_DAYS, "Dini Günler", "Holy Days", Icons.Rounded.Event, TileCrimson))
            add(ExploreTileSpec(null, "Hicri Takvim", "Hijri Schedule", Icons.Rounded.CalendarMonth, TileTealDeep, onAction = onOpenImsakiye))
        }
    }

    val prayerTiles = remember(todayLoggedCount, totalKazaCount) {
        listOf(
            ExploreTileSpec(
                ExploreTool.PRAYER_TRACKER,
                "Namaz Takibi",
                "Prayer Log",
                Icons.Rounded.CheckCircle,
                TileAmberOrange,
                badge = "$todayLoggedCount/5"
            ),
            ExploreTileSpec(
                ExploreTool.KAZA_PRAYERS,
                "Kaza Namazları",
                "Missed Prayers",
                Icons.Rounded.History,
                TileIndigo,
                badge = if (totalKazaCount > 0) "$totalKazaCount" else null
            ),
            ExploreTileSpec(ExploreTool.PRAYER_GUIDE_FARZ, "32 Farz & Rehber", "32 Fard & Guide", Icons.Rounded.School, TileOceanBlue),
            ExploreTileSpec(null, "Kıble Yönü", "Qibla Compass", Icons.Rounded.Explore, TileIndigoDeep, onAction = onOpenQibla),
            ExploreTileSpec(null, "Yakındaki Camiler", "Mosques", Icons.Rounded.Mosque, TileJade, onAction = onOpenMosques)
        )
    }

    val worshipTiles = remember {
        listOf(
            ExploreTileSpec(null, "Zikir Sayacı", "Tasbih", Icons.Rounded.AutoAwesome, TileEmerald, onAction = onOpenZikirmatik),
            ExploreTileSpec(ExploreTool.ESMA_UL_HUSNA, "Esmaül Hüsna", "99 Names", Icons.Rounded.AutoAwesome, TileGoldOchre, badge = "99"),
            ExploreTileSpec(ExploreTool.HADITH_COLLECTION, "Hadis-i Şerifler", "Hadiths", Icons.Rounded.FormatQuote, TileRoyalPurple),
            ExploreTileSpec(ExploreTool.SHORT_SURAHS, "Sık Okunan Sureler", "Short Surahs", Icons.AutoMirrored.Rounded.MenuBook, TileBronze)
        )
    }

    val calcTiles = remember(tracker.fastingDebtCount, tracker.sadaqahEntries.size) {
        listOf(
            ExploreTileSpec(ExploreTool.ZAKAT_CALC, "Zekât Hesapla", "Zakat Calc", Icons.Rounded.Calculate, TileForestGreen),
            ExploreTileSpec(
                ExploreTool.FASTING_DEBT,
                "Oruç Borcu",
                "Fasting Debt",
                Icons.Rounded.Checklist,
                TilePineTeal,
                badge = if (tracker.fastingDebtCount > 0) "${tracker.fastingDebtCount}" else null
            ),
            ExploreTileSpec(
                ExploreTool.SADAQAH_TRACKER,
                "Sadaka Takibi",
                "Sadaqah Log",
                Icons.Rounded.VolunteerActivism,
                TileLeafGreen,
                badge = if (tracker.sadaqahEntries.isNotEmpty()) "${tracker.sadaqahEntries.size}" else null
            )
        )
    }

    val shareTiles = remember {
        listOf(
            ExploreTileSpec(ExploreTool.GREETING_CARDS, "Tebrik Kartı", "Greeting Card", Icons.Rounded.CardGiftcard, TilePlum),
            ExploreTileSpec(ExploreTool.WIDGETS_GALLERY, "Widget'lar", "Widgets", Icons.Rounded.Widgets, EmeraldPrimary),
            ExploreTileSpec(ExploreTool.SEERAH, "Sîret & Salavât", "Prophet's Life", Icons.AutoMirrored.Rounded.MenuBook, TileAntiqueBronze)
        )
    }

    val onSelectTile: (ExploreTileSpec) -> Unit = { spec ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        spec.onAction?.invoke() ?: spec.tool?.let { activeTool = it }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.navExplore,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenSettings()
                },
                modifier = Modifier.testTag("explore_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = strings.settingsTitle,
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val columnCount = if (maxWidth >= 680.dp) 5 else 3
            LazyColumn(
                state = gridListState,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "seerah_hero") {
                    Card(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeTool = ExploreTool.SEERAH
                        },
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("explore_seerah_hero")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.linearGradient(listOf(EmeraldDark, EmeraldPrimary)))
                        ) {
                            IslamicStarOrnament(
                                color = GoldLight.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .size(96.dp)
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 12.dp)
                            )
                            Row(
                                modifier = Modifier.padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isTr) "Gönlümdeki Peygamber" else "Life of the Prophet (PBUH)",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (isTr) "Hayatı · Hicret · Veda Hutbesi · Salavât" else "Seerah · Hijrah · Farewell Sermon · Salawat",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = GoldLight
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }

                item(key = "widgets_banner") {
                    Card(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeTool = ExploreTool.WIDGETS_GALLERY
                        },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("explore_widgets_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Widgets,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isTr) "Ana Ekran Widget'ları (2x1, 2x2, 4x2)" else "Home Screen Widgets (2x1, 2x2, 4x2)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = if (isTr) "Canlı geri sayım ve vakit kartlarını ana ekrana ekleyin" else "Pin live prayer countdown cards to your home screen",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                        }
                    }
                }

                item(key = "cat_special_days") {
                    ExploreCategorySection(
                        title = if (isTr) "Özel Günler & Takvim" else "Special Days & Calendar",
                        tiles = specialDaysTiles,
                        isTr = isTr,
                        columns = columnCount,
                        onSelect = onSelectTile
                    )
                }

                item(key = "cat_prayer") {
                    ExploreCategorySection(
                        title = if (isTr) "Namaz" else "Prayer Tools",
                        tiles = prayerTiles,
                        isTr = isTr,
                        columns = columnCount,
                        onSelect = onSelectTile
                    )
                }

                item(key = "cat_worship") {
                    ExploreCategorySection(
                        title = if (isTr) "Zikir & Kur'an" else "Dhikr, Quran & Hadith",
                        tiles = worshipTiles,
                        isTr = isTr,
                        columns = columnCount,
                        onSelect = onSelectTile
                    )
                }

                item(key = "cat_calc") {
                    ExploreCategorySection(
                        title = if (isTr) "Hesaplama & Takip" else "Calculators & Trackers",
                        tiles = calcTiles,
                        isTr = isTr,
                        columns = columnCount,
                        onSelect = onSelectTile
                    )
                }

                item(key = "cat_share") {
                    ExploreCategorySection(
                        title = if (isTr) "Paylaşım & Araçlar" else "Sharing & Extras",
                        tiles = shareTiles,
                        isTr = isTr,
                        columns = columnCount,
                        onSelect = onSelectTile
                    )
                }
            }
        }
    }

    AnimatedVisibility(
        visible = activeTool != null,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(140)),
        modifier = Modifier.fillMaxSize()
    ) {
        val currentTool = activeTool ?: lastShownTool
        if (currentTool != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                ExploreToolDetailScaffold(
                    tool = currentTool,
                    isTr = isTr,
                    onBack = { activeTool = null }
                ) {
                    when (currentTool) {
                        ExploreTool.FRIDAY_MODE -> FridayModeView(
                            tracker = tracker,
                            fridayKey = fridayKey,
                            onToggleTask = onToggleFridayTask,
                            onOpenSalavatZikir = {
                                activeTool = null
                                onOpenSalavatZikir()
                            }
                        )
                        ExploreTool.RAMADAN_MODE -> RamadanModeView(
                            todayTimes = todayTimes,
                            tracker = tracker,
                            onAdjustFasting = onAdjustFasting
                        )
                        ExploreTool.RELIGIOUS_DAYS -> ReligiousDaysView(timeZoneId = timeZoneId)
                        ExploreTool.PRAYER_TRACKER -> PrayerTrackerView(
                            tracker = tracker,
                            todayKey = todayKey,
                            onTogglePrayer = onToggleDailyPrayer,
                            onMarkAll = onMarkAllDailyPrayers
                        )
                        ExploreTool.KAZA_PRAYERS -> KazaTrackerView(
                            tracker = tracker,
                            onAdjustKaza = onAdjustKaza
                        )
                        ExploreTool.PRAYER_GUIDE_FARZ -> PrayerGuideAndFarzView()
                        ExploreTool.ESMA_UL_HUSNA -> EsmaUlHusnaView(
                            onOpenInZikirmatik = { id, title ->
                                activeTool = null
                                onStartEsmaZikir(id, title)
                            }
                        )
                        ExploreTool.HADITH_COLLECTION -> HadithScreen(
                            fontScale = tracker.hadithFontScale,
                            onChangeFontScale = onChangeHadithFontScale,
                            onBack = null,
                            showHeader = false,
                            horizontalPadding = 0.dp
                        )
                        ExploreTool.SHORT_SURAHS -> SurahsView()
                        ExploreTool.ZAKAT_CALC -> ZakatCalculatorView()
                        ExploreTool.FASTING_DEBT -> FastingDebtView(
                            tracker = tracker,
                            onAdjustFasting = onAdjustFasting
                        )
                        ExploreTool.SADAQAH_TRACKER -> SadaqahTrackerView(
                            tracker = tracker,
                            timeZoneId = timeZoneId,
                            onAdd = onAddSadaqah,
                            onDelete = onDeleteSadaqah
                        )
                        ExploreTool.SEERAH -> SeerahView()
                        ExploreTool.GREETING_CARDS -> GreetingCardsView()
                        ExploreTool.WIDGETS_GALLERY -> WidgetsGalleryView(
                            todayTimes = todayTimes,
                            timeZoneId = timeZoneId
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun ExploreCategorySection(
    title: String,
    tiles: List<ExploreTileSpec>,
    isTr: Boolean,
    columns: Int,
    onSelect: (ExploreTileSpec) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(16.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.tertiary)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
        tiles.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { spec ->
                    val tag = spec.tool?.name?.lowercase() ?: spec.titleEn.lowercase().replace(' ', '_')
                    val displayTint = if (isDark) lerp(spec.tint, Color.White, 0.44f) else spec.tint
                    Surface(
                        onClick = { onSelect(spec) },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, displayTint.copy(alpha = if (isDark) 0.30f else 0.24f)),
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 108.dp)
                            .testTag("explore_tile_$tag")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 12.dp)
                        ) {
                            if (spec.badge != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = displayTint.copy(alpha = if (isDark) 0.20f else 0.14f),
                                    modifier = Modifier.align(Alignment.TopEnd)
                                ) {
                                    Text(
                                        text = spec.badge,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = displayTint,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = if (spec.badge != null) 14.dp else 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    displayTint.copy(alpha = if (isDark) 0.26f else 0.20f),
                                                    displayTint.copy(alpha = if (isDark) 0.12f else 0.08f)
                                                )
                                            )
                                        )
                                ) {
                                    Icon(
                                        imageVector = spec.icon,
                                        contentDescription = null,
                                        tint = displayTint,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (isTr) spec.titleTr else spec.titleEn,
                                    style = MaterialTheme.typography.labelLarge,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ExploreToolDetailScaffold(
    tool: ExploreTool,
    isTr: Boolean,
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    val title = when (tool) {
        ExploreTool.FRIDAY_MODE -> if (isTr) "Cuma Modu" else "Friday Mode"
        ExploreTool.RAMADAN_MODE -> if (isTr) "Ramazan Modu" else "Ramadan Mode"
        ExploreTool.RELIGIOUS_DAYS -> if (isTr) "Dini Günler" else "Religious Days"
        ExploreTool.PRAYER_TRACKER -> if (isTr) "Namaz Takibi" else "Prayer Log"
        ExploreTool.KAZA_PRAYERS -> if (isTr) "Kaza Namazları" else "Missed Prayers"
        ExploreTool.PRAYER_GUIDE_FARZ -> if (isTr) "32 Farz & Rehber" else "32 Fard & Guide"
        ExploreTool.ESMA_UL_HUSNA -> if (isTr) "Esmaül Hüsna" else "99 Names of Allah"
        ExploreTool.HADITH_COLLECTION -> if (isTr) "Hadis-i Şerifler" else "Hadith Collections"
        ExploreTool.SHORT_SURAHS -> if (isTr) "Sık Okunan Sureler" else "Short Surahs"
        ExploreTool.ZAKAT_CALC -> if (isTr) "Zekât Hesapla" else "Zakat Calculator"
        ExploreTool.FASTING_DEBT -> if (isTr) "Oruç Borcu" else "Fasting Debt"
        ExploreTool.SADAQAH_TRACKER -> if (isTr) "Sadaka Takibi" else "Sadaqah Log"
        ExploreTool.SEERAH -> if (isTr) "Gönlümdeki Peygamber" else "Seerah & Salawat"
        ExploreTool.GREETING_CARDS -> if (isTr) "Tebrik Kartları" else "Greeting Cards"
        ExploreTool.WIDGETS_GALLERY -> if (isTr) "Ana Ekran Widget'ları" else "Home Screen Widgets"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("explore_detail_back")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = LocalAppStrings.current.backLabel
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Box(modifier = Modifier.weight(1f)) {
            content()
        }
    }
}
