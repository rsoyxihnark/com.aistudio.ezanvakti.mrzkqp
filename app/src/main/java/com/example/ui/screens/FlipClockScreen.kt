package com.example.ui.screens

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.BatteryManager
import android.view.OrientationEventListener
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.domain.resolveCityZoneId
import com.example.localization.LocalAppStrings
import com.example.model.FlipClockDisplayMode
import com.example.model.FlipClockSize
import com.example.model.FlipClockTheme
import com.example.ui.viewmodel.CountdownState
import kotlinx.coroutines.delay
import java.time.Instant
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val SkyTopTeal = Color(0xFF08394F)
private val SkyMidTeal = Color(0xFF05293B)
private val SkyLowNavy = Color(0xFF031B29)
private val SkyDeepBase = Color(0xFF02111B)
private val HorizonMist = Color(0xFF0F4C63)
private val PineSilhouetteDark = Color(0xFF010D16)
private val PineSilhouetteMid = Color(0xFF021520)
private val MoonCream = Color(0xFFFFFCF0)
private val MoonSilverEdge = Color(0xFFBBD9E6)
private val CardNavyTop = Color(0xF008263A)
private val CardNavyBottom = Color(0xF2061E2F)
private val CardBorderSubtle = Color(0x523E8FA6)
private val SplitSeamDark = Color(0xFF020C14)
private val SplitSeamHighlight = Color(0x2E8AD6E8)
private val AccentTealSoft = Color(0xFF2EA8C4)
private val DigitPureWhite = Color(0xFFF6FCFF)
private val MetaIceWhite = Color(0xFFDCEEF5)
private val AmberNextTint = Color(0xFFFFCA6C)
private val BatteryLowRed = Color(0xFFFF7A6B)
private val BatteryChargeGreen = Color(0xFF5FE0A0)

private data class ClockPalette(
    val skyTop: Color,
    val skyMid: Color,
    val skyLow: Color,
    val skyBase: Color,
    val horizonGlow: Color,
    val silhouetteDark: Color,
    val silhouetteMid: Color,
    val moonGlowInner: Color,
    val moonGlowOuter: Color,
    val moonPrimary: Color,
    val moonSecondary: Color,
    val cardTop: Color,
    val cardBottom: Color,
    val cardBorder: Color,
    val seamDark: Color,
    val seamHighlight: Color,
    val pillBg: Color,
    val accentTint: Color,
    val digitColor: Color,
    val metaColor: Color,
    val nextTint: Color,
    val showSkyDecor: Boolean,
    val showPines: Boolean,
    val showMosque: Boolean
)

