package com.example.financialcontrolapp

import android.app.Application
import com.example.financialcontrolapp.di.AppContainer
import com.example.financialcontrolapp.service.health.HealthSyncWorker
import com.example.financialcontrolapp.service.sync.DriveSyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FinancialControlApplication : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)

        appScope.launch {
            val settings = container.userPreferencesRepository.getSettingsOnce()
            if (settings.backgroundHealthSyncEnabled) {
                HealthSyncWorker.schedulePeriodicSync(this@FinancialControlApplication)
            }
            if (settings.isSignedInWithGoogle && settings.autoDriveSyncEnabled) {
                DriveSyncWorker.schedulePeriodicSync(this@FinancialControlApplication)
            }
        }
    }
}
