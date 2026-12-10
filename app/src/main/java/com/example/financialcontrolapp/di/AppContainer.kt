package com.example.financialcontrolapp.di

import android.content.Context
import com.example.financialcontrolapp.data.backup.BackupRestoreManager
import com.example.financialcontrolapp.data.local.AppDatabase
import com.example.financialcontrolapp.data.preferences.SecurePrefsManager
import com.example.financialcontrolapp.data.preferences.UserPreferencesRepository
import com.example.financialcontrolapp.data.repository.CommsRepository
import com.example.financialcontrolapp.data.repository.DashboardRepository
import com.example.financialcontrolapp.data.repository.FinanceRepository
import com.example.financialcontrolapp.data.repository.FoodRepository
import com.example.financialcontrolapp.data.repository.GeminiRepository
import com.example.financialcontrolapp.data.repository.HealthRepository
import com.example.financialcontrolapp.data.sync.GoogleDriveSyncManager
import com.example.financialcontrolapp.domain.security.BiometricAuthManager
import com.example.financialcontrolapp.service.health.HealthConnectManager

class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }
    val securePrefsManager: SecurePrefsManager by lazy { SecurePrefsManager(appContext) }
    val userPreferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(appContext)
    }
    val biometricAuthManager: BiometricAuthManager by lazy { BiometricAuthManager() }

    val backupRestoreManager: BackupRestoreManager by lazy {
        BackupRestoreManager(
            context = appContext,
            database = database,
            preferencesRepository = userPreferencesRepository,
        )
    }

    val googleDriveSyncManager: GoogleDriveSyncManager by lazy {
        GoogleDriveSyncManager(
            context = appContext,
            preferencesRepository = userPreferencesRepository,
            backupRestoreManager = backupRestoreManager,
            securePrefsManager = securePrefsManager,
        )
    }

    val healthConnectManager: HealthConnectManager by lazy {
        HealthConnectManager(
            context = appContext,
            healthSnapshotDao = database.healthSnapshotDao(),
        )
    }

    val geminiRepository: GeminiRepository by lazy {
        GeminiRepository(
            context = appContext,
            securePrefsManager = securePrefsManager,
            preferencesRepository = userPreferencesRepository,
        )
    }

    val financeRepository: FinanceRepository by lazy {
        FinanceRepository(
            context = appContext,
            transactionDao = database.transactionDao(),
            preferencesRepository = userPreferencesRepository,
            geminiRepository = geminiRepository,
        )
    }

    val foodRepository: FoodRepository by lazy {
        FoodRepository(
            context = appContext,
            mealDao = database.mealDao(),
            geminiRepository = geminiRepository,
        )
    }

    val healthRepository: HealthRepository by lazy {
        HealthRepository(
            healthSnapshotDao = database.healthSnapshotDao(),
            mealDao = database.mealDao(),
            aiInsightDao = database.aiInsightDao(),
            healthConnectManager = healthConnectManager,
            geminiRepository = geminiRepository,
        )
    }

    val commsRepository: CommsRepository by lazy {
        CommsRepository(
            context = appContext,
            notificationDao = database.notificationDao(),
        )
    }

    val dashboardRepository: DashboardRepository by lazy {
        DashboardRepository(
            transactionDao = database.transactionDao(),
            mealDao = database.mealDao(),
            healthSnapshotDao = database.healthSnapshotDao(),
            notificationDao = database.notificationDao(),
            aiInsightDao = database.aiInsightDao(),
            preferencesRepository = userPreferencesRepository,
            geminiRepository = geminiRepository,
        )
    }
}
