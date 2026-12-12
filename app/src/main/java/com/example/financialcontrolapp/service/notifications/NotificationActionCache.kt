package com.example.financialcontrolapp.service.notifications

import android.app.ActivityOptions
import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import java.util.concurrent.ConcurrentHashMap

data class CachedNotificationActions(
    val contentIntent: PendingIntent?,
    val replyAction: Notification.Action?,
    val remoteInput: RemoteInput?,
    val packageName: String,
    val cachedAtMillis: Long = System.currentTimeMillis(),
)

/**
 * Bounded in-memory cache mapping active StatusBarNotification keys to their PendingIntents
 * and RemoteInput reply actions so tapping opens the exact conversation and inline replies
 * can be dispatched directly from the Comms Hub.
 */
object NotificationActionCache {

    private const val MAX_CACHE_ENTRIES = 150

    private val cache = ConcurrentHashMap<String, CachedNotificationActions>()

    fun put(key: String, notification: Notification, packageName: String): Boolean {
        val (replyAction, remoteInput) = findInlineReplyAction(notification)
        cache[key] = CachedNotificationActions(
            contentIntent = notification.contentIntent,
            replyAction = replyAction,
            remoteInput = remoteInput,
            packageName = packageName,
        )
        evictOldestIfNeeded()
        return replyAction != null && remoteInput != null
    }

    private fun evictOldestIfNeeded() {
        val overflow = cache.size - MAX_CACHE_ENTRIES
        if (overflow <= 0) return
        cache.entries
            .sortedBy { it.value.cachedAtMillis }
            .take(overflow)
            .forEach { cache.remove(it.key) }
    }

    fun remove(key: String) {
        cache.remove(key)
    }

    fun clearAll() {
        cache.clear()
    }

    fun hasInlineReply(key: String): Boolean {
        val entry = cache[key] ?: return false
        return entry.replyAction != null && entry.remoteInput != null
    }

    fun openConversation(context: Context, key: String, fallbackPackageName: String): Boolean {
        val cached = cache[key]
        val contentIntent = cached?.contentIntent
        if (contentIntent != null) {
            val sent = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    val options = ActivityOptions.makeBasic().apply {
                        setPendingIntentBackgroundActivityStartMode(
                            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED,
                        )
                    }
                    contentIntent.send(
                        context,
                        0,
                        null,
                        null,
                        null,
                        null,
                        options.toBundle(),
                    )
                } else {
                    contentIntent.send()
                }
            }.isSuccess
            if (sent) return true
        }

        // Fallback to launching the source app when the PendingIntent has expired
        val launchIntent = context.packageManager.getLaunchIntentForPackage(fallbackPackageName)
            ?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        return if (launchIntent != null) {
            runCatching { context.startActivity(launchIntent) }.isSuccess
        } else {
            false
        }
    }

    fun sendInlineReply(context: Context, key: String, message: String): Result<Unit> {
        val trimmed = message.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Reply message cannot be empty."))
        }
        val entry = cache[key]
            ?: return Result.failure(IllegalStateException("Conversation reply action expired. Tap to open in app."))
        val replyAction = entry.replyAction
            ?: return Result.failure(IllegalStateException("Inline reply is not available for this notification."))
        val remoteInput = entry.remoteInput
            ?: return Result.failure(IllegalStateException("Inline reply input is unavailable."))

        return runCatching {
            val fillInIntent = Intent()
            val resultsBundle = Bundle().apply {
                putCharSequence(remoteInput.resultKey, trimmed)
            }
            RemoteInput.addResultsToIntent(arrayOf(remoteInput), fillInIntent, resultsBundle)
            replyAction.actionIntent.send(context, 0, fillInIntent)
        }
    }

    private fun findInlineReplyAction(notification: Notification): Pair<Notification.Action?, RemoteInput?> {
        val actions = notification.actions ?: return null to null
        for (action in actions) {
            val inputs = action.remoteInputs ?: continue
            val textInput = inputs.firstOrNull { it.allowFreeFormInput } ?: inputs.firstOrNull()
            if (textInput != null && action.actionIntent != null) {
                return action to textInput
            }
        }
        return null to null
    }
}
