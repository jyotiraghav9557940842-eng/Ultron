package com.aj.ultron.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aj.ultron.data.AssistantState
import com.aj.ultron.data.UltronUiState
import com.aj.ultron.data.WakeWordState
import com.aj.ultron.ui.components.ConnectionStatusPill
import com.aj.ultron.ui.components.HolographicGlassCard
import com.aj.ultron.ui.components.UltronBackdrop
import com.aj.ultron.ui.orb.UltronAiCore
import com.aj.ultron.ui.theme.ErrorCrimson
import com.aj.ultron.ui.theme.OnlineEmerald
import com.aj.ultron.ui.theme.UltronThemeTokens
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    uiState: UltronUiState,
    onMicClick: () -> Unit,
    onToggleMute: () -> Unit,
    onInterrupt: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit,
    onDismissError: () -> Unit,
    onQuickPrompt: (String) -> Unit
) {
    val palette = UltronThemeTokens.palette
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val timeStr = remember(nowMs / 1000) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMs))
    }
    val dateStr = remember(nowMs / 60000) {
        SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date(nowMs)).uppercase()
    }

    UltronBackdrop {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            val coreSize = minOf(maxWidth * 0.84f, maxHeight * 0.44f, 340.dp).coerceAtLeast(210.dp)

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // ---- Top Header ----
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "AJ ULTRON",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 2.6.sp
                                ),
                                color = palette.iceAccent
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "$dateStr  •  $timeStr",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ConnectionStatusPill(
                            connectionState = uiState.connectionState,
                            isNetworkAvailable = uiState.isNetworkAvailable
                        )
                        Spacer(Modifier.width(4.dp))
                        IconButton(onClick = onOpenHistory, modifier = Modifier.size(38.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = "History",
                                tint = palette.textSecondary
                            )
                        }
                        IconButton(onClick = onOpenSettings, modifier = Modifier.size(38.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                tint = palette.primaryAccent
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // ---- Wake Word & Active Voice Strip ----
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val wakeActive = uiState.wakeWordState == WakeWordState.LISTENING
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.surfaceGlass)
                            .border(
                                1.dp,
                                if (wakeActive) OnlineEmerald.copy(alpha = 0.4f) else palette.borderSubtle,
                                RoundedCornerShape(50)
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (wakeActive) OnlineEmerald else palette.textSecondary)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (wakeActive) "WAKE: HEY ULTRON" else "WAKE: ${uiState.wakeWordState.label.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = palette.textSecondary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.surfaceGlass)
                            .border(1.dp, palette.borderSubtle, RoundedCornerShape(50))
                            .clickable { onOpenSettings() }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = palette.primaryAccent,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "VOICE: ${uiState.activeVoiceName.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = palette.iceAccent
                        )
                    }
                }

                // ---- Dismissible Error Banner ----
                AnimatedVisibility(
                    visible = !uiState.errorBanner.isNullOrBlank(),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ErrorCrimson.copy(alpha = 0.14f))
                            .border(1.dp, ErrorCrimson.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = ErrorCrimson,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = uiState.errorBanner.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.iceAccent,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(onClick = onDismissError, modifier = Modifier.size(28.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss error",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // ---- Central Animated 3D-Style AI Core ----
                Spacer(Modifier.weight(1f))

                UltronAiCore(
                    state = uiState.assistantState,
                    audioLevel = uiState.audioLevel,
                    spectrumBands = uiState.spectrumBands,
                    size = coreSize,
                    onTap = {
                        if (uiState.assistantState == AssistantState.SPEAKING) {
                            onInterrupt()
                        } else {
                            onMicClick()
                        }
                    }
                )

                Spacer(Modifier.height(8.dp))

                // ---- Dynamic Assistant Status Label ----
                val statusColor = when (uiState.assistantState) {
                    AssistantState.CONNECTION_FAILED -> ErrorCrimson
                    AssistantState.THINKING -> palette.secondaryAccent
                    AssistantState.SPEAKING -> palette.iceAccent
                    else -> palette.primaryAccent
                }
                Text(
                    text = uiState.assistantState.statusLabel,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        letterSpacing = 3.2.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = statusColor,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = uiState.lastToolStatus
                        ?: if (!uiState.hasApiKey) "Configure your Gemini API key in Settings"
                        else uiState.assistantState.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                Spacer(Modifier.weight(1f))

                // ---- Live Transcript Glass Card ----
                if (uiState.liveUserTranscript.isNotBlank() || uiState.liveAssistantTranscript.isNotBlank()) {
                    HolographicGlassCard(
                        cornerRadius = 18.dp,
                        accentBorder = uiState.assistantState == AssistantState.SPEAKING
                    ) {
                        if (uiState.liveUserTranscript.isNotBlank()) {
                            Text(
                                text = "YOU",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = palette.secondaryAccent
                            )
                            Text(
                                text = uiState.liveUserTranscript,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (uiState.liveUserTranscript.isNotBlank() && uiState.liveAssistantTranscript.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                        }
                        if (uiState.liveAssistantTranscript.isNotBlank()) {
                            Text(
                                text = "AJ ULTRON",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = palette.primaryAccent
                            )
                            Text(
                                text = uiState.liveAssistantTranscript,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.iceAccent,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                } else {
                    // Quick voice prompt pills when idle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickChip(
                            icon = Icons.Rounded.PlayArrow,
                            label = "Open YouTube",
                            onClick = { onQuickPrompt("Open YouTube on my phone") }
                        )
                        QuickChip(
                            icon = Icons.Rounded.FlashlightOn,
                            label = "Flashlight",
                            onClick = { onQuickPrompt("Turn on the flashlight") }
                        )
                        QuickChip(
                            icon = Icons.Rounded.Schedule,
                            label = "Time & Date",
                            onClick = { onQuickPrompt("What is the current date and time?") }
                        )
                        QuickChip(
                            icon = Icons.Rounded.GraphicEq,
                            label = "Who are you?",
                            onClick = { onQuickPrompt("Who are you and who created you?") }
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                }

                // ---- Bottom Control Deck (Mic + Mute + Interrupt) ----
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Mute / Unmute during active session
                    if (uiState.isLiveSessionActive) {
                        SecondaryOrbButton(
                            icon = if (uiState.isMicMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            tint = if (uiState.isMicMuted) ErrorCrimson else palette.iceAccent,
                            contentDesc = if (uiState.isMicMuted) "Unmute microphone" else "Mute microphone",
                            onClick = onToggleMute
                        )
                        Spacer(Modifier.width(22.dp))
                    }

                    // Primary Animated Mic / End Button
                    PrimaryMicButton(
                        assistantState = uiState.assistantState,
                        isActive = uiState.isLiveSessionActive,
                        onClick = onMicClick
                    )

                    // Interrupt speech button when AJ ULTRON is speaking
                    if (uiState.isLiveSessionActive) {
                        Spacer(Modifier.width(22.dp))
                        SecondaryOrbButton(
                            icon = Icons.Rounded.Stop,
                            tint = if (uiState.assistantState == AssistantState.SPEAKING) {
                                palette.primaryAccent
                            } else {
                                palette.textSecondary
                            },
                            contentDesc = "Interrupt response",
                            onClick = onInterrupt
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val palette = UltronThemeTokens.palette
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(palette.surfaceGlass)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.primaryAccent,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textPrimary
        )
    }
}

@Composable
private fun PrimaryMicButton(
    assistantState: AssistantState,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val palette = UltronThemeTokens.palette
    val infinite = rememberInfiniteTransition(label = "micPulse")
    val ringScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ringScale"
    )
    val accent = when {
        assistantState == AssistantState.CONNECTION_FAILED -> ErrorCrimson
        isActive -> palette.primaryAccent
        else -> palette.primaryAccent
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(92.dp)
    ) {
        // Outer animated aura ring
        Box(
            modifier = Modifier
                .size(76.dp)
                .scale(if (isActive) ringScale else 1.04f)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            accent.copy(alpha = if (isActive) 0.36f else 0.16f),
                            Color.Transparent
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        if (isActive) {
                            listOf(palette.primaryAccent, palette.secondaryAccent)
                        } else {
                            listOf(palette.surfaceGlass, Color(0xFF10203A))
                        }
                    )
                )
                .border(
                    width = 1.8.dp,
                    brush = Brush.linearGradient(
                        listOf(accent, palette.secondaryAccent.copy(alpha = 0.7f))
                    ),
                    shape = CircleShape
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isActive) Icons.Rounded.Close else Icons.Rounded.Mic,
                contentDescription = if (isActive) "End live conversation" else "Start live conversation",
                tint = if (isActive) palette.background else palette.iceAccent,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@Composable
private fun SecondaryOrbButton(
    icon: ImageVector,
    tint: Color,
    contentDesc: String,
    onClick: () -> Unit
) {
    val palette = UltronThemeTokens.palette
    Box(
        modifier = Modifier
            .size(50.dp)
            .clip(CircleShape)
            .background(palette.surfaceGlass)
            .border(1.dp, palette.borderSubtle, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}
