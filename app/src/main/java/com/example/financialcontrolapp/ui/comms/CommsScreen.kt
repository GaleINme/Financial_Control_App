package com.example.financialcontrolapp.ui.comms

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.financialcontrolapp.data.repository.CommsFeedItem
import com.example.financialcontrolapp.ui.components.CommandCard
import com.example.financialcontrolapp.ui.components.EmptyStateCard
import com.example.financialcontrolapp.ui.components.InlineStatusBanner
import com.example.financialcontrolapp.ui.components.SectionHeader
import com.example.financialcontrolapp.ui.components.formatRelativeTime
import com.example.financialcontrolapp.ui.theme.AmberAccent
import com.example.financialcontrolapp.ui.theme.CoralAccent
import com.example.financialcontrolapp.ui.theme.EmeraldAccent
import com.example.financialcontrolapp.ui.theme.InstagramPink
import com.example.financialcontrolapp.ui.theme.MessengerBlue
import com.example.financialcontrolapp.ui.theme.TextMuted
import com.example.financialcontrolapp.ui.theme.TextSecondary
import com.example.financialcontrolapp.ui.theme.WhatsAppGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommsScreen(viewModel: CommsViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var replyTarget by remember { mutableStateOf<CommsFeedItem?>(null) }

    // Re-check Notification Access whenever returning from Android Settings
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Onboarding Banner deep-linking to Android Notification Access Settings
        if (!state.isNotificationAccessGranted) {
            item {
                InlineStatusBanner(
                    icon = Icons.Rounded.NotificationsOff,
                    title = "Enable Notification Access",
                    message = "Grant Notification Access to capture unread WhatsApp, Messenger, and Instagram messages locally with zero cloud sync.",
                    accent = AmberAccent,
                    actionLabel = "Open Settings",
                    onAction = {
                        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(intent) }
                    },
                )
            }
        }

        state.errorMessage?.let { err ->
            item {
                InlineStatusBanner(
                    icon = Icons.Rounded.Warning,
                    title = "Comms Notice",
                    message = err,
                    accent = CoralAccent,
                    actionLabel = "OK",
                    onAction = { viewModel.clearMessages() },
                )
            }
        }

        state.statusMessage?.let { msg ->
            item {
                InlineStatusBanner(
                    icon = Icons.Rounded.Check,
                    title = "Comms Hub",
                    message = msg,
                    accent = EmeraldAccent,
                    actionLabel = "OK",
                    onAction = { viewModel.clearMessages() },
                )
            }
        }

        // Filter Chips + Mark All Read
        item {
            SectionHeader(
                title = "Unified Unread Feed (${state.totalActiveUnread})",
                subtitle = "Swipe any card to mark read · Tap to jump directly to chat",
                actionLabel = if (state.totalActiveUnread > 0) "Mark all read" else null,
                onAction = if (state.totalActiveUnread > 0) {
                    { viewModel.markAllAsRead() }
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
                    FilterChip(
                        selected = state.selectedFilter == filter,
                        onClick = { viewModel.selectFilter(filter) },
                        label = { Text(filter.label) },
                    )
                }
                FilterChip(
                    selected = state.showMuted,
                    onClick = { viewModel.toggleShowMuted() },
                    label = { Text(if (state.showMuted) "Showing Muted" else "Hidden Muted (${state.mutedSenders.size})") },
                )
            }
        }

        if (state.visibleItems.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Forum,
                    title = "Inbox Zero",
                    description = if (state.isNotificationAccessGranted) {
                        "No unread messages matching this filter. Incoming WhatsApp, Messenger, and Instagram messages appear here automatically."
                    } else {
                        "Enable Notification Access above to unify your WhatsApp, Messenger, and Instagram messages."
                    },
                )
            }
        } else {
            items(state.visibleItems, key = { it.notificationKey }) { item ->
                val dismissState = rememberSwipeToDismissBoxState(
                    confirmValueChange = { value ->
                        if (value == SwipeToDismissBoxValue.EndToStart || value == SwipeToDismissBoxValue.StartToEnd) {
                            viewModel.markAsRead(item.notificationKey)
                            true
                        } else {
                            false
                        }
                    },
                )

                SwipeToDismissBox(
                    state = dismissState,
                    backgroundContent = {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(18.dp))
                                .background(EmeraldAccent.copy(alpha = 0.22f))
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.CenterEnd,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.DoneAll, contentDescription = null, tint = EmeraldAccent)
                                Text("Mark Read", color = EmeraldAccent, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    },
                ) {
                    CommsMessageCard(
                        item = item,
                        onOpen = { viewModel.openConversation(item) },
                        onToggleVip = { viewModel.toggleVip(item) },
                        onToggleMute = {
                            viewModel.toggleMuted(item.senderKey, item.packageName, item.senderName)
                        },
                        onInlineReply = { replyTarget = item },
                    )
                }
            }
        }
    }

    replyTarget?.let { target ->
        InlineReplyDialog(
            item = target,
            onSend = { text ->
                viewModel.sendInlineReply(target, text)
                replyTarget = null
            },
            onDismiss = { replyTarget = null },
        )
    }
}

@Composable
private fun CommsMessageCard(
    item: CommsFeedItem,
    onOpen: () -> Unit,
    onToggleVip: () -> Unit,
    onToggleMute: () -> Unit,
    onInlineReply: () -> Unit,
) {
    val platformColor = when {
        item.appSource.startsWith("WhatsApp") -> WhatsAppGreen
        item.appSource == "Messenger" -> MessengerBlue
        item.appSource == "Instagram" -> InstagramPink
        else -> TextMuted
    }

    CommandCard(
        modifier = Modifier.clickable { onOpen() },
        borderColor = if (item.isVip) AmberAccent.copy(alpha = 0.65f) else platformColor.copy(alpha = 0.35f),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(platformColor),
                )
                Text(
                    text = item.senderName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.isVip) {
                    Text(
                        text = "VIP",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberAccent,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Text(
                text = "${item.appSource} · ${formatRelativeTime(item.timestamp)}",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
            )
        }

        Text(
            text = item.messagePreview,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onToggleVip, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = if (item.isVip) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = "Pin VIP",
                        tint = if (item.isVip) AmberAccent else TextMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onToggleMute, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = if (item.isMuted) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                        contentDescription = if (item.isMuted) "Unmute Sender" else "Mute Sender",
                        tint = if (item.isMuted) CoralAccent else TextMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            if (item.canInlineReply) {
                TextButton(onClick = onInlineReply) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Reply,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Inline Reply")
                }
            } else {
                Text(
                    text = "Tap to open chat",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun InlineReplyDialog(
    item: CommsFeedItem,
    onSend: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var replyText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reply to ${item.senderName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "\"${item.messagePreview}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    label = { Text("Type your reply") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 4,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSend(replyText) },
                enabled = replyText.isNotBlank(),
            ) {
                Text("Send via ${item.appSource}")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
