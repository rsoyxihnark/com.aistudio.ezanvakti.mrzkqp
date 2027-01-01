package com.example

import android.Manifest
import android.content.pm.ActivityInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.localization.AppStrings
import com.example.localization.LocalAppStrings
import com.example.localization.stringsFor
import com.example.notifications.PrayerNotificationHelper
import com.example.ui.components.CityPickerBottomSheet
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.ExploreTool
import com.example.ui.screens.FlipClockScreen
import com.example.ui.screens.ImsakiyeScreen
import com.example.ui.screens.resolvePhysicalLandscapeFromAccel
import com.example.ui.screens.QiblaMosquesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.screens.WorshipScreen
import com.example.ui.theme.VakitTheme
import com.example.ui.viewmodel.PrayerViewModel
import com.example.ui.viewmodel.QiblaMosqueViewModel
import com.example.ui.viewmodel.WorshipViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val ROUTE_MAIN = "main"
private const val ROUTE_SETTINGS = "settings"

enum class VakitDestination(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TODAY("today", Icons.Rounded.WbTwilight, Icons.Outlined.WbTwilight),
    CALENDAR("calendar", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    QIBLA("qibla", Icons.Rounded.Explore, Icons.Outlined.Explore),
    WORSHIP("worship", Icons.Rounded.Mosque, Icons.Outlined.Mosque),
    EXPLORE("explore", Icons.Rounded.GridView, Icons.Outlined.GridView);

    fun label(strings: AppStrings): String = when (this) {
        TODAY -> strings.navToday
        CALENDAR -> strings.navCalendar
        QIBLA -> strings.navQibla
        WORSHIP -> strings.navWorship
        EXPLORE -> strings.navExplore
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (resources.configuration.smallestScreenWidthDp < 600) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        enableEdgeToEdge()
        setContent {
            VakitRootApp()
        }
    }
}

@Composable
fun VakitRootApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val prayerViewModel: PrayerViewModel = viewModel()
    val qiblaViewModel: QiblaMosqueViewModel = viewModel()
    val worshipViewModel: WorshipViewModel = viewModel()

    val prefs by prayerViewModel.preferencesFlow.collectAsStateWithLifecycle()
    val strings = remember(prefs.language) { stringsFor(prefs.language) }

    var showCityPicker by rememberSaveable { mutableStateOf(false) }
    var pendingExploreTool by remember { mutableStateOf<ExploreTool?>(null) }
    var pendingQiblaTab by remember { mutableStateOf<Int?>(null) }
    var hasNotifPermission by remember {
        mutableStateOf(PrayerNotificationHelper.hasNotificationPermission(context))
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    var isAppResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isAppResumed = true
                    hasNotifPermission = PrayerNotificationHelper.hasNotificationPermission(context)
                    prayerViewModel.onAppResumed()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    isAppResumed = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun triggerGpsFetch() {
        prayerViewModel.fetchGpsLocation { resolvedCity ->
            showCityPicker = false
            scope.launch {
                snackbarHostState.showSnackbar(strings.gpsLocationSuccess(resolvedCity))
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            triggerGpsFetch()
        } else {
            prayerViewModel.reportLocationPermissionDenied()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted || PrayerNotificationHelper.hasNotificationPermission(context)
    }

    VakitTheme(themeMode = prefs.themeMode) {
        CompositionLocalProvider(LocalAppStrings provides strings) {
            val navController = rememberNavController()
            val backStackEntry by navController.currentBackStackEntryAsState()
            val navRoute = backStackEntry?.destination?.route ?: ROUTE_MAIN
            val pagerState = rememberPagerState(
                initialPage = 0,
                pageCount = { VakitDestination.entries.size }
            )
            var isExploreToolOpen by remember { mutableStateOf(false) }
            val currentDestination = VakitDestination.entries[pagerState.currentPage]
            val currentRoute = if (navRoute == ROUTE_SETTINGS) ROUTE_SETTINGS else currentDestination.route

            fun navigateToTab(destination: VakitDestination) {
                if (navRoute == ROUTE_SETTINGS) {
                    navController.popBackStack(ROUTE_MAIN, inclusive = false)
                }
                if (destination != VakitDestination.EXPLORE) {
                    isExploreToolOpen = false
                }
                val targetIndex = destination.ordinal
                if (pagerState.currentPage != targetIndex || pagerState.targetPage != targetIndex) {
                    scope.launch {
                        pagerState.animateScrollToPage(targetIndex)
                    }
                }
            }

            fun openSettings() {
                navController.navigate(ROUTE_SETTINGS) {
                    launchSingleTop = true
                }
            }

            var manualClockPreview by rememberSaveable { mutableStateOf(false) }
            var dismissedAutoClock by rememberSaveable { mutableStateOf(false) }
            var pendingLandscapeOrientation by remember { mutableStateOf<Int?>(null) }
            var physicalLandscapeOrientation by remember { mutableStateOf<Int?>(null) }

            val canAutoTriggerFlipClock = isAppResumed &&
                prefs.clockModeEnabled &&
                !showCityPicker &&
                navRoute == ROUTE_MAIN &&
                currentDestination == VakitDestination.TODAY

            DisposableEffect(context, canAutoTriggerFlipClock) {
                if (!canAutoTriggerFlipClock) {
                    pendingLandscapeOrientation = null
                    physicalLandscapeOrientation = null
                    if (!prefs.clockModeEnabled) {
                        dismissedAutoClock = false
                    }
                    return@DisposableEffect onDispose {}
                }
                val sensorManager = context.getSystemService(SensorManager::class.java)
                val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
                    ?: return@DisposableEffect onDispose {}
                var filteredX = 0f
                var filteredY = 0f
                var filteredZ = 0f
                var initialized = false
                val listener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent) {
                        val alpha = 0.2f
                        if (!initialized) {
                            filteredX = event.values[0]
                            filteredY = event.values[1]
                            filteredZ = event.values[2]
                            initialized = true
                        } else {
                            filteredX += alpha * (event.values[0] - filteredX)
                            filteredY += alpha * (event.values[1] - filteredY)
                            filteredZ += alpha * (event.values[2] - filteredZ)
                        }
                        val next = resolvePhysicalLandscapeFromAccel(
                            x = filteredX,
                            y = filteredY,
                            z = filteredZ,
                            current = pendingLandscapeOrientation
                        )
                        if (next != pendingLandscapeOrientation) {
                            pendingLandscapeOrientation = next
                        }
                    }

                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                }
                sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
                onDispose {
                    sensorManager.unregisterListener(listener)
                }
            }

            LaunchedEffect(pendingLandscapeOrientation, canAutoTriggerFlipClock) {
                if (!canAutoTriggerFlipClock) return@LaunchedEffect
                val target = pendingLandscapeOrientation
                if (target == null) {
                    if (physicalLandscapeOrientation != null) {
                        delay(800L)
                    }
                    physicalLandscapeOrientation = null
                    dismissedAutoClock = false
                } else if (physicalLandscapeOrientation == null) {
                    delay(1400L)
                    physicalLandscapeOrientation = target
                } else {
                    physicalLandscapeOrientation = target
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val autoLandscapeActive = canAutoTriggerFlipClock &&
                    physicalLandscapeOrientation != null &&
                    !dismissedAutoClock
                val showFlipClock = manualClockPreview || autoLandscapeActive
                val targetForcedOrientation = physicalLandscapeOrientation ?: ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                val useRail = maxWidth >= 680.dp
                val showNavChrome = currentRoute != ROUTE_SETTINGS

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (!useRail && showNavChrome) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                HorizontalDivider(
                                    thickness = 0.75.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 0.dp
                                ) {
                                    val navColors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    VakitDestination.entries.forEach { dest ->
                                        val selected = currentRoute == dest.route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateToTab(dest) },
                                            colors = navColors,
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = dest.label(strings)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = dest.label(strings),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            modifier = Modifier.testTag("nav_${dest.route}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail && showNavChrome) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                val railColors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                VakitDestination.entries.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateToTab(dest) },
                                        colors = railColors,
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label(strings)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = dest.label(strings),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag("rail_${dest.route}")
                                    )
                                }
                            }
                            VerticalDivider(
                                thickness = 0.75.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.fillMaxHeight()
                            )
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            NavHost(
                                navController = navController,
                                startDestination = ROUTE_MAIN,
                                enterTransition = {
                                    fadeIn(animationSpec = tween(200)) +
                                        scaleIn(initialScale = 0.985f, animationSpec = tween(200))
                                },
                                exitTransition = { fadeOut(animationSpec = tween(140)) },
                                popEnterTransition = {
                                    fadeIn(animationSpec = tween(200)) +
                                        scaleIn(initialScale = 0.985f, animationSpec = tween(200))
                                },
                                popExitTransition = {
                                    fadeOut(animationSpec = tween(150)) +
                                        scaleOut(targetScale = 0.985f, animationSpec = tween(150))
                                }
                            ) {
                                composable(ROUTE_MAIN) {
                                    val canHandleBackToToday =
                                        pagerState.currentPage != 0 &&
                                            !(currentDestination == VakitDestination.EXPLORE && isExploreToolOpen)
                                    BackHandler(enabled = canHandleBackToToday) {
                                        scope.launch {
                                            pagerState.animateScrollToPage(0)
                                        }
                                    }

                                    HorizontalPager(
                                        state = pagerState,
                                        beyondViewportPageCount = 0,
                                        userScrollEnabled = !(currentDestination == VakitDestination.EXPLORE && isExploreToolOpen),
                                        key = { page -> VakitDestination.entries[page].route },
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("main_pager")
                                    ) { page ->
                                        when (VakitDestination.entries[page]) {
                                            VakitDestination.TODAY -> {
                                                val homeState by prayerViewModel.homeUiState.collectAsStateWithLifecycle()
                                                TodayScreen(
                                                    state = homeState,
                                                    onOpenCityPicker = {
                                                        prayerViewModel.clearGpsFeedback()
                                                        showCityPicker = true
                                                    },
                                                    onTogglePrayerAlert = { prayer ->
                                                        val currentCfg = prefs.alertConfigs[prayer]
                                                        val nextEnabled = !(currentCfg?.enabled ?: false)
                                                        if (nextEnabled && !hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                        }
                                                        prayerViewModel.updatePrayerAlert(
                                                            prayer = prayer,
                                                            enabled = nextEnabled,
                                                            leadMinutesSet = currentCfg?.leadMinutesSet ?: setOf(0)
                                                        )
                                                    },
                                                    onOpenQibla = {
                                                        pendingQiblaTab = 0
                                                        navigateToTab(VakitDestination.QIBLA)
                                                    },
                                                    onOpenWorship = { navigateToTab(VakitDestination.WORSHIP) },
                                                    onOpenSettings = { openSettings() },
                                                    onOpenFridayMode = {
                                                        pendingExploreTool = ExploreTool.FRIDAY_MODE
                                                        navigateToTab(VakitDestination.EXPLORE)
                                                    }
                                                )
                                            }

                                            VakitDestination.CALENDAR -> {
                                                val calendarState by prayerViewModel.calendarUiState.collectAsStateWithLifecycle()
                                                ImsakiyeScreen(
                                                    state = calendarState,
                                                    onPreviousMonth = { prayerViewModel.changeCalendarMonth(-1) },
                                                    onNextMonth = { prayerViewModel.changeCalendarMonth(1) },
                                                    onJumpToToday = { prayerViewModel.jumpCalendarToToday() }
                                                )
                                            }

                                            VakitDestination.QIBLA -> {
                                                val qiblaState by qiblaViewModel.uiState.collectAsStateWithLifecycle()
                                                QiblaMosquesScreen(
                                                    state = qiblaState,
                                                    onSelectRadius = { qiblaViewModel.setSearchRadius(it) },
                                                    onRefreshMosques = { qiblaViewModel.refreshMosques() },
                                                    onEnsureMosquesLoaded = { qiblaViewModel.ensureMosquesLoaded() },
                                                    initialTab = pendingQiblaTab,
                                                    onClearInitialTab = { pendingQiblaTab = null }
                                                )
                                            }

                                            VakitDestination.WORSHIP -> {
                                                val worshipState by worshipViewModel.uiState.collectAsStateWithLifecycle()
                                                WorshipScreen(
                                                    state = worshipState,
                                                    onSelectPreset = { worshipViewModel.selectPreset(it) },
                                                    onAddCustomDhikr = { title, target ->
                                                        worshipViewModel.addCustomDhikrAndSelect(title, target)
                                                    },
                                                    onToggleFavoriteDhikr = { worshipViewModel.toggleFavoriteDhikr(it) },
                                                    onToggleFavoriteDua = { worshipViewModel.toggleFavoriteDua(it) },
                                                    onChangeHadithFontScale = { worshipViewModel.setHadithFontScale(it) },
                                                    onIncrement = { onDone -> worshipViewModel.increment(onDone) },
                                                    onDecrement = { worshipViewModel.decrement() },
                                                    onReset = { worshipViewModel.reset() },
                                                    onSetTarget = { worshipViewModel.setTarget(it) },
                                                    onDeleteCustomDhikr = { worshipViewModel.deleteCustomDhikr(it) }
                                                )
                                            }

                                            VakitDestination.EXPLORE -> {
                                                val todayTimes by prayerViewModel.todayTimesFlow.collectAsStateWithLifecycle()
                                                val worshipState by worshipViewModel.uiState.collectAsStateWithLifecycle()
                                                ExploreScreen(
                                                    todayTimes = todayTimes,
                                                    timeZoneId = prefs.selectedCity.timeZoneId,
                                                    tracker = worshipState.trackerState,
                                                    onOpenSettings = { openSettings() },
                                                    onOpenImsakiye = { navigateToTab(VakitDestination.CALENDAR) },
                                                    onOpenQibla = {
                                                        pendingQiblaTab = 0
                                                        navigateToTab(VakitDestination.QIBLA)
                                                    },
                                                    onOpenMosques = {
                                                        pendingQiblaTab = 1
                                                        navigateToTab(VakitDestination.QIBLA)
                                                    },
                                                    onOpenZikirmatik = { navigateToTab(VakitDestination.WORSHIP) },
                                                    onOpenSalavatZikir = {
                                                        worshipViewModel.selectPreset("salavat")
                                                        navigateToTab(VakitDestination.WORSHIP)
                                                    },
                                                    onStartEsmaZikir = { id, title ->
                                                        worshipViewModel.selectPresetFromEsma(id, title)
                                                        navigateToTab(VakitDestination.WORSHIP)
                                                    },
                                                    onToggleDailyPrayer = { dateKey, prayer ->
                                                        worshipViewModel.toggleDailyPrayer(dateKey, prayer)
                                                    },
                                                    onMarkAllDailyPrayers = { dateKey, prayers ->
                                                        worshipViewModel.markAllDailyPrayers(dateKey, prayers)
                                                    },
                                                    onAdjustKaza = { prayer, delta ->
                                                        worshipViewModel.adjustKaza(prayer, delta)
                                                    },
                                                    onAdjustFasting = { deltaDebt, deltaCompleted ->
                                                        worshipViewModel.adjustFastingDebt(deltaDebt, deltaCompleted)
                                                    },
                                                    onAddSadaqah = { note, amount ->
                                                        worshipViewModel.addSadaqah(note, amount)
                                                    },
                                                    onDeleteSadaqah = { worshipViewModel.deleteSadaqah(it) },
                                                    onToggleFridayTask = { dateKey, taskId ->
                                                        worshipViewModel.toggleFridayTask(dateKey, taskId)
                                                    },
                                                    onChangeHadithFontScale = { worshipViewModel.setHadithFontScale(it) },
                                                    initialTool = pendingExploreTool,
                                                    onClearInitialTool = { pendingExploreTool = null },
                                                    onToolOpenChanged = { open -> isExploreToolOpen = open }
                                                )
                                            }
                                        }
                                    }
                                }

                                composable(ROUTE_SETTINGS) {
                                    val nextAlert by prayerViewModel.nextAlertFlow.collectAsStateWithLifecycle()
                                    SettingsScreen(
                                        preferences = prefs,
                                        nextAlert = nextAlert,
                                        hasNotificationPermission = hasNotifPermission,
                                        onRequestNotificationPermission = {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                        },
                                        onUpdatePrayerAlert = { prayer, enabled, leads ->
                                            if (enabled && !hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                            prayerViewModel.updatePrayerAlert(prayer, enabled, leads)
                                        },
                                        onSetSoundMode = { prayerViewModel.setSoundMode(it) },
                                        onSetCalculationMethod = { prayerViewModel.setCalculationMethod(it) },
                                        onSetLanguage = { prayerViewModel.setLanguage(it) },
                                        onSetThemeMode = { prayerViewModel.setThemeMode(it) },
                                        onSetHourlyTimeAnnouncement = { prayerViewModel.setHourlyTimeAnnouncement(it) },
                                        onTestHourlyTimeAnnouncement = { prayerViewModel.testHourlyTimeAnnouncement() },
                                        onSetClockMode = { prayerViewModel.setClockMode(it) },
                                        onSetClockModeDisplay = { prayerViewModel.setClockModeDisplay(it) },
                                        onSetClockModeTheme = { prayerViewModel.setClockModeTheme(it) },
                                        onSetClockModeSize = { prayerViewModel.setClockModeSize(it) },
                                        onPreviewClockMode = { manualClockPreview = true },
                                        onSendTestNotification = { prayerViewModel.sendTestNotification() },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                            }
                        }
                    }
                }

                if (showFlipClock) {
                    val homeState by prayerViewModel.homeUiState.collectAsStateWithLifecycle()
                    FlipClockScreen(
                        cityName = prefs.selectedCity.name,
                        timeZoneId = prefs.selectedCity.timeZoneId,
                        countdown = homeState.countdown,
                        displayMode = prefs.clockModeDisplay,
                        clockTheme = prefs.clockModeTheme,
                        clockSize = prefs.clockModeSize,
                        forcedOrientation = targetForcedOrientation,
                        isManualPreview = manualClockPreview,
                        onToggleDisplayMode = { mode -> prayerViewModel.setClockModeDisplay(mode) },
                        onDismiss = {
                            manualClockPreview = false
                            dismissedAutoClock = true
                        }
                    )
                }
            }

            if (showCityPicker) {
                val gpsState by prayerViewModel.gpsUiState.collectAsStateWithLifecycle()
                CityPickerBottomSheet(
                    selectedCity = prefs.selectedCity,
                    isLocatingGps = gpsState.isLocating,
                    gpsFeedback = gpsState.feedback,
                    onSelectCity = { city ->
                        prayerViewModel.selectCity(city)
                    },
                    onRequestGps = {
                        val hasPerm = (context.applicationContext as VakitApplication)
                            .container.locationHelper.hasLocationPermission()
                        if (hasPerm) {
                            triggerGpsFetch()
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                    Manifest.permission.ACCESS_FINE_LOCATION
                                )
                            )
                        }
                    },
                    onDismiss = { showCityPicker = false }
                )
            }
        }
    }
}
