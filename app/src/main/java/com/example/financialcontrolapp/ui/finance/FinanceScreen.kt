package com.example.financialcontrolapp.ui.finance

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financialcontrolapp.data.local.entity.TransactionEntity
import com.example.financialcontrolapp.domain.finance.FinancialAnalyticsEngine
import com.example.financialcontrolapp.domain.finance.FinancialAnalyticsSnapshot
import com.example.financialcontrolapp.ui.components.AiShimmerCard
import com.example.financialcontrolapp.ui.components.AppCard
import com.example.financialcontrolapp.ui.components.CategoryDonutChart
import com.example.financialcontrolapp.ui.components.EmptyStateView
import com.example.financialcontrolapp.ui.components.InlineStatusBanner
import com.example.financialcontrolapp.ui.components.MetricRing
import com.example.financialcontrolapp.ui.components.MonthlyCashflowChart
import com.example.financialcontrolapp.ui.components.SectionHeader
import com.example.financialcontrolapp.ui.components.StatusPill
import com.example.financialcontrolapp.ui.components.formatMoney
import com.example.financialcontrolapp.ui.components.formatShortDate
import com.example.financialcontrolapp.ui.theme.AppTheme
import com.example.financialcontrolapp.ui.theme.tabular
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun FinanceScreen(viewModel: FinanceViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }

    val statementPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importStatement(uri)
        }
    }

    val launchImport = {
        statementPicker.launch(
            arrayOf(
                "application/pdf",
                "text/csv",
                "text/comma-separated-values",
                "text/plain",
                "image/*",
            ),
        )
    }

    FinanceContent(
        state = state,
        onImportStatement = launchImport,
        onOpenAddManual = { showAddDialog = true },
        onSearchQueryChange = viewModel::updateSearchQuery,
        onTypeFilterChange = viewModel::updateTypeFilter,
        onApprovePending = viewModel::approvePending,
        onDeleteTransaction = viewModel::deleteTransaction,
        onClearMessages = viewModel::clearMessages,
    )

    if (showAddDialog) {
        AddTransactionDialog(
            defaultCurrency = state.analytics.currency,
            onDismiss = { showAddDialog = false },
            onSave = { merchant, category, amount, type, account, currency, recurring, notes ->
                viewModel.addManualTransaction(
                    merchant = merchant,
                    category = category,
                    amount = amount,
                    type = type,
                    account = account,
                    currency = currency,
                    isRecurring = recurring,
                    notes = notes,
                )
                showAddDialog = false
            },
        )
    }

    if (state.importReviewItems.isNotEmpty()) {
        StatementReviewDialog(
            items = state.importReviewItems,
            onToggle = viewModel::toggleImportItem,
            onConfirm = viewModel::commitReviewedImports,
            onDismiss = viewModel::dismissImportReview,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FinanceContent(
    state: FinanceUiState,
    onImportStatement: () -> Unit,
    onOpenAddManual: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onTypeFilterChange: (LedgerTypeFilter) -> Unit,
    onApprovePending: (Long) -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    onClearMessages: () -> Unit,
) {
    val colors = AppTheme.colors
    val haptic = LocalHapticFeedback.current
    var pendingExpanded by rememberSaveable { mutableStateOf(true) }

    val groupedTransactions = remember(state.filteredTransactions) {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val yesterday = today.minusDays(1)
        val formatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)

        state.filteredTransactions.groupBy { tx ->
            val date = Instant.ofEpochMilli(tx.dateEpochMillis).atZone(zone).toLocalDate()
            when (date) {
                today -> "Today"
                yesterday -> "Yesterday"
                else -> date.format(formatter)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Collapsible Pending Auto-Captured Transactions Banner
            if (state.pendingTransactions.isNotEmpty()) {
                item {
                    PendingTransactionsBanner(
                        pending = state.pendingTransactions,
                        expanded = pendingExpanded,
                        onToggleExpand = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            pendingExpanded = !pendingExpanded
                        },
                        onApprove = { id ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onApprovePending(id)
                        },
                        onDismiss = { id ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDeleteTransaction(id)
                        },
                    )
                }
            }

            // Shimmer placeholder while AI extracts statement
            if (state.isParsingStatement) {
                item {
                    AiShimmerCard(
                        label = "Extracting statement transactions & checking duplicates…",
                        accentColor = colors.accent,
                    )
                }
            }

            state.errorMessage?.let { err ->
                item {
                    InlineStatusBanner(
                        icon = Icons.Rounded.Warning,
                        title = "Import Issue",
                        message = err,
                        accent = colors.negative,
                        actionLabel = "Dismiss",
                        onAction = onClearMessages,
                    )
                }
            }

            state.statusMessage?.let { msg ->
                item {
                    InlineStatusBanner(
                        icon = Icons.Rounded.Check,
                        title = "Finance Updated",
                        message = msg,
                        accent = colors.positive,
                        actionLabel = "OK",
                        onAction = onClearMessages,
                    )
                }
            }

            // Top Swipeable Summary Carousel
            item {
                FinanceSummaryCarousel(analytics = state.analytics)
            }

            // Interactive Spending Donut Chart
            item {
                val a = state.analytics
                AppCard {
                    SectionHeader(
                        title = "Spending by Category",
                        subtitle = "Tap any slice to inspect · Recurring ${String.format(Locale.US, "%.0f", a.recurringExpenseRatioPercent)}%",
                    )
                    CategoryDonutChart(items = a.categoryBreakdown, currency = a.currency)
                }
            }

            // 6-Month Income vs Expense Bar Chart
            item {
                val a = state.analytics
                AppCard {
                    SectionHeader(
                        title = "6-Month Cashflow",
                        subtitle = "In ${formatMoney(a.monthlyIncome, a.currency)} · Out ${formatMoney(a.monthlyExpense, a.currency)}",
                    )
                    MonthlyCashflowChart(points = a.monthlyTrend)
                }
            }

            // Recurring Commitments Detector
            if (state.analytics.recurringCommitments.isNotEmpty()) {
                item {
                    AppCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Rounded.Repeat,
                                contentDescription = null,
                                tint = colors.secondaryAccent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Recurring Commitments",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                            )
                        }
                        state.analytics.recurringCommitments.take(5).forEach { rec ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.elevatedSurface)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rec.merchant,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary,
                                    )
                                    Text(
                                        text = "${rec.category} · ${rec.occurrences}× detected",
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = colors.textMuted,
                                    )
                                }
                                Text(
                                    text = "${formatMoney(rec.estimatedMonthlyAmount, rec.currency)}/mo",
                                    style = MaterialTheme.typography.labelLarge.tabular(),
                                    color = colors.secondaryAccent,
                                )
                            }
                        }
                    }
                }
            }

            // Transaction Ledger Header + Search + Filters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "Transaction Ledger",
                        subtitle = "${state.filteredTransactions.size} confirmed entries",
                        actionLabel = "+ Manual",
                        onAction = onOpenAddManual,
                    )
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchQueryChange,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        placeholder = { Text("Search merchant, category, or account…") },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = null,
                                tint = colors.textMuted,
                            )
                        },
                        singleLine = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LedgerTypeFilter.entries.forEach { filter ->
                            val selected = state.typeFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTypeFilterChange(filter)
                                },
                                label = { Text(filter.label) },
                                shape = RoundedCornerShape(50),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.accent.copy(
                                        alpha = if (colors.isDark) 0.2f else 0.14f,
                                    ),
                                    selectedLabelColor = colors.accent,
                                ),
                            )
                        }
                    }
                }
            }

            if (state.filteredTransactions.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        title = "No transactions yet",
                        description = "Import a bank PDF, CSV, or screenshot to unlock cashflow and spending charts.",
                        accentColor = colors.positive,
                        actionLabel = "Import your first statement",
                        onAction = onImportStatement,
                    )
                }
            } else {
                groupedTransactions.forEach { (dateLabel, txs) ->
                    stickyHeader(key = "header_$dateLabel") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.background.copy(alpha = 0.96f))
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = dateLabel.uppercase(Locale.ENGLISH),
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                fontWeight = FontWeight.Bold,
                                color = colors.textMuted,
                            )
                            val dayNet = txs.sumOf {
                                if (it.type == TransactionEntity.TYPE_INCOME) it.amount else -it.amount
                            }
                            Text(
                                text = (if (dayNet >= 0) "+" else "") +
                                    formatMoney(dayNet, state.analytics.currency),
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = if (dayNet >= 0) colors.positive else colors.textSecondary,
                            )
                        }
                    }

                    items(txs, key = { it.id }) { tx ->
                        TransactionLedgerRow(
                            tx = tx,
                            onDelete = { onDeleteTransaction(tx.id) },
                        )
                    }
                }
            }
        }

        // Import Statement FAB
        ExtendedFloatingActionButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onImportStatement()
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            shape = RoundedCornerShape(18.dp),
            containerColor = colors.accent,
            contentColor = if (colors.isDark) Color(0xFF04131D) else Color.White,
            icon = { Icon(Icons.Rounded.UploadFile, contentDescription = null) },
            text = { Text("Import Statement", style = MaterialTheme.typography.labelLarge) },
        )
    }
}