private fun paletteFor(theme: FlipClockTheme): ClockPalette = when (theme) {
    FlipClockTheme.MYSTIC_FOREST -> ClockPalette(
        skyTop = SkyTopTeal,
        skyMid = SkyMidTeal,
        skyLow = SkyLowNavy,
        skyBase = SkyDeepBase,
        horizonGlow = HorizonMist,
        silhouetteDark = PineSilhouetteDark,
        silhouetteMid = PineSilhouetteMid,
        moonGlowInner = Color(0x389ADAE8),
        moonGlowOuter = Color(0x14389DB5),
        moonPrimary = MoonCream,
        moonSecondary = MoonSilverEdge,
        cardTop = CardNavyTop,
        cardBottom = CardNavyBottom,
        cardBorder = CardBorderSubtle,
        seamDark = SplitSeamDark,
        seamHighlight = SplitSeamHighlight,
        pillBg = Color(0xC8031826),
        accentTint = AccentTealSoft,
        digitColor = DigitPureWhite,
        metaColor = MetaIceWhite,
        nextTint = AmberNextTint,
        showSkyDecor = true,
        showPines = true,
        showMosque = false
    )
    FlipClockTheme.AMOLED_BLACK -> ClockPalette(
        skyTop = Color.Black,
        skyMid = Color.Black,
        skyLow = Color.Black,
        skyBase = Color.Black,
        horizonGlow = Color.Black,
        silhouetteDark = Color.Black,
        silhouetteMid = Color.Black,
        moonGlowInner = Color.Transparent,
        moonGlowOuter = Color.Transparent,
        moonPrimary = Color.Transparent,
        moonSecondary = Color.Transparent,
        cardTop = Color(0xFF1A1B1F),
        cardBottom = Color(0xFF111215),
        cardBorder = Color(0xFF2E3138),
        seamDark = Color(0xFF040405),
        seamHighlight = Color(0x1EFFFFFF),
        pillBg = Color(0xD8121316),
        accentTint = Color(0xFFFFB74D),
        digitColor = Color(0xFFF4F4F6),
        metaColor = Color(0xFFC5C7CC),
        nextTint = AmberNextTint,
        showSkyDecor = false,
        showPines = false,
        showMosque = false
    )
    FlipClockTheme.DESERT_DUSK -> ClockPalette(
        skyTop = Color(0xFF1E1630),
        skyMid = Color(0xFF44233C),
        skyLow = Color(0xFF763C38),
        skyBase = Color(0xFF241418),
        horizonGlow = Color(0xFFD47B4E),
        silhouetteDark = Color(0xFF140B10),
        silhouetteMid = Color(0xFF2B151B),
        moonGlowInner = Color(0x38FFD399),
        moonGlowOuter = Color(0x14C86E42),
        moonPrimary = Color(0xFFFFF3DC),
        moonSecondary = Color(0xFFE8B480),
        cardTop = Color(0xEB2A1624),
        cardBottom = Color(0xEE1A0E18),
        cardBorder = Color(0x52D68A62),
        seamDark = Color(0xFF0E060B),
        seamHighlight = Color(0x2AFFC89E),
        pillBg = Color(0xC81D0F18),
        accentTint = Color(0xFFECA066),
        digitColor = Color(0xFFFFF7EE),
        metaColor = Color(0xFFF0D5BE),
        nextTint = Color(0xFFFFD07A),
        showSkyDecor = true,
        showPines = false,
        showMosque = true
    )
    FlipClockTheme.EMERALD_MOSQUE -> ClockPalette(
        skyTop = Color(0xFF0B3B31),
        skyMid = Color(0xFF072721),
        skyLow = Color(0xFF041814),
        skyBase = Color(0xFF020E0C),
        horizonGlow = Color(0xFF196E5B),
        silhouetteDark = Color(0xFF010B09),
        silhouetteMid = Color(0xFF031814),
        moonGlowInner = Color(0x38B9F2DC),
        moonGlowOuter = Color(0x142A9E82),
        moonPrimary = Color(0xFFFFFBEF),
        moonSecondary = Color(0xFFB8E2CE),
        cardTop = Color(0xF0082B23),
        cardBottom = Color(0xF2051F19),
        cardBorder = Color(0x523DA68B),
        seamDark = Color(0xFF010C09),
        seamHighlight = Color(0x2E8BE6C8),
        pillBg = Color(0xC8031A15),
        accentTint = Color(0xFF4CD1A8),
        digitColor = Color(0xFFF3FFF9),
        metaColor = Color(0xFFCFECE0),
        nextTint = Color(0xFFFFD07A),
        showSkyDecor = true,
        showPines = false,
        showMosque = true
    )
}

internal fun resolvePhysicalLandscapeOrientation(degrees: Int, current: Int?): Int? {
    if (degrees == OrientationEventListener.ORIENTATION_UNKNOWN) return current
    val normalized = ((degrees % 360) + 360) % 360
    return when {
        normalized in 235..305 -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        normalized in 55..125 -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
        normalized in 0..35 || normalized in 325..360 -> null
        else -> current
    }
}

internal fun resolvePhysicalLandscapeFromAccel(
    x: Float,
    y: Float,
    z: Float,
    current: Int?
): Int? {
    val magSq = x * x + y * y + z * z
    if (magSq < 1f) return current
    val mag = kotlin.math.sqrt(magSq)
    val planar = kotlin.math.sqrt(x * x + y * y)
    if (planar / mag < 0.65f) return current
    val rawDeg = Math.toDegrees(kotlin.math.atan2(-x.toDouble(), y.toDouble())).toInt()
    val normalized = ((rawDeg % 360) + 360) % 360
    return when {
        normalized in 250..290 -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        normalized in 70..110 -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
        normalized in 0..35 || normalized in 325..360 -> null
        else -> current
    }
}

private data class BatterySnapshot(
    val percent: Int = -1,
    val isCharging: Boolean = false
)

