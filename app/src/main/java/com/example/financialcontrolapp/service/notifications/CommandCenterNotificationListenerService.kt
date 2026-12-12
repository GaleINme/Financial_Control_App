package com.example.financialcontrolapp.service.notifications

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.financialcontrolapp.FinancialControlApplication
import com.example.financialcontrolapp.data.local.AppDatabase
import com.example.financialcontrolapp.data.local.entity.CachedNotificationEntity
import com.example.financialcontrolapp.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Locale

class CommandCenterNotificationListenerService : NotificationListenerService() {

    private val exceptionHandler = CoroutineExceptionHandler { _, _ ->
        // Prevent uncaught background IO exceptions from crashing the system notification listener.
    }
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)

    @Volatile
    private var paymentCaptureEnabled: Boolean = false

    @Volatile
    private var watchedPaymentPackages: Set<String> = emptySet()

    @Volatile
    private var defaultCurrency: String = "USD"

    private var settingsObserverJob: Job? = null

    private val preferencesRepository: UserPreferencesRepository by lazy {
        (applicationContext as? FinancialControlApplication)?.container?.userPreferencesRepository
            ?: UserPreferencesRepository(applicationContext)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        startObservingSettings()
        serviceScope.launch {
            runCatching {
                val cutoff = System.currentTimeMillis() - NOTIFICATION_RETENTION_MILLIS
                AppDatabase.getInstance(applicationContext)
                    .notificationDao()
                    .deleteReadOlderThan(cutoff)
            }
        }
        runCatching {
            activeNotifications?.forEach { sbn ->
                processPostedNotification(sbn)
            }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn != null) {
            processPostedNotification(sbn)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        val key = sbn?.key ?: return
        NotificationActionCache.remove(key)
        if (sbn.packageName in SUPPORTED_COMMS_PACKAGES) {
            serviceScope.launch {
                runCatching {
                    val db = AppDatabase.getInstance(applicationContext)
                    db.notificationDao().markAsRead(key)
                }
            }
        }
    }

    override fun onDestroy() {
        settingsObserverJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startObservingSettings() {
        if (settingsObserverJob?.isActive == true) return
        settingsObserverJob = serviceScope.launch {
            runCatching {
                preferencesRepository.settingsFlow.collectLatest { settings ->
                    paymentCaptureEnabled = settings.paymentCaptureEnabled
                    watchedPaymentPackages = settings.watchedPaymentPackages
                    defaultCurrency = settings.currency
                }
            }
        }
    }

    private fun processPostedNotification(sbn: StatusBarNotification) {
        val pkg = sbn.packageName ?: return
        val notification = sbn.notification ?: return

        // Always filter out ongoing system alerts and group container summaries
        if (sbn.isOngoing ||
            (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0 ||
            (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
        ) {
            return
        }

        val extras = notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().trim()
        val text = (
            extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras?.getCharSequence(Notification.EXTRA_TEXT)
            )?.toString().orEmpty().trim()
        val conversationTitle = extras?.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)
            ?.toString()?.trim()?.takeIf { it.isNotBlank() }

        if (title.isBlank() && text.isBlank()) return

        // 1. Unified Communications Hub (WhatsApp, WhatsApp Business, Messenger, Instagram)
        if (pkg in SUPPORTED_COMMS_PACKAGES) {
            if (isSystemNoise(title, text)) return

            val senderName = conversationTitle ?: title.ifBlank { appDisplayName(pkg) }
            val senderKey = "$pkg|$senderName"
            val hasInlineReply = NotificationActionCache.put(sbn.key, notification, pkg)

            serviceScope.launch {
                runCatching {
                    val db = AppDatabase.getInstance(applicationContext)
                    val entity = CachedNotificationEntity(
                        notificationKey = sbn.key,
                        packageName = pkg,
                        appSource = appDisplayName(pkg),
                        senderName = senderName,
                        conversationTitle = conversationTitle,
                        messagePreview = text.ifBlank { title },
                        timestamp = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis(),
                        isRead = false,
                        hasInlineReply = hasInlineReply,
                        senderKey = senderKey,
                    )
                    db.notificationDao().upsert(entity)
                }
            }
            return
        }

        // 2. Optional Real-Time Payment Notification Capture (fast-path exit when disabled/unwatched)
        if (!paymentCaptureEnabled || pkg !in watchedPaymentPackages) return

        val postTimestamp = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()
        val currency = defaultCurrency
        serviceScope.launch {
            runCatching {
                val candidate = PaymentNotificationParser.parsePaymentNotification(
                    packageName = pkg,
                    title = title,
                    body = text,
                    timestamp = postTimestamp,
                    defaultCurrency = currency,
                ) ?: return@runCatching

                val db = AppDatabase.getInstance(applicationContext)
                val existingHashes = db.transactionDao().getAllDedupeHashes().toSet()
                if (candidate.dedupeHash !in existingHashes) {
                    db.transactionDao().insert(candidate)
                }
            }
        }
    }

    private fun isSystemNoise(title: String, text: String): Boolean {
        val combined = "$title $text".lowercase(Locale.US)
        return SYSTEM_NOISE_PATTERNS.any { combined.contains(it) }
    }

    companion object {
        private const val NOTIFICATION_RETENTION_MILLIS = 30L * 24L * 60L * 60L * 1000L

        const val PKG_WHATSAPP = "com.whatsapp"
        const val PKG_WHATSAPP_BUSINESS = "com.whatsapp.w4b"
        const val PKG_MESSENGER = "com.facebook.orca"
        const val PKG_INSTAGRAM = "com.instagram.android"

        val SUPPORTED_COMMS_PACKAGES = setOf(
            PKG_WHATSAPP,
            PKG_WHATSAPP_BUSINESS,
            PKG_MESSENGER,
            PKG_INSTAGRAM,
        )

        private val SYSTEM_NOISE_PATTERNS = listOf(
            "checking for new messages",
            "chat heads active",
            "bubbles active",
            "whatsapp web is currently active",
            "linked devices",
            "backing up messages",
            "uploading",
            "downloading",
            "finished backup",
            "sending media",
            "ongoing call",
            "incoming voice call",
            "incoming video call",
            "new messages from",
            "messages from",
        )

        fun appDisplayName(packageName: String): String = when (packageName) {
            PKG_WHATSAPP -> "WhatsApp"
            PKG_WHATSAPP_BUSINESS -> "WhatsApp Business"
            PKG_MESSENGER -> "Messenger"
            PKG_INSTAGRAM -> "Instagram"
            else -> "App"
        }

        fun isNotificationAccessEnabled(context: Context): Boolean {
            val enabledListeners = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners",
            ).orEmpty()
            val expected = ComponentName(context, CommandCenterNotificationListenerService::class.java)
                .flattenToString()
            return enabledListeners.split(":").any {
                it.equals(expected, ignoreCase = true) ||
                    it.contains(context.packageName, ignoreCase = true)
            }
        }
    }
}
