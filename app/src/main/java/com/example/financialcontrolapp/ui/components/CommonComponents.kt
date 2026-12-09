package com.example.financialcontrolapp.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.financialcontrolapp.domain.finance.CategoryBreakdownItem
import com.example.financialcontrolapp.domain.finance.MonthlyCashflowPoint
import com.example.financialcontrolapp.ui.theme.AppTheme
import com.example.financialcontrolapp.ui.theme.ThemeMode
import com.example.financialcontrolapp.ui.theme.tabular
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

// ============================================================================
// AppCard — Standardized 20.dp bento card with hairline border & adaptive depth
// ============================================================================
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    containerColor: Color = AppTheme.colors.surface,
    borderColor: Color = AppTheme.colors.border,
    borderBrush: Brush? = null,
    cornerRadius: Dp = 20.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    verticalSpacing: Dp = 10.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(cornerRadius)
    val shadowElevation = if (colors.isDark) 0.dp else 2.dp
    val border = if (borderBrush != null) {
        BorderStroke(1.25.dp, borderBrush)
    } else {
        BorderStroke(1.dp, borderColor)
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            shadowElevation = shadowElevation,
            border = border,
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(verticalSpacing),
                content = content,
            )
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            shadowElevation = shadowElevation,
            border = border,
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(verticalSpacing),
                content = content,
            )
        }
    }
}

// ============================================================================
// MetricRing — Animated circular / arc radial gauge
// ============================================================================
@Composable
fun MetricRing(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    strokeWidth: Dp = 9.dp,
    trackColor: Color = AppTheme.colors.elevatedSurface,
    startAngle: Float = -90f,
    maxSweepAngle: Float = 360f,
    centerContent: @Composable BoxScope.() -> Unit = {},
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "metricRingProgress",
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)

            drawArc(
                color = trackColor,
                startAngle = startAngle,
                sweepAngle = maxSweepAngle,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            if (animatedProgress > 0f) {
                drawArc(
                    color = color,
                    startAngle = startAngle,
                    sweepAngle = animatedProgress * maxSweepAngle,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }
        centerContent()
    }
}

// ============================================================================
// ShimmerBox & AI Loading Placeholders
// ============================================================================
@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
) {
    val colors = AppTheme.colors
    val baseColor = colors.elevatedSurface
    val highlightColor = if (colors.isDark) {
        Color(0xFF2B3548)
    } else {
        Color(0xFFFFFFFF)
    }

    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnim by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmerOffset",
    )

    val brush = Brush.linearGradient(
        colors = listOf(baseColor, highlightColor, baseColor),
        start = Offset(translateAnim, 0f),
        end = Offset(translateAnim + 280f, 120f),
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(brush),
    )
}

@Composable
fun AiShimmerCard(
    label: String,
    modifier: Modifier = Modifier,
    accentColor: Color = AppTheme.colors.ai,
) {
    AppCard(
        modifier = modifier,
        borderBrush = Brush.linearGradient(
            listOf(
                accentColor.copy(alpha = 0.55f),
                AppTheme.colors.accent.copy(alpha = 0.35f),
            ),
        ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = accentColor,
            )
        }
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth(0.68f)
                .height(16.dp),
            cornerRadius = 8.dp,
        )
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(13.dp),
            cornerRadius = 6.dp,
        )
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .height(13.dp),
            cornerRadius = 6.dp,
        )
    }
}