@Composable
fun FlipClockScreen(
    cityName: String,
    timeZoneId: String?,
    countdown: CountdownState?,
    displayMode: FlipClockDisplayMode,
    clockTheme: FlipClockTheme = FlipClockTheme.MYSTIC_FOREST,
    clockSize: FlipClockSize = FlipClockSize.MEDIUM,
    forcedOrientation: Int?,
    isManualPreview: Boolean,
    onToggleDisplayMode: ((FlipClockDisplayMode) -> Unit)? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val palette = remember(clockTheme) { paletteFor(clockTheme) }
    val context = LocalContext.current
    val view = LocalView.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showControls by remember { mutableStateOf(isManualPreview) }
    var battery by remember { mutableStateOf(readBatterySnapshot(context)) }
    var lockedOrientation by remember(forcedOrientation) {
        mutableIntStateOf(forcedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE)
    }

    BackHandler(onBack = onDismiss)

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                battery = parseBatteryIntent(intent)
            }
        }
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val initial = ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        if (initial != null) {
            battery = parseBatteryIntent(initial)
        }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    DisposableEffect(context) {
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
                val resolved = resolvePhysicalLandscapeFromAccel(
                    x = filteredX,
                    y = filteredY,
                    z = filteredZ,
                    current = lockedOrientation
                )
                if (resolved != null && resolved != lockedOrientation) {
                    lockedOrientation = resolved
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
        onDispose { sensorManager.unregisterListener(listener) }
    }

    DisposableEffect(view) {
        val activity = view.context.findActivity()
        val previousOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        val previousKeepScreenOn = view.keepScreenOn
        view.keepScreenOn = true
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevAppearanceLightStatus = controller?.isAppearanceLightStatusBars
        val prevAppearanceLightNav = controller?.isAppearanceLightNavigationBars
        val prevBehavior = controller?.systemBarsBehavior
        controller?.apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        onDispose {
            view.keepScreenOn = previousKeepScreenOn
            activity?.requestedOrientation = previousOrientation
            controller?.apply {
                show(WindowInsetsCompat.Type.systemBars())
                if (prevBehavior != null) systemBarsBehavior = prevBehavior
                if (prevAppearanceLightStatus != null) isAppearanceLightStatusBars = prevAppearanceLightStatus
                if (prevAppearanceLightNav != null) isAppearanceLightNavigationBars = prevAppearanceLightNav
            }
        }
    }

    DisposableEffect(view, lockedOrientation) {
        val activity = view.context.findActivity()
        activity?.requestedOrientation = lockedOrientation
        onDispose {}
    }

    LaunchedEffect(Unit) {
        while (true) {
            val current = System.currentTimeMillis()
            nowMillis = current
            val sleepMs = (1000L - (current % 1000L)).coerceIn(80L, 1000L)
            delay(sleepMs)
        }
    }

    LaunchedEffect(showControls) {
        if (showControls) {
            delay(4_000L)
            showControls = false
        }
    }

    val zone = remember(timeZoneId) { resolveCityZoneId(timeZoneId) }
    val zonedNow = remember(nowMillis / 1000L, zone) {
        Instant.ofEpochMilli(nowMillis).atZone(zone)
    }

    val isCountdownMode = displayMode == FlipClockDisplayMode.NEXT_PRAYER && countdown != null
    val hourText = remember(zonedNow.hour, isCountdownMode, countdown?.hoursRemaining) {
        val value = if (isCountdownMode && countdown != null) countdown.hoursRemaining.coerceAtMost(99) else zonedNow.hour
        String.format(Locale.US, "%02d", value)
    }
    val minuteText = remember(zonedNow.minute, isCountdownMode, countdown?.minutesRemaining) {
        val value = if (isCountdownMode && countdown != null) countdown.minutesRemaining else zonedNow.minute
        String.format(Locale.US, "%02d", value)
    }
    val secondText = remember(zonedNow.second, isCountdownMode, countdown?.secondsRemaining) {
        val value = if (isCountdownMode && countdown != null) countdown.secondsRemaining else zonedNow.second
        String.format(Locale.US, "%02d", value)
    }
    val dateDotText = remember(zonedNow.year, zonedNow.monthValue, zonedNow.dayOfMonth) {
        String.format(Locale.US, "%02d.%02d.%04d", zonedNow.dayOfMonth, zonedNow.monthValue, zonedNow.year)
    }
    val weekdayText = remember(zonedNow.dayOfWeek, strings) {
        strings.weekdayFull(zonedNow.dayOfWeek.value)
    }
    val wallTimeText = remember(zonedNow.hour, zonedNow.minute) {
        String.format(Locale.US, "%02d:%02d", zonedNow.hour, zonedNow.minute)
    }

    val leftHeaderText = if (isCountdownMode && countdown != null) {
        "${strings.prayerName(countdown.nextPrayer)} · ${countdown.nextPrayerTime}"
    } else {
        dateDotText
    }
    val rightHeaderText = if (isCountdownMode) wallTimeText else weekdayText

    val driftAngle = ((zonedNow.minute * 60 + zonedNow.second) / 3600.0) * 2.0 * PI
    val driftOffsetX = (sin(driftAngle) * 5.0).dp
    val driftOffsetY = (cos(driftAngle * 0.5) * 3.0).dp

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(palette.skyBase)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { showControls = !showControls }
            .testTag("flip_clock_screen")
    ) {
        ScenicNightSkyBackground(
            palette = palette,
            modifier = Modifier.fillMaxSize()
        )

        val density = LocalDensity.current
        val mediumMaxW = (maxWidth.value - 84f) / 2f
        val mediumMaxH = (maxHeight.value - 88f) * 0.72f
        val mediumCardW = min(mediumMaxW, mediumMaxH * 1.14f).coerceIn(130f, 340f)

        val cardWidthDp: Float
        val cardHeightDp: Float
        val cardGap: Dp
        val cornerRadius: Dp
        val digitFontSize: TextUnit
        val secondsFontSize: TextUnit
        val headerFontSize: TextUnit
        val cardsTopPadding: Dp
        val headerGap: Dp

        when (clockSize) {
            FlipClockSize.SMALL -> {
                cardWidthDp = (mediumCardW * 0.76f).coerceIn(104f, 260f)
                cardHeightDp = (cardWidthDp * 0.86f).coerceIn(92f, 222f)
                cardGap = (cardWidthDp * 0.12f).coerceIn(14f, 30f).dp
                cornerRadius = (cardHeightDp * 0.11f).coerceIn(14f, 24f).dp
                digitFontSize = with(density) { (cardHeightDp * 0.68f).dp.toSp() }
                secondsFontSize = with(density) { (cardHeightDp * 0.12f).dp.toSp() }
                headerFontSize = with(density) { (cardHeightDp * 0.105f).coerceIn(12f, 19f).dp.toSp() }
                cardsTopPadding = 34.dp
                headerGap = 10.dp
            }
            FlipClockSize.MEDIUM -> {
                cardWidthDp = mediumCardW
                cardHeightDp = (cardWidthDp * 0.86f).coerceIn(118f, 285f)
                cardGap = (cardWidthDp * 0.105f).coerceIn(14f, 34f).dp
                cornerRadius = (cardHeightDp * 0.11f).coerceIn(16f, 28f).dp
                digitFontSize = with(density) { (cardHeightDp * 0.70f).dp.toSp() }
                secondsFontSize = with(density) { (cardHeightDp * 0.115f).dp.toSp() }
                headerFontSize = with(density) { (cardHeightDp * 0.095f).coerceIn(13f, 22f).dp.toSp() }
                cardsTopPadding = 34.dp
                headerGap = 10.dp
            }
            FlipClockSize.LARGE -> {
                val largeMaxW = (maxWidth.value - 44f) / 2f
                val largeMaxH = (maxHeight.value - 96f).coerceAtLeast(140f)
                cardHeightDp = min(largeMaxW * 0.86f, largeMaxH).coerceIn(145f, 380f)
                cardWidthDp = min(largeMaxW, cardHeightDp * 1.18f).coerceIn(160f, 460f)
                cardGap = (cardWidthDp * 0.055f).coerceIn(12f, 22f).dp
                cornerRadius = (cardHeightDp * 0.095f).coerceIn(18f, 32f).dp
                digitFontSize = with(density) { (cardHeightDp * 0.78f).dp.toSp() }
                secondsFontSize = with(density) { (cardHeightDp * 0.125f).dp.toSp() }
                headerFontSize = with(density) { (cardHeightDp * 0.075f).coerceIn(13f, 20f).dp.toSp() }
                cardsTopPadding = 38.dp
                headerGap = 6.dp
            }
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = palette.pillBg,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp)
                .border(
                    width = 1.dp,
                    color = palette.cardBorder,
                    shape = RoundedCornerShape(999.dp)
                )
                .testTag("flip_clock_location_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = if (isCountdownMode) palette.nextTint else palette.accentTint,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = cityName,
                    color = palette.metaColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.3.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (battery.percent in 0..100) {
            BatteryStatusBadge(
                percent = battery.percent,
                isCharging = battery.isCharging,
                labelColor = palette.metaColor,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 24.dp, top = 19.dp)
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = cardsTopPadding)
                .offset(x = driftOffsetX, y = driftOffsetY),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(cardGap)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = leftHeaderText,
                    color = if (isCountdownMode) palette.nextTint else palette.metaColor,
                    fontSize = headerFontSize,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
                Spacer(modifier = Modifier.height(headerGap))
                ScenicFlipDigitCard(
                    value = hourText,
                    width = cardWidthDp.dp,
                    height = cardHeightDp.dp,
                    fontSize = digitFontSize,
                    digitColor = if (isCountdownMode) palette.nextTint else palette.digitColor,
                    palette = palette,
                    cornerRadius = cornerRadius,
                    modifier = Modifier.testTag("flip_clock_hours")
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = rightHeaderText,
                    color = palette.metaColor,
                    fontSize = headerFontSize,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
                Spacer(modifier = Modifier.height(headerGap))
                Box {
                    ScenicFlipDigitCard(
                        value = minuteText,
                        width = cardWidthDp.dp,
                        height = cardHeightDp.dp,
                        fontSize = digitFontSize,
                        digitColor = if (isCountdownMode) palette.nextTint else palette.digitColor,
                        palette = palette,
                        cornerRadius = cornerRadius,
                        modifier = Modifier.testTag("flip_clock_minutes")
                    )
                    Text(
                        text = secondText,
                        color = if (isCountdownMode) {
                            palette.nextTint.copy(alpha = 0.9f)
                        } else {
                            palette.digitColor.copy(alpha = 0.92f)
                        },
                        fontSize = secondsFontSize,
                        fontWeight = FontWeight.Bold,
                        style = TextStyle(
                            fontFeatureSettings = "tnum",
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = (cardWidthDp * 0.055f).dp, bottom = (cardHeightDp * 0.05f).dp)
                            .testTag("flip_clock_seconds")
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showControls && onToggleDisplayMode != null,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(250)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
        ) {
            if (onToggleDisplayMode != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.pillBg,
                    modifier = Modifier.border(
                        width = 1.dp,
                        color = palette.cardBorder,
                        shape = RoundedCornerShape(999.dp)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            FlipClockDisplayMode.NORMAL_CLOCK to strings.clockModeOptionNormal,
                            FlipClockDisplayMode.NEXT_PRAYER to strings.clockModeOptionNextPrayer
                        ).forEach { (mode, label) ->
                            val selected = displayMode == mode
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (selected) palette.accentTint.copy(alpha = 0.30f) else Color.Transparent
                                    )
                                    .clickable { onToggleDisplayMode(mode) }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) palette.digitColor else palette.metaColor.copy(alpha = 0.72f),
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(250)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 56.dp, end = 18.dp)
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(palette.pillBg)
                    .border(1.dp, palette.cardBorder, CircleShape)
                    .testTag("flip_clock_close_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = strings.close,
                    tint = palette.digitColor
                )
            }
        }
    }
}

