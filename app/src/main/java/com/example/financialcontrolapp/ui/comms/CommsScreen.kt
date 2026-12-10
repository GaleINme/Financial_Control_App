package com.example.financialcontrolapp.ui.comms

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financialcontrolapp.data.repository.CommsFeedItem
import com.example.financialcontrolapp.ui.components.EmptyStateView
import com.example.financialcontrolapp.ui.components.InlineStatusBanner
import com.example.financialcontrolapp.ui.components.NotificationAccessDisclosureDialog
import com.example.financialcontrolapp.ui.components.SectionHeader
import com.example.financialcontrolapp.ui.components.StatusPill
import com.example.financialcontrolapp.ui.components.formatRelativeTime
import com.example.financialcontrolapp.ui.theme.AppTheme
import com.example.financialcontrolapp.ui.theme.tabular

@Composable
fun CommsScreen(viewModel: CommsViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showNotifDisclosureDialog by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshAccessState(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        viewModel.refreshAccessState(context)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val openNotificationSettings = {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
        Unit
    }

    CommsContent(
        state = state,
        onOpenNotificationSettings = { showNotifDisclosureDialog = true },
        onSelectFilter = viewModel::selectFilter,
        onToggleShowMuted = viewModel::toggleShowMuted,
        onMarkAsRead = viewModel::markAsRead,
        onMarkAllAsRead = viewModel::markAllAsRead,
        onOpenConversation = viewModel::openConversation,
        onToggleVip = viewModel::toggleVip,
        onToggleMuted = { item ->
            viewModel.toggleMuted(item.senderKey, item.packageName, item.senderName)
        },
        onSendInlineReply = viewModel::sendInlineReply,
        onClearMessages = viewModel::clearMessages,
    )

    if (showNotifDisclosureDialog) {
        NotificationAccessDisclosureDialog(
            onAcceptAndContinue = {
                showNotifDisclosureDialog = false
                openNotificationSettings()
            },
            onDismiss = { showNotifDisclosureDialog = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommsContent(
    state: CommsUiState,
    onOpenNotificationSettings: () -> Unit,
    onSelectFilter: (CommsFilter) -> Unit,
    onToggleShowMuted: () -> Unit,
    onMarkAsRead: (String) -> Unit,
    onMarkAllAsRead: () -> Unit,
    onOpenConversation: (CommsFeedItem) -> Unit,
    onToggleVip: (CommsFeedItem) -> Unit,
    onToggleMuted: (CommsFeedItem) -> Unit,
    onSendInlineReply: (CommsFeedItem, String) -> Unit,
    onClearMessages: () -> Unit,
) {
    val colors = AppTheme.colors
    val haptic = LocalHapticFeedback.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!state.isNotificationAccessGranted) {
            item {
                InlineStatusBanner(
                    icon = Icons.Rounded.NotificationsOff,
                    title = "Enable Notification Access",
                    message = "Grant Notification Access to unify unread WhatsApp, Messenger & Instagram chats locally.",
                    accent = colors.food,
                    actionLabel = "Open Settings",
                    onAction = onOpenNotificationSettings,
                )
            }
        }

        state.errorMessage?.let { err ->
            item {
                InlineStatusBanner(
                    icon = Icons.Rounded.Warning,
                    title = "Comms Notice",
                    message = err,
                    accent = colors.negative,
                    actionLabel = "OK",
                    onAction = onClearMessages,
                )
            }
        }

        state.statusMessage?.let { msg ->
            item {
                InlineStatusBanner(
                    icon = Icons.Rounded.Check,
                    title = "Comms Hub",
                    message = msg,
                    accent = colors.positive,
                    actionLabel = "OK",
                    onAction = onClearMessages,
                )
            }
        }

        // Header + Filter Chip Row with unread counts
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    title = "Unified Inbox",
                    subtitle = "Tap to open · Swipe right to read · Long-press for VIP/Mute",
                    actionLabel = if (state.totalActiveUnread > 0) "Mark all read" else null,
                    onAction = if (state.totalActiveUnread > 0) {
                        {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMarkAllAsRead()
                        }
                    } else {
                        null
                    },
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CommsFilter.entries.forEach { filter ->
                        val count = state.filterCounts[filter] ?: 0
                        val selected = state.selectedFilter == filter
                        val chipAccent = when (filter) {
                            CommsFilter.WHATSAPP -> colors.whatsApp
                            CommsFilter.MESSENGER -> colors.messenger
                            CommsFilter.INSTAGRAM -> colors.instagram
                            CommsFilter.VIP -> colors.food
                            CommsFilter.ALL -> colors.accent
                        }
                        FilterChip(
                            selected = selected,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectFilter(filter)
                            },
                            shape = RoundedCornerShape(50),
                            label = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(filter.label)
                                    if (count > 0) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(
                                                    if (selected) chipAccent else colors.elevatedSurface,
                                                )
                                                .padding(horizontal = 6.dp, vertical = 1.dp),
                                        ) {
                                            Text(
                                                text = "$count",
                                                style = MaterialTheme.typography.labelSmall.tabular(),
                                                color = if (selected) {
                                                    Color.White
                                                } else {
                                                    colors.textSecondary
                                                },
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = chipAccent.copy(
                                    alpha = if (colors.isDark) 0.18f else 0.12f,
                                ),
                                selectedLabelColor = chipAccent,
                            ),
                        )
                    }

                    if (state.mutedSenders.isNotEmpty() || state.showMuted) {
                        FilterChip(
                            selected = state.showMuted,
                            onClick = { onToggleShowMuted() },
                            shape = RoundedCornerShape(50),
                            label = {
                                Text(
                                    if (state.showMuted) {
                                        "Showing Muted"
                                    } else {
                                        "Muted (${state.mutedSenders.size})"
                                    },
                                )
                            },
                        )
                    }
                }
            }
        }

        if (state.visibleItems.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.Forum,
                    title = if (state.isNotificationAccessGranted) "Inbox Zero" else "Connect your messaging apps",
                    description = if (state.isNotificationAccessGranted) {
                        "No unread messages match this filter. New WhatsApp, Messenger, and Instagram messages appear automatically."
                    } else {
                        "Grant Notification Access to see and reply to unread messages from one unified hub."
                    },
                    accentColor = colors.accent,
                    actionLabel = if (!state.isNotificationAccessGranted) "Enable Notification Access" else null,
                    onAction = if (!state.isNotificationAccessGranted) onOpenNotificationSettings else null,
                )
            }
        } else {
            items(state.visibleItems, key = { it.notificationKey }) { item ->
                val dismissState = rememberSwipeToDismissBoxState(
                    confirmValueChange = { value ->
                        if (value == SwipeToDismissBoxValue.StartToEnd) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMarkAsRead(item.notificationKey)
                            true
                        } else {
                            false
                        }
                    },
                )

                SwipeToDismissBox(
                    state = dismissState,
                    enableDismissFromStartToEnd = true,
                    enableDismissFromEndToStart = false,
                    backgroundContent = {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(20.dp))
                                .background(colors.positive.copy(alpha = if (colors.isDark) 0.22f else 0.15f))
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.DoneAll,
                                    contentDescription = null,
                                    tint = colors.positive,
                                )
                                Text(
                                    text = "Mark as Read",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.positive,
                                )
                            }
                        }
                    },
                ) {
                    CommsInboxCard(
                        item = item,
                        onOpen = { onOpenConversation(item) },
                        onToggleVip = { onToggleVip(item) },
                        onToggleMute = { onToggleMuted(item) },
                        onSendInlineReply = { text -> onSendInlineReply(item, text) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CommsInboxCard(
    item: CommsFeedItem,
    onOpen: () -> Unit,
    onToggleVip: () -> Unit,
    onToggleMute: () -> Unit,
    onSendInlineReply: (String) -> Unit,
) {
    val colors = AppTheme.colors
    val haptic = LocalHapticFeedback.current
    var showContextMenu by remember { mutableStateOf(false) }
    var showInlineReplyBar by remember { mutableStateOf(false) }
    var replyText by remember { mutableStateOf("") }

    val brandColor = when {
        item.appSource.startsWith("WhatsApp") -> colors.whatsApp
        item.appSource == "Messenger" -> colors.messenger
        item.appSource == "Instagram" -> colors.instagram
        else -> colors.accent
    }

    val initial = item.senderName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    val borderColor = if (item.isVip) colors.food.copy(alpha = 0.6f) else colors.border

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .combinedClickable(
                    onClick = onOpen,
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showContextMenu = true
                    },
                ),
            shape = RoundedCornerShape(20.dp),
            color = colors.surface,
            shadowElevation = if (colors.isDark) 0.dp else 2.dp,
            border = BorderStroke(1.dp, borderColor),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    // Sender Avatar Initial
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(brandColor.copy(alpha = if (colors.isDark) 0.18f else 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = initial,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = brandColor,
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = item.senderName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (item.isVip) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = "VIP",
                                        tint = colors.food,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                            Text(
                                text = formatRelativeTime(item.timestamp),
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = colors.textMuted,
                            )
                        }

                        Text(
                            text = item.messagePreview,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StatusPill(text = item.appSource, accentColor = brandColor)

                            if (item.canInlineReply) {
                                TextButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showInlineReplyBar = !showInlineReplyBar
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Reply,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (showInlineReplyBar) "Close" else "Reply",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.accent,
                                    )
                                }
                            }
                        }
                    }
                }

                // Compact Inline Reply Bar expanded directly inside the card
                AnimatedVisibility(
                    visible = showInlineReplyBar && item.canInlineReply,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = replyText,
                            onValueChange = { replyText = it },
                            placeholder = { Text("Reply to ${item.senderName}…", maxLines = 1) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (replyText.isNotBlank()) {
                                        onSendInlineReply(replyText.trim())
                                        replyText = ""
                                        showInlineReplyBar = false
                                    }
                                },
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = {
                                if (replyText.isNotBlank()) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSendInlineReply(replyText.trim())
                                    replyText = ""
                                    showInlineReplyBar = false
                                }
                            },
                            enabled = replyText.isNotBlank(),
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (replyText.isNotBlank()) brandColor else colors.elevatedSurface,
                                ),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send Reply",
                                tint = if (replyText.isNotBlank()) Color.White else colors.textMuted,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        }

        // Long-press VIP / Mute contextual menu
        DropdownMenu(
            expanded = showContextMenu,
            onDismissRequest = { showContextMenu = false },
            containerColor = colors.surface,
        ) {
            DropdownMenuItem(
                text = { Text(if (item.isVip) "Unpin VIP" else "Pin as VIP") },
                leadingIcon = {
                    Icon(
                        imageVector = if (item.isVip) Icons.Rounded.StarOutline else Icons.Rounded.Star,
                        contentDescription = null,
                        tint = colors.food,
                    )
                },
                onClick = {
                    showContextMenu = false
                    onToggleVip()
                },
            )
            DropdownMenuItem(
                text = { Text(if (item.isMuted) "Unmute Sender" else "Mute Sender") },
                leadingIcon = {
                    Icon(
                        imageVector = if (item.isMuted) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                        contentDescription = null,
                        tint = colors.negative,
                    )
                },
                onClick = {
                    showContextMenu = false
                    onToggleMute()
                },
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun CommsScreenPreview() {
    val now = System.currentTimeMillis()
    val items = listOf(
        CommsFeedItem(
            notificationKey = "wa_1",
            packageName = "com.whatsapp",
            appSource = "WhatsApp",
            senderName = "Sarah Tan",
            conversationTitle = null,
            messagePreview = "Are we still on for dinner at 7:30pm near KLCC tonight?",
            timestamp = now - 4 * 60_000L,
            isVip = true,
            isMuted = false,
            canInlineReply = true,
            senderKey = "wa:sarah",
        ),
        CommsFeedItem(
            notificationKey = "fb_1",
            packageName = "com.facebook.orca",
            appSource = "Messenger",
            senderName = "Daniel Lim",
            conversationTitle = null,
            messagePreview = "Just shared the updated budget spreadsheet and receipt breakdown.",
            timestamp = now - 25 * 60_000L,
            isVip = false,
            isMuted = false,
            canInlineReply = true,
            senderKey = "fb:daniel",
        ),
        CommsFeedItem(
            notificationKey = "ig_1",
            packageName = "com.instagram.android",
            appSource = "Instagram",
            senderName = "Aina Studio",
            conversationTitle = null,
            messagePreview = "Loved your running streak update! Which park trail was that?",
            timestamp = now - 90 * 60_000L,
            isVip = false,
            isMuted = false,
            canInlineReply = false,
            senderKey = "ig:aina",
        ),
    )
    AppTheme {
        CommsContent(
            state = CommsUiState(
                isNotificationAccessGranted = true,
                visibleItems = items,
                totalActiveUnread = items.size,
                filterCounts = mapOf(
                    CommsFilter.ALL to 3,
                    CommsFilter.VIP to 1,
                    CommsFilter.WHATSAPP to 1,
                    CommsFilter.MESSENGER to 1,
                    CommsFilter.INSTAGRAM to 1,
                ),
            ),
            onOpenNotificationSettings = {},
            onSelectFilter = {},
            onToggleShowMuted = {},
            onMarkAsRead = {},
            onMarkAllAsRead = {},
            onOpenConversation = {},
            onToggleVip = {},
            onToggleMuted = {},
            onSendInlineReply = { _, _ -> },
            onClearMessages = {},
        )
    }
}
