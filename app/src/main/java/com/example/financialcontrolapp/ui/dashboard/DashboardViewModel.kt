package com.example.financialcontrolapp.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.financialcontrolapp.data.local.entity.AiInsightEntity
import com.example.financialcontrolapp.data.local.entity.HealthSnapshotEntity
import com.example.financialcontrolapp.data.preferences.UserPreferencesRepository
import com.example.financialcontrolapp.data.repository.CommsFeedItem
import com.example.financialcontrolapp.data.repository.CommsRepository
import com.example.financialcontrolapp.data.repository.DashboardRepository
import com.example.financialcontrolapp.data.repository.FinanceRepository
import com.example.financialcontrolapp.data.repository.FoodRepository
import com.example.financialcontrolapp.data.repository.HealthRepository
import com.example.financialcontrolapp.di.AppContainer
import com.example.financialcontrolapp.domain.finance.FinancialAnalyticsEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.abs

data class DashboardUiState(
    val currency: String = "MYR",
    val monthlyNetCashflow: Double = 0.0,
    val monthlyIncome: Double = 0.0,
    val monthlyExpense: Double = 0.0,
    val monthOverMonthChangePercent: Double? = null,
    val savingsRatePercent: Double = 0.0,
    val financialPowerScore: Int = 50,
    val financialPowerTier: String = "Balanced",
    val pendingPaymentsCount: Int = 0,
    val todayCaloriesIn: Int = 0,
    val dailyCalorieTarget: Int = 2100,
    val todayCaloriesBurned: Int = 0,
    val todayActiveCaloriesBurned: Int = 0,
    val latestHealth: HealthSnapshotEntity? = null,
    val dailyStepTarget: Int = 8000,
    val unreadMessagesCount: Int = 0,
    val vipUnreadCount: Int = 0,
    val unreadWhatsApp: Int = 0,
    val unreadMessenger: Int = 0,
    val unreadInstagram: Int = 0,
    val topUnreadMessages: List<CommsFeedItem> = emptyList(),
    val latestBrief: AiInsightEntity? = null,
    val briefActionItems: List<String> = emptyList(),
    val isGeneratingBrief: Boolean = false,
    val briefError: String? = null,
) {
    val netCalorieBalance: Int get() = todayCaloriesIn - todayCaloriesBurned
}

class DashboardViewModel(
    private val dashboardRepository: DashboardRepository,
    financeRepository: FinanceRepository,
    foodRepository: FoodRepository,
    healthRepository: HealthRepository,
    commsRepository: CommsRepository,
    preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val isGeneratingBrief = MutableStateFlow(false)
    private val briefError = MutableStateFlow<String?>(null)

    private val financeAndFoodFlow = combine(
        financeRepository.observeConfirmedTransactions(),
        financeRepository.observePendingTransactions(),
        foodRepository.observeTodayMeals(),
        preferencesRepository.settingsFlow,
    ) { confirmed, pending, todayMeals, settings ->
        val analytics = FinancialAnalyticsEngine.analyze(
            transactions = confirmed,
            liquidCashReserve = settings.liquidCashReserve,
            currency = settings.currency,
        )
        val trend = analytics.monthlyTrend
        val momDelta = if (trend.size >= 2) {
            val prevNet = trend[trend.lastIndex - 1].net
            val currNet = trend.last().net
            if (abs(prevNet) > 1.0) ((currNet - prevNet) / abs(prevNet)) * 100.0 else null
        } else {
            null
        }
        FinanceFoodSlice(
            currency = settings.currency,
            monthlyNetCashflow = analytics.monthlyNetCashflow,
            monthlyIncome = analytics.monthlyIncome,
            monthlyExpense = analytics.monthlyExpense,
            momDeltaPercent = momDelta,
            savingsRatePercent = analytics.savingsRatePercent,
            financialPowerScore = analytics.financialPowerScore,
            financialPowerTier = analytics.financialPowerTier,
            pendingPaymentsCount = pending.size,
            todayCaloriesIn = todayMeals.sumOf { it.totalCalories },
            dailyCalorieTarget = settings.dailyCalorieTarget,
            dailyStepTarget = settings.dailyStepTarget,
        )
    }

    private val briefStateFlow = combine(
        dashboardRepository.observeLatestDailyBrief(),
        isGeneratingBrief,
        briefError,
    ) { brief, loading, error ->
        Triple(brief, loading, error)
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        financeAndFoodFlow,
        healthRepository.observeRecentSnapshots(7),
        commsRepository.observeUnreadFeed(),
        briefStateFlow,
    ) { ff, healthList, unreadComms, (brief, loading, error) ->
        val activeComms = unreadComms.filterNot { it.isMuted }
        val latestHealth = healthList.firstOrNull()
        val totalBurned = latestHealth?.totalCaloriesBurned?.takeIf { it > 0 }
            ?: latestHealth?.activeCaloriesBurned ?: 0

        DashboardUiState(
            currency = ff.currency,
            monthlyNetCashflow = ff.monthlyNetCashflow,
            monthlyIncome = ff.monthlyIncome,
            monthlyExpense = ff.monthlyExpense,
            monthOverMonthChangePercent = ff.momDeltaPercent,
            savingsRatePercent = ff.savingsRatePercent,
            financialPowerScore = ff.financialPowerScore,
            financialPowerTier = ff.financialPowerTier,
            pendingPaymentsCount = ff.pendingPaymentsCount,
            todayCaloriesIn = ff.todayCaloriesIn,
            dailyCalorieTarget = ff.dailyCalorieTarget,
            todayCaloriesBurned = totalBurned,
            todayActiveCaloriesBurned = latestHealth?.activeCaloriesBurned ?: 0,
            latestHealth = latestHealth,
            dailyStepTarget = ff.dailyStepTarget,
            unreadMessagesCount = activeComms.size,
            vipUnreadCount = activeComms.count { it.isVip },
            unreadWhatsApp = activeComms.count { it.appSource.startsWith("WhatsApp") },
            unreadMessenger = activeComms.count { it.appSource == "Messenger" },
            unreadInstagram = activeComms.count { it.appSource == "Instagram" },
            topUnreadMessages = activeComms.take(3),
            latestBrief = brief,
            briefActionItems = brief?.let { dashboardRepository.decodeActionItems(it.actionItemsJson) }
                .orEmpty(),
            isGeneratingBrief = loading,
            briefError = error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(),
    )

    fun generateTodaysBrief() {
        if (isGeneratingBrief.value) return
        viewModelScope.launch {
            isGeneratingBrief.value = true
            briefError.value = null
            dashboardRepository.generateTodaysBrief()
                .onFailure { err ->
                    briefError.value = err.message ?: "Failed to generate today's brief."
                }
            isGeneratingBrief.value = false
        }
    }

    fun dismissError() {
        briefError.value = null
    }

    private data class FinanceFoodSlice(
        val currency: String,
        val monthlyNetCashflow: Double,
        val monthlyIncome: Double,
        val monthlyExpense: Double,
        val momDeltaPercent: Double?,
        val savingsRatePercent: Double,
        val financialPowerScore: Int,
        val financialPowerTier: String,
        val pendingPaymentsCount: Int,
        val todayCaloriesIn: Int,
        val dailyCalorieTarget: Int,
        val dailyStepTarget: Int,
    )

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DashboardViewModel(
                        dashboardRepository = container.dashboardRepository,
                        financeRepository = container.financeRepository,
                        foodRepository = container.foodRepository,
                        healthRepository = container.healthRepository,
                        commsRepository = container.commsRepository,
                        preferencesRepository = container.userPreferencesRepository,
                    ) as T
                }
            }
    }
}