@Composable
private fun ScenicNightSkyBackground(
    palette: ClockPalette,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to palette.skyTop,
                    0.42f to palette.skyMid,
                    0.78f to palette.skyLow,
                    1.0f to palette.skyBase
                )
            )
        )

        if (!palette.showSkyDecor) return@Canvas

        val moonRadius = (min(w, h) * 0.088f).coerceIn(22.dp.toPx(), 42.dp.toPx())
        val moonCenter = Offset(
            x = moonRadius + 24.dp.toPx(),
            y = moonRadius + 16.dp.toPx()
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.moonGlowInner,
                    palette.moonGlowOuter,
                    Color.Transparent
                ),
                center = moonCenter,
                radius = moonRadius * 3.1f
            ),
            radius = moonRadius * 3.1f,
            center = moonCenter
        )

        val outerCircle = Path().apply {
            addOval(
                androidx.compose.ui.geometry.Rect(
                    left = moonCenter.x - moonRadius,
                    top = moonCenter.y - moonRadius,
                    right = moonCenter.x + moonRadius,
                    bottom = moonCenter.y + moonRadius
                )
            )
        }
        val cutoutCenter = Offset(
            x = moonCenter.x + moonRadius * 0.44f,
            y = moonCenter.y - moonRadius * 0.24f
        )
        val cutoutRadius = moonRadius * 0.86f
        val innerCircle = Path().apply {
            addOval(
                androidx.compose.ui.geometry.Rect(
                    left = cutoutCenter.x - cutoutRadius,
                    top = cutoutCenter.y - cutoutRadius,
                    right = cutoutCenter.x + cutoutRadius,
                    bottom = cutoutCenter.y + cutoutRadius
                )
            )
        }
        val crescentPath = Path().apply {
            op(outerCircle, innerCircle, PathOperation.Difference)
        }
        drawPath(
            path = crescentPath,
            brush = Brush.linearGradient(
                colors = listOf(palette.moonPrimary, palette.moonSecondary),
                start = Offset(moonCenter.x - moonRadius, moonCenter.y - moonRadius * 0.3f),
                end = Offset(moonCenter.x + moonRadius * 0.6f, moonCenter.y + moonRadius)
            )
        )

        drawSparkleStar(
            center = Offset(moonCenter.x + moonRadius * 1.18f, moonCenter.y - moonRadius * 0.35f),
            radius = moonRadius * 0.24f,
            color = palette.moonPrimary.copy(alpha = 0.88f)
        )
        drawSparkleStar(
            center = Offset(moonCenter.x + moonRadius * 0.66f, moonCenter.y - moonRadius * 0.72f),
            radius = moonRadius * 0.12f,
            color = palette.metaColor.copy(alpha = 0.65f)
        )

        val starPositions = listOf(
            0.26f to 0.10f, 0.33f to 0.06f, 0.64f to 0.10f,
            0.73f to 0.07f, 0.81f to 0.15f, 0.20f to 0.25f,
            0.77f to 0.27f, 0.88f to 0.23f, 0.15f to 0.36f
        )
        starPositions.forEachIndexed { idx, (sx, sy) ->
            drawCircle(
                color = palette.digitColor.copy(alpha = if (idx % 2 == 0) 0.42f else 0.24f),
                radius = if (idx % 3 == 0) 2.0f else 1.3f,
                center = Offset(w * sx, h * sy)
            )
        }

        val farHillPath = Path().apply {
            moveTo(0f, h * 0.84f)
            cubicTo(w * 0.24f, h * 0.77f, w * 0.52f, h * 0.86f, w * 0.78f, h * 0.79f)
            quadraticTo(w * 0.90f, h * 0.76f, w, h * 0.81f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = farHillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    palette.horizonGlow.copy(alpha = 0.30f),
                    palette.silhouetteMid.copy(alpha = 0.85f)
                ),
                startY = h * 0.76f,
                endY = h
            )
        )

        val nearHillPath = Path().apply {
            moveTo(0f, h * 0.92f)
            quadraticTo(w * 0.26f, h * 0.84f, w * 0.52f, h * 0.93f)
            quadraticTo(w * 0.78f, h * 0.98f, w, h * 0.88f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(path = nearHillPath, color = palette.silhouetteMid)

        if (palette.showPines) {
            drawPineTree(w * 0.03f, h * 1.0f, w * 0.048f, h * 0.28f, palette.silhouetteDark)
            drawPineTree(w * 0.075f, h * 1.0f, w * 0.036f, h * 0.21f, palette.silhouetteDark)
            drawPineTree(w * 0.12f, h * 1.0f, w * 0.030f, h * 0.15f, palette.silhouetteMid)
            drawPineTree(w * 0.165f, h * 1.0f, w * 0.025f, h * 0.11f, palette.silhouetteDark)

            drawPineTree(w * 0.84f, h * 1.0f, w * 0.026f, h * 0.13f, palette.silhouetteMid)
            drawPineTree(w * 0.885f, h * 1.0f, w * 0.034f, h * 0.19f, palette.silhouetteDark)
            drawPineTree(w * 0.93f, h * 1.0f, w * 0.042f, h * 0.25f, palette.silhouetteDark)
            drawPineTree(w * 0.975f, h * 1.0f, w * 0.048f, h * 0.30f, palette.silhouetteDark)
        }

        if (palette.showMosque) {
            drawMosqueSilhouette(
                baseX = w * 0.89f,
                baseY = h,
                scale = (min(w, h) * 0.0024f).coerceIn(0.65f, 1.3f),
                color = palette.silhouetteDark
            )
        }
    }
}

