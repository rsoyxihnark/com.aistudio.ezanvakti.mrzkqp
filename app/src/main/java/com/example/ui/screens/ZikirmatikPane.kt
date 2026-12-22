package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.LocalAppStrings
import com.example.model.AppLanguage
import com.example.ui.viewmodel.WorshipUiState
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

private val beadUnitCos = FloatArray(33) { b -> cos(Math.toRadians(-90.0 + (360.0 / 33.0) * b)).toFloat() }
private val beadUnitSin = FloatArray(33) { b -> sin(Math.toRadians(-90.0 + (360.0 / 33.0) * b)).toFloat() }

@Composable
internal fun ZikirmatikPane(
    state: WorshipUiState,
    onSelectPreset: (String) -> Unit,
    onToggleFavoriteDhikr: (String) -> Unit,
    onDeleteCustomDhikr: (String) -> Unit,
    onOpenAddDialog: () -> Unit,
    onIncrement: (onTargetReached: () -> Unit) -> Unit,
    onDecrement: () -> Unit,
    onReset: () -> Unit,
    onSetTarget: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val haptics = LocalHapticFeedback.current
    val isTr = strings.language == AppLanguage.TR
    val preset = state.selectedPreset

    val ringCycle = if (state.targetCount > 0) state.targetCount else 33
    val progressFraction = if (state.currentCount == 0) {
        0f
    } else {
        val mod = state.currentCount % ringCycle
        if (mod == 0) 1f else mod.toFloat() / ringCycle.toFloat()
    }

    val roundsCompleted = if (state.targetCount > 0) state.currentCount / state.targetCount else 0
    val isTargetMilestone = state.targetCount > 0 && state.currentCount > 0 && state.currentCount % state.targetCount == 0
    val remainingInRound = if (state.targetCount > 0) {
        val mod = state.currentCount % state.targetCount
        if (state.currentCount > 0 && mod == 0) 0 else state.targetCount - mod
    } else {
        0
    }

    val animatedFraction by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = spring(stiffness = 280f),
        label = "zikir_progress"
    )
    val milestoneGlow by animateFloatAsState(
        targetValue = if (isTargetMilestone) 1f else 0f,
        animationSpec = tween(durationMillis = 360),
        label = "zikir_milestone_glow"
    )

    val tapPulse = remember { Animatable(1f) }
    val rippleProgress = remember { Animatable(0f) }
    var prevCount by remember(preset.id) { mutableIntStateOf(state.currentCount) }

    LaunchedEffect(state.currentCount, preset.id) {
        val shouldPulse = state.currentCount == prevCount + 1
        prevCount = state.currentCount
        if (shouldPulse) {
            tapPulse.snapTo(0.94f)
            rippleProgress.snapTo(0f)
            launch {
                tapPulse.animateTo(1f, animationSpec = spring(dampingRatio = 0.5f, stiffness = 450f))
            }
            launch {
                rippleProgress.animateTo(1f, animationSpec = tween(durationMillis = 360))
            }
        }
    }

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val primaryCol = MaterialTheme.colorScheme.primary
    val tertiaryCol = MaterialTheme.colorScheme.tertiary
    val isHighProgress by remember { derivedStateOf { animatedFraction >= 0.8f } }
    val dialRingColor by animateColorAsState(
        targetValue = if (isHighProgress) tertiaryCol.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
        animationSpec = tween(durationMillis = 280),
        label = "zikir_dial_ring_color"
    )

    val presetSelectorRow: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            state.presets.forEach { item ->
                val isFav = state.trackerState.favoriteDhikrIds.contains(item.id)
                FilterChip(
                    selected = item.id == preset.id,
                    onClick = {
                        if (item.id != preset.id) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectPreset(item.id)
                        }
                    },
                    leadingIcon = if (isFav) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = tertiaryCol,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    label = { Text(if (isTr) item.titleTr else item.titleEn, maxLines = 1) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dhikr_chip_${item.id}")
                )
            }
        }
    }

    val dhikrHeaderCard: @Composable (Boolean, Boolean) -> Unit = { compact, tightLines ->
        val displayTransliteration = if (preset.id.startsWith("esma_") && !isTr) {
            "Ya ${preset.titleEn}"
        } else {
            preset.transliteration
        }
        Surface(
            shape = RoundedCornerShape(if (compact) 16.dp else 22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(
                    start = if (compact) 12.dp else 18.dp,
                    end = 2.dp,
                    top = if (compact) 0.dp else 6.dp,
                    bottom = if (compact) 8.dp else 18.dp
                ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isTr) preset.titleTr else preset.titleEn,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val isCustomPreset = preset.id.startsWith("custom_") || preset.id.startsWith("esma_")
                        if (isCustomPreset) {
                            IconButton(
                                onClick = { onDeleteCustomDhikr(preset.id) },
                                modifier = Modifier.testTag("delete_custom_dhikr_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = strings.deleteDhikrLabel,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(if (compact) 20.dp else 22.dp)
                                )
                            }
                        }
                        val isFav = state.trackerState.favoriteDhikrIds.contains(preset.id)
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleFavoriteDhikr(preset.id)
                            },
                            modifier = Modifier.testTag("favorite_dhikr_button")
                        ) {
                            Icon(
                                imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = strings.favoriteLabel,
                                tint = if (isFav) tertiaryCol else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(if (compact) 20.dp else 22.dp)
                            )
                        }
                        IconButton(
                            onClick = onOpenAddDialog,
                            modifier = Modifier.testTag("add_custom_dhikr_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = strings.addCustomDhikrLabel,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(if (compact) 22.dp else 24.dp)
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = if (compact) 10.dp else 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = preset.arabicText,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = if (tightLines) 20.sp else if (compact) 23.sp else 28.sp,
                            lineHeight = if (tightLines) 25.sp else if (compact) 29.sp else 36.sp
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        maxLines = if (tightLines) 1 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(if (compact) 1.dp else 6.dp))
                    Text(
                        text = displayTransliteration,
                        style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isTr) preset.meaningTr else preset.meaningEn,
                        style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = if (tightLines) 1 else if (compact) 2 else 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    val dialRing: @Composable (Dp) -> Unit = { dialSize ->
        val isTinyDial = dialSize < 140.dp
        val isSmallDial = dialSize < 176.dp
        val strokeDp = when {
            isTinyDial -> 7.dp
            isSmallDial -> 9.dp
            else -> 12.dp
        }
        val insetDp = when {
            isTinyDial -> 6.dp
            isSmallDial -> 8.dp
            else -> 10.dp
        }
        val countFontSize = (dialSize.value * 0.25f).coerceIn(26f, 54f).sp
        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(dialSize)
                .scale(tapPulse.value)
                .clip(CircleShape)
                .border(1.5.dp, dialRingColor, CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .semantics {
                    contentDescription = "${if (isTr) preset.titleTr else preset.titleEn}, ${state.currentCount}"
                }
                .clickable(role = Role.Button) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onIncrement {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                }
                .testTag("zikirmatik_tap_circle")
        ) {
            Spacer(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val stroke = strokeDp.toPx()
                        val inset = insetDp.toPx()
                        val arcSize = Size(size.width - stroke - inset * 2, size.height - stroke - inset * 2)
                        val topLeft = Offset(stroke / 2f + inset, stroke / 2f + inset)
                        val centerPt = Offset(size.width / 2f, size.height / 2f)
                        val baseRadius = size.minDimension * 0.42f
                        val outerRadius = size.minDimension / 2f
                        val beadRadiusRing = outerRadius - (if (isTinyDial) 2.8.dp else 3.8.dp).toPx()
                        val innerRingRadius = outerRadius - inset
                        val imamahR = when {
                            isTinyDial -> 2.dp.toPx()
                            isSmallDial -> 2.6.dp.toPx()
                            else -> 3.2.dp.toPx()
                        }
                        val beadR = when {
                            isTinyDial -> 1.1.dp.toPx()
                            isSmallDial -> 1.5.dp.toPx()
                            else -> 1.8.dp.toPx()
                        }
                        val rippleStroke = Stroke(width = 3.dp.toPx())
                        val innerRingStroke = Stroke(width = 1.dp.toPx())
                        val trackStroke = Stroke(width = stroke)
                        val activeStroke = Stroke(width = stroke, cap = StrokeCap.Round)
                        val baseGlowBrush = Brush.radialGradient(
                            colors = listOf(primaryCol.copy(alpha = 0.08f), Color.Transparent),
                            center = centerPt,
                            radius = baseRadius
                        )
                        val milestoneBrush = Brush.radialGradient(
                            colors = listOf(
                                tertiaryCol.copy(alpha = 0.24f),
                                tertiaryCol.copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = centerPt,
                            radius = outerRadius
                        )
                        val arcGradientBrush = Brush.linearGradient(
                            colors = listOf(primaryCol, tertiaryCol),
                            start = Offset(topLeft.x, topLeft.y),
                            end = Offset(topLeft.x + arcSize.width, topLeft.y + arcSize.height)
                        )

                        onDrawBehind {
                            drawCircle(
                                brush = baseGlowBrush,
                                radius = baseRadius,
                                center = centerPt
                            )
                            if (milestoneGlow > 0.01f) {
                                drawCircle(
                                    brush = milestoneBrush,
                                    radius = outerRadius,
                                    center = centerPt,
                                    alpha = milestoneGlow
                                )
                            }
                            val beadFill = (animatedFraction * 33f).toInt()
                            for (b in 0 until 33) {
                                val bx = centerPt.x + beadRadiusRing * beadUnitCos[b]
                                val by = centerPt.y + beadRadiusRing * beadUnitSin[b]
                                val isLit = b < beadFill || isTargetMilestone
                                val isImamah = b % 11 == 0
                                drawCircle(
                                    color = when {
                                        isLit -> tertiaryCol
                                        isImamah -> tertiaryCol.copy(alpha = 0.5f)
                                        else -> trackColor.copy(alpha = 0.72f)
                                    },
                                    radius = if (isImamah) imamahR else beadR,
                                    center = Offset(bx, by)
                                )
                            }
                            drawCircle(
                                color = tertiaryCol.copy(alpha = 0.2f),
                                radius = innerRingRadius,
                                center = centerPt,
                                style = innerRingStroke
                            )
                            val rProg = rippleProgress.value
                            if (rProg > 0f && rProg < 1f) {
                                val rippleAlpha = (1f - rProg) * 0.24f
                                val rippleRadius = (size.minDimension * 0.20f) + (size.minDimension * 0.22f * rProg)
                                drawCircle(
                                    color = tertiaryCol.copy(alpha = rippleAlpha),
                                    radius = rippleRadius,
                                    style = rippleStroke
                                )
                            }
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = trackStroke
                            )
                            if (isTargetMilestone) {
                                drawArc(
                                    color = tertiaryCol,
                                    startAngle = -90f,
                                    sweepAngle = 360f * animatedFraction,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = activeStroke
                                )
                            } else {
                                drawArc(
                                    brush = arcGradientBrush,
                                    startAngle = -90f,
                                    sweepAngle = 360f * animatedFraction,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = activeStroke
                                )
                            }
                        }
                    }
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = state.currentCount.toString(),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFeatureSettings = "tnum",
                        fontSize = countFontSize,
                        lineHeight = countFontSize * 1.04f
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("zikirmatik_count_text")
                )
                Text(
                    text = if (state.targetCount > 0) "${strings.targetLabel}: ${state.targetCount}" else strings.freeTarget,
                    style = (if (isSmallDial) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge)
                        .copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.tertiary,
                    maxLines = 1
                )
                if (!isTinyDial) {
                    Spacer(modifier = Modifier.height(if (isSmallDial) 2.dp else 5.dp))
                    Text(
                        text = strings.tapToCount,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }

    val milestoneBadge: @Composable (Modifier) -> Unit = { badgeModifier ->
        AnimatedVisibility(
            visible = isTargetMilestone,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.88f, animationSpec = tween(220)),
            exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.9f, animationSpec = tween(140)),
            modifier = badgeModifier
        ) {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, tertiaryCol),
                shadowElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = tertiaryCol,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.targetCompletedBadge,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        maxLines = 1
                    )
                }
            }
        }
    }

    val statsBar: @Composable (Boolean) -> Unit = { compactRow ->
        Surface(
            shape = RoundedCornerShape(if (compactRow) 12.dp else 16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (compactRow) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    CompactStatInline(
                        label = strings.totalCountLabel,
                        value = state.lifetimeCount.toString(),
                        accentColor = MaterialTheme.colorScheme.primary
                    )
                    if (state.targetCount > 0) {
                        VerticalDivider(
                            modifier = Modifier.height(14.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        CompactStatInline(
                            label = if (isTr) "Kalan" else "Left",
                            value = remainingInRound.toString(),
                            accentColor = MaterialTheme.colorScheme.secondary
                        )
                        VerticalDivider(
                            modifier = Modifier.height(14.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        CompactStatInline(
                            label = strings.roundLabel,
                            value = roundsCompleted.toString(),
                            accentColor = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TasbihStatCell(
                        label = strings.totalCountLabel,
                        value = state.lifetimeCount.toString(),
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    if (state.targetCount > 0) {
                        VerticalDivider(
                            modifier = Modifier.height(22.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        TasbihStatCell(
                            label = if (isTr) "Kalan" else "Left",
                            value = remainingInRound.toString(),
                            accentColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            modifier = Modifier.height(22.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        TasbihStatCell(
                            label = strings.roundLabel,
                            value = roundsCompleted.toString(),
                            accentColor = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    val targetChipsRow: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(33, 99, 100, 0).forEach { targetVal ->
                FilterChip(
                    selected = state.targetCount == targetVal,
                    onClick = {
                        if (state.targetCount != targetVal) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSetTarget(targetVal)
                        }
                    },
                    label = {
                        Text(
                            text = if (targetVal == 0) strings.freeTarget else targetVal.toString(),
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            maxLines = 1
                        )
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("zikir_target_$targetVal")
                )
            }
        }
    }

    val actionButtonsRow: @Composable () -> Unit = {
        val hasCount = state.currentCount > 0
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FilledTonalButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDecrement()
                },
                enabled = hasCount,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("zikirmatik_undo_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.undoCountLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            OutlinedButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onReset()
                },
                enabled = hasCount,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                border = if (hasCount) {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f))
                } else {
                    ButtonDefaults.outlinedButtonBorder(enabled = false)
                },
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("zikirmatik_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.resetCounter, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    BoxWithConstraints(modifier = modifier) {
        if (maxWidth >= 680.dp) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    presetSelectorRow()
                    dhikrHeaderCard(false, false)
                    statsBar(false)
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BoxWithConstraints(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        val dialSize = minOf(maxWidth - 16.dp, maxHeight - 4.dp).coerceIn(112.dp, 232.dp)
                        dialRing(dialSize)
                        milestoneBadge(Modifier.align(Alignment.TopCenter))
                    }
                    targetChipsRow()
                    actionButtonsRow()
                }
            }
        } else {
            val tightPortrait = maxHeight < 520.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = if (tightPortrait) 8.dp else 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (maxHeight < 280.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            presetSelectorRow()
                            dhikrHeaderCard(true, true)
                            BoxWithConstraints(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                dialRing(136.dp)
                                milestoneBadge(Modifier.align(Alignment.TopCenter))
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            presetSelectorRow()
                            Spacer(modifier = Modifier.height(if (tightPortrait) 6.dp else 10.dp))
                            dhikrHeaderCard(true, tightPortrait)
                            BoxWithConstraints(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(vertical = if (tightPortrait) 6.dp else 10.dp)
                            ) {
                                val dialSize = minOf(maxWidth - 20.dp, maxHeight - 8.dp).coerceIn(104.dp, 224.dp)
                                dialRing(dialSize)
                                milestoneBadge(Modifier.align(Alignment.TopCenter))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (tightPortrait) 6.dp else 8.dp))
                statsBar(tightPortrait)
                Spacer(modifier = Modifier.height(if (tightPortrait) 6.dp else 10.dp))
                targetChipsRow()
                Spacer(modifier = Modifier.height(if (tightPortrait) 6.dp else 10.dp))
                actionButtonsRow()
            }
        }
    }
}

@Composable
private fun CompactStatInline(
    label: String,
    value: String,
    accentColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = accentColor,
            maxLines = 1
        )
    }
}

@Composable
private fun TasbihStatCell(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = accentColor,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