// ============================================================================
// EmptyStateView — Thoughtful empty state with icon badge & primary CTA
// ============================================================================
@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    accentColor: Color = AppTheme.colors.accent,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = AppTheme.colors
    AppCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = if (colors.isDark) 0.16f else 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = if (colors.isDark) Color(0xFF04131D) else Color.White,
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                ) {
                    Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

// ============================================================================
// Status Pills, Section Headers & Theme Toggle Button
// ============================================================================
@Composable
fun StatusPill(
    text: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    tabular: Boolean = false,
) {
    val colors = AppTheme.colors
    val style = if (tabular) {
        MaterialTheme.typography.labelSmall.tabular()
    } else {
        MaterialTheme.typography.labelSmall
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(accentColor.copy(alpha = if (colors.isDark) 0.16f else 0.12f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(13.dp),
            )
        }
        Text(
            text = text,
            style = style,
            fontWeight = FontWeight.SemiBold,
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun ThemeModeToggleButton(
    themeMode: ThemeMode,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val colors = AppTheme.colors
    IconButton(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onToggle()
        },
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(colors.elevatedSurface),
    ) {
        AnimatedContent(
            targetState = themeMode,
            transitionSpec = {
                (fadeIn(tween(180)) + scaleIn(initialScale = 0.85f, animationSpec = tween(180))) togetherWith
                    (fadeOut(tween(140)) + scaleOut(targetScale = 0.85f, animationSpec = tween(140)))
            },
            label = "themeModeIcon",
        ) { mode ->
            val icon = when (mode) {
                ThemeMode.LIGHT -> Icons.Rounded.LightMode
                ThemeMode.DARK -> Icons.Rounded.DarkMode
                ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
            }
            val tint = when (mode) {
                ThemeMode.LIGHT -> colors.food
                ThemeMode.DARK -> colors.accent
                ThemeMode.SYSTEM -> colors.secondaryAccent
            }
            Icon(
                imageVector = icon,
                contentDescription = "Theme: ${mode.label} (tap to switch)",
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.accent,
                )
            }
        }
    }
}

// ============================================================================
// Calorie Gauges & Macro Progress Bars
// ============================================================================
@Composable
fun CalorieProgressRing(
    consumed: Int,
    target: Int,
    burned: Int,
    modifier: Modifier = Modifier,
    ringSize: Dp = 112.dp,
    accentColor: Color = AppTheme.colors.food,
) {
    val colors = AppTheme.colors
    val effectiveTarget = (target + burned).coerceAtLeast(1)
    val progress = (consumed.toFloat() / effectiveTarget.toFloat()).coerceIn(0f, 1.25f)
    val ringColor = if (consumed > effectiveTarget) colors.negative else accentColor

    MetricRing(
        progress = progress.coerceAtMost(1f),
        color = ringColor,
        modifier = modifier,
        size = ringSize,
        strokeWidth = 10.dp,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$consumed",
                style = MaterialTheme.typography.titleLarge.tabular(),
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
            )
            Text(
                text = "/ $effectiveTarget",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
fun CalorieSemiCircleGauge(
    consumed: Int,
    target: Int,
    burned: Int,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val effectiveTarget = (target + burned).coerceAtLeast(1)
    val remaining = effectiveTarget - consumed
    val progress = (consumed.toFloat() / effectiveTarget.toFloat()).coerceIn(0f, 1f)
    val gaugeColor = if (consumed > effectiveTarget) colors.negative else colors.food

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "semiCircleCalories",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(142.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Canvas(
            modifier = Modifier
                .size(width = 236.dp, height = 132.dp)
                .align(Alignment.TopCenter),
        ) {
            val strokePx = 15.dp.toPx()
            val inset = strokePx / 2f
            val diameter = size.width - strokePx
            val arcSize = Size(diameter, diameter)

            drawArc(
                color = colors.elevatedSurface,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            if (animatedProgress > 0f) {
                drawArc(
                    color = gaugeColor,
                    startAngle = 180f,
                    sweepAngle = animatedProgress * 180f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 6.dp),
        ) {
            Text(
                text = if (remaining >= 0) "$remaining" else "+${abs(remaining)}",
                style = MaterialTheme.typography.displaySmall.tabular(),
                color = if (remaining >= 0) colors.textPrimary else colors.negative,
            )
            Text(
                text = if (remaining >= 0) "kcal remaining" else "kcal over budget",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Eaten $consumed",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = colors.food,
                )
                Text(
                    text = "·",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
                Text(
                    text = "Goal $effectiveTarget",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = colors.textSecondary,
                )
                if (burned > 0) {
                    Text(
                        text = "·",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                    )
                    Text(
                        text = "+$burned burn",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = colors.health,
                    )
                }
            }
        }
    }
}

@Composable
fun MacroProgressBar(
    label: String,
    currentGrams: Double,
    targetGrams: Int,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val progress by animateFloatAsState(
        targetValue = (currentGrams.toFloat() / targetGrams.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "macroProgress",
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
            )
            Text(
                text = "${currentGrams.toInt()}g / ${targetGrams}g",
                style = MaterialTheme.typography.labelSmall.tabular(),
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50))
                .background(colors.elevatedSurface),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(7.dp)
                    .clip(RoundedCornerShape(50))
                    .background(color),
            )
        }
    }
}

// ============================================================================
// Interactive Category Donut Chart (Tap slice or legend to highlight)
// ============================================================================
@Composable
fun CategoryDonutChart(
    items: List<CategoryBreakdownItem>,
    currency: String,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val haptic = LocalHapticFeedback.current
    if (items.isEmpty()) {
        Text(
            text = "Import a statement or log expenses to inspect category distribution.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
        return
    }

    val topItems = items.take(6)
    var selectedIndex by remember(topItems) { mutableIntStateOf(-1) }
    val palette = colors.chartPalette
    val totalSpend = topItems.sumOf { it.totalAmount }

    val sliceAngles = remember(topItems) {
        var cursor = -90f
        topItems.map { item ->
            val sweep = (item.percentage * 360f).coerceAtLeast(6f)
            val range = cursor to (cursor + sweep)
            cursor += sweep
            range
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier.size(138.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(
                    modifier = Modifier
                        .size(138.dp)
                        .pointerInput(sliceAngles) {
                            detectTapGestures { offset ->
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val dx = offset.x - cx
                                val dy = offset.y - cy
                                val dist = hypot(dx, dy)
                                val outerR = size.width / 2f
                                val innerR = outerR * 0.45f
                                if (dist in innerR..outerR) {
                                    var angleDeg = (atan2(dy, dx) * 180.0 / PI).toFloat()
                                    if (angleDeg < -90f) angleDeg += 360f
                                    val hit = sliceAngles.indexOfFirst { (s, e) ->
                                        angleDeg >= s && angleDeg <= e
                                    }
                                    if (hit >= 0) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedIndex = if (selectedIndex == hit) -1 else hit
                                    }
                                } else {
                                    selectedIndex = -1
                                }
                            }
                        },
                ) {
                    val baseStroke = 18.dp.toPx()
                    val selectedStroke = 23.dp.toPx()
                    val maxStroke = selectedStroke
                    val inset = maxStroke / 2f
                    val arcSize = Size(size.width - maxStroke, size.height - maxStroke)

                    sliceAngles.forEachIndexed { index, (startAngle, endAngle) ->
                        val isSelected = selectedIndex == index
                        val dimmed = selectedIndex != -1 && !isSelected
                        val color = palette[index % palette.size].copy(alpha = if (dimmed) 0.28f else 1f)
                        val sweep = (endAngle - startAngle - 2.5f).coerceAtLeast(2f)

                        drawArc(
                            color = color,
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(
                                width = if (isSelected) selectedStroke else baseStroke,
                                cap = StrokeCap.Butt,
                            ),
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 18.dp),
                ) {
                    val active = topItems.getOrNull(selectedIndex)
                    if (active != null) {
                        Text(
                            text = "${(active.percentage * 100).toInt()}%",
                            style = MaterialTheme.typography.titleLarge.tabular(),
                            fontWeight = FontWeight.Bold,
                            color = palette[selectedIndex % palette.size],
                        )
                        Text(
                            text = active.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    } else {
                        Text(
                            text = "Total",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                        )
                        Text(
                            text = formatCompactMoney(totalSpend, currency),
                            style = MaterialTheme.typography.titleSmall.tabular(),
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                topItems.forEachIndexed { index, item ->
                    val isSelected = selectedIndex == index
                    val sliceColor = palette[index % palette.size]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) sliceColor.copy(alpha = 0.14f) else Color.Transparent,
                            )
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedIndex = if (isSelected) -1 else index
                            }
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(sliceColor),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = item.category,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) colors.textPrimary else colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${(item.percentage * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) sliceColor else colors.textPrimary,
                        )
                    }
                }
            }
        }

        val activeItem = topItems.getOrNull(selectedIndex)
        if (activeItem != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.elevatedSurface)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${activeItem.category} · ${activeItem.count} tx",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = formatMoney(activeItem.totalAmount, currency),
                    style = MaterialTheme.typography.labelLarge.tabular(),
                    color = palette[selectedIndex % palette.size],
                )
            }
        }
    }
}

