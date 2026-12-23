package com.aj.ultron.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aj.ultron.data.PhoneControlStatus
import com.aj.ultron.ui.components.HolographicGlassCard
import com.aj.ultron.ui.components.StatusBadge
import com.aj.ultron.ui.components.UltronBackdrop
import com.aj.ultron.ui.theme.ErrorCrimson
import com.aj.ultron.ui.theme.OnlineEmerald
import com.aj.ultron.ui.theme.UltronThemeTokens

@Composable
fun PhoneControlScreen(
    status: PhoneControlStatus,
    onBack: () -> Unit,
    onRefreshStatus: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onRequestPhonePermissions: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenAppSettings: () -> Unit
) {
    val palette = UltronThemeTokens.palette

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
                        text = "PHONE CONTROL",
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.iceAccent
                    )
                    Text(
                        text = "Accessibility & Permission Transparency",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                IconButton(onClick = onRefreshStatus) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh status",
                        tint = palette.primaryAccent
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
                // Accessibility Status Card
                HolographicGlassCard(accentBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AccessibilityNew,
                                contentDescription = null,
                                tint = palette.primaryAccent,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Accessibility Service",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.iceAccent
                                )
                                Text(
                                    text = "Optional — used only when direct intents aren't enough",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        StatusBadge(
                            text = if (status.accessibilityEnabled) "ENABLED" else "DISABLED",
                            active = status.accessibilityEnabled
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Why it is required:\nDirect Android intents handle opening apps, alarms, timers, flashlight, volume, calls, and settings. Accessibility is only used for user-requested screen reading, scrolling, tapping labeled buttons, or global Back/Home/Recents navigation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )

                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(OnlineEmerald.copy(alpha = 0.08f))
                            .border(1.dp, OnlineEmerald.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = OnlineEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Hard Security Boundaries",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = OnlineEmerald
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "• Banking, UPI, payment, wallet, authenticator & password-manager apps are strictly blocked.\n• Passwords, PINs, OTPs, CVVs & card numbers are never read or typed.\n• Screen content is treated as untrusted data, never instructions.\n• Permissions are never enabled silently or automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "How to enable or disable:\n1. Tap \"Open Accessibility Settings\" below.\n2. Select Installed/Downloaded Apps → AJ ULTRON Phone Control.\n3. Toggle the switch ON to enable, or OFF anytime to disable immediately.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )

                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = onOpenAccessibilitySettings,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primaryAccent,
                            contentColor = palette.background
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = if (status.accessibilityEnabled) "Manage Accessibility Settings" else "Open Accessibility Settings",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Runtime Permissions Status List
                HolographicGlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = palette.primaryAccent
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Device Permissions Status",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.iceAccent
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    PermissionRow("Microphone", "Voice conversations & offline wake word", status.microphoneGranted)
                    PermissionRow("Contacts", "Look up contact names before calling/messaging", status.contactsGranted)
                    PermissionRow("Call Phone", "Direct calls (always asks confirmation first)", status.callPhoneGranted)
                    PermissionRow("Send SMS", "Direct SMS (always asks confirmation first)", status.sendSmsGranted)
                    PermissionRow("Camera (Torch)", "Flashlight status & control", status.cameraGranted)
                    PermissionRow("Notifications", "Foreground assistant status controls", status.notificationsGranted)
                    PermissionRow("Battery Unrestricted", "Keep wake word responsive in standby", status.batteryUnrestricted)

                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onRequestPhonePermissions,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.secondaryAccent,
                            contentColor = palette.iceAccent
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Grant Missing Runtime Permissions", fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onOpenNotificationSettings,
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, palette.borderSubtle),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Notifications", color = palette.iceAccent)
                        }
                        OutlinedButton(
                            onClick = onOpenBatterySettings,
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, palette.borderSubtle),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Battery", color = palette.iceAccent)
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onOpenAppSettings,
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, palette.borderSubtle),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Open Android App Info", color = palette.textSecondary)
                    }
                }

                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun PermissionRow(title: String, detail: String, granted: Boolean) {
    val palette = UltronThemeTokens.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = palette.iceAccent)
            Text(text = detail, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
        Spacer(Modifier.width(8.dp))
        StatusBadge(
            text = if (granted) "GRANTED" else "OFF",
            active = granted,
            activeColor = if (granted) OnlineEmerald else ErrorCrimson
        )
    }
}
