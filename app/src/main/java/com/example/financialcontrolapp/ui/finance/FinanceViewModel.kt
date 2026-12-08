package com.example.financialcontrolapp.ui.finance

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.financialcontrolapp.data.local.entity.TransactionEntity
import com.example.financialcontrolapp.data.preferences.UserPreferencesRepository
import com.example.financialcontrolapp.data.repository.FinanceRepository
import com.example.financialcontrolapp.di.AppContainer
import com.example.financialcontrolapp.domain.finance.FinancialAnalyticsEngine
import com.example.financialcontrolapp.domain.finance.FinancialAnalyticsSnapshot
import com.example.financialcontrolapp.domain.finance.ParsedTransactionCandidate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LedgerTypeFilter(val label: String) {
    ALL("All"),
    EXPENSE("Expenses"),
    INCOME("Income"),
}

data class ReviewableImportItem(
    val id: Int,
    val candidate: ParsedTransactionCandidate,
    val selected: Boolean,
)

data class FinanceUiState(
    val analytics: FinancialAnalyticsSnapshot = FinancialAnalyticsEngine.analyze(emptyList(), 10000.0, "MYR"),
    val filteredTransactions: List<TransactionEntity> = emptyList(),
    val pendingTransactions: List<TransactionEntity> = emptyList(),
    val searchQuery: String = "",
    val typeFilter: LedgerTypeFilter = LedgerTypeFilter.ALL,
    val isParsingStatement: Boolean = false,
    val importReviewItems: List<ReviewableImportItem> = emptyList(),
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

class FinanceViewModel(
    private val financeRepository: FinanceRepository,
    preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val typeFilter = MutableStateFlow(LedgerTypeFilter.ALL)
    private val isParsing = MutableStateFlow(false)
    private val importReviewItems = MutableStateFlow<List<ReviewableImportItem>>(emptyList())
    private val statusMessage = MutableStateFlow<String?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)

    private val baseDataFlow = combine(
        financeRepository.observeConfirmedTransactions(),
        financeRepository.observePendingTransactions(),
        preferencesRepository.settingsFlow,
        searchQuery,
        typeFilter,
    ) { confirmed, pending, settings, query, filter ->
        val analytics = FinancialAnalyticsEngine.analyze(
            transactions = confirmed,
            liquidCashReserve = settings.liquidCashReserve,
            currency = settings.currency,
        )
        val q = query.trim().lowercase()
        val filtered = confirmed.filter { tx ->
            val matchesType = when (filter) {
                LedgerTypeFilter.ALL -> true
                LedgerTypeFilter.EXPENSE -> tx.type == TransactionEntity.TYPE_EXPENSE
                LedgerTypeFilter.INCOME -> tx.type == TransactionEntity.TYPE_INCOME
            }
            val matchesQuery = q.isEmpty() ||
                tx.merchant.lowercase().contains(q) ||
                tx.category.lowercase().contains(q) ||
                tx.account.lowercase().contains(q) ||
                tx.notes.lowercase().contains(q)
            matchesType && matchesQuery
        }
        BaseFinanceSlice(analytics, filtered, pending, query, filter)
    }

    private val transientFlow = combine(
        isParsing,
        importReviewItems,
        statusMessage,
        errorMessage,
    ) { parsing, review, status, err ->
        TransientSlice(parsing, review, status, err)
    }

    val uiState: StateFlow<FinanceUiState> = combine(baseDataFlow, transientFlow) { base, trans ->
        FinanceUiState(
            analytics = base.analytics,
            filteredTransactions = base.filtered,
            pendingTransactions = base.pending,
            searchQuery = base.query,
            typeFilter = base.filter,
            isParsingStatement = trans.parsing,
            importReviewItems = trans.reviewItems,
            statusMessage = trans.status,
            errorMessage = trans.error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FinanceUiState(),
    )

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun updateTypeFilter(filter: LedgerTypeFilter) {
        typeFilter.value = filter
    }

    fun addManualTransaction(
        merchant: String,
        category: String,
        amount: Double,
        type: String,
        account: String,
        currency: String,
        isRecurring: Boolean,
        notes: String,
    ) {
        viewModelScope.launch {
            financeRepository.addManualTransaction(
                dateEpochMillis = System.currentTimeMillis(),
                merchant = merchant,
                category = category,
                amount = amount,
                type = type,
                account = account,
                currency = currency,
                isRecurring = isRecurring,
                notes = notes,
            )
            statusMessage.value = "Saved transaction for $merchant."
        }
    }

    fun approvePending(id: Long) {
        viewModelScope.launch {
            financeRepository.approvePendingTransaction(id)
            statusMessage.value = "Pending payment approved and added to ledger."
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            financeRepository.deleteTransaction(id)
        }
    }

    fun importStatement(uri: Uri) {
        if (isParsing.value) return
        viewModelScope.launch {
            isParsing.value = true
            errorMessage.value = null
            statusMessage.value = null
            financeRepository.parseStatementUri(uri)
                .onSuccess { candidates ->
                    if (candidates.isEmpty()) {
                        errorMessage.value = "No transactions could be extracted from the selected file."
                    } else {
                        importReviewItems.value = candidates.mapIndexed { index, candidate ->
                            ReviewableImportItem(
                                id = index,
                                candidate = candidate,
                                selected = !candidate.isPossibleDuplicate,
                            )
                        }
                    }
                }
                .onFailure { err ->
                    errorMessage.value = err.message ?: "Failed to parse statement."
                }
            isParsing.value = false
        }
    }

    fun toggleImportItem(id: Int) {
        importReviewItems.value = importReviewItems.value.map { item ->
            if (item.id == id) item.copy(selected = !item.selected) else item
        }
    }

    fun commitReviewedImports() {
        val selected = importReviewItems.value.filter { it.selected }.map { it.candidate }
        viewModelScope.launch {
            val savedCount = financeRepository.saveReviewedCandidates(selected)
            importReviewItems.value = emptyList()
            statusMessage.value = "Imported $savedCount transactions into local ledger."
        }
    }

    fun dismissImportReview() {
        importReviewItems.value = emptyList()
    }

    fun clearMessages() {
        statusMessage.value = null
        errorMessage.value = null
    }

    private data class BaseFinanceSlice(
        val analytics: FinancialAnalyticsSnapshot,
        val filtered: List<TransactionEntity>,
        val pending: List<TransactionEntity>,
        val query: String,
        val filter: LedgerTypeFilter,
    )

    private data class TransientSlice(
        val parsing: Boolean,
        val reviewItems: List<ReviewableImportItem>,
        val status: String?,
        val error: String?,
    )

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return FinanceViewModel(
                        financeRepository = container.financeRepository,
                        preferencesRepository = container.userPreferencesRepository,
                    ) as T
                }
            }
    }
}