private fun DrawScope.drawMosqueSilhouette(
    baseX: Float,
    baseY: Float,
    scale: Float,
    color: Color
) {
    val s = scale * 1.dp.toPx()
    val domeRadius = 38f * s
    val domeCenterY = baseY - 40f * s

    drawRect(
        color = color,
        topLeft = Offset(baseX - 48f * s, baseY - 44f * s),
        size = Size(96f * s, 44f * s)
    )

    val mainDome = Path().apply {
        moveTo(baseX - domeRadius, domeCenterY)
        cubicTo(
            baseX - domeRadius, domeCenterY - domeRadius * 0.92f,
            baseX - domeRadius * 0.35f, domeCenterY - domeRadius * 1.18f,
            baseX, domeCenterY - domeRadius * 1.24f
        )
        cubicTo(
            baseX + domeRadius * 0.35f, domeCenterY - domeRadius * 1.18f,
            baseX + domeRadius, domeCenterY - domeRadius * 0.92f,
            baseX + domeRadius, domeCenterY
        )
        close()
    }
    drawPath(path = mainDome, color = color)

    drawLine(
        color = color,
        start = Offset(baseX, domeCenterY - domeRadius * 1.24f),
        end = Offset(baseX, domeCenterY - domeRadius * 1.56f),
        strokeWidth = 2.4f * s
    )

    listOf(-58f * s, 58f * s).forEach { offsetX ->
        val mx = baseX + offsetX
        val mw = 11f * s
        val mh = 118f * s
        drawRect(
            color = color,
            topLeft = Offset(mx - mw / 2f, baseY - mh),
            size = Size(mw, mh)
        )
        drawRect(
            color = color,
            topLeft = Offset(mx - mw * 0.78f, baseY - mh * 0.76f),
            size = Size(mw * 1.56f, 5f * s)
        )
        val spire = Path().apply {
            moveTo(mx - mw / 2f, baseY - mh)
            lineTo(mx, baseY - mh - 28f * s)
            lineTo(mx + mw / 2f, baseY - mh)
            close()
        }
        drawPath(path = spire, color = color)
    }
}

