package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.DayBarStat
import com.example.ui.theme.OutloopMetrics
import com.example.ui.theme.OutloopTheme

data class ChartColumnData(
    val shortLabel: String,
    val detailLabel: String,
    val count: Int,
    val fraction: Float
)

/**
 * Compact 86dp full-circle progress ring wrapping the animated tabular daily count.
 */
@Composable
fun OutloopHeroCounterRing(
    count: Int,
    dailyBudgetCuts: Int = 0,
    modifier: Modifier = Modifier
) {
    val colors = OutloopTheme.colors
    val targetFraction = if (dailyBudgetCuts > 0) {
        (count.toFloat() / dailyBudgetCuts.toFloat()).coerceIn(0f, 1f)
    } else {
        1f
    }
    val animatedFraction by androidx.compose.animation.core.animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "heroRingProgress"
    )
    val animatedCount by animateIntAsState(
        targetValue = count,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "heroCountValue"
    )
    Box(
        modifier = modifier.size(OutloopMetrics.HeroRingSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 7.5.dp.toPx()
            val inset = strokePx / 2f + 2.dp.toPx()
            val diameter = (size.minDimension - inset * 2f).coerceAtLeast(1f)
            val radius = diameter / 2f
            if (dailyBudgetCuts > 0) {
                drawCircle(
                    color = colors.primaryTint.copy(alpha = 0.22f),
                    radius = radius,
                    style = Stroke(width = strokePx)
                )
                if (animatedFraction > 0f) {
                    drawArc(
                        color = if (count >= dailyBudgetCuts) colors.switchOn else colors.primaryTint,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedFraction,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = Size(diameter, diameter),
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            } else {
                drawCircle(
                    color = colors.primaryTint,
                    radius = radius,
                    style = Stroke(width = strokePx)
                )
            }
        }
        Text(
            text = animatedCount.toString(),
            fontSize = 31.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.7).sp,
            color = colors.ink,
            style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum")
        )
    }
}

/**
 * Calm tonal skeleton block used across empty and loading placeholder states.
 */
@Composable
fun OutloopSkeletonBlock(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
    subtle: Boolean = false,
    animate: Boolean = true
) {
    val colors = OutloopTheme.colors
    val pulseAlpha = if (animate) {
        val transition = rememberInfiniteTransition(label = "skeletonPulse")
        val value by transition.animateFloat(
            initialValue = 0.58f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "skeletonAlpha"
        )
        value
    } else {
        1f
    }
    val baseColor = if (subtle) {
        colors.ink.copy(alpha = 0.055f)
    } else {
        colors.ink.copy(alpha = 0.095f)
    }
    Box(
        modifier = modifier
            .alpha(pulseAlpha)
            .clip(shape)
            .background(baseColor)
    )
}

/**
 * 7-day circular skeleton strip shown while daily rhythm metrics are initializing.
 */
@Composable
fun OutloopDailyRhythmSkeletonStrip(
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        repeat(7) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                OutloopSkeletonBlock(
                    modifier = Modifier.size(width = 12.dp, height = 9.dp),
                    shape = CircleShape,
                    subtle = true
                )
                OutloopSkeletonBlock(
                    modifier = Modifier.size(OutloopMetrics.RhythmCircleSize),
                    shape = CircleShape
                )
            }
        }
    }
}

/**
 * Ghost app-list skeleton placeholder card used when no supported apps are found or while scanning.
 */
