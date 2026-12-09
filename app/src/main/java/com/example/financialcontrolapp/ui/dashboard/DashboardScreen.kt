package com.example.financialcontrolapp.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MarkChatRead
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financialcontrolapp.data.local.entity.AiInsightEntity
import com.example.financialcontrolapp.data.local.entity.HealthSnapshotEntity
import com.example.financialcontrolapp.data.repository.CommsFeedItem
import com.example.financialcontrolapp.ui.components.AiShimmerCard
import com.example.financialcontrolapp.ui.components.AppCard
import com.example.financialcontrolapp.ui.components.MetricRing
import com.example.financialcontrolapp.ui.components.StatusPill
import com.example.financialcontrolapp.ui.components.formatDurationMinutes
import com.example.financialcontrolapp.ui.components.formatMoney
import com.example.financialcontrolapp.ui.components.formatRelativeTime
import com.example.financialcontrolapp.ui.navigation.BottomNavDestination
import com.example.financialcontrolapp.ui.theme.AppTheme
import com.example.financialcontrolapp.ui.theme.tabular
import java.util.Locale

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onNavigateToModule: (BottomNavDestination) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DashboardContent(
        state = state,
        onNavigateToModule = onNavigateToModule,
        onGenerateBrief = viewModel::generateTodaysBrief,
    )
}

@Composable
fun DashboardContent(
    state: DashboardUiState,
    onNavigateToModule: (BottomNavDestination) -> Unit,
    onGenerateBrief: () -> Unit,
) {
    val colors = AppTheme.colors
    val haptic = LocalHapticFeedback.current
    var insightsExpanded by rememberSaveable { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Hero Financial Card
        item {
            HeroFinancialCard(
                state = state,
                onClick = { onNavigateToModule(BottomNavDestination.FINANCE) },
            )
        }

        // 2. 2-Column Bento Row: Net Calorie Balance + Health Pulse
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CalorieBentoCard(
                    state = state,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onClick = { onNavigateToModule(BottomNavDestination.FOOD) },
                )
                HealthPulseBentoCard(
                    state = state,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onClick = { onNavigateToModule(BottomNavDestination.HEALTH) },
                )
            }
        }

        // 3. Unread Comms Strip
        item {
            UnreadCommsStrip(
                state = state,
                onViewAll = { onNavigateToModule(BottomNavDestination.COMMS) },
            )
        }

        // 4. Daily AI Digest Card
        item {
            DailyAiDigestCard(
                state = state,
                expanded = insightsExpanded,
                onToggleExpanded = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    insightsExpanded = !insightsExpanded
                },
                onGenerateBrief = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onGenerateBrief()
                },
            )
        }
    }
}

@Composable
private fun HeroFinancialCard(
    state: DashboardUiState,
    onClick: () -> Unit,
) {
    val colors = AppTheme.colors
    val netPositive = state.monthlyNetCashflow >= 0
    val netColor = if (netPositive) colors.positive else colors.negative

    AppCard(
        onClick = onClick,
        contentPadding = PaddingValues(18.dp),
        verticalSpacing = 14.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = colors.positive,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "NET CASHFLOW · THIS MONTH",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                    )
                }

                Text(
                    text = (if (netPositive) "+" else "") +
                        formatMoney(state.monthlyNetCashflow, state.currency),
                    style = MaterialTheme.typography.displaySmall.tabular(),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val mom = state.monthOverMonthChangePercent
                    if (mom != null) {
                        val up = mom >= 0
                        StatusPill(
                            text = "${if (up) "+" else ""}${String.format(Locale.US, "%.1f", mom)}% MoM",
                            accentColor = if (up) colors.positive else colors.negative,
                            leadingIcon = if (up) {
                                Icons.AutoMirrored.Rounded.TrendingUp
                            } else {
                                Icons.AutoMirrored.Rounded.TrendingDown
                            },
                            tabular = true,
                        )
                    } else {
                        StatusPill(
                            text = "Savings ${state.savingsRatePercent.toInt()}%",
                            accentColor = netColor,
                            leadingIcon = if (netPositive) {
                                Icons.AutoMirrored.Rounded.TrendingUp
                            } else {
                                Icons.AutoMirrored.Rounded.TrendingDown
                            },
                            tabular = true,
                        )
                    }

                    if (state.pendingPaymentsCount > 0) {
                        StatusPill(
                            text = "${state.pendingPaymentsCount} pending",
                            accentColor = colors.food,
                            leadingIcon = Icons.Rounded.NotificationsActive,
                            tabular = true,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Compact Financial Power Radial Gauge
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                MetricRing(
                    progress = state.financialPowerScore / 100f,
                    color = colors.positive,
                    size = 76.dp,
                    strokeWidth = 7.5.dp,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${state.financialPowerScore}",
                            style = MaterialTheme.typography.titleLarge.tabular(),
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "PWR",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                        )
                    }
                }
                Text(
                    text = state.financialPowerTier,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.positive,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        HorizontalDivider(thickness = 1.dp, color = colors.border.copy(alpha = 0.7f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            CashflowMiniStat(
                label = "Income",
                value = formatMoney(state.monthlyIncome, state.currency),
                dotColor = colors.positive,
            )
            CashflowMiniStat(
                label = "Expenses",
                value = formatMoney(state.monthlyExpense, state.currency),
                dotColor = colors.negative,
                alignEnd = true,
            )
        }
    }
}

@Composable
private fun CashflowMiniStat(
    label: String,
    value: String,
    dotColor: Color,
    alignEnd: Boolean = false,
) {
    val colors = AppTheme.colors
    Column(
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.tabular(),
            color = colors.textPrimary,
        )
    }
}

