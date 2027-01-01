package com.example.ui.screens

import android.content.Context
import android.graphics.Paint
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.Surface
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.localization.LocalAppStrings
import com.example.model.AppLanguage
import com.example.model.CityOption
import com.example.ui.theme.KaabaSwatch
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private val starUnitCos = FloatArray(16) { i -> cos(Math.toRadians(i * 22.5 - 90.0)).toFloat() }
private val starUnitSin = FloatArray(16) { i -> sin(Math.toRadians(i * 22.5 - 90.0)).toFloat() }
private val tickUnitCos = FloatArray(72) { i -> cos(Math.toRadians(i * 5.0 - 90.0)).toFloat() }
private val tickUnitSin = FloatArray(72) { i -> sin(Math.toRadians(i * 5.0 - 90.0)).toFloat() }
private val cardinalUnitCos = FloatArray(4) { i -> cos(Math.toRadians(i * 90.0 - 90.0)).toFloat() }
private val cardinalUnitSin = FloatArray(4) { i -> sin(Math.toRadians(i * 90.0 - 90.0)).toFloat() }

@Composable
internal fun QiblaCompassPane(
    qiblaBearing: Double,
    city: CityOption,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    var rawAzimuth by remember { mutableFloatStateOf(0f) }
    var continuousAzimuth by remember { mutableFloatStateOf(0f) }
    var hasInitializedAzimuth by remember { mutableStateOf(false) }
    var sensorAvailable by remember { mutableStateOf(true) }
    var sensorAccuracy by remember { mutableIntStateOf(SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM) }
    var magneticInterference by remember { mutableStateOf(false) }
    var wasAligned by remember { mutableStateOf(false) }

    val magneticDeclination = remember(city.latitude, city.longitude) {
        GeomagneticField(
            city.latitude.toFloat(),
            city.longitude.toFloat(),
            0f,
            System.currentTimeMillis()
        ).declination
    }

    DisposableEffect(context, lifecycleOwner, magneticDeclination) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val geoRotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)
        val activeRotationSensor = rotationVector ?: geoRotationVector
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (activeRotationSensor == null && (accelerometer == null || magnetometer == null)) {
            sensorAvailable = false
            onDispose {}
        } else {
            val gravity = FloatArray(3)
            val geomagnetic = FloatArray(3)
            val rotVec = FloatArray(4)
            val rMat = FloatArray(9)
            val screenRMat = FloatArray(9)
            val iMat = FloatArray(9)
            var hasGravity = false
            var hasMag = false

            val displayManager = context.getSystemService(DisplayManager::class.java)

            fun queryDisplayRotation(): Int {
                return displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
            }

            var cachedRotation = queryDisplayRotation()
            val displayListener = object : DisplayManager.DisplayListener {
                override fun onDisplayAdded(displayId: Int) = Unit
                override fun onDisplayRemoved(displayId: Int) = Unit
                override fun onDisplayChanged(displayId: Int) {
                    if (displayId == Display.DEFAULT_DISPLAY) {
                        cachedRotation = queryDisplayRotation()
                    }
                }
            }
            displayManager?.registerDisplayListener(displayListener, Handler(Looper.getMainLooper()))

            var internalSmoothed = 0f
            var internalContinuous = 0f
            var needsSnap = true
            var isUprightMode = false
            var lastRotAcc = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM
            var lastMagAcc = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM
            var lastEstimatedLow = false
            var currentInterference = false

            fun resetTrackingState() {
                needsSnap = true
                hasGravity = false
                hasMag = false
                isUprightMode = false
                wasAligned = false
                currentInterference = false
                lastEstimatedLow = false
                magneticInterference = false
            }

            fun refreshSensorAccuracy() {
                val baseAcc = if (activeRotationSensor != null && magnetometer != null) {
                    minOf(lastRotAcc, lastMagAcc)
                } else if (activeRotationSensor != null) {
                    lastRotAcc
                } else {
                    lastMagAcc
                }
                val effective = when {
                    currentInterference || lastEstimatedLow -> SensorManager.SENSOR_STATUS_ACCURACY_LOW
                    baseAcc < 0 -> SensorManager.SENSOR_STATUS_UNRELIABLE
                    else -> baseAcc
                }
                if (effective != sensorAccuracy) {
                    sensorAccuracy = effective
                }
            }

            fun updateAzimuthFromRotationMatrix(smoothingAlpha: Float) {
                val activeMat = when (cachedRotation) {
                    Surface.ROTATION_90 -> {
                        SensorManager.remapCoordinateSystem(
                            rMat, SensorManager.AXIS_MINUS_Y, SensorManager.AXIS_X, screenRMat
                        )
                        screenRMat
                    }
                    Surface.ROTATION_180 -> {
                        SensorManager.remapCoordinateSystem(
                            rMat, SensorManager.AXIS_MINUS_X, SensorManager.AXIS_MINUS_Y, screenRMat
                        )
                        screenRMat
                    }
                    Surface.ROTATION_270 -> {
                        SensorManager.remapCoordinateSystem(
                            rMat, SensorManager.AXIS_Y, SensorManager.AXIS_MINUS_X, screenRMat
                        )
                        screenRMat
                    }
                    else -> rMat
                }

                val (targetDeg, nextUpright) = extractTrueAzimuthWithMode(
                    rMat = activeMat,
                    magneticDeclinationDeg = magneticDeclination,
                    currentlyUpright = isUprightMode
                )
                isUprightMode = nextUpright
                if (!targetDeg.isFinite()) return
                if (needsSnap || !hasInitializedAzimuth) {
                    internalSmoothed = targetDeg
                    internalContinuous = targetDeg
                    rawAzimuth = targetDeg
                    continuousAzimuth = targetDeg
                    needsSnap = false
                    hasInitializedAzimuth = true
                } else {
                    val (nextSmoothed, nextContinuous) = smoothCompassStep(
                        currentSmoothed = internalSmoothed,
                        currentContinuous = internalContinuous,
                        targetDeg = targetDeg,
                        alpha = smoothingAlpha
                    )
                    internalSmoothed = nextSmoothed
                    internalContinuous = nextContinuous
                    if (abs(nextContinuous - continuousAzimuth) >= 0.25f) {
                        rawAzimuth = nextSmoothed
                        continuousAzimuth = nextContinuous
                    }
                }
            }

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    when (event.sensor.type) {
                        Sensor.TYPE_ROTATION_VECTOR,
                        Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR -> {
                            lastEstimatedLow = event.values.size >= 5 && event.values[4] >= 0f && event.values[4] > 0.35f
                            lastRotAcc = event.accuracy
                            refreshSensorAccuracy()
                            if (event.values.size < 3) return
                            val x = event.values[0]
                            val y = event.values[1]
                            val z = event.values[2]
                            if (!x.isFinite() || !y.isFinite() || !z.isFinite()) return
                            val xyzSq = x * x + y * y + z * z
                            if (xyzSq > 1.0001f) {
                                val invNorm = 1f / sqrt(xyzSq)
                                rotVec[0] = x * invNorm
                                rotVec[1] = y * invNorm
                                rotVec[2] = z * invNorm
                                rotVec[3] = 0f
                                SensorManager.getRotationMatrixFromVector(rMat, rotVec)
                            } else if (event.values.size >= 4 && event.values[3].isFinite()) {
                                System.arraycopy(event.values, 0, rotVec, 0, 4)
                                val qSq = xyzSq + rotVec[3] * rotVec[3]
                                if (qSq < 0.001f) return
                                if (abs(qSq - 1f) > 0.01f) {
                                    val invQ = 1f / sqrt(qSq)
                                    rotVec[0] *= invQ
                                    rotVec[1] *= invQ
                                    rotVec[2] *= invQ
                                    rotVec[3] *= invQ
                                }
                                SensorManager.getRotationMatrixFromVector(rMat, rotVec)
                            } else {
                                SensorManager.getRotationMatrixFromVector(rMat, event.values)
                            }
                            updateAzimuthFromRotationMatrix(smoothingAlpha = 0.28f)
                        }
                        Sensor.TYPE_ACCELEROMETER -> {
                            if (activeRotationSensor != null || event.values.size < 3) return
                            if (!hasGravity) {
                                System.arraycopy(event.values, 0, gravity, 0, 3)
                                hasGravity = true
                            } else {
                                val alpha = 0.60f
                                for (i in 0..2) {
                                    gravity[i] = alpha * gravity[i] + (1 - alpha) * event.values[i]
                                }
                            }
                            if (hasMag && SensorManager.getRotationMatrix(rMat, iMat, gravity, geomagnetic)) {
                                updateAzimuthFromRotationMatrix(smoothingAlpha = 0.22f)
                            }
                        }
                        Sensor.TYPE_MAGNETIC_FIELD -> {
                            if (event.values.size < 3) return
                            val mx = event.values[0]
                            val my = event.values[1]
                            val mz = event.values[2]
                            if (mx.isFinite() && my.isFinite() && mz.isFinite()) {
                                val fieldUt = sqrt(mx * mx + my * my + mz * mz)
                                val nextInterference = fieldUt < 15f || fieldUt > 75f
                                if (nextInterference != currentInterference) {
                                    currentInterference = nextInterference
                                    magneticInterference = nextInterference
                                }
                            }
                            lastMagAcc = event.accuracy
                            refreshSensorAccuracy()
                            if (activeRotationSensor != null) return
                            if (!hasMag) {
                                System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                                hasMag = true
                            } else {
                                val alpha = 0.50f
                                for (i in 0..2) {
                                    geomagnetic[i] = alpha * geomagnetic[i] + (1 - alpha) * event.values[i]
                                }
                            }
                            if (hasGravity && SensorManager.getRotationMatrix(rMat, iMat, gravity, geomagnetic)) {
                                updateAzimuthFromRotationMatrix(smoothingAlpha = 0.22f)
                            }
                        }
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                    when (sensor?.type) {
                        Sensor.TYPE_MAGNETIC_FIELD -> {
                            lastMagAcc = accuracy
                            refreshSensorAccuracy()
                        }
                        Sensor.TYPE_ROTATION_VECTOR,
                        Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR -> {
                            lastRotAcc = accuracy
                            refreshSensorAccuracy()
                        }
                    }
                }
            }

            var isRegistered = false
            fun registerSensors() {
                if (isRegistered) return
                isRegistered = true
                if (activeRotationSensor != null) {
                    sensorManager.registerListener(listener, activeRotationSensor, SensorManager.SENSOR_DELAY_GAME)
                    if (magnetometer != null) {
                        sensorManager.registerListener(listener, magnetometer, SensorManager.SENSOR_DELAY_UI)
                    }
                } else {
                    sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_GAME)
                    sensorManager.registerListener(listener, magnetometer, SensorManager.SENSOR_DELAY_GAME)
                }
            }

            fun unregisterSensors() {
                if (!isRegistered) return
                isRegistered = false
                sensorManager.unregisterListener(listener)
            }

            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                registerSensors()
            }
            val lifecycleObserver = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> {
                        resetTrackingState()
                        cachedRotation = queryDisplayRotation()
                        registerSensors()
                    }
                    Lifecycle.Event.ON_PAUSE -> {
                        resetTrackingState()
                        unregisterSensors()
                    }
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

            onDispose {
                lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
                displayManager?.unregisterDisplayListener(displayListener)
                resetTrackingState()
                unregisterSensors()
            }
        }
    }

    val diffRaw = ((qiblaBearing.toFloat() - rawAzimuth + 540f) % 360f) - 180f
    val isAligned = sensorAvailable && hasInitializedAzimuth && computeQiblaAlignment(diffRaw, wasAligned)
    LaunchedEffect(isAligned) {
        wasAligned = isAligned
        if (isAligned) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val dialRotation = if (hasInitializedAzimuth) -continuousAzimuth else 0f
    val qiblaPointerAngle = qiblaBearing.toFloat() + dialRotation
    val primaryCol = MaterialTheme.colorScheme.primary
    val tertiaryCol = MaterialTheme.colorScheme.tertiary
    val surfaceCol = MaterialTheme.colorScheme.surface
    val surfaceVariantCol = MaterialTheme.colorScheme.surfaceVariant
    val outlineCol = MaterialTheme.colorScheme.outline
    val onSurfaceCol = MaterialTheme.colorScheme.onSurface
    val errorCol = MaterialTheme.colorScheme.error

    val statusColor by animateColorAsState(
        targetValue = if (isAligned) primaryCol else tertiaryCol,
        label = "qibla_status_color"
    )
    val alignedPulseTransition = rememberInfiniteTransition(label = "qibla_aligned_pulse")
    val alignedHaloAlpha by alignedPulseTransition.animateFloat(
        initialValue = 0.12f,
        targetValue = 0.36f,
        animationSpec = infiniteRepeatable(animation = tween(1100), repeatMode = RepeatMode.Reverse),
        label = "aligned_halo"
    )

    val cardinalTextPaint = remember(density, strings.language) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = with(density) { 13.dp.toPx() }
            isFakeBoldText = true
        }
    }

    val cardinals = remember(strings.language) {
        if (strings.language == AppLanguage.TR) listOf("K", "D", "G", "B")
        else listOf("N", "E", "S", "W")
    }

    val topMarker = remember { Path() }
    val needlePath = remember { Path() }
    val tailPath = remember { Path() }
    val starPath = remember { Path() }

    val statusBanner: @Composable () -> Unit = {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = statusColor.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, statusColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp, horizontal = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isAligned) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = when {
                        !sensorAvailable || !hasInitializedAzimuth ->
                            "${strings.qiblaAngleLabel}: ${((qiblaBearing.roundToInt() % 360) + 360) % 360}° (${strings.cardinalDirection(qiblaBearing)})"
                        isAligned -> strings.qiblaAligned
                        diffRaw > 0 -> "${strings.turnRightToQibla} (${diffRaw.roundToInt()}°)"
                        else -> "${strings.turnLeftToQibla} (${abs(diffRaw).roundToInt()}°)"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = statusColor,
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    val accuracyBadge: @Composable () -> Unit = {
        if (sensorAvailable) {
            val (accText, accColor) = when (sensorAccuracy) {
                SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> strings.compassAccuracyHigh to primaryCol
                SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> strings.compassAccuracyMedium to tertiaryCol
                else -> strings.compassAccuracyLow to errorCol
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accColor.copy(alpha = 0.12f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(accColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = accText,
                        style = MaterialTheme.typography.labelMedium,
                        color = accColor
                    )
                }
            }
        }
    }

    val compassDial: @Composable (Dp) -> Unit = { dialSize ->
        val isCompactDial = dialSize < 210.dp
        val cardinalSizePx = with(density) { (if (isCompactDial) 11.dp else 13.dp).toPx() }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(dialSize)
                .testTag("qibla_compass_dial")
        ) {
            Spacer(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        cardinalTextPaint.textSize = cardinalSizePx
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = size.minDimension / 2f - 14.dp.toPx()
                        val alignedHaloR = radius + 14.dp.toPx()
                        val proximityHaloR = radius + 10.dp.toPx()
                        val arcTopLeft = Offset(center.x - radius, center.y - radius)
                        val arcSize = Size(radius * 2f, radius * 2f)
                        val arcStroke = Stroke(width = (if (isCompactDial) 5.5.dp else 7.dp).toPx(), cap = StrokeCap.Round)
                        val markerTipOffset = 11.dp.toPx()
                        val markerBaseOffset = 2.dp.toPx()
                        val markerHalfW = 6.dp.toPx()
                        val ringStrokeAligned = Stroke(width = 4.5.dp.toPx())
                        val ringStrokeNormal = Stroke(width = 3.dp.toPx())
                        val innerThinStroke = Stroke(width = 1.dp.toPx())
                        val starStroke = Stroke(width = 1.2.dp.toPx())
                        val innerRingR = radius - 5.dp.toPx()
                        val tickEnd = radius - 3.dp.toPx()
                        val majorStart = radius - (if (isCompactDial) 10.dp else 13.dp).toPx()
                        val interStart = radius - (if (isCompactDial) 8.dp else 10.dp).toPx()
                        val midStart = radius - (if (isCompactDial) 6.5.dp else 8.dp).toPx()
                        val minorStart = radius - 4.5.dp.toPx()
                        val majorStroke = 2.4.dp.toPx()
                        val midStroke = 1.4.dp.toPx()
                        val minorStroke = 0.9.dp.toPx()
                        val labelR = radius - (if (isCompactDial) 21.dp else 27.dp).toPx()
                        val labelOffsetY = (if (isCompactDial) 3.8.dp else 4.5.dp).toPx()
                        val guideR1 = radius * 0.72f
                        val crossR = radius * 0.44f
                        val needleTipY = center.y - radius * 0.66f
                        val needleHalfW = (if (isCompactDial) 9.dp else 11.dp).toPx()
                        val needleNotch = (if (isCompactDial) 8.dp else 10.dp).toPx()
                        val tailLen = radius * 0.42f
                        val tailHalfW = (if (isCompactDial) 5.dp else 6.dp).toPx()
                        val kaabaSize = (if (isCompactDial) 12.dp else 15.dp).toPx()
                        val kaabaGap = 3.dp.toPx()
                        val hubOuterR = (if (isCompactDial) 9.dp else 11.dp).toPx()
                        val hubInnerR = (if (isCompactDial) 3.8.dp else 4.5.dp).toPx()
                        val crossStrokeW = 1.dp.toPx()

                        val dialSurfaceBrush = Brush.radialGradient(
                            colors = listOf(surfaceCol, surfaceVariantCol.copy(alpha = 0.48f)),
                            center = center,
                            radius = radius
                        )
                        val alignedHaloBrush = Brush.radialGradient(
                            colors = listOf(primaryCol, Color.Transparent),
                            center = center,
                            radius = alignedHaloR
                        )
                        val proximityHaloBrush = Brush.radialGradient(
                            colors = listOf(tertiaryCol, Color.Transparent),
                            center = center,
                            radius = proximityHaloR
                        )

                        onDrawBehind {
                            if (isAligned) {
                                drawCircle(
                                    brush = alignedHaloBrush,
                                    radius = alignedHaloR,
                                    center = center,
                                    alpha = alignedHaloAlpha
                                )
                            } else if (sensorAvailable && hasInitializedAzimuth) {
                                if (abs(diffRaw) <= 12f) {
                                    val proximity = (1f - (abs(diffRaw) / 12f)).coerceIn(0f, 1f)
                                    drawCircle(
                                        brush = proximityHaloBrush,
                                        radius = proximityHaloR,
                                        center = center,
                                        alpha = 0.22f * proximity
                                    )
                                }
                                drawArc(
                                    color = tertiaryCol.copy(alpha = if (abs(diffRaw) <= 22f) 0.42f else 0.20f),
                                    startAngle = -90f,
                                    sweepAngle = diffRaw,
                                    useCenter = false,
                                    topLeft = arcTopLeft,
                                    size = arcSize,
                                    style = arcStroke
                                )
                            }

                            topMarker.reset()
                            topMarker.moveTo(center.x, center.y - radius - markerTipOffset)
                            topMarker.lineTo(center.x - markerHalfW, center.y - radius - markerBaseOffset)
                            topMarker.lineTo(center.x + markerHalfW, center.y - radius - markerBaseOffset)
                            topMarker.close()
                            drawPath(path = topMarker, color = if (isAligned) primaryCol else tertiaryCol)

                            drawCircle(
                                brush = dialSurfaceBrush,
                                radius = radius,
                                center = center
                            )
                            drawCircle(
                                color = if (isAligned) primaryCol else tertiaryCol,
                                radius = radius,
                                center = center,
                                style = if (isAligned) ringStrokeAligned else ringStrokeNormal
                            )
                            drawCircle(
                                color = (if (isAligned) primaryCol else tertiaryCol).copy(alpha = 0.22f),
                                radius = innerRingR,
                                center = center,
                                style = innerThinStroke
                            )

                            val starOuterR = radius * 0.41f
                            val starInnerR = starOuterR * 0.44f
                            starPath.reset()
                            for (i in 0 until 16) {
                                val sr = if (i % 2 == 0) starOuterR else starInnerR
                                val sx = center.x + sr * starUnitCos[i]
                                val sy = center.y + sr * starUnitSin[i]
                                if (i == 0) starPath.moveTo(sx, sy) else starPath.lineTo(sx, sy)
                            }
                            starPath.close()
                            drawPath(
                                path = starPath,
                                color = if (isAligned) primaryCol.copy(alpha = 0.22f) else tertiaryCol.copy(alpha = 0.16f),
                                style = starStroke
                            )

                            rotate(degrees = dialRotation, pivot = center) {
                                for (idx in 0 until 72) {
                                    val deg = idx * 5
                                    val isMajor = deg % 30 == 0
                                    val isMid = deg % 15 == 0
                                    val isIntercardinal = deg % 45 == 0 && deg % 90 != 0
                                    val tickStart = when {
                                        isMajor -> majorStart
                                        isIntercardinal -> interStart
                                        isMid -> midStart
                                        else -> minorStart
                                    }
                                    val cosV = tickUnitCos[idx]
                                    val sinV = tickUnitSin[idx]
                                    drawLine(
                                        color = when {
                                            deg == 0 -> errorCol
                                            isIntercardinal -> tertiaryCol.copy(alpha = 0.85f)
                                            isMajor -> onSurfaceCol.copy(alpha = 0.6f)
                                            else -> outlineCol.copy(alpha = 0.55f)
                                        },
                                        start = Offset(center.x + tickStart * cosV, center.y + tickStart * sinV),
                                        end = Offset(center.x + tickEnd * cosV, center.y + tickEnd * sinV),
                                        strokeWidth = when {
                                            isMajor -> majorStroke
                                            isMid -> midStroke
                                            else -> minorStroke
                                        },
                                        cap = StrokeCap.Round
                                    )
                                }

                                cardinals.forEachIndexed { i, label ->
                                    val lx = center.x + labelR * cardinalUnitCos[i]
                                    val ly = center.y + labelR * cardinalUnitSin[i] + labelOffsetY
                                    cardinalTextPaint.color = if (i == 0) errorCol.toArgb() else onSurfaceCol.toArgb()
                                    drawContext.canvas.nativeCanvas.drawText(label, lx, ly, cardinalTextPaint)
                                }
                            }

                            drawCircle(
                                color = tertiaryCol.copy(alpha = 0.26f),
                                radius = guideR1,
                                center = center,
                                style = innerThinStroke
                            )
                            drawCircle(
                                color = outlineCol.copy(alpha = 0.22f),
                                radius = crossR,
                                center = center,
                                style = innerThinStroke
                            )
                            drawLine(
                                color = outlineCol.copy(alpha = 0.16f),
                                start = Offset(center.x - crossR, center.y),
                                end = Offset(center.x + crossR, center.y),
                                strokeWidth = crossStrokeW
                            )
                            drawLine(
                                color = outlineCol.copy(alpha = 0.16f),
                                start = Offset(center.x, center.y - crossR),
                                end = Offset(center.x, center.y + crossR),
                                strokeWidth = crossStrokeW
                            )

                            rotate(degrees = qiblaPointerAngle, pivot = center) {
                                needlePath.reset()
                                needlePath.moveTo(center.x, needleTipY)
                                needlePath.lineTo(center.x - needleHalfW, center.y)
                                needlePath.lineTo(center.x, center.y - needleNotch)
                                needlePath.lineTo(center.x + needleHalfW, center.y)
                                needlePath.close()
                                drawPath(
                                    path = needlePath,
                                    color = if (isAligned) primaryCol else tertiaryCol
                                )

                                tailPath.reset()
                                tailPath.moveTo(center.x, center.y + tailLen)
                                tailPath.lineTo(center.x - tailHalfW, center.y)
                                tailPath.lineTo(center.x + tailHalfW, center.y)
                                tailPath.close()
                                drawPath(
                                    path = tailPath,
                                    color = onSurfaceCol.copy(alpha = 0.22f)
                                )

                                val kaabaTopLeft = Offset(center.x - kaabaSize / 2f, needleTipY - kaabaSize - kaabaGap)
                                drawRect(
                                    color = KaabaSwatch,
                                    topLeft = kaabaTopLeft,
                                    size = Size(kaabaSize, kaabaSize)
                                )
                                drawRect(
                                    color = tertiaryCol,
                                    topLeft = Offset(kaabaTopLeft.x, kaabaTopLeft.y + kaabaSize * 0.28f),
                                    size = Size(kaabaSize, kaabaSize * 0.18f)
                                )
                            }

                            drawCircle(color = primaryCol, radius = hubOuterR, center = center)
                            drawCircle(color = tertiaryCol, radius = hubInnerR, center = center)
                        }
                    }
            )
        }
    }

    val metricAndHintContent: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricTile(
                    label = strings.qiblaAngleLabel,
                    value = "${((qiblaBearing.roundToInt() % 360) + 360) % 360}° ${strings.cardinalDirection(qiblaBearing)}",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = strings.deviceHeadingLabel,
                    value = if (sensorAvailable && hasInitializedAzimuth) {
                        "${((rawAzimuth.roundToInt() % 360) + 360) % 360}° ${strings.cardinalDirection(rawAzimuth.toDouble())}"
                    } else "--",
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (magneticInterference || !sensorAvailable) {
                    MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                },
                border = if (magneticInterference) BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)) else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (sensorAvailable && !magneticInterference) Icons.Rounded.Explore else Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = if (sensorAvailable && !magneticInterference) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = when {
                            !sensorAvailable -> strings.sensorUnavailableWarning
                            magneticInterference -> if (strings.language == AppLanguage.TR) {
                                "Manyetik parazit algılandı. Mıknatıslı kılıf, metal veya elektronik cihazlardan uzaklaşıp telefonu 8 şeklinde sallayın."
                            } else {
                                "Magnetic interference detected. Move away from magnets, metal, or electronics and calibrate in a figure-8."
                            }
                            else -> strings.calibrateCompassHint
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (magneticInterference || !sensorAvailable) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }

    BoxWithConstraints(modifier = modifier) {
        if (maxWidth >= 680.dp) {
            val wideDialSize = minOf(maxWidth * 0.46f, maxHeight - 16.dp, 300.dp).coerceAtLeast(156.dp)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    compassDial(wideDialSize)
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    statusBanner()
                    accuracyBadge()
                    metricAndHintContent()
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                statusBanner()
                if (sensorAvailable) {
                    Spacer(modifier = Modifier.height(8.dp))
                    accuracyBadge()
                }

                BoxWithConstraints(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    val adaptiveDialSize = minOf(maxWidth - 8.dp, maxHeight - 4.dp).coerceIn(148.dp, 296.dp)
                    compassDial(adaptiveDialSize)
                }

                metricAndHintContent()
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

internal fun extractTrueAzimuthWithMode(
    rMat: FloatArray,
    magneticDeclinationDeg: Float,
    currentlyUpright: Boolean
): Pair<Float, Boolean> {
    val yLen = hypot(rMat[1], rMat[4])
    val zLen = hypot(rMat[2], rMat[5])
    if (maxOf(yLen, zLen) < 0.15f) {
        return Float.NaN to currentlyUpright
    }
    val zUp = rMat[8]
    val nextUpright = if (currentlyUpright) {
        !(zUp > 0.34f && yLen > 0.25f)
    } else {
        (zUp < 0.22f && zLen > yLen) || (yLen < 0.18f && zLen >= 0.18f)
    }
    val east: Float
    val north: Float
    if (nextUpright) {
        east = -rMat[2]
        north = -rMat[5]
    } else {
        east = rMat[1]
        north = rMat[4]
    }
    val magneticDeg = Math.toDegrees(atan2(east.toDouble(), north.toDouble())).toFloat()
    val trueDeg = ((magneticDeg + magneticDeclinationDeg) % 360f + 360f) % 360f
    return trueDeg to nextUpright
}

internal fun extractTrueAzimuthDegrees(rMat: FloatArray, magneticDeclinationDeg: Float): Float {
    return extractTrueAzimuthWithMode(
        rMat = rMat,
        magneticDeclinationDeg = magneticDeclinationDeg,
        currentlyUpright = false
    ).first
}

internal fun smoothCompassStep(
    currentSmoothed: Float,
    currentContinuous: Float,
    targetDeg: Float,
    alpha: Float
): Pair<Float, Float> {
    val delta = ((targetDeg - currentSmoothed + 540f) % 360f) - 180f
    val step = delta * alpha
    val nextSmoothed = (((currentSmoothed + step) % 360f) + 360f) % 360f
    val nextContinuous = currentContinuous + step
    return nextSmoothed to nextContinuous
}

internal fun computeQiblaAlignment(diffDeg: Float, wasAligned: Boolean): Boolean {
    val absDiff = abs(diffDeg)
    return if (wasAligned) absDiff <= 6.5f else absDiff <= 3.5f
}