private fun DrawScope.drawSparkleStar(center: Offset, radius: Float, color: Color) {
    val inner = radius * 0.22f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x + inner, center.y - inner, center.x + radius, center.y)
        quadraticTo(center.x + inner, center.y + inner, center.x, center.y + radius)
        quadraticTo(center.x - inner, center.y + inner, center.x - radius, center.y)
        quadraticTo(center.x - inner, center.y - inner, center.x, center.y - radius)
        close()
    }
    drawPath(path = path, color = color)
}

private fun DrawScope.drawPineTree(
    centerX: Float,
    baseY: Float,
    halfWidth: Float,
    height: Float,
    color: Color
) {
    val tiers = 4
    for (i in 0 until tiers) {
        val ratioTop = i.toFloat() / tiers
        val ratioBot = (i + 1.35f).coerceAtMost(tiers.toFloat()) / tiers
        val topY = baseY - height * (1f - ratioTop * 0.72f)
        val botY = baseY - height * (1f - ratioBot * 0.88f)
        val tierHalfW = halfWidth * (0.48f + ratioTop * 0.56f)
        val path = Path().apply {
            moveTo(centerX, topY)
            lineTo(centerX - tierHalfW, botY)
            lineTo(centerX + tierHalfW, botY)
            close()
        }
        drawPath(path = path, color = color)
    }
}