@Composable
private fun FinanceSummaryCarousel(analytics: FinancialAnalyticsSnapshot) {
    val colors = AppTheme.colors
    val pagerState = rememberPagerState(pageCount = { 3 })

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
        ) { page ->
            when (page) {
                0 -> MonthlyCashflowCarouselCard(analytics)
                1 -> FinancialPowerCarouselCard(analytics)
                else -> CreditHealthCarouselCard(analytics)
            }
        }

        // Pager Indicator Dots
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(3) { idx ->
                val active = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .height(6.dp)
                        .width(if (active) 20.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (active) colors.accent else colors.border),
                )
            }
        }
    }
}

@Composable
private fun MonthlyCashflowCarouselCard(a: FinancialAnalyticsSnapshot) {
    val colors = AppTheme.colors
    val positive = a.monthlyNetCashflow >= 0
    AppCard(
        contentPadding = PaddingValues(18.dp),
        verticalSpacing = 12.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "MONTHLY CASHFLOW",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
            )
            StatusPill(
                text = "Savings ${String.format(Locale.US, "%.0f", a.savingsRatePercent)}%",
                accentColor = if (positive) colors.positive else colors.negative,
                tabular = true,
            )
        }
        Text(
            text = (if (positive) "+" else "") + formatMoney(a.monthlyNetCashflow, a.currency),
            style = MaterialTheme.typography.displaySmall.tabular(),
            color = if (positive) colors.positive else colors.negative,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.elevatedSurface)
                    .padding(10.dp),
            ) {
                Text("Income", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                Text(
                    text = formatMoney(a.monthlyIncome, a.currency),
                    style = MaterialTheme.typography.titleSmall.tabular(),
                    color = colors.positive,
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.elevatedSurface)
                    .padding(10.dp),
            ) {
                Text("Expenses", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                Text(
                    text = formatMoney(a.monthlyExpense, a.currency),
                    style = MaterialTheme.typography.titleSmall.tabular(),
                    color = colors.negative,
                )
            }
        }
    }
}