// ============================================================================
// 6-Month Income vs Expense Bar Chart
// ============================================================================
@Composable
fun MonthlyCashflowChart(
    points: List<MonthlyCashflowPoint>,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    if (points.all { it.income == 0.0 && it.expense == 0.0 }) {
        Text(
            text = "No monthly cashflow history yet.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
        return
    }
    val maxVal = points.maxOf { maxOf(it.income, it.expense) }.coerceAtLeast(1.0)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LegendDot(label = "Income", color = colors.positive)
            LegendDot(label = "Expense", color = colors.negative)
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(124.dp),
        ) {
            // Subtle horizontal guide lines
            val guideColor = colors.border.copy(alpha = 0.65f)
            listOf(0.25f, 0.5f, 0.75f, 1f).forEach { ratio ->
                val y = size.height * ratio
                drawLine(
                    color = guideColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                )
            }

            val slotWidth = size.width / points.size.coerceAtLeast(1)
            val barWidth = (slotWidth * 0.27f).coerceAtMost(20.dp.toPx())
            val gap = 4.dp.toPx()

            points.forEachIndexed { idx, pt ->
                val centerX = slotWidth * idx + slotWidth / 2f
                val incHeight = ((pt.income / maxVal).toFloat() * (size.height - 6.dp.toPx()))
                    .coerceAtLeast(if (pt.income > 0) 4.dp.toPx() else 0f)
                val expHeight = ((pt.expense / maxVal).toFloat() * (size.height - 6.dp.toPx()))
                    .coerceAtLeast(if (pt.expense > 0) 4.dp.toPx() else 0f)

                if (incHeight > 0f) {
                    drawRoundRect(
                        color = colors.positive,
                        topLeft = Offset(centerX - barWidth - gap / 2f, size.height - incHeight),
                        size = Size(barWidth, incHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    )
                }
                if (expHeight > 0f) {
                    drawRoundRect(
                        color = colors.negative,
                        topLeft = Offset(centerX + gap / 2f, size.height - expHeight),
                        size = Size(barWidth, expHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            points.forEach { pt ->
                Text(
                    text = pt.yearMonth.month.name.take(3).lowercase()
                        .replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = colors.textMuted,
                )
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = AppTheme.colors.textSecondary,
        )
    }
}

@Composable
fun InlineStatusBanner(
    icon: ImageVector,
    title: String,
    message: String,
    accent: Color,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = AppTheme.colors
    AppCard(
        containerColor = accent.copy(alpha = if (colors.isDark) 0.12f else 0.08f),
        borderColor = accent.copy(alpha = 0.4f),
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(19.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = accent,
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textPrimary,
                )
            }
            if (actionLabel != null && onAction != null) {
                TextButton(onClick = onAction) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                    )
                }
            }
        }
    }
}

// ============================================================================
// Formatting Utilities
// ============================================================================
fun formatMoney(amount: Double, currency: String): String {
    val sign = if (amount < 0) "-" else ""
    return "$sign$currency ${String.format(Locale.US, "%,.2f", abs(amount))}"
}

fun formatCompactMoney(amount: Double, currency: String): String {
    val absVal = abs(amount)
    val sign = if (amount < 0) "-" else ""
    return when {
        absVal >= 1_000_000 -> "$sign$currency ${String.format(Locale.US, "%.1fM", absVal / 1_000_000)}"
        absVal >= 10_000 -> "$sign$currency ${String.format(Locale.US, "%.1fk", absVal / 1_000)}"
        else -> "$sign$currency ${String.format(Locale.US, "%,.0f", absVal)}"
    }
}

fun formatDurationMinutes(minutes: Int): String {
    if (minutes <= 0) return "—"
    val hrs = minutes / 60
    val mins = minutes % 60
    return "${hrs}h ${mins}m"
}

fun formatShortDate(epochMillis: Long): String {
    val formatter = DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH)
    return Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).format(formatter)
}

