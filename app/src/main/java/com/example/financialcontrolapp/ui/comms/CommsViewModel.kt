package com.example.financialcontrolapp.ui.comms

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.financialcontrolapp.data.local.entity.SenderPreferenceEntity
import com.example.financialcontrolapp.data.repository.CommsFeedItem
import com.example.financialcontrolapp.data.repository.CommsRepository
import com.example.financialcontrolapp.di.AppContainer
import com.example.financialcontrolapp.service.notifications.CommandCenterNotificationListenerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CommsFilter(val label: String) {
    ALL("All"),
    VIP("VIP"),
    WHATSAPP("WhatsApp"),
    MESSENGER("Messenger"),
    INSTAGRAM("Instagram"),
}

data class CommsUiState(
    val isNotificationAccessGranted: Boolean = false,
    val selectedFilter: CommsFilter = CommsFilter.ALL,
    val showMuted: Boolean = false,
    val visibleItems: List<CommsFeedItem> = emptyList(),
    val totalActiveUnread: Int = 0,
    val filterCounts: Map<CommsFilter, Int> = emptyMap(),
    val mutedSenders: List<SenderPreferenceEntity> = emptyList(),
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

class CommsViewModel(
    private val commsRepository: CommsRepository,
) : ViewModel() {

    private val accessGranted = MutableStateFlow(false)
    private val selectedFilter = MutableStateFlow(CommsFilter.ALL)
    private val showMuted = MutableStateFlow(false)
    private val statusMessage = MutableStateFlow<String?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)

    private val filterFlow = combine(accessGranted, selectedFilter, showMuted) { access, filter, muted ->
        Triple(access, filter, muted)
    }

    private val messagesFlow = combine(statusMessage, errorMessage) { status, err ->
        status to err
    }

    val uiState: StateFlow<CommsUiState> = combine(
        commsRepository.observeUnreadFeed(),
        commsRepository.observeSenderPreferences(),
        filterFlow,
        messagesFlow,
    ) { allItems, senderPrefs, (access, filter, includeMuted), (status, err) ->
        val nonMuted = allItems.filterNot { it.isMuted }
        val baseList = if (includeMuted) allItems else nonMuted
        val counts = mapOf(
            CommsFilter.ALL to nonMuted.size,
            CommsFilter.VIP to nonMuted.count { it.isVip },
            CommsFilter.WHATSAPP to nonMuted.count {
                it.packageName == CommandCenterNotificationListenerService.PKG_WHATSAPP ||
                    it.packageName == CommandCenterNotificationListenerService.PKG_WHATSAPP_BUSINESS
            },
            CommsFilter.MESSENGER to nonMuted.count {
                it.packageName == CommandCenterNotificationListenerService.PKG_MESSENGER
            },
            CommsFilter.INSTAGRAM to nonMuted.count {
                it.packageName == CommandCenterNotificationListenerService.PKG_INSTAGRAM
            },
        )
        val filtered = baseList.filter { item ->
            when (filter) {
                CommsFilter.ALL -> true
                CommsFilter.VIP -> item.isVip
                CommsFilter.WHATSAPP -> item.packageName == CommandCenterNotificationListenerService.PKG_WHATSAPP ||
                    item.packageName == CommandCenterNotificationListenerService.PKG_WHATSAPP_BUSINESS
                CommsFilter.MESSENGER -> item.packageName == CommandCenterNotificationListenerService.PKG_MESSENGER
                CommsFilter.INSTAGRAM -> item.packageName == CommandCenterNotificationListenerService.PKG_INSTAGRAM
            }
        }
        CommsUiState(
            isNotificationAccessGranted = access,
            selectedFilter = filter,
            showMuted = includeMuted,
            visibleItems = filtered,
            totalActiveUnread = nonMuted.size,
            filterCounts = counts,
            mutedSenders = senderPrefs.filter { it.isMuted },
            statusMessage = status,
            errorMessage = err,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CommsUiState(),
    )

    fun refreshAccessState(context: Context) {
        accessGranted.value = CommandCenterNotificationListenerService.isNotificationAccessEnabled(context)
    }

    fun selectFilter(filter: CommsFilter) {
        selectedFilter.value = filter
    }

    fun toggleShowMuted() {
        showMuted.value = !showMuted.value
    }

    fun markAsRead(key: String) {
        viewModelScope.launch {
            commsRepository.markAsRead(key)
        }
    }

    fun markAllAsRead() {
        viewModelScope.launch {
            commsRepository.markAllAsRead()
            statusMessage.value = "All messages marked as read."
        }
    }

    fun toggleVip(item: CommsFeedItem) {
        viewModelScope.launch {
            commsRepository.toggleVip(item)
        }
    }

    fun toggleMuted(senderKey: String, packageName: String, senderName: String) {
        viewModelScope.launch {
            commsRepository.toggleMuted(senderKey, packageName, senderName)
        }
    }

    fun openConversation(item: CommsFeedItem) {
        val opened = commsRepository.openConversation(item)
        if (!opened) {
            errorMessage.value = "Could not launch ${item.appSource}. Make sure the app is installed."
        } else {
            markAsRead(item.notificationKey)
        }
    }

    fun sendInlineReply(item: CommsFeedItem, message: String) {
        viewModelScope.launch {
            errorMessage.value = null
            commsRepository.sendInlineReply(item, message)
                .onSuccess {
                    statusMessage.value = "Reply sent to ${item.senderName}."
                }
                .onFailure { err ->
                    errorMessage.value = err.message ?: "Unable to send inline reply."
                }
        }
    }

    fun clearMessages() {
        statusMessage.value = null
        errorMessage.value = null
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return CommsViewModel(container.commsRepository) as T
                }
            }
    }
}