@Composable
private fun CalorieBentoCard(
    state: DashboardUiState,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = AppTheme.colors
    val effectiveGoal = (state.dailyCalorieTarget + state.todayActiveCaloriesBurned).coerceAtLeast(1)
    val progress = (state.todayCaloriesIn.toFloat() / effectiveGoal.toFloat()).coerceIn(0f, 1f)
    val ringColor = if (state.todayCaloriesIn > effectiveGoal) colors.negative else colors.food

    AppCard(
        modifier = modifier,
        onClick = onClick,
        verticalSpacing = 10.dp,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.LocalFireDepartment,
                contentDescription = null,
                tint = colors.food,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "Calorie Balance",
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            MetricRing(
                progress = progress,
                color = ringColor,
                size = 94.dp,
                strokeWidth = 9.dp,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${state.todayCaloriesIn}",
                        style = MaterialTheme.typography.titleMedium.tabular(),
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "kcal in",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("Burn", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                Text(
                    text = "${state.todayCaloriesBurned}",
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    fontWeight = FontWeight.SemiBold,
                    color = colors.health,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Net", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                Text(
                    text = "${if (state.netCalorieBalance >= 0) "+" else ""}${state.netCalorieBalance}",
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    fontWeight = FontWeight.SemiBold,
                    color = if (state.netCalorieBalance <= 300) colors.positive else colors.negative,
                )
            }
        }
    }
}

@Composable
private fun HealthPulseBentoCard(
    state: DashboardUiState,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = AppTheme.colors
    val steps = state.latestHealth?.steps ?: 0L
    val stepTarget = state.dailyStepTarget.coerceAtLeast(1)
    val stepProgress by animateFloatAsState(
        targetValue = (steps.toFloat() / stepTarget.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "stepsProgress",
    )

    AppCard(
        modifier = modifier,
        onClick = onClick,
        verticalSpacing = 10.dp,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = colors.health,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "Health Pulse",
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Steps + Progress Bar
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.DirectionsWalk,
                        contentDescription = null,
                        tint = colors.health,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = String.format(Locale.US, "%,d", steps),
                        style = MaterialTheme.typography.titleMedium.tabular(),
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    )
                }
                Text(
                    text = "${(stepProgress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = colors.health,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.elevatedSurface),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(stepProgress)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.health),
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Sleep + Resting HR mini rows
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Nightlight,
                        contentDescription = null,
                        tint = colors.secondaryAccent,
                        modifier = Modifier.size(14.dp),
                    )
                    Text("Sleep", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                }
                Text(
                    text = formatDurationMinutes(state.latestHealth?.sleepDurationMinutes ?: 0),
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MonitorHeart,
                        contentDescription = null,
                        tint = colors.negative,
                        modifier = Modifier.size(14.dp),
                    )
                    Text("Resting HR", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                }
                Text(
                    text = state.latestHealth?.restingHeartRateBpm?.let { "$it bpm" } ?: "—",
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                )
            }
        }
    }
}

