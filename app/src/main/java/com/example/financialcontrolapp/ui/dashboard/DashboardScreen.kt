package com.example.financialcontrolapp.ui.dashboard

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financialcontrolapp.ui.components.CommandCard
import com.example.financialcontrolapp.ui.components.LoadingChipRow
import com.example.financialcontrolapp.ui.components.SectionHeader
import com.example.financialcontrolapp.ui.components.formatDurationMinutes
import com.example.financialcontrolapp.ui.components.formatMoney
import com.example.financialcontrolapp.ui.components.formatRelativeTime
import com.example.financialcontrolapp.ui.navigation.BottomNavDestination
import com.example.financialcontrolapp.ui.theme.AmberAccent
import com.example.financialcontrolapp.ui.theme.CoralAccent
import com.example.financialcontrolapp.ui.theme.CyanAccent
import com.example.financialcontrolapp.ui.theme.EmeraldAccent
import com.example.financialcontrolapp.ui.theme.InstagramPink
import com.example.financialcontrolapp.ui.theme.MessengerBlue
import com.example.financialcontrolapp.ui.theme.ObsidianSurfaceVariant
import com.example.financialcontrolapp.ui.theme.TextMuted
import com.example.financialcontrolapp.ui.theme.TextSecondary
import com.example.financialcontrolapp.ui.theme.VioletAccent
import com.example.financialcontrolapp.ui.theme.WhatsAppGreen

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onNavigateToModule: (BottomNavDestination) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Finance At-a-Glance Card
        item {
            CommandCard(
                modifier = Modifier.clickable { onNavigateToModule(BottomNavDestination.FINANCE) },
            ) {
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
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = EmeraldAccent,
                        )
                        Text(
                            text = "Monthly Net Cashflow",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    ScorePill(
                        label = "Power ${state.financialPowerScore}/100 · ${state.financialPowerTier}",
                        accent = EmeraldAccent,
                    )
                }

                val netColor = if (state.monthlyNetCashflow >= 0) EmeraldAccent else CoralAccent
                Text(
                    text = (if (state.monthlyNetCashflow >= 0) "+" else "") +
                        formatMoney(state.monthlyNetCashflow, state.currency),
                    style = MaterialTheme.typography.headlineLarge,
                    color = netColor,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    MetricMini(
                        label = "Income",
                        value = formatMoney(state.monthlyIncome, state.currency),
                        color = EmeraldAccent,
                    )
                    MetricMini(
                        label = "Expenses",
                        value = formatMoney(state.monthlyExpense, state.currency),
                        color = CoralAccent,
                    )
                    if (state.pendingPaymentsCount > 0) {
                        ScorePill(
                            label = "${state.pendingPaymentsCount} pending",
                            accent = AmberAccent,
                        )
                    }
                }
            }
        }

        // 2. Net Calorie Balance (Food Intake vs Health Connect Burn)
        item {
            CommandCard(
                modifier = Modifier.clickable { onNavigateToModule(BottomNavDestination.FOOD) },
            ) {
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
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = AmberAccent,
                        )
                        Text(
                            text = "Net Calorie Balance",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    ScorePill(
                        label = "Target ${state.dailyCalorieTarget} kcal",
                        accent = AmberAccent,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    MetricMini(
                        label = "Food Intake",
                        value = "${state.todayCaloriesIn} kcal",
                        color = AmberAccent,
                    )
                    MetricMini(
                        label = "Burned (HC)",
                        value = "${state.todayCaloriesBurned} kcal",
                        color = CyanAccent,
                    )
                    MetricMini(
                        label = "Net Balance",
                        value = "${if (state.netCalorieBalance >= 0) "+" else ""}${state.netCalorieBalance} kcal",
                        color = if (state.netCalorieBalance <= 300) EmeraldAccent else CoralAccent,
                    )
                }
            }
        }

        // 3. Latest Health Snapshot + Unread Comms Badge
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Health Snapshot Card
                CommandCard(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onNavigateToModule(BottomNavDestination.HEALTH) },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = CyanAccent,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(text = "Health", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.DirectionsWalk,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "${state.latestHealth?.steps ?: 0} steps",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Nightlight,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Sleep ${formatDurationMinutes(state.latestHealth?.sleepDurationMinutes ?: 0)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Text(
                        text = "Resting HR: ${state.latestHealth?.restingHeartRateBpm?.let { "$it bpm" } ?: "—"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }

                // Unread Messages Badge Card
                CommandCard(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onNavigateToModule(BottomNavDestination.COMMS) },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Forum,
                                contentDescription = null,
                                tint = VioletAccent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(text = "Comms", style = MaterialTheme.typography.titleMedium)
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (state.unreadMessagesCount > 0) VioletAccent else ObsidianSurfaceVariant)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "${state.unreadMessagesCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.unreadMessagesCount > 0) Color.Black else TextSecondary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    PlatformCountRow("WhatsApp", state.unreadWhatsApp, WhatsAppGreen)
                    PlatformCountRow("Messenger", state.unreadMessenger, MessengerBlue)
                    PlatformCountRow("Instagram", state.unreadInstagram, InstagramPink)
                }
            }
        }

        // 4. Daily AI Digest
        item {
            SectionHeader(
                title = "Daily AI Digest",
                subtitle = "Synthesizes Finance, Food, Health Connect & Comms",
            )
            Spacer(modifier = Modifier.height(6.dp))
            CommandCard(
                borderColor = VioletAccent.copy(alpha = 0.45f),
            ) {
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
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = VioletAccent,
                        )
                        Text(
                            text = state.latestBrief?.title ?: "Cross-Module Command Brief",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    state.latestBrief?.let {
                        Text(
                            text = formatRelativeTime(it.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                        )
                    }
                }

                if (state.isGeneratingBrief) {
                    LoadingChipRow("Synthesizing Finance, Food, Health & Comms with Gemini...")
                } else if (state.latestBrief != null) {
                    Text(
                        text = state.latestBrief!!.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (state.briefActionItems.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.briefActionItems.forEach { action ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = EmeraldAccent,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(16.dp),
                                    )
                                    Text(
                                        text = action,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Tap below to generate 3–4 concrete action items based on your latest cashflow, calorie balance, sleep, and unread priorities.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }

                state.briefError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = CoralAccent,
                    )
                }

                Button(
                    onClick = { viewModel.generateTodaysBrief() },
                    enabled = !state.isGeneratingBrief,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VioletAccent,
                        contentColor = Color(0xFF14072A),
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Generate Today's Brief")
                }
            }
        }
    }
}

@Composable
private fun ScorePill(label: String, accent: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(accent.copy(alpha = 0.16f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun MetricMini(label: String, value: String, color: Color) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = color,
        )
    }
}

@Composable
private fun PlatformCountRow(name: String, count: Int, dotColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Text(text = name, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelSmall,
            color = if (count > 0) MaterialTheme.colorScheme.onSurface else TextMuted,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