@Composable
private fun BatteryStatusBadge(
    percent: Int,
    isCharging: Boolean,
    labelColor: Color,
    modifier: Modifier = Modifier
) {
    val fillColor = when {
        isCharging -> BatteryChargeGreen
        percent <= 20 -> BatteryLowRed
        else -> labelColor
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (isCharging) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = BatteryChargeGreen,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = "$percent%",
            color = labelColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
        Canvas(modifier = Modifier.size(width = 24.dp, height = 13.dp)) {
            val bodyW = size.width - 3.dp.toPx()
            val strokePx = 1.6.dp.toPx()
            drawRoundRect(
                color = labelColor.copy(alpha = 0.85f),
                topLeft = Offset(0f, 0f),
                size = Size(bodyW, size.height),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                style = Stroke(width = strokePx)
            )
            drawRoundRect(
                color = labelColor.copy(alpha = 0.85f),
                topLeft = Offset(bodyW + 1.dp.toPx(), size.height * 0.28f),
                size = Size(2.2.dp.toPx(), size.height * 0.44f),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
            )
            val innerPad = 2.6.dp.toPx()
            val availW = (bodyW - innerPad * 2f).coerceAtLeast(0f)
            val fillW = availW * (percent.coerceIn(0, 100) / 100f)
            if (fillW > 0f) {
                drawRoundRect(
                    color = fillColor,
                    topLeft = Offset(innerPad, innerPad),
                    size = Size(fillW, size.height - innerPad * 2f),
                    cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                )
            }
        }
    }
}

