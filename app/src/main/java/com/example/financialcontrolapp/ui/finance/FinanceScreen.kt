package com.example.financialcontrolapp.ui.finance

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financialcontrolapp.data.local.entity.TransactionEntity
import com.example.financialcontrolapp.ui.components.CategoryDonutChart
import com.example.financialcontrolapp.ui.components.CommandCard
import com.example.financialcontrolapp.ui.components.EmptyStateCard
import com.example.financialcontrolapp.ui.components.InlineStatusBanner
import com.example.financialcontrolapp.ui.components.LoadingChipRow
import com.example.financialcontrolapp.ui.components.MonthlyCashflowChart
import com.example.financialcontrolapp.ui.components.SectionHeader
import com.example.financialcontrolapp.ui.components.formatMoney
import com.example.financialcontrolapp.ui.components.formatShortDate
import com.example.financialcontrolapp.ui.theme.AmberAccent
import com.example.financialcontrolapp.ui.theme.CoralAccent
import com.example.financialcontrolapp.ui.theme.CyanAccent
import com.example.financialcontrolapp.ui.theme.EmeraldAccent
import com.example.financialcontrolapp.ui.theme.ObsidianSurfaceVariant
import com.example.financialcontrolapp.ui.theme.TextMuted
import com.example.financialcontrolapp.ui.theme.TextSecondary
import com.example.financialcontrolapp.ui.theme.VioletAccent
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Action Bar: Import Statement + Add Manual
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        statementPicker.launch(
                            arrayOf(
                                "application/pdf",
                                "text/csv",
                                "text/comma-separated-values",
                                "text/plain",
                                "image/*",
                            ),
                        )
                    },
                    enabled = !state.isParsingStatement,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import Statement")
                }
                OutlinedButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.weight(0.75f),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Entry")
                }
            }
        }

        if (state.isParsingStatement) {
            item {
                CommandCard {
                    LoadingChipRow("Extracting transactions and checking deduplication hashes...")
                }
            }
        }

        state.errorMessage?.let { err ->
            item {
                InlineStatusBanner(
                    icon = Icons.Rounded.Warning,
                    title = "Import Issue",
                    message = err,
                    accent = CoralAccent,
                    actionLabel = "Dismiss",
                    onAction = { viewModel.clearMessages() },
                )
            }
        }

        state.statusMessage?.let { msg ->
            item {
                InlineStatusBanner(
                    icon = Icons.Rounded.Check,
                    title = "Finance Updated",
                    message = msg,
                    accent = EmeraldAccent,
                    actionLabel = "OK",
                    onAction = { viewModel.clearMessages() },
                )
            }
        }

        // Pending Auto-Captured Payment Notifications
        if (state.pendingTransactions.isNotEmpty()) {
            item {
                CommandCard(borderColor = AmberAccent.copy(alpha = 0.55f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = AmberAccent)
                        Text(
                            text = "Pending Payment Approvals (${state.pendingTransactions.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = AmberAccent,
                        )
                    }
                    Text(
                        text = "Captured from banking/e-wallet notifications. Tap ✓ to confirm into your ledger.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    state.pendingTransactions.forEach { pending ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianSurfaceVariant)
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pending.merchant,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "${pending.account} · ${pending.category} · ${formatShortDate(pending.dateEpochMillis)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                )
                            }
                            Text(
                                text = formatMoney(pending.amount, pending.currency),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (pending.type == TransactionEntity.TYPE_INCOME) EmeraldAccent else CoralAccent,
                            )
                            IconButton(onClick = { viewModel.approvePending(pending.id) }) {
                                Icon(Icons.Rounded.Check, contentDescription = "Approve", tint = EmeraldAccent)
                            }
                            IconButton(onClick = { viewModel.deleteTransaction(pending.id) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = TextMuted)
                            }
                        }
                    }
                }
            }
        }

        // Financial Power Index & Estimated Credit Health
        item {
            val a = state.analytics
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CommandCard(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    Text("Financial Power", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    Text(
                        text = "${a.financialPowerScore}/100",
                        style = MaterialTheme.typography.headlineSmall,
                        color = EmeraldAccent,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${a.financialPowerTier} · Savings ${String.format(Locale.US, "%.0f", a.savingsRatePercent)}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Text(
                        text = "Runway: ${String.format(Locale.US, "%.1f", a.liquidRunwayMonths)} mo",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                }

                CommandCard(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    Text("Est. Credit Health", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    Text(
                        text = "${a.estimatedCreditHealthScore}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = CyanAccent,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${a.creditHealthBand} (300–850)",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Info,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = "Internal estimate only, not a credit bureau score",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                        )
                    }
                }
            }
        }

        // Monthly Income vs Expenses Bar Chart
        item {
            val a = state.analytics
            CommandCard {
                SectionHeader(
                    title = "Cashflow Trend (6 Months)",
                    subtitle = "Income ${formatMoney(a.monthlyIncome, a.currency)} · Expense ${formatMoney(a.monthlyExpense, a.currency)}",
                )
                MonthlyCashflowChart(points = a.monthlyTrend)
            }
        }

        // Category Breakdown Donut Chart
        item {
            val a = state.analytics
            CommandCard {
                SectionHeader(
                    title = "Spending by Category",
                    subtitle = "Recurring load: ${String.format(Locale.US, "%.0f", a.recurringExpenseRatioPercent)}% of expenses",
                )
                CategoryDonutChart(items = a.categoryBreakdown, currency = a.currency)
            }
        }

        // Recurring Commitments Detector
        if (state.analytics.recurringCommitments.isNotEmpty()) {
            item {
                CommandCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Repeat, contentDescription = null, tint = VioletAccent)
                        Text(
                            text = "Detected Recurring Commitments",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    state.analytics.recurringCommitments.take(5).forEach { rec ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.merchant, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${rec.category} · ${rec.occurrences}x detected",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                )
                            }
                            Text(
                                text = "${formatMoney(rec.estimatedMonthlyAmount, rec.currency)}/mo",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = VioletAccent,
                            )
                        }
                    }
                }
            }
        }

        // Searchable Ledger Header
        item {
            SectionHeader(
                title = "Transaction Ledger",
                subtitle = "${state.filteredTransactions.size} entries shown",
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = { viewModel.updateSearchQuery(it) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search merchant, category, or account...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LedgerTypeFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = state.typeFilter == filter,
                        onClick = { viewModel.updateTypeFilter(filter) },
                        label = { Text(filter.label) },
                    )
                }
            }
        }

        if (state.filteredTransactions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = "No Transactions Yet",
                    description = "Import a PDF, CSV, or screenshot statement, or add a manual transaction to activate cashflow analytics.",
                    actionLabel = "Add First Entry",
                    onAction = { showAddDialog = true },
                )
            }
        } else {
            items(state.filteredTransactions, key = { it.id }) { tx ->
                TransactionRowCard(
                    tx = tx,
                    onDelete = { viewModel.deleteTransaction(tx.id) },
                )
            }
        }
    }

    // Manual Entry Dialog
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

    // Statement Deduplication Review Dialog
    if (state.importReviewItems.isNotEmpty()) {
        StatementReviewDialog(
            items = state.importReviewItems,
            onToggle = { viewModel.toggleImportItem(it) },
            onConfirm = { viewModel.commitReviewedImports() },
            onDismiss = { viewModel.dismissImportReview() },
        )
    }
}