@Composable
private fun UnreadCommsStrip(
    state: DashboardUiState,
    onViewAll: () -> Unit,
) {
    val colors = AppTheme.colors
    AppCard(verticalSpacing = 10.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Forum,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Unread Comms",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                if (state.unreadMessagesCount > 0) {
                    StatusPill(
                        text = "${state.unreadMessagesCount}",
                        accentColor = colors.accent,
                        tabular = true,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onViewAll)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "View All",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accent,
                    fontWeight = FontWeight.SemiBold,
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        if (state.topUnreadMessages.isEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.elevatedSurface)
                    .clickable(onClick = onViewAll)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MarkChatRead,
                    contentDescription = null,
                    tint = colors.positive,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Inbox zero across WhatsApp, Messenger & Instagram.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(state.topUnreadMessages, key = { it.notificationKey }) { msg ->
                    val dotColor = when {
                        msg.appSource.startsWith("WhatsApp") -> colors.whatsApp
                        msg.appSource == "Messenger" -> colors.messenger
                        msg.appSource == "Instagram" -> colors.instagram
                        else -> colors.accent
                    }
                    Column(
                        modifier = Modifier
                            .width(214.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.elevatedSurface)
                            .clickable(onClick = onViewAll)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(dotColor),
                                )
                                Text(
                                    text = msg.senderName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = formatRelativeTime(msg.timestamp),
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = colors.textMuted,
                            )
                        }
                        Text(
                            text = msg.messagePreview,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyAiDigestCard(
    state: DashboardUiState,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onGenerateBrief: () -> Unit,
) {
    val colors = AppTheme.colors
    val gradientBorder = Brush.linearGradient(
        colors = listOf(
            colors.accent.copy(alpha = 0.7f),
            colors.secondaryAccent.copy(alpha = 0.7f),
            colors.health.copy(alpha = 0.55f),
        ),
    )

    if (state.isGeneratingBrief) {
        AiShimmerCard(
            label = "Synthesizing Finance, Food, Health & Comms…",
            accentColor = colors.ai,
        )
        return
    }

    AppCard(
        borderBrush = gradientBorder,
        verticalSpacing = 12.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    colors.accent.copy(alpha = 0.22f),
                                    colors.secondaryAccent.copy(alpha = 0.22f),
                                ),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = colors.ai,
                        modifier = Modifier.size(17.dp),
                    )
                }
                Column {
                    Text(
                        text = state.latestBrief?.title ?: "Daily AI Digest",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = state.latestBrief?.let { "Updated ${formatRelativeTime(it.createdAt)}" }
                            ?: "Cross-module intelligence brief",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = colors.textMuted,
                    )
                }
            }

            if (state.briefActionItems.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onToggleExpanded)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "${state.briefActionItems.size} tips",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = colors.ai,
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse insights" else "Expand insights",
                        tint = colors.ai,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        if (state.latestBrief != null) {
            Text(
                text = state.latestBrief.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )

            AnimatedVisibility(
                visible = expanded && state.briefActionItems.isNotEmpty(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.elevatedSurface)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.briefActionItems.forEach { action ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = colors.positive,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(15.dp),
                            )
                            Text(
                                text = action,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary,
                            )
                        }
                    }
                }
            }
        } else {
            Text(
                text = "Synthesize your monthly cashflow, calorie budget, Health Connect recovery, and unread VIP messages into 3–4 crisp priorities.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }

        state.briefError?.let { err ->
            Text(
                text = err,
                style = MaterialTheme.typography.bodySmall,
                color = colors.negative,
            )
        }

        Button(
            onClick = onGenerateBrief,
            shape = RoundedCornerShape(50),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.secondaryAccent,
                contentColor = Color.White,
            ),
            contentPadding = PaddingValues(vertical = 12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Generate Today's Brief",
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun DashboardScreenPreview() {
    AppTheme {
        DashboardContent(
            state = DashboardUiState(
                currency = "MYR",
                monthlyNetCashflow = 3420.50,
                monthlyIncome = 8200.0,
                monthlyExpense = 4779.50,
                monthOverMonthChangePercent = 12.4,
                savingsRatePercent = 41.7,
                financialPowerScore = 84,
                financialPowerTier = "Strong",
                pendingPaymentsCount = 2,
                todayCaloriesIn = 1480,
                dailyCalorieTarget = 2100,
                todayCaloriesBurned = 2190,
                todayActiveCaloriesBurned = 460,
                latestHealth = HealthSnapshotEntity(
                    dateEpochDay = 20000L,
                    steps = 6840,
                    sleepDurationMinutes = 452,
                    restingHeartRateBpm = 58,
                    activeCaloriesBurned = 460,
                    totalCaloriesBurned = 2190,
                ),
                unreadMessagesCount = 4,
                topUnreadMessages = listOf(
                    CommsFeedItem(
                        notificationKey = "1",
                        packageName = "com.whatsapp",
                        appSource = "WhatsApp",
                        senderName = "Sarah Tan",
                        conversationTitle = null,
                        messagePreview = "Dinner at 7:30pm near KLCC?",
                        timestamp = System.currentTimeMillis() - 5 * 60_000L,
                        isVip = true,
                        isMuted = false,
                        canInlineReply = true,
                        senderKey = "wa:sarah",
                    ),
                    CommsFeedItem(
                        notificationKey = "2",
                        packageName = "com.facebook.orca",
                        appSource = "Messenger",
                        senderName = "Daniel Lim",
                        conversationTitle = null,
                        messagePreview = "Sent over the Q4 invoice PDF.",
                        timestamp = System.currentTimeMillis() - 28 * 60_000L,
                        isVip = false,
                        isMuted = false,
                        canInlineReply = true,
                        senderKey = "fb:daniel",
                    ),
                ),
                latestBrief = AiInsightEntity(
                    module = AiInsightEntity.MODULE_DASHBOARD,
                    title = "Strong Momentum Today",
                    summary = "Your savings rate is pacing 12% ahead of last month and recovery sleep hit 7h 32m.",
                    actionItemsJson = "[]",
                ),
                briefActionItems = listOf(
                    "Review 2 pending bank notifications to keep your ledger current.",
                    "1,160 steps left to cross your 8,000-step daily target.",
                    "Reply to VIP message from Sarah Tan before 6pm.",
                ),
            ),
            onNavigateToModule = {},
            onGenerateBrief = {},
        )
    }
}
