package com.example.financialcontrolapp.ui.health

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.financialcontrolapp.data.local.entity.AiInsightEntity
import com.example.financialcontrolapp.data.local.entity.HealthSnapshotEntity
import com.example.financialcontrolapp.data.preferences.UserPreferencesRepository
import com.example.financialcontrolapp.data.repository.HealthRepository
import com.example.financialcontrolapp.di.AppContainer
import com.example.financialcontrolapp.service.health.HealthConnectAvailability
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HealthUiState(
    val availability: HealthConnectAvailability = HealthConnectAvailability.AVAILABLE,
    val grantedPermissionsCount: Int = 0,
    val totalRequiredPermissions: Int = 7,
    val allPermissionsGranted: Boolean = false,
    val snapshots: List<HealthSnapshotEntity> = emptyList(),
    val latestSnapshot: HealthSnapshotEntity? = null,
    val avgSteps7d: Long = 0L,
    val avgSleepMinutes7d: Int = 0,
    val dailyStepTarget: Int = 8000,
    val latestAnalysis: AiInsightEntity? = null,
    val recommendations: List<String> = emptyList(),
    val isSyncing: Boolean = false,
    val isAnalyzing: Boolean = false,
    val isParsingScreenshot: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

class HealthViewModel(
    val healthRepository: HealthRepository,
    preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val availability = MutableStateFlow(healthRepository.checkAvailability())
    private val grantedPermissions = MutableStateFlow<Set<String>>(emptySet())
    private val isSyncing = MutableStateFlow(false)
    private val isAnalyzing = MutableStateFlow(false)
    private val isParsingScreenshot = MutableStateFlow(false)
    private val statusMessage = MutableStateFlow<String?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)

    private val permissionFlow = combine(availability, grantedPermissions) { avail, granted ->
        avail to granted
    }

    private val loadingFlow = combine(
        isSyncing,
        isAnalyzing,
        isParsingScreenshot,
        statusMessage,
        errorMessage,
    ) { syncing, analyzing, screenshot, status, err ->
        HealthTransientSlice(syncing, analyzing, screenshot, status, err)
    }

    val uiState: StateFlow<HealthUiState> = combine(
        permissionFlow,
        healthRepository.observeRecentSnapshots(30),
        healthRepository.observeLatestHealthInsight(),
        preferencesRepository.settingsFlow,
        loadingFlow,
    ) { (avail, granted), snapshots, analysis, settings, trans ->
        val required = healthRepository.healthConnectManager.requiredPermissions
        val grantedRequired = granted.intersect(required)
        val recent7 = snapshots.take(7)
        val avgSteps = recent7.map { it.steps }.takeIf { it.isNotEmpty() }?.average()?.toLong() ?: 0L
        val avgSleep = recent7.map { it.sleepDurationMinutes }.filter { it > 0 }
            .takeIf { it.isNotEmpty() }?.average()?.toInt() ?: 0

        HealthUiState(
            availability = avail,
            grantedPermissionsCount = grantedRequired.size,
            totalRequiredPermissions = required.size,
            allPermissionsGranted = grantedRequired.size == required.size,
            snapshots = snapshots,
            latestSnapshot = snapshots.firstOrNull(),
            avgSteps7d = avgSteps,
            avgSleepMinutes7d = avgSleep,
            dailyStepTarget = settings.dailyStepTarget,
            latestAnalysis = analysis,
            recommendations = analysis?.let { healthRepository.decodeActionItems(it.actionItemsJson) }
                .orEmpty(),
            isSyncing = trans.syncing,
            isAnalyzing = trans.analyzing,
            isParsingScreenshot = trans.screenshot,
            statusMessage = trans.status,
            errorMessage = trans.error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HealthUiState(),
    )

    init {
        refreshPermissionsStatus()
    }

    fun refreshPermissionsStatus() {
        viewModelScope.launch {
            availability.value = healthRepository.checkAvailability()
            grantedPermissions.value = healthRepository.getGrantedPermissions()
        }
    }

    fun syncNow(days: Int = 30) {
        if (isSyncing.value) return
        viewModelScope.launch {
            isSyncing.value = true
            errorMessage.value = null
            statusMessage.value = null
            healthRepository.syncFromHealthConnect(days)
                .onSuccess { count ->
                    statusMessage.value = "Synced $count daily snapshots from Health Connect."
                }
                .onFailure { err ->
                    errorMessage.value = err.message ?: "Health Connect sync failed."
                }
            refreshPermissionsStatus()
            isSyncing.value = false
        }
    }

    fun saveManualStressAndEnergy(stressScore: Int?, energyScore: Int?) {
        viewModelScope.launch {
            healthRepository.updateManualWellnessMetrics(
                stressScore = stressScore,
                energyScore = energyScore,
            )
            statusMessage.value = "Saved Samsung Health Stress / Energy metrics for today."
        }
    }

    fun uploadHealthScreenshot(uri: Uri) {
        if (isParsingScreenshot.value) return
        viewModelScope.launch {
            isParsingScreenshot.value = true
            errorMessage.value = null
            statusMessage.value = null
            healthRepository.importFromSamsungHealthScreenshot(uri)
                .onSuccess { msg -> statusMessage.value = msg }
                .onFailure { err ->
                    errorMessage.value = err.message ?: "Failed to parse health screenshot."
                }
            isParsingScreenshot.value = false
        }
    }

    fun runAiHealthAnalysis() {
        if (isAnalyzing.value) return
        viewModelScope.launch {
            isAnalyzing.value = true
            errorMessage.value = null
            healthRepository.generateHealthAnalysis()
                .onFailure { err ->
                    errorMessage.value = err.message ?: "Failed to generate health analysis."
                }
            isAnalyzing.value = false
        }
    }

    fun clearMessages() {
        statusMessage.value = null
        errorMessage.value = null
    }

    private data class HealthTransientSlice(
        val syncing: Boolean,
        val analyzing: Boolean,
        val screenshot: Boolean,
        val status: String?,
        val error: String?,
    )

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HealthViewModel(
                        healthRepository = container.healthRepository,
                        preferencesRepository = container.userPreferencesRepository,
                    ) as T
                }
            }
    }
}