@Composable
private fun FinancialPowerCarouselCard(a: FinancialAnalyticsSnapshot) {
    val colors = AppTheme.colors
    AppCard(
        contentPadding = PaddingValues(18.dp),
        verticalSpacing = 12.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "FINANCIAL POWER INDEX",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                )
                Text(
                    text = a.financialPowerTier,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.positive,
                )
                Text(
                    text = "Runway ${String.format(Locale.US, "%.1f", a.liquidRunwayMonths)} mo · Recurring ${String.format(Locale.US, "%.0f", a.recurringExpenseRatioPercent)}%",
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = colors.textSecondary,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            MetricRing(
                progress = a.financialPowerScore / 100f,
                color = colors.positive,
                size = 86.dp,
                strokeWidth = 8.dp,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${a.financialPowerScore}",
                        style = MaterialTheme.typography.titleLarge.tabular(),
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "/100",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = colors.textMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun CreditHealthCarouselCard(a: FinancialAnalyticsSnapshot) {
    val colors = AppTheme.colors
    val normalized = ((a.estimatedCreditHealthScore - 300f) / 550f).coerceIn(0f, 1f)
    AppCard(
        contentPadding = PaddingValues(18.dp),
        verticalSpacing = 10.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "ESTIMATED CREDIT HEALTH",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
            )
            StatusPill(
                text = "Internal Estimate",
                accentColor = colors.accent,
                leadingIcon = Icons.Rounded.Info,
            )
        }
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "${a.estimatedCreditHealthScore}",
                style = MaterialTheme.typography.displaySmall.tabular(),
                color = colors.accent,
            )
            Text(
                text = "${a.creditHealthBand} · 300–850",
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = colors.textSecondary,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(colors.elevatedSurface),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(normalized)
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.accent),
            )
        }
        Text(
            text = "Derived locally from savings stability & recurring load; not a credit bureau score.",
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
        )
    }
}

