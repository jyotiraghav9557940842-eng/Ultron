package com.aj.ultron.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aj.ultron.data.AssistantLanguage
import com.aj.ultron.data.LiveModelOption
import com.aj.ultron.data.ResponseStyle
import com.aj.ultron.data.UltronThemePreset
import com.aj.ultron.data.UltronUiState
import com.aj.ultron.data.UltronVoice
import com.aj.ultron.data.WakeWordState
import com.aj.ultron.ui.components.HolographicGlassCard
import com.aj.ultron.ui.components.StatusBadge
import com.aj.ultron.ui.components.UltronBackdrop
import com.aj.ultron.ui.theme.ErrorCrimson
import com.aj.ultron.ui.theme.OnlineEmerald
import com.aj.ultron.ui.theme.UltronThemeTokens
import com.aj.ultron.ui.theme.WarningAmber
import com.aj.ultron.ui.theme.paletteForPreset
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    uiState: UltronUiState,
    onBack: () -> Unit,
    onSaveApiKey: (String) -> Unit,
    onClearApiKey: () -> Unit,
    onTestApiKey: () -> Unit,
    onSelectModel: (LiveModelOption) -> Unit,
    onSelectVoice: (UltronVoice) -> Unit,
    onPreviewVoice: (UltronVoice) -> Unit,
    onVoiceVolumeChange: (Int) -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onDownloadWakeModel: () -> Unit,
    onSelectTheme: (UltronThemePreset) -> Unit,
    onOpenPhoneControl: () -> Unit,
    onSelectLanguage: (AssistantLanguage) -> Unit,
    onSelectResponseStyle: (ResponseStyle) -> Unit,
    onToggleAutoReconnect: (Boolean) -> Unit,
    onSilenceTimeoutChange: (Int) -> Unit,
    onToggleSaveHistory: (Boolean) -> Unit,
    onPersonalityNoteChange: (String) -> Unit,
    onOpenBatterySettings: () -> Unit
) {
    val palette = UltronThemeTokens.palette
    var apiKeyInput by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var personalityDraft by remember(uiState.settings.personalityNote) {
        mutableStateOf(uiState.settings.personalityNote)
    }

    UltronBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar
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
                Spacer(Modifier.width(4.dp))
                Column {
                    Text(
                        text = "SETTINGS",
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.iceAccent
                    )
                    Text(
                        text = "AJ ULTRON Neural & System Configuration",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Gemini API Key & Model
                HolographicGlassCard(accentBorder = true) {
                    SectionHeader(Icons.Rounded.Key, "1. Gemini API Key", "Encrypted via Android Keystore")
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (uiState.hasApiKey) "Stored: ${uiState.apiKeyMasked}" else "No API key stored",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (uiState.hasApiKey) OnlineEmerald else WarningAmber
                        )
                        StatusBadge(
                            text = if (uiState.hasApiKey) "SECURED" else "REQUIRED",
                            active = uiState.hasApiKey
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = apiKeyInput,
                        onValueChange = { apiKeyInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Enter Gemini API Key") },
                        placeholder = { Text("Paste key from Google AI Studio") },
                        visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showKey = !showKey }) {
                                Icon(
                                    imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showKey) "Hide key" else "Show key",
                                    tint = palette.textSecondary
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.primaryAccent,
                            unfocusedBorderColor = palette.borderSubtle,
                            focusedTextColor = palette.iceAccent,
                            unfocusedTextColor = palette.textPrimary,
                            focusedLabelColor = palette.primaryAccent,
                            unfocusedLabelColor = palette.textSecondary
                        ),
                        shape = RoundedCornerShape(14.dp)
                    )

                    Spacer(Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (apiKeyInput.isNotBlank()) {
                                    onSaveApiKey(apiKeyInput)
                                    apiKeyInput = ""
                                }
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primaryAccent,
                                contentColor = palette.background
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Save Securely", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onTestApiKey,
                            enabled = uiState.hasApiKey && !uiState.isTestingApi,
                            border = BorderStroke(1.dp, palette.borderSubtle),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (uiState.isTestingApi) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = palette.primaryAccent
                                )
                            } else {
                                Text("Test", color = palette.iceAccent)
                            }
                        }

                        if (uiState.hasApiKey) {
                            OutlinedButton(
                                onClick = onClearApiKey,
                                border = BorderStroke(1.dp, ErrorCrimson.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Clear", color = ErrorCrimson)
                            }
                        }
                    }

                    uiState.apiTestResult?.let { msg ->
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (msg.startsWith("Connected") || msg.contains("saved")) OnlineEmerald else palette.textSecondary
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = palette.borderSubtle)
                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = "Gemini Live Model",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    LiveModelOption.entries.forEach { option ->
                        val selected = uiState.settings.liveModel == option
                        SelectableOptionRow(
                            title = option.displayName,
                            subtitle = option.note,
                            selected = selected,
                            onClick = { onSelectModel(option) }
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                }

                // 2. AI Voice Selection (All 8 voices with real preview + live switching)
                HolographicGlassCard {
                    SectionHeader(
                        Icons.Rounded.GraphicEq,
                        "2. AI Voice Selection",
                        "Selected: ${uiState.settings.selectedVoice.displayName} (${uiState.settings.selectedVoice.characterTag})"
                    )
                    uiState.voicePreviewMessage?.let { status ->
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = status,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.primaryAccent
                        )
                    }
                    Spacer(Modifier.height(10.dp))

                    UltronVoice.entries.forEach { voice ->
                        val isSelected = uiState.settings.selectedVoice == voice
                        val isPreviewing = uiState.previewingVoiceId == voice.voiceId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) palette.primaryAccent.copy(alpha = 0.14f)
                                    else Color.White.copy(alpha = 0.03f)
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) palette.primaryAccent.copy(alpha = 0.7f) else palette.borderSubtle,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelectVoice(voice) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (isSelected) palette.primaryAccent else palette.textSecondary.copy(alpha = 0.3f),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = voice.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.iceAccent
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = voice.characterTag.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = palette.secondaryAccent
                                    )
                                }
                                Text(
                                    text = voice.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                            IconButton(
                                onClick = { onPreviewVoice(voice) },
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(palette.primaryAccent.copy(alpha = 0.14f))
                            ) {
                                Icon(
                                    imageVector = if (isPreviewing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = "Preview ${voice.displayName}",
                                    tint = palette.primaryAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = palette.borderSubtle)
                    Spacer(Modifier.height(12.dp))

                    // Voice Volume Boost Slider (50% - 250%, default 180%)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = palette.primaryAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Voice Volume",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.iceAccent
                            )
                        }
                        StatusBadge(
                            text = "${uiState.settings.voiceVolumePercent}%",
                            active = uiState.settings.voiceVolumePercent >= 100,
                            activeColor = palette.primaryAccent
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Loud media speaker boost with soft-knee limiter (50%–250%, default 180%)",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Slider(
                        value = uiState.settings.voiceVolumePercent.toFloat(),
                        onValueChange = { raw ->
                            val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(50, 250)
                            onVoiceVolumeChange(snapped)
                        },
                        valueRange = 50f..250f,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.primaryAccent,
                            activeTrackColor = palette.primaryAccent,
                            inactiveTrackColor = palette.surface
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("50%", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        Text("180% Default", style = MaterialTheme.typography.labelSmall, color = palette.primaryAccent)
                        Text("250%", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                }

                // 3. Offline Wake Word (Vosk)
                HolographicGlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            SectionIcon(Icons.Rounded.Mic)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "3. Offline Wake Word",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.iceAccent
                                )
                                Text(
                                    text = "Phrases: \"Hey Ultron\", \"OK Ultron\", \"Ultron\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        Switch(
                            checked = uiState.settings.wakeWordEnabled,
                            onCheckedChange = onToggleWakeWord,
                            colors = ultronSwitchColors()
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = uiState.wakeWordStatusDetail.ifBlank { uiState.wakeWordState.label },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        StatusBadge(
                            text = uiState.wakeWordState.label.uppercase(),
                            active = uiState.wakeWordState == WakeWordState.LISTENING
                        )
                    }

                    if (uiState.wakeWordState == WakeWordState.DOWNLOADING) {
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { uiState.wakeWordDownloadProgress },
                            modifier = Modifier.fillMaxWidth(),
                            color = palette.primaryAccent,
                            trackColor = palette.surface
                        )
                    }

                    if (uiState.wakeWordState == WakeWordState.MODEL_MISSING ||
                        uiState.wakeWordState == WakeWordState.ERROR
                    ) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onDownloadWakeModel,
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = palette.primaryAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Download Vosk Offline Model (~40 MB)", color = palette.iceAccent)
                        }
                    }
                }

                // 4. UI Theme (15 Futuristic Themes with live preview circles)
                HolographicGlassCard {
                    SectionHeader(
                        Icons.Rounded.Palette,
                        "4. UI Theme",
                        "Selected: ${uiState.settings.themePreset.displayName} (15 themes)"
                    )
                    Spacer(Modifier.height(10.dp))
                    UltronThemePreset.entries.forEachIndexed { index, preset ->
                        val previewPalette = paletteForPreset(preset)
                        val isSelected = uiState.settings.themePreset == preset
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) previewPalette.primaryAccent.copy(alpha = 0.14f)
                                    else Color.White.copy(alpha = 0.03f)
                                )
                                .border(
                                    width = if (isSelected) 1.4.dp else 1.dp,
                                    color = if (isSelected) previewPalette.primaryAccent.copy(alpha = 0.85f)
                                    else palette.borderSubtle,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelectTheme(preset) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Preview Circle showing theme background + primary/secondary gradient
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(previewPalette.background)
                                    .border(
                                        width = 2.5.dp,
                                        brush = Brush.linearGradient(
                                            listOf(
                                                previewPalette.primaryAccent,
                                                previewPalette.secondaryAccent
                                            )
                                        ),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(
                                                listOf(
                                                    previewPalette.iceAccent,
                                                    previewPalette.primaryAccent,
                                                    previewPalette.secondaryAccent.copy(alpha = 0.65f)
                                                )
                                            )
                                        )
                                )
                            }

                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${index + 1}. ${preset.displayName}",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) previewPalette.iceAccent else palette.textPrimary
                                )
                                Text(
                                    text = preset.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = if (isSelected) "Selected theme" else null,
                                tint = if (isSelected) previewPalette.primaryAccent else palette.textSecondary.copy(alpha = 0.25f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // 5. Phone Control & Accessibility Permission
                HolographicGlassCard(onClick = onOpenPhoneControl, accentBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionIcon(Icons.Rounded.AccessibilityNew)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "5. Phone Control & Accessibility",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.iceAccent
                            )
                            Text(
                                text = if (uiState.permissionStatus.accessibilityEnabled)
                                    "Accessibility active • Tap to manage permissions & guards"
                                else
                                    "Accessibility disabled • Tap to review details & enable",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        StatusBadge(
                            text = if (uiState.permissionStatus.accessibilityEnabled) "ON" else "OFF",
                            active = uiState.permissionStatus.accessibilityEnabled
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = palette.textSecondary
                        )
                    }
                }

                // 6. Language Selection
                HolographicGlassCard {
                    SectionHeader(Icons.Rounded.Language, "6. Language Selection", "Hindi, English & Hinglish support")
                    Spacer(Modifier.height(10.dp))
                    AssistantLanguage.entries.forEach { lang ->
                        SelectableOptionRow(
                            title = lang.displayName,
                            subtitle = if (lang == AssistantLanguage.AUTO) "Mirrors user's spoken language" else null,
                            selected = uiState.settings.language == lang,
                            onClick = { onSelectLanguage(lang) }
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                }

                // 7. Voice Response & Privacy Settings
                HolographicGlassCard {
                    SectionHeader(Icons.Rounded.Tune, "7. Voice Response Settings", "Style, timeouts, reconnect & privacy")
                    Spacer(Modifier.height(10.dp))

                    ResponseStyle.entries.forEach { style ->
                        SelectableOptionRow(
                            title = style.displayName,
                            subtitle = style.directive,
                            selected = uiState.settings.responseStyle == style,
                            onClick = { onSelectResponseStyle(style) }
                        )
                        Spacer(Modifier.height(6.dp))
                    }

                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = palette.borderSubtle)
                    Spacer(Modifier.height(10.dp))

                    SwitchRow(
                        title = "Auto-Reconnect",
                        subtitle = "Safely recover from transient network drops",
                        checked = uiState.settings.autoReconnect,
                        onCheckedChange = onToggleAutoReconnect
                    )
                    Spacer(Modifier.height(8.dp))
                    SwitchRow(
                        title = "Save Conversation History",
                        subtitle = "Store transcripts locally on device only",
                        checked = uiState.settings.saveHistory,
                        onCheckedChange = onToggleSaveHistory
                    )

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Silence Timeout: ${uiState.settings.silenceTimeoutSeconds}s",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.iceAccent
                    )
                    Slider(
                        value = uiState.settings.silenceTimeoutSeconds.toFloat(),
                        onValueChange = { onSilenceTimeoutChange(it.toInt()) },
                        valueRange = 30f..300f,
                        steps = 8,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.primaryAccent,
                            activeTrackColor = palette.primaryAccent,
                            inactiveTrackColor = palette.surface
                        )
                    )

                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = personalityDraft,
                        onValueChange = {
                            personalityDraft = it
                            onPersonalityNoteChange(it)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 3,
                        label = { Text("Custom Personality Note (optional)") },
                        placeholder = { Text("e.g., Speak a bit more formal in meetings") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.primaryAccent,
                            unfocusedBorderColor = palette.borderSubtle,
                            focusedTextColor = palette.iceAccent,
                            unfocusedTextColor = palette.textPrimary,
                            focusedLabelColor = palette.primaryAccent,
                            unfocusedLabelColor = palette.textSecondary
                        ),
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                // 8. Battery Optimization Information
                HolographicGlassCard {
                    SectionHeader(
                        Icons.Rounded.BatteryChargingFull,
                        "8. Battery Optimization",
                        if (uiState.permissionStatus.batteryUnrestricted) "Unrestricted (recommended)" else "Optimized (may pause wake word)"
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Android Doze and aggressive OEM battery savers can kill background microphone services. Exempting AJ ULTRON helps offline wake word stay responsive.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenBatterySettings,
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, palette.borderSubtle),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (uiState.permissionStatus.batteryUnrestricted) "Review Battery Settings" else "Disable Battery Restrictions",
                            color = palette.iceAccent
                        )
                    }
                }

                // 9. About AJ ULTRON
                HolographicGlassCard(accentBorder = true) {
                    SectionHeader(Icons.Rounded.Info, "9. About AJ ULTRON", "Version 1.0.0  •  com.aj.ultron")
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "\"I am AJ ULTRON. Mujhe AJ Sir ne banaya hai.\"",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.primaryAccent
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Created by AJ Sir. Native Android AI voice assistant built with Kotlin, Jetpack Compose, Gemini Live WebSocket (BidiGenerateContent), offline Vosk wake word detection, encrypted credential storage, and guarded Android phone control.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun SectionHeader(icon: ImageVector, title: String, subtitle: String) {
    val palette = UltronThemeTokens.palette
    Row(verticalAlignment = Alignment.CenterVertically) {
        SectionIcon(icon)
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.iceAccent
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
private fun SectionIcon(icon: ImageVector) {
    val palette = UltronThemeTokens.palette
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(palette.primaryAccent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.primaryAccent,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SelectableOptionRow(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = UltronThemeTokens.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) palette.primaryAccent.copy(alpha = 0.13f) else Color.White.copy(alpha = 0.03f))
            .border(
                1.dp,
                if (selected) palette.primaryAccent.copy(alpha = 0.7f) else palette.borderSubtle,
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = if (selected) palette.primaryAccent else palette.textSecondary.copy(alpha = 0.28f),
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = if (selected) palette.iceAccent else palette.textPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = UltronThemeTokens.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = palette.iceAccent)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, colors = ultronSwitchColors())
    }
}

@Composable
private fun ultronSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = UltronThemeTokens.palette.background,
    checkedTrackColor = UltronThemeTokens.palette.primaryAccent,
    uncheckedThumbColor = UltronThemeTokens.palette.textSecondary,
    uncheckedTrackColor = UltronThemeTokens.palette.surface
)