@Composable
fun OutloopAppListSkeletonCard(
    caption: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    animate: Boolean = true,
    rowCount: Int = 2,
    onClick: (() -> Unit)? = null
) {
    val colors = OutloopTheme.colors
    OutloopTonalCard(
        cornerRadius = OutloopMetrics.CardCornerRadius,
        contentPadding = PaddingValues(0.dp),
        onClick = onClick,
        modifier = modifier
    ) {
        repeat(rowCount.coerceIn(1, 3)) { idx ->
            if (idx > 0) OutloopHairlineDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = OutloopMetrics.RowMinHeight)
                    .padding(
                        horizontal = OutloopMetrics.ListRowPaddingHorizontal,
                        vertical = OutloopMetrics.ListRowPaddingVertical
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutloopSkeletonBlock(
                    modifier = Modifier.size(OutloopMetrics.AppBadgeSize),
                    shape = RoundedCornerShape(OutloopMetrics.AppBadgeCornerRadius),
                    animate = animate
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutloopSkeletonBlock(
                        modifier = Modifier
                            .fillMaxWidth(if (idx % 2 == 0) 0.44f else 0.56f)
                            .height(12.dp),
                        shape = CircleShape,
                        animate = animate
                    )
                    OutloopSkeletonBlock(
                        modifier = Modifier
                            .fillMaxWidth(if (idx % 2 == 0) 0.68f else 0.58f)
                            .height(9.dp),
                        shape = CircleShape,
                        subtle = true,
                        animate = animate
                    )
                }
                OutloopSkeletonBlock(
                    modifier = Modifier.size(width = 44.dp, height = 26.dp),
                    shape = CircleShape,
                    subtle = true,
                    animate = animate
                )
            }
        }
        OutloopHairlineDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = OutloopMetrics.ListRowPaddingHorizontal,
                    vertical = 11.dp
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryInk,
                modifier = Modifier.weight(1f)
            )
            if (!actionLabel.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.surfaceSubtle)
                        .border(1.dp, colors.hairlineBorder, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primaryTint
                    )
                }
            }
        }
    }
}

/**
 * Muted skeleton preview of the Insights 2x2 KPI card and 7-day capsule bar chart for empty states.
 */
@Composable
fun OutloopInsightsSkeletonPreviewCard(
    modifier: Modifier = Modifier
) {
    val barHeights = listOf(22.dp, 38.dp, 28.dp, 54.dp, 34.dp, 46.dp, 26.dp)
    OutloopTonalCard(
        contentPadding = OutloopMetrics.CardPadding,
        modifier = modifier
    ) {
        OutloopSkeletonBlock(
            modifier = Modifier
                .fillMaxWidth(0.55f)
                .height(13.dp),
            shape = CircleShape
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            repeat(2) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutloopSkeletonBlock(
                        modifier = Modifier
                            .width(46.dp)
                            .height(22.dp),
                        shape = RoundedCornerShape(7.dp)
                    )
                    OutloopSkeletonBlock(
                        modifier = Modifier
                            .fillMaxWidth(0.7f)
                            .height(10.dp),
                        shape = CircleShape,
                        subtle = true
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            barHeights.forEach { barHeight ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutloopSkeletonBlock(
                        modifier = Modifier
                            .fillMaxWidth(0.78f)
                            .height(barHeight),
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutloopSkeletonBlock(
                        modifier = Modifier
                            .width(12.dp)
                            .height(8.dp),
                        shape = CircleShape,
                        subtle = true
                    )
                }
            }
        }
    }
}

/**
 * Compact 7-day circular pill strip ("S M T W T F S" ending on today).
 */
@Composable
fun OutloopDailyRhythmStrip(
    dayBars: List<DayBarStat>,
    modifier: Modifier = Modifier
) {
    val colors = OutloopTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        dayBars.forEach { day ->
            val accessibilityLabel = buildString {
                append(day.dayName)
                if (day.isToday) append(", today")
                append(": ${day.count} feeds interrupted")
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.semantics(mergeDescendants = true) {
                    contentDescription = accessibilityLabel
                }
            ) {
                Text(
                    text = day.dayLetter,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (day.isToday) colors.ink else colors.secondaryInk
                )
                Box(
                    modifier = Modifier
                        .size(OutloopMetrics.RhythmCircleSize)
                        .clip(CircleShape)
                        .background(if (day.isToday) colors.primaryTint else colors.subtleFill)
                        .then(
                            if (day.isToday) Modifier
                            else Modifier.border(1.dp, colors.divider, CircleShape)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = day.count.toString(),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (day.isToday) colors.onPrimaryTint else colors.ink
                    )
                }
            }
        }
    }
}

/**
 * Compact interactive capsule bar chart with smooth spring bar height & selection color transitions.
 */