@Composable
private fun PendingTransactionsBanner(
    pending: List<TransactionEntity>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onApprove: (Long) -> Unit,
    onDismiss: (Long) -> Unit,
) {
    val colors = AppTheme.colors
    AppCard(
        containerColor = colors.food.copy(alpha = if (colors.isDark) 0.10f else 0.08f),
        borderColor = colors.food.copy(alpha = 0.45f),
        verticalSpacing = 10.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = colors.food,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "${pending.size} Pending Auto-Captures",
                    style = MaterialTheme.typography.titleSmall.tabular(),
                    color = colors.food,
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = colors.food,
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                pending.forEach { item ->
                    val isIncome = item.type == TransactionEntity.TYPE_INCOME
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surface)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.merchant,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${item.account} · ${item.category}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                            )
                        }
                        Text(
                            text = formatMoney(item.amount, item.currency),
                            style = MaterialTheme.typography.labelLarge.tabular(),
                            color = if (isIncome) colors.positive else colors.negative,
                        )
                        IconButton(
                            onClick = { onApprove(item.id) },
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(colors.positive.copy(alpha = 0.16f)),
                        ) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = "Approve",
                                tint = colors.positive,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(
                            onClick = { onDismiss(item.id) },
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(colors.elevatedSurface),
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Dismiss",
                                tint = colors.textMuted,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransactionLedgerRow(
    tx: TransactionEntity,
    onDelete: () -> Unit,
) {
    val colors = AppTheme.colors
    val isIncome = tx.type == TransactionEntity.TYPE_INCOME
    val (icon, tint) = categoryVisual(tx.category, isIncome)

    AppCard(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        cornerRadius = 16.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = if (colors.isDark) 0.16f else 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = tx.merchant,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${tx.category} · ${tx.account}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = (if (isIncome) "+" else "-") + formatMoney(tx.amount, tx.currency),
                    style = MaterialTheme.typography.bodyMedium.tabular(),
                    fontWeight = FontWeight.Bold,
                    color = if (isIncome) colors.positive else colors.negative,
                )
                Text(
                    text = tx.source.replace("_", " "),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete",
                    tint = colors.textMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun categoryVisual(category: String, isIncome: Boolean): Pair<ImageVector, Color> {
    val colors = AppTheme.colors
    if (isIncome) return Icons.Rounded.Payments to colors.positive
    return when {
        category.contains("Food", true) || category.contains("Dining", true) ->
            Icons.Rounded.Restaurant to colors.food
        category.contains("Grocer", true) -> Icons.Rounded.ShoppingCart to colors.positive
        category.contains("Transport", true) -> Icons.Rounded.DirectionsCar to colors.accent
        category.contains("Utilit", true) -> Icons.Rounded.Bolt to colors.food
        category.contains("Hous", true) -> Icons.Rounded.Home to colors.secondaryAccent
        category.contains("Shop", true) -> Icons.Rounded.ShoppingBag to colors.instagram
        category.contains("Health", true) -> Icons.Rounded.Favorite to colors.health
        category.contains("Subscript", true) -> Icons.Rounded.Subscriptions to colors.secondaryAccent
        category.contains("Entertain", true) -> Icons.Rounded.Movie to colors.ai
        category.contains("Invest", true) -> Icons.AutoMirrored.Rounded.TrendingUp to colors.positive
        category.contains("Transfer", true) -> Icons.Rounded.SwapHoriz to colors.accent
        category.contains("Insur", true) -> Icons.Rounded.Shield to colors.health
        else -> Icons.Rounded.Receipt to colors.textSecondary
    }
}

@Composable
private fun StatementReviewDialog(
    items: List<ReviewableImportItem>,
    onToggle: (Int) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = AppTheme.colors
    val selectedCount = items.count { it.selected }
    val dupCount = items.count { it.candidate.isPossibleDuplicate }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text("Review Extracted Transactions", color = colors.textPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Found ${items.size} items ($dupCount possible duplicates unchecked by default).",
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = colors.textSecondary,
                )
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(items, key = { it.id }) { item ->
                        val c = item.candidate
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.elevatedSurface)
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = item.selected,
                                onCheckedChange = { onToggle(item.id) },
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = c.merchant,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = "${formatShortDate(c.dateEpochMillis)} · ${c.category} · ${c.account}",
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = colors.textSecondary,
                                )
                                if (c.isPossibleDuplicate) {
                                    Text(
                                        text = "Possible duplicate (hash matched)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.food,
                                    )
                                }
                            }
                            Text(
                                text = formatMoney(c.amount, c.currency),
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                fontWeight = FontWeight.Bold,
                                color = if (c.type == TransactionEntity.TYPE_INCOME) colors.positive else colors.negative,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirm, enabled = selectedCount > 0) {
                Text("Save $selectedCount Items")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun AddTransactionDialog(
    defaultCurrency: String,
    onDismiss: () -> Unit,
    onSave: (String, String, Double, String, String, String, Boolean, String) -> Unit,
) {
    val colors = AppTheme.colors
    var merchant by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Food & Dining") }
    var account by remember { mutableStateOf("Main Bank") }
    var currency by remember { mutableStateOf(defaultCurrency) }
    var type by remember { mutableStateOf(TransactionEntity.TYPE_EXPENSE) }
    var isRecurring by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text("Add Transaction", color = colors.textPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == TransactionEntity.TYPE_EXPENSE,
                        onClick = { type = TransactionEntity.TYPE_EXPENSE },
                        label = { Text("Expense") },
                    )
                    FilterChip(
                        selected = type == TransactionEntity.TYPE_INCOME,
                        onClick = { type = TransactionEntity.TYPE_INCOME },
                        label = { Text("Income") },
                    )
                }
                OutlinedTextField(
                    value = merchant,
                    onValueChange = { merchant = it },
                    label = { Text("Merchant / Source") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Amount") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1.4f),
                    )
                    OutlinedTextField(
                        value = currency,
                        onValueChange = { currency = it.uppercase().take(4) },
                        label = { Text("CCY") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f),
                    )
                }
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = account,
                    onValueChange = { account = it },
                    label = { Text("Account / Card / Wallet") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Recurring monthly commitment",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary,
                    )
                    Switch(checked = isRecurring, onCheckedChange = { isRecurring = it })
                }
            }
        },
        confirmButton = {
            val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
            Button(
                onClick = {
                    onSave(merchant, category, parsedAmount, type, account, currency, isRecurring, notes)
                },
                enabled = merchant.isNotBlank() && parsedAmount > 0.0,
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@PreviewLightDark
@Composable
private fun FinanceScreenPreview() {
    val now = System.currentTimeMillis()
    val sampleTxs = listOf(
        TransactionEntity(
            id = 1,
            dateEpochMillis = now,
            merchant = "Village Grocer",
            category = "Groceries",
            amount = 148.60,
            type = TransactionEntity.TYPE_EXPENSE,
            account = "Maybank MAE",
            currency = "MYR",
            dedupeHash = "h1",
        ),
        TransactionEntity(
            id = 2,
            dateEpochMillis = now,
            merchant = "Monthly Salary",
            category = "Salary",
            amount = 8200.00,
            type = TransactionEntity.TYPE_INCOME,
            account = "CIMB OCTO",
            currency = "MYR",
            dedupeHash = "h2",
        ),
        TransactionEntity(
            id = 3,
            dateEpochMillis = now - 86_400_000L,
            merchant = "Grab Transport",
            category = "Transport",
            amount = 34.50,
            type = TransactionEntity.TYPE_EXPENSE,
            account = "TNG eWallet",
            currency = "MYR",
            dedupeHash = "h3",
        ),
    )
    AppTheme {
        FinanceContent(
            state = FinanceUiState(
                analytics = FinancialAnalyticsEngine.analyze(sampleTxs, 15000.0, "MYR"),
                filteredTransactions = sampleTxs,
                pendingTransactions = listOf(
                    TransactionEntity(
                        id = 99,
                        dateEpochMillis = now,
                        merchant = "Starbucks Pavilion",
                        category = "Food & Dining",
                        amount = 22.90,
                        type = TransactionEntity.TYPE_EXPENSE,
                        account = "TNG eWallet",
                        currency = "MYR",
                        dedupeHash = "h99",
                        isPending = true,
                    ),
                ),
            ),
            onImportStatement = {},
            onOpenAddManual = {},
            onSearchQueryChange = {},
            onTypeFilterChange = {},
            onApprovePending = {},
            onDeleteTransaction = {},
            onClearMessages = {},
        )
    }
}
