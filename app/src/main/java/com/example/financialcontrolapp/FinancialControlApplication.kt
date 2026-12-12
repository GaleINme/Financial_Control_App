package com.example.financialcontrolapp

import android.app.Application
import com.example.financialcontrolapp.di.AppContainer
import com.example.financialcontrolapp.service.health.HealthSyncWorker
import com.example.financialcontrolapp.service.sync.DriveSyncWorker
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FinancialControlApplication : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, _ -> },
    )

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)

        appScope.launch {
            // Cancel any legacy background Health Connect periodic work since Health Connect
            // is read strictly in the foreground (no READ_HEALTH_DATA_IN_BACKGROUND permission).
            HealthSyncWorker.cancelPeriodicSync(this@FinancialControlApplication)

            val settings = container.userPreferencesRepository.getSettingsOnce()
            if (settings.isSignedInWithGoogle && settings.autoDriveSyncEnabled) {
                DriveSyncWorker.schedulePeriodicSync(this@FinancialControlApplication)
            }
        }
    }
}