@Composable
private fun TransactionRowCard(
    tx: TransactionEntity,
    onDelete: () -> Unit,
) {
    val isIncome = tx.type == TransactionEntity.TYPE_INCOME
    CommandCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.merchant,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${tx.category} · ${tx.account} · ${formatShortDate(tx.dateEpochMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = (if (isIncome) "+" else "-") + formatMoney(tx.amount, tx.currency),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isIncome) EmeraldAccent else CoralAccent,
                )
                Text(
                    text = tx.source,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = TextMuted)
            }
        }
    }
}

@Composable
private fun StatementReviewDialog(
    items: List<ReviewableImportItem>,
    onToggle: (Int) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val selectedCount = items.count { it.selected }
    val dupCount = items.count { it.candidate.isPossibleDuplicate }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Review Extracted Transactions") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Found ${items.size} items ($dupCount flagged as potential duplicates and unchecked by default).",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(items, key = { it.id }) { item ->
                        val c = item.candidate
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ObsidianSurfaceVariant)
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = item.selected,
                                onCheckedChange = { onToggle(item.id) },
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.merchant, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${formatShortDate(c.dateEpochMillis)} · ${c.category} · ${c.account}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                )
                                if (c.isPossibleDuplicate) {
                                    Text(
                                        "Possible duplicate (hash matched)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberAccent,
                                    )
                                }
                            }
                            Text(
                                text = formatMoney(c.amount, c.currency),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (c.type == TransactionEntity.TYPE_INCOME) EmeraldAccent else CoralAccent,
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
        title = { Text("Add Transaction") },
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
                    Text("Recurring monthly commitment", style = MaterialTheme.typography.bodyMedium)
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
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