@Composable
fun OutloopInsightsBarChart(
    columns: List<ChartColumnData>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = OutloopTheme.colors
    val haptic = rememberOutloopHaptic()
    val safeSelected = selectedIndex.coerceIn(0, (columns.size - 1).coerceAtLeast(0))

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(122.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            columns.forEachIndexed { idx, col ->
                val isSelected = idx == safeSelected
                val targetHeight = if (col.count == 0) {
                    5.dp
                } else {
                    (12f + 64f * col.fraction.coerceIn(0f, 1f)).dp
                }
                val barHeight by animateDpAsState(
                    targetValue = targetHeight,
                    animationSpec = spring(
                        dampingRatio = 0.8f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "insightBarHeight_$idx"
                )
                val barColor by animateColorAsState(
                    targetValue = colors.primaryTint.copy(alpha = if (isSelected) 1f else 0.28f),
                    animationSpec = tween(180),
                    label = "insightBarColor_$idx"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(122.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            haptic()
                            onSelectIndex(idx)
                        }
                        .semantics(mergeDescendants = true) {
                            contentDescription = "${col.detailLabel}: ${col.count} feeds interrupted"
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Box(
                        modifier = Modifier.height(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Text(
                                text = col.count.toString(),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = colors.ink
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.74f)
                            .height(barHeight)
                            .clip(RoundedCornerShape(14.dp))
                            .background(barColor)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = col.shortLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) colors.ink else colors.secondaryInk,
                        maxLines = 1
                    )
                }
            }
        }

        if (columns.isNotEmpty()) {
            val chosen = columns[safeSelected]
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${chosen.detailLabel}: ${chosen.count}",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = colors.secondaryInk,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Exact Compose mirror of the live AccessibilityOverlayShield pause card so previews
 * (Onboarding Step 3 inline + full-screen simulation modal) match the real overlay 1:1.
 */
@Composable
fun OutloopPauseOverlayCard(
    appName: String,
    feedLabel: String,
    onReturnClick: () -> Unit,
    onAllowClick: () -> Unit,
    onSnoozeClick: () -> Unit,
    modifier: Modifier = Modifier,
    onCardClick: (() -> Unit)? = null,
    returnButtonTag: String? = null,
    allowButtonTag: String? = null,
    snoozeButtonTag: String? = null
) {
    val colors = OutloopTheme.colors
    val haptic = rememberOutloopHaptic()
    val cardShape = RoundedCornerShape(28.dp)
    val secondaryBtnBg = if (colors.isDark) colors.surfaceElevated else colors.surfaceSubtle
    val returnInteraction = remember { MutableInteractionSource() }
    val allowInteraction = remember { MutableInteractionSource() }
    val snoozeInteraction = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .widthIn(max = 400.dp)
            .fillMaxWidth()
            .clip(cardShape)
            .background(colors.sheetSurface)
            .border(1.dp, colors.hairlineBorder, cardShape)
            .clickable(
                enabled = onCardClick != null,
                onClick = { onCardClick?.invoke() }
            )
            .padding(start = 22.dp, top = 22.dp, end = 22.dp, bottom = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(secondaryBtnBg)
                .border(1.dp, colors.hairlineBorder, CircleShape)
                .padding(start = 12.dp, top = 6.dp, end = 14.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            OutloopMark(
                size = 16.dp,
                strokeWidth = 2.5.dp,
                color = colors.primaryTint
            )
            Text(
                text = "$appName \u00B7 $feedLabel",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textAction,
                textAlign = TextAlign.Center
            )
        }

        Text(
            text = "Take a moment.",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
            color = colors.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp)
        )
        Text(
            text = "Is this what you came here for?",
            fontSize = 14.5.sp,
            lineHeight = 20.sp,
            color = colors.secondaryInk,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp)
        )

        OutloopHairlineDivider(
            modifier = Modifier.padding(vertical = 18.dp)
        )

        Button(
            onClick = {
                haptic()
                onReturnClick()
            },
            interactionSource = returnInteraction,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primaryTint,
                contentColor = colors.onPrimaryTint
            ),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 13.dp),
            modifier = Modifier
                .outloopPressScale(returnInteraction)
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .let { base -> if (returnButtonTag != null) base.testTag(returnButtonTag) else base }
        ) {
            Text(
                text = "Return to my intention",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    haptic()
                    onAllowClick()
                },
                interactionSource = allowInteraction,
                shape = CircleShape,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                colors = ButtonDefaults.buttonColors(
                    containerColor = secondaryBtnBg,
                    contentColor = colors.ink
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier
                    .outloopPressScale(allowInteraction)
                    .weight(1f)
                    .heightIn(min = OutloopMetrics.ButtonMinHeight)
                    .let { base -> if (allowButtonTag != null) base.testTag(allowButtonTag) else base }
            ) {
                Text(
                    text = "Allow once",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }

            Button(
                onClick = {
                    haptic()
                    onSnoozeClick()
                },
                interactionSource = snoozeInteraction,
                shape = CircleShape,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                colors = ButtonDefaults.buttonColors(
                    containerColor = secondaryBtnBg,
                    contentColor = colors.textAction
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier
                    .outloopPressScale(snoozeInteraction)
                    .weight(1f)
                    .heightIn(min = OutloopMetrics.ButtonMinHeight)
                    .let { base -> if (snoozeButtonTag != null) base.testTag(snoozeButtonTag) else base }
            ) {
                Text(
                    text = "Snooze 15 min",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }

        Text(
            text = "Allow once lets this feed open for 5 min",
            fontSize = 11.5.sp,
            color = colors.secondaryInk.copy(alpha = 0.86f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp)
        )
    }
}

/**
 * Simulated short-form feed backdrop darkened with the exact AccessibilityOverlayShield scrim.
 */
@Composable
fun OutloopSimulatedFeedBackdrop(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val colors = OutloopTheme.colors
    Box(
        modifier = modifier
            .background(Color(0xFF0D120E))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.72f)
                .height(if (compact) 160.dp else 240.dp)
                .align(Alignment.TopStart)
                .offset(x = 10.dp, y = if (compact) 16.dp else 40.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF27382D), Color(0xFF141C17))
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 10.dp, bottom = if (compact) 24.dp else 120.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
        ) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 24.dp else 32.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.overlayScrim)
        )
    }
}