fun formatRelativeTime(epochMillis: Long): String {
    val diffMs = (System.currentTimeMillis() - epochMillis).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    return when {
        mins < 1 -> "Just now"
        mins < 60 -> "${mins}m ago"
        mins < 1440 -> "${mins / 60}h ago"
        else -> formatShortDate(epochMillis)
    }
}

// ============================================================================
// Previews (Light & Dark side-by-side)
// ============================================================================
@PreviewLightDark
@Composable
private fun DesignComponentsPreview() {
    AppTheme {
        Column(
            modifier = Modifier
                .background(AppTheme.colors.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AppCard {
                SectionHeader(title = "Spending Breakdown", subtitle = "Tap a slice to inspect")
                CategoryDonutChart(
                    items = listOf(
                        CategoryBreakdownItem("Food & Dining", 820.0, 0.42f, 18),
                        CategoryBreakdownItem("Transport", 460.0, 0.24f, 11),
                        CategoryBreakdownItem("Groceries", 390.0, 0.20f, 6),
                        CategoryBreakdownItem("Utilities", 270.0, 0.14f, 3),
                    ),
                    currency = "MYR",
                )
            }
            AppCard {
                MonthlyCashflowChart(
                    points = listOf(
                        MonthlyCashflowPoint(YearMonth.of(2026, 7), 6200.0, 3900.0),
                        MonthlyCashflowPoint(YearMonth.of(2026, 8), 6400.0, 4200.0),
                        MonthlyCashflowPoint(YearMonth.of(2026, 9), 6100.0, 3600.0),
                        MonthlyCashflowPoint(YearMonth.of(2026, 10), 6800.0, 4400.0),
                        MonthlyCashflowPoint(YearMonth.of(2026, 11), 6500.0, 3850.0),
                        MonthlyCashflowPoint(YearMonth.of(2026, 12), 7100.0, 4100.0),
                    ),
                )
            }
            AiShimmerCard(label = "Gemini AI analyzing statement…")
            EmptyStateView(
                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                title = "No transactions yet",
                description = "Import a bank PDF, CSV, or screenshot to build your financial overview.",
                actionLabel = "Import your first statement",
                onAction = {},
            )
        }
    }
}