@Composable
private fun ScenicFlipDigitCard(
    value: String,
    width: Dp,
    height: Dp,
    fontSize: TextUnit,
    digitColor: Color,
    palette: ClockPalette,
    cornerRadius: Dp,
    animationDurationMs: Int = 460,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density
    var previousValue by remember { mutableStateOf(value) }
    var currentValue by remember { mutableStateOf(value) }
    val flipProgress = remember { Animatable(1f) }

    LaunchedEffect(value) {
        if (value != currentValue) {
            previousValue = currentValue
            currentValue = value
            flipProgress.snapTo(0f)
            flipProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = animationDurationMs,
                    easing = FastOutSlowInEasing
                )
            )
            previousValue = value
        }
    }

    val progress = flipProgress.value
    val isFlipping = progress < 0.999f
    val halfHeight = height / 2
    val cardShape = RoundedCornerShape(cornerRadius)
    val topShape = RoundedCornerShape(topStart = cornerRadius, topEnd = cornerRadius)
    val bottomShape = RoundedCornerShape(bottomStart = cornerRadius, bottomEnd = cornerRadius)

    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(cardShape)
            .border(width = 1.dp, color = palette.cardBorder, shape = cardShape)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScenicFlapHalf(
                text = currentValue,
                isTop = true,
                width = width,
                fullHeight = height,
                halfHeight = halfHeight,
                fontSize = fontSize,
                digitColor = digitColor,
                palette = palette,
                shape = topShape
            )
            ScenicFlapHalf(
                text = if (isFlipping) previousValue else currentValue,
                isTop = false,
                width = width,
                fullHeight = height,
                halfHeight = halfHeight,
                fontSize = fontSize,
                digitColor = digitColor,
                palette = palette,
                shape = bottomShape
            )
        }

        if (isFlipping && progress < 0.5f) {
            val foldAngle = -(progress / 0.5f) * 90f
            val shadeAlpha = (progress / 0.5f) * 0.42f
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        rotationX = foldAngle
                        cameraDistance = 14f * density
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    }
            ) {
                ScenicFlapHalf(
                    text = previousValue,
                    isTop = true,
                    width = width,
                    fullHeight = height,
                    halfHeight = halfHeight,
                    fontSize = fontSize,
                    digitColor = digitColor,
                    palette = palette,
                    shape = topShape
                )
                Box(
                    modifier = Modifier
                        .width(width)
                        .height(halfHeight)
                        .clip(topShape)
                        .background(Color.Black.copy(alpha = shadeAlpha))
                )
            }
        }

        if (isFlipping && progress >= 0.5f) {
            val unfoldAngle = (1f - (progress - 0.5f) / 0.5f) * 90f
            val shadeAlpha = (1f - (progress - 0.5f) / 0.5f) * 0.36f
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .graphicsLayer {
                        rotationX = unfoldAngle
                        cameraDistance = 14f * density
                        transformOrigin = TransformOrigin(0.5f, 0f)
                    }
            ) {
                ScenicFlapHalf(
                    text = currentValue,
                    isTop = false,
                    width = width,
                    fullHeight = height,
                    halfHeight = halfHeight,
                    fontSize = fontSize,
                    digitColor = digitColor,
                    palette = palette,
                    shape = bottomShape
                )
                Box(
                    modifier = Modifier
                        .width(width)
                        .height(halfHeight)
                        .clip(bottomShape)
                        .background(Color.Black.copy(alpha = shadeAlpha))
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(2.dp)
                .background(palette.seamDark)
        )
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 2.dp)
                .fillMaxWidth()
                .height(0.8.dp)
                .background(palette.seamHighlight)
        )
    }
}

@Composable
private fun ScenicFlapHalf(
    text: String,
    isTop: Boolean,
    width: Dp,
    fullHeight: Dp,
    halfHeight: Dp,
    fontSize: TextUnit,
    digitColor: Color,
    palette: ClockPalette,
    shape: RoundedCornerShape
) {
    val bgColor = if (isTop) palette.cardTop else palette.cardBottom
    Box(
        modifier = Modifier
            .width(width)
            .height(halfHeight)
            .clip(shape)
            .background(bgColor),
        contentAlignment = if (isTop) Alignment.TopCenter else Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(
                    align = if (isTop) Alignment.Top else Alignment.Bottom,
                    unbounded = true
                )
                .height(fullHeight),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = if (isTop) digitColor else digitColor.copy(alpha = 0.94f),
                fontSize = fontSize,
                lineHeight = fontSize,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                letterSpacing = (-2).sp,
                style = TextStyle(
                    fontFeatureSettings = "tnum",
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                )
            )
        }
    }
}

private fun readBatterySnapshot(context: Context): BatterySnapshot {
    val intent = runCatching {
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }.getOrNull() ?: return BatterySnapshot()
    return parseBatteryIntent(intent)
}

private fun parseBatteryIntent(intent: Intent): BatterySnapshot {
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL
    val pct = if (level >= 0 && scale > 0) (level * 100f / scale).toInt().coerceIn(0, 100) else -1
    return BatterySnapshot(percent = pct, isCharging = isCharging)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
