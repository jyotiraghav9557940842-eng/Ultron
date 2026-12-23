package com.aj.ultron.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aj.ultron.data.ChatMessage
import com.aj.ultron.ui.components.HolographicGlassCard
import com.aj.ultron.ui.components.UltronBackdrop
import com.aj.ultron.ui.theme.ErrorCrimson
import com.aj.ultron.ui.theme.OnlineEmerald
import com.aj.ultron.ui.theme.UltronThemeTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    messages: List<ChatMessage>,
    historyEnabled: Boolean,
    onBack: () -> Unit,
    onClearHistory: () -> Unit
) {
    val palette = UltronThemeTokens.palette
    val timeFormat = SimpleDateFormat("d MMM, HH:mm", Locale.getDefault())

    UltronBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.iceAccent
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CONVERSATION LOG",
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.iceAccent
                    )
                    Text(
                        text = if (historyEnabled) "Stored locally on device" else "History saving paused in Settings",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                if (messages.isNotEmpty()) {
                    IconButton(onClick = onClearHistory) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Clear history",
                            tint = ErrorCrimson
                        )
                    }
                }
            }

            if (messages.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No conversations recorded yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages.reversed(), key = { it.id }) { msg ->
                        val roleLabel = when (msg.role) {
                            ChatMessage.Role.USER -> "YOU"
                            ChatMessage.Role.ASSISTANT -> "AJ ULTRON"
                            ChatMessage.Role.TOOL -> "TOOL • ${msg.toolName.orEmpty()}"
                            ChatMessage.Role.SYSTEM -> "SYSTEM"
                        }
                        val roleColor = when (msg.role) {
                            ChatMessage.Role.USER -> palette.secondaryAccent
                            ChatMessage.Role.ASSISTANT -> palette.primaryAccent
                            ChatMessage.Role.TOOL -> OnlineEmerald
                            ChatMessage.Role.SYSTEM -> palette.textSecondary
                        }
                        HolographicGlassCard(
                            cornerRadius = 16.dp,
                            accentBorder = msg.role == ChatMessage.Role.ASSISTANT
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = roleLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = roleColor
                                )
                                Text(
                                    text = timeFormat.format(Date(msg.timestamp)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.iceAccent
                            )
                        }
                    }
                }
            }
        }
    }
}
