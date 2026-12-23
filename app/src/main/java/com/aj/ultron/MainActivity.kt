package com.aj.ultron

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.aj.ultron.ui.components.ConfirmationActionDialog
import com.aj.ultron.ui.home.HomeScreen
import com.aj.ultron.ui.settings.HistoryScreen
import com.aj.ultron.ui.settings.PhoneControlScreen
import com.aj.ultron.ui.settings.SettingsScreen
import com.aj.ultron.ui.theme.UltronTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val controller = (application as UltronApp).sessionController

        setContent {
            val uiState by controller.uiState.collectAsState()
            val navController = rememberNavController()
            val lifecycleOwner = LocalLifecycleOwner.current

            // Refresh live permission/accessibility state whenever user returns from Android Settings
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        controller.refreshPermissions()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            val micPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                controller.refreshPermissions()
                if (granted) {
                    controller.startLiveSession()
                }
            }

            val bulkPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) {
                controller.refreshPermissions()
            }

            UltronTheme(preset = uiState.settings.themePreset) {
                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME
                ) {
                    composable(ROUTE_HOME) {
                        HomeScreen(
                            uiState = uiState,
                            onMicClick = {
                                if (!controller.permissionManager.hasMicrophonePermission()) {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                } else {
                                    controller.toggleLiveSession()
                                }
                            },
                            onToggleMute = controller::toggleMute,
                            onInterrupt = controller::interruptSpeaking,
                            onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                            onOpenHistory = { navController.navigate(ROUTE_HISTORY) },
                            onDismissError = controller::dismissError,
                            onQuickPrompt = { prompt ->
                                if (!controller.permissionManager.hasMicrophonePermission()) {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                } else {
                                    controller.sendQuickTextPrompt(prompt)
                                }
                            }
                        )
                    }

                    composable(ROUTE_SETTINGS) {
                        SettingsScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onSaveApiKey = controller::saveApiKey,
                            onClearApiKey = controller::clearApiKey,
                            onTestApiKey = controller::testGeminiApiConnection,
                            onSelectModel = controller::setLiveModel,
                            onSelectVoice = controller::selectVoice,
                            onPreviewVoice = controller::previewVoice,
                            onVoiceVolumeChange = controller::setVoiceVolumePercent,
                            onToggleWakeWord = { enabled ->
                                if (enabled && !controller.permissionManager.hasMicrophonePermission()) {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                } else {
                                    controller.setWakeWordEnabled(enabled)
                                }
                            },
                            onDownloadWakeModel = controller::downloadWakeWordModel,
                            onSelectTheme = controller::setThemePreset,
                            onOpenPhoneControl = { navController.navigate(ROUTE_PHONE_CONTROL) },
                            onSelectLanguage = controller::setLanguage,
                            onSelectResponseStyle = controller::setResponseStyle,
                            onToggleAutoReconnect = controller::setAutoReconnect,
                            onSilenceTimeoutChange = controller::setSilenceTimeout,
                            onToggleSaveHistory = controller::setSaveHistory,
                            onPersonalityNoteChange = controller::setPersonalityNote,
                            onOpenBatterySettings = controller.permissionManager::openBatteryOptimizationSettings
                        )
                    }

                    composable(ROUTE_PHONE_CONTROL) {
                        PhoneControlScreen(
                            status = uiState.permissionStatus,
                            onBack = { navController.popBackStack() },
                            onRefreshStatus = controller::refreshPermissions,
                            onOpenAccessibilitySettings = controller.permissionManager::openAccessibilitySettings,
                            onRequestPhonePermissions = {
                                val perms = buildList {
                                    add(Manifest.permission.RECORD_AUDIO)
                                    add(Manifest.permission.READ_CONTACTS)
                                    add(Manifest.permission.CALL_PHONE)
                                    add(Manifest.permission.SEND_SMS)
                                    add(Manifest.permission.CAMERA)
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        add(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }.toTypedArray()
                                bulkPermissionLauncher.launch(perms)
                            },
                            onOpenBatterySettings = controller.permissionManager::openBatteryOptimizationSettings,
                            onOpenNotificationSettings = controller.permissionManager::openNotificationSettings,
                            onOpenAppSettings = controller.permissionManager::openAppDetailsSettings
                        )
                    }

                    composable(ROUTE_HISTORY) {
                        HistoryScreen(
                            messages = uiState.messages,
                            historyEnabled = uiState.settings.saveHistory,
                            onBack = { navController.popBackStack() },
                            onClearHistory = controller::clearConversationHistory
                        )
                    }
                }

                // Explicit confirmation modal for calls, SMS sending, and calendar events
                uiState.pendingConfirmation?.let { confirmation ->
                    ConfirmationActionDialog(
                        confirmation = confirmation,
                        onConfirm = controller::confirmPendingAction,
                        onDismiss = controller::cancelPendingAction
                    )
                }
            }
        }
    }

    companion object {
        private const val ROUTE_HOME = "home"
        private const val ROUTE_SETTINGS = "settings"
        private const val ROUTE_PHONE_CONTROL = "phone_control"
        private const val ROUTE_HISTORY = "history"
    }
}