/**
 * Interactive simulation pause modal shown from Onboarding Step 3 Preview and App Detail Preview.
 */
@Composable
fun OutloopSimulationOverlay(
    appName: String,
    feedLabel: String,
    onActionFeedback: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = OutloopTheme.colors
    val cardEnter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        cardEnter.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.82f,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val backdropInteraction = remember { MutableInteractionSource() }
        val closeInteraction = remember { MutableInteractionSource() }
        Box(modifier = Modifier.fillMaxSize()) {
            OutloopSimulatedFeedBackdrop(
                modifier = Modifier
                    .matchParentSize()
                    .clickable(
                        interactionSource = backdropInteraction,
                        indication = null,
                        onClick = onDismiss
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    OutloopStatusPill(
                        text = "Preview, not a real feed",
                        tone = PillTone.NEUTRAL,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .testTag("simulation_backdrop_badge")
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .outloopPressScale(closeInteraction, 0.94f)
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = closeInteraction,
                                indication = null,
                                onClick = onDismiss
                            )
                            .testTag("sim_close_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceCard)
                                .border(1.dp, colors.hairlineBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close preview",
                                tint = colors.ink,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center
                ) {
                    OutloopPauseOverlayCard(
                        appName = appName,
                        feedLabel = feedLabel,
                        onReturnClick = {
                            onActionFeedback("Preview: returned to your intention.")
                            onDismiss()
                        },
                        onAllowClick = {
                            onActionFeedback("Preview: allowed once for 5 minutes.")
                            onDismiss()
                        },
                        onSnoozeClick = {
                            onActionFeedback("Preview: snoozed for 15 minutes.")
                            onDismiss()
                        },
                        returnButtonTag = "sim_return_button",
                        allowButtonTag = "sim_allow_button",
                        snoozeButtonTag = "sim_snooze_button",
                        modifier = Modifier
                            .graphicsLayer {
                                val v = cardEnter.value
                                alpha = v.coerceIn(0.1f, 1f)
                                scaleX = 0.94f + 0.06f * v
                                scaleY = 0.94f + 0.06f * v
                            }
                            .testTag("simulation_pause_dialog")
                    )
                }

                Text(
                    text = "Tap outside to close preview",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
                )
            }
        }
    }
}
