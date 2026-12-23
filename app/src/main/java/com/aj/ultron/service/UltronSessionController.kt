package com.aj.ultron.service

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import com.aj.ultron.audio.AudioOwnershipManager
import com.aj.ultron.audio.MicOwner
import com.aj.ultron.audio.PcmAudioPlayer
import com.aj.ultron.audio.PcmAudioRecorder
import com.aj.ultron.audio.VoicePreviewPlayer
import com.aj.ultron.data.AppSettings
import com.aj.ultron.data.AssistantLanguage
import com.aj.ultron.data.AssistantState
import com.aj.ultron.data.ChatMessage
import com.aj.ultron.data.ConnectionState
import com.aj.ultron.data.LiveModelOption
import com.aj.ultron.data.PendingConfirmation
import com.aj.ultron.data.PreferencesRepository
import com.aj.ultron.data.ResponseStyle
import com.aj.ultron.data.SecureStorage
import com.aj.ultron.data.UltronThemePreset
import com.aj.ultron.data.UltronUiState
import com.aj.ultron.data.UltronVoice
import com.aj.ultron.data.WakeWordState
import com.aj.ultron.live.GeminiLiveClient
import com.aj.ultron.live.GeminiLiveEvent
import com.aj.ultron.permissions.PermissionManager
import com.aj.ultron.tools.PhoneToolExecutor
import com.aj.ultron.wake.VoskWakeWordEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Central orchestrator for AJ ULTRON.
 * Coordinates Gemini Live WebSocket, 16kHz PCM recorder, 24kHz PCM player,
 * Vosk offline wake word detection, single-owner mic arbitration,
 * phone control tools, confirmation dialogs, network monitoring, and UI state.
 */
class UltronSessionController(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val secureStorage = SecureStorage(appContext)
    val preferences = PreferencesRepository(appContext)
    val permissionManager = PermissionManager(appContext)

    private val audioOwnership = AudioOwnershipManager()
    private val audioRecorder = PcmAudioRecorder()
    private val audioPlayer = PcmAudioPlayer()
    private val voicePreviewPlayer = VoicePreviewPlayer()
    private val wakeWordEngine = VoskWakeWordEngine(appContext)
    private val liveClient = GeminiLiveClient()
    private val toolExecutor = PhoneToolExecutor(
        context = appContext,
        permissionManager = permissionManager,
        onRequestConfirmation = { pending ->
            _uiState.update { it.copy(pendingConfirmation = pending) }
        }
    )

    private val _uiState = MutableStateFlow(
        UltronUiState(
            hasApiKey = secureStorage.hasGeminiApiKey(),
            apiKeyMasked = secureStorage.getMaskedApiKey(),
            settings = preferences.settings.value,
            permissionStatus = permissionManager.snapshot(),
            messages = preferences.history.value,
            activeVoiceName = preferences.settings.value.selectedVoice.displayName,
            isNetworkAvailable = checkCurrentNetwork()
        )
    )
    val uiState: StateFlow<UltronUiState> = _uiState.asStateFlow()

    private val userTranscriptBuffer = StringBuilder()
    private val assistantTranscriptBuffer = StringBuilder()
    private var reconnectAttempts = 0
    private var reconnectJob: Job? = null
    private var silenceTimerJob: Job? = null
    private var lastActivityTimeMs = 0L
    private var pendingVoiceSwitchContext: String? = null
    private var connectivityCallback: ConnectivityManager.NetworkCallback? = null

    init {
        observeSettings()
        observeHistory()
        observeWakeWordState()
        observeAudioMetrics()
        observeLiveEvents()
        registerNetworkMonitor()
    }

    private fun observeSettings() {
        scope.launch {
            preferences.settings.collect { settings ->
                audioPlayer.setVolumeGainPercent(settings.voiceVolumePercent)
                _uiState.update {
                    it.copy(
                        settings = settings,
                        activeVoiceName = settings.selectedVoice.displayName
                    )
                }
            }
        }
    }

    private fun observeHistory() {
        scope.launch {
            preferences.history.collect { messages ->
                _uiState.update { it.copy(messages = messages) }
            }
        }
    }

    private fun observeWakeWordState() {
        scope.launch {
            wakeWordEngine.state.collect { state ->
                _uiState.update { it.copy(wakeWordState = state) }
            }
        }
        scope.launch {
            wakeWordEngine.detail.collect { detail ->
                _uiState.update { it.copy(wakeWordStatusDetail = detail) }
            }
        }
        scope.launch {
            wakeWordEngine.downloadProgress.collect { progress ->
                _uiState.update { it.copy(wakeWordDownloadProgress = progress) }
            }
        }
    }

    private fun observeAudioMetrics() {
        scope.launch {
            audioRecorder.amplitude.collect { amp ->
                if (_uiState.value.assistantState == AssistantState.LISTENING) {
                    _uiState.update { it.copy(audioLevel = amp) }
                }
            }
        }
        scope.launch {
            audioRecorder.spectrumBands.collect { bands ->
                if (_uiState.value.assistantState == AssistantState.LISTENING) {
                    _uiState.update { it.copy(spectrumBands = bands) }
                }
            }
        }
        scope.launch {
            audioPlayer.amplitude.collect { amp ->
                if (_uiState.value.assistantState == AssistantState.SPEAKING) {
                    _uiState.update { it.copy(audioLevel = amp) }
                }
            }
        }
        scope.launch {
            audioPlayer.spectrumBands.collect { bands ->
                if (_uiState.value.assistantState == AssistantState.SPEAKING) {
                    _uiState.update { it.copy(spectrumBands = bands) }
                }
            }
        }
        scope.launch {
            audioPlayer.isPlaying.collect { playing ->
                if (_uiState.value.isLiveSessionActive && !playing &&
                    _uiState.value.assistantState == AssistantState.SPEAKING
                ) {
                    _uiState.update {
                        it.copy(
                            assistantState = AssistantState.LISTENING,
                            audioLevel = 0f,
                            spectrumBands = List(32) { 0f }
                        )
                    }
                }
            }
        }
    }

    private fun observeLiveEvents() {
        scope.launch {
            liveClient.events.collect { event ->
                when (event) {
                    GeminiLiveEvent.SocketOpened -> {
                        _uiState.update {
                            it.copy(
                                connectionState = ConnectionState.CONNECTING,
                                assistantState = AssistantState.CONNECTING,
                                errorBanner = null
                            )
                        }
                    }

                    GeminiLiveEvent.SetupComplete -> {
                        reconnectAttempts = 0
                        lastActivityTimeMs = System.currentTimeMillis()
                        _uiState.update {
                            it.copy(
                                connectionState = ConnectionState.CONNECTED,
                                assistantState = AssistantState.LISTENING,
                                isLiveSessionActive = true,
                                errorBanner = null
                            )
                        }
                        // Resume context if this reconnect was triggered by a live voice switch
                        pendingVoiceSwitchContext?.let { ctx ->
                            pendingVoiceSwitchContext = null
                            liveClient.sendSeedContext(ctx)
                        }
                        startLiveAudioPipeline()
                        startSilenceWatchdog()
                    }

                    is GeminiLiveEvent.AudioChunk -> {
                        lastActivityTimeMs = System.currentTimeMillis()
                        if (_uiState.value.assistantState != AssistantState.SPEAKING) {
                            _uiState.update { it.copy(assistantState = AssistantState.SPEAKING) }
                        }
                        audioPlayer.enqueue(event.pcm24kBytes)
                    }

                    is GeminiLiveEvent.InputTranscript -> {
                        lastActivityTimeMs = System.currentTimeMillis()
                        userTranscriptBuffer.append(event.text)
                        _uiState.update { it.copy(liveUserTranscript = userTranscriptBuffer.toString().trim()) }
                    }

                    is GeminiLiveEvent.OutputTranscript -> {
                        lastActivityTimeMs = System.currentTimeMillis()
                        assistantTranscriptBuffer.append(event.text)
                        _uiState.update { it.copy(liveAssistantTranscript = assistantTranscriptBuffer.toString().trim()) }
                    }

                    is GeminiLiveEvent.TextResponse -> {
                        lastActivityTimeMs = System.currentTimeMillis()
                        assistantTranscriptBuffer.append(event.text)
                        _uiState.update { it.copy(liveAssistantTranscript = assistantTranscriptBuffer.toString().trim()) }
                    }

                    is GeminiLiveEvent.ToolCallRequest -> {
                        lastActivityTimeMs = System.currentTimeMillis()
                        _uiState.update {
                            it.copy(
                                assistantState = AssistantState.THINKING,
                                lastToolStatus = "Running ${event.calls.joinToString(", ") { c -> c.name }}..."
                            )
                        }
                        scope.launch(Dispatchers.IO) {
                            val responses = event.calls.map { call ->
                                val result = toolExecutor.execute(call)
                                preferences.appendMessage(
                                    ChatMessage(
                                        id = UUID.randomUUID().toString(),
                                        role = ChatMessage.Role.TOOL,
                                        text = "${call.name}: ${result.message}",
                                        toolName = call.name
                                    )
                                )
                                _uiState.update { it.copy(lastToolStatus = result.message) }
                                call to result
                            }
                            liveClient.sendToolResponses(responses)
                        }
                    }

                    GeminiLiveEvent.Interrupted -> {
                        lastActivityTimeMs = System.currentTimeMillis()
                        audioPlayer.interrupt()
                        flushAssistantTranscript()
                        _uiState.update {
                            it.copy(
                                assistantState = AssistantState.LISTENING,
                                audioLevel = 0f,
                                spectrumBands = List(32) { 0f }
                            )
                        }
                    }

                    GeminiLiveEvent.TurnComplete -> {
                        lastActivityTimeMs = System.currentTimeMillis()
                        flushUserTranscript()
                        flushAssistantTranscript()
                        if (!audioPlayer.isPlaying.value && _uiState.value.isLiveSessionActive) {
                            _uiState.update { it.copy(assistantState = AssistantState.LISTENING) }
                        }
                    }

                    is GeminiLiveEvent.Error -> {
                        Log.w(TAG, "Live event error: ${event.message} (fatal=${event.isFatal})")
                        _uiState.update {
                            it.copy(
                                assistantState = AssistantState.CONNECTION_FAILED,
                                connectionState = ConnectionState.FAILED,
                                errorBanner = event.message
                            )
                        }
                        if (event.isFatal) {
                            stopLiveSession(resumeWakeWord = true, keepErrorBanner = true)
                        } else if (_uiState.value.settings.autoReconnect && _uiState.value.isLiveSessionActive) {
                            scheduleReconnect()
                        }
                    }

                    is GeminiLiveEvent.Disconnected -> {
                        if (_uiState.value.isLiveSessionActive) {
                            if (_uiState.value.settings.autoReconnect && _uiState.value.isNetworkAvailable) {
                                scheduleReconnect()
                            } else {
                                stopLiveSession(resumeWakeWord = true)
                            }
                        }
                    }
                }
            }
        }
    }

    // ---- Public UI Actions ----

    fun refreshPermissions() {
        _uiState.update { it.copy(permissionStatus = permissionManager.snapshot()) }
    }

    fun toggleLiveSession() {
        if (_uiState.value.isLiveSessionActive ||
            _uiState.value.assistantState == AssistantState.CONNECTING
        ) {
            stopLiveSession(resumeWakeWord = true)
        } else {
            startLiveSession()
        }
    }

    fun startLiveSession(triggerPhrase: String? = null) {
        refreshPermissions()
        voicePreviewPlayer.cancel()
        _uiState.update { it.copy(previewingVoiceId = null, voicePreviewMessage = null) }

        if (!permissionManager.hasMicrophonePermission()) {
            _uiState.update {
                it.copy(
                    assistantState = AssistantState.CONNECTION_FAILED,
                    errorBanner = "Microphone permission is required for voice conversations."
                )
            }
            return
        }

        val apiKey = secureStorage.getGeminiApiKey()
        if (apiKey.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    assistantState = AssistantState.CONNECTION_FAILED,
                    connectionState = ConnectionState.DISCONNECTED,
                    errorBanner = "Add your Gemini API key in Settings to start AJ ULTRON Live."
                )
            }
            return
        }

        if (!checkCurrentNetwork()) {
            _uiState.update {
                it.copy(
                    assistantState = AssistantState.CONNECTION_FAILED,
                    connectionState = ConnectionState.DISCONNECTED,
                    errorBanner = "No internet connection detected. Offline wake word remains available."
                )
            }
            return
        }

        reconnectJob?.cancel()
        userTranscriptBuffer.clear()
        assistantTranscriptBuffer.clear()

        scope.launch {
            // Strictly hand off microphone ownership from Vosk wake word to Live session
            audioOwnership.acquire(MicOwner.LIVE_CONVERSATION) { previous ->
                if (previous == MicOwner.WAKE_WORD) {
                    wakeWordEngine.pauseForLiveSession()
                }
            }

            _uiState.update {
                it.copy(
                    assistantState = AssistantState.CONNECTING,
                    connectionState = ConnectionState.CONNECTING,
                    isLiveSessionActive = true,
                    isMicMuted = false,
                    errorBanner = null,
                    liveUserTranscript = if (triggerPhrase != null) "Wake: \"$triggerPhrase\"" else "",
                    liveAssistantTranscript = ""
                )
            }

            UltronForegroundService.start(appContext, "AJ ULTRON Live Active")
            liveClient.connect(
                apiKey = apiKey,
                settings = preferences.settings.value
            )
        }
    }

    fun stopLiveSession(resumeWakeWord: Boolean = true, keepErrorBanner: Boolean = false) {
        reconnectJob?.cancel()
        silenceTimerJob?.cancel()
        flushUserTranscript()
        flushAssistantTranscript()

        audioRecorder.stop()
        audioPlayer.stop()
        liveClient.disconnect(sendNormalClose = true)

        scope.launch {
            audioOwnership.release(MicOwner.LIVE_CONVERSATION)
            _uiState.update {
                it.copy(
                    isLiveSessionActive = false,
                    isMicMuted = false,
                    audioLevel = 0f,
                    spectrumBands = List(32) { 0f },
                    connectionState = if (keepErrorBanner) ConnectionState.FAILED else ConnectionState.DISCONNECTED,
                    assistantState = when {
                        keepErrorBanner -> AssistantState.CONNECTION_FAILED
                        resumeWakeWord && it.settings.wakeWordEnabled -> AssistantState.STANDBY
                        else -> AssistantState.SYSTEM_ONLINE
                    },
                    errorBanner = if (keepErrorBanner) it.errorBanner else null
                )
            }

            if (resumeWakeWord && preferences.settings.value.wakeWordEnabled && permissionManager.hasMicrophonePermission()) {
                startWakeWordMonitoring()
            } else {
                UltronForegroundService.stop(appContext)
            }
        }
    }

    fun toggleMute() {
        val nextMuted = !_uiState.value.isMicMuted
        audioRecorder.setMuted(nextMuted)
        _uiState.update { it.copy(isMicMuted = nextMuted) }
    }

    fun interruptSpeaking() {
        if (_uiState.value.isLiveSessionActive) {
            audioPlayer.interrupt()
            _uiState.update {
                it.copy(
                    assistantState = AssistantState.LISTENING,
                    audioLevel = 0f,
                    spectrumBands = List(32) { 0f }
                )
            }
        }
    }

    fun dismissError() {
        _uiState.update {
            it.copy(
                errorBanner = null,
                assistantState = if (it.isLiveSessionActive) {
                    it.assistantState
                } else if (it.settings.wakeWordEnabled) {
                    AssistantState.STANDBY
                } else {
                    AssistantState.SYSTEM_ONLINE
                }
            )
        }
    }

    fun confirmPendingAction() {
        val pending = _uiState.value.pendingConfirmation ?: return
        _uiState.update { it.copy(pendingConfirmation = null) }
        scope.launch(Dispatchers.IO) {
            val result = pending.onConfirmAction()
            preferences.appendMessage(
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    role = ChatMessage.Role.TOOL,
                    text = "${pending.title}: ${result.message}",
                    toolName = pending.riskTag
                )
            )
            _uiState.update { it.copy(lastToolStatus = result.message) }
            if (liveClient.isReady) {
                liveClient.sendTextTurn(
                    "Tool confirmation result for ${pending.title}: ${result.message}",
                    endOfTurn = true
                )
            }
        }
    }

    fun cancelPendingAction() {
        val pending = _uiState.value.pendingConfirmation ?: return
        _uiState.update { it.copy(pendingConfirmation = null, lastToolStatus = "${pending.title} cancelled.") }
        if (liveClient.isReady) {
            liveClient.sendTextTurn(
                "User cancelled ${pending.title}. Do not execute it.",
                endOfTurn = true
            )
        }
    }

    // ---- Quick Direct Commands from Dashboard ----

    fun sendQuickTextPrompt(prompt: String) {
        if (prompt.isBlank()) return
        if (!_uiState.value.isLiveSessionActive) {
            startLiveSession()
            scope.launch {
                // Wait briefly for setupComplete before sending
                repeat(30) {
                    delay(200)
                    if (liveClient.isReady) {
                        liveClient.sendTextTurn(prompt, endOfTurn = true)
                        return@launch
                    }
                }
            }
        } else if (liveClient.isReady) {
            liveClient.sendTextTurn(prompt, endOfTurn = true)
        }
    }

    // ---- Settings Management ----

    fun saveApiKey(rawKey: String) {
        val cleaned = rawKey.trim()
        val ok = secureStorage.saveGeminiApiKey(cleaned)
        if (!ok) {
            _uiState.update { it.copy(apiTestResult = "Failed to access Android encrypted keystore.") }
            return
        }
        _uiState.update {
            it.copy(
                hasApiKey = secureStorage.hasGeminiApiKey(),
                apiKeyMasked = secureStorage.getMaskedApiKey(),
                apiTestResult = if (cleaned.isNotEmpty()) "API key saved securely in encrypted storage." else "API key cleared.",
                errorBanner = null
            )
        }
    }

    fun clearApiKey() {
        secureStorage.clearGeminiApiKey()
        _uiState.update {
            it.copy(
                hasApiKey = false,
                apiKeyMasked = "",
                apiTestResult = "Stored API key removed."
            )
        }
    }

    fun testGeminiApiConnection() {
        val key = secureStorage.getGeminiApiKey()
        if (key.isNullOrBlank()) {
            _uiState.update { it.copy(apiTestResult = "No API key saved yet.") }
            return
        }
        if (!checkCurrentNetwork()) {
            _uiState.update { it.copy(apiTestResult = "No internet connection.") }
            return
        }

        _uiState.update { it.copy(isTestingApi = true, apiTestResult = "Verifying Gemini Live WebSocket...") }
        val testClient = GeminiLiveClient()
        val job = scope.launch {
            var resolved = false
            val collector = launch {
                testClient.events.collect { event ->
                    when (event) {
                        GeminiLiveEvent.SetupComplete -> {
                            resolved = true
                            testClient.disconnect(true)
                            _uiState.update {
                                it.copy(
                                    isTestingApi = false,
                                    apiTestResult = "Connected! ${preferences.settings.value.liveModel.modelId} is ready."
                                )
                            }
                        }
                        is GeminiLiveEvent.Error -> {
                            resolved = true
                            testClient.disconnect(true)
                            _uiState.update {
                                it.copy(
                                    isTestingApi = false,
                                    apiTestResult = "Failed: ${event.message}"
                                )
                            }
                        }
                        else -> Unit
                    }
                }
            }
            testClient.connect(key, preferences.settings.value)
            delay(10000)
            if (!resolved) {
                collector.cancel()
                testClient.disconnect(true)
                _uiState.update {
                    it.copy(
                        isTestingApi = false,
                        apiTestResult = "Connection timed out. Check network or key permissions."
                    )
                }
            }
        }
        job.invokeOnCompletion { testClient.disconnect(true) }
    }

    fun selectVoice(voice: UltronVoice) {
        val previous = preferences.settings.value.selectedVoice
        preferences.setVoice(voice)
        if (previous == voice) return

        // Switch voice cleanly during an active Live conversation by reconnecting with context summary.
        if (_uiState.value.isLiveSessionActive) {
            val recent = preferences.history.value
                .filter { it.role == ChatMessage.Role.USER || it.role == ChatMessage.Role.ASSISTANT }
                .takeLast(6)
                .joinToString(" | ") { "${it.role.name}: ${it.text}" }
                .take(800)
            pendingVoiceSwitchContext = recent.ifBlank { null }
            val apiKey = secureStorage.getGeminiApiKey() ?: return
            audioPlayer.interrupt()
            _uiState.update {
                it.copy(
                    assistantState = AssistantState.CONNECTING,
                    connectionState = ConnectionState.RECONNECTING,
                    lastToolStatus = "Switching voice to ${voice.displayName}..."
                )
            }
            liveClient.connect(apiKey, preferences.settings.value)
        }
    }

    fun previewVoice(voice: UltronVoice) {
        if (_uiState.value.previewingVoiceId == voice.voiceId) {
            voicePreviewPlayer.cancel()
            _uiState.update { it.copy(previewingVoiceId = null, voicePreviewMessage = null) }
            return
        }
        if (_uiState.value.isLiveSessionActive) {
            _uiState.update { it.copy(voicePreviewMessage = "End active conversation to preview voices, or tap the voice to switch live.") }
            return
        }

        _uiState.update { it.copy(previewingVoiceId = voice.voiceId, voicePreviewMessage = "Loading preview...") }
        voicePreviewPlayer.playPreview(
            scope = scope,
            apiKey = secureStorage.getGeminiApiKey(),
            baseSettings = preferences.settings.value,
            voice = voice,
            onStatus = { status ->
                _uiState.update { it.copy(voicePreviewMessage = status) }
            },
            onFinished = {
                _uiState.update { it.copy(previewingVoiceId = null) }
            }
        )
    }

    fun setWakeWordEnabled(enabled: Boolean) {
        preferences.setWakeWordEnabled(enabled)
        if (!enabled) {
            scope.launch {
                wakeWordEngine.disable()
                audioOwnership.release(MicOwner.WAKE_WORD)
                if (!_uiState.value.isLiveSessionActive) {
                    _uiState.update { it.copy(assistantState = AssistantState.SYSTEM_ONLINE) }
                    UltronForegroundService.stop(appContext)
                }
            }
        } else {
            if (!permissionManager.hasMicrophonePermission()) {
                _uiState.update {
                    it.copy(errorBanner = "Grant Microphone permission to enable offline wake word.")
                }
                return
            }
            if (!_uiState.value.isLiveSessionActive) {
                startWakeWordMonitoring()
            }
        }
    }

    fun downloadWakeWordModel() {
        scope.launch {
            val result = wakeWordEngine.downloadAndInstallModel()
            if (result.isSuccess && preferences.settings.value.wakeWordEnabled && !_uiState.value.isLiveSessionActive) {
                startWakeWordMonitoring()
            }
        }
    }

    fun setThemePreset(preset: UltronThemePreset) = preferences.setThemePreset(preset)
    fun setLanguage(language: AssistantLanguage) = preferences.setLanguage(language)
    fun setResponseStyle(style: ResponseStyle) = preferences.setResponseStyle(style)
    fun setLiveModel(model: LiveModelOption) = preferences.setLiveModel(model)
    fun setVoiceVolumePercent(percent: Int) {
        val clamped = percent.coerceIn(50, 250)
        audioPlayer.setVolumeGainPercent(clamped)
        preferences.setVoiceVolumePercent(clamped)
    }
    fun setAutoReconnect(enabled: Boolean) = preferences.setAutoReconnect(enabled)
    fun setSilenceTimeout(seconds: Int) = preferences.setSilenceTimeout(seconds)
    fun setSaveHistory(enabled: Boolean) = preferences.setSaveHistory(enabled)
    fun setPersonalityNote(note: String) = preferences.setPersonalityNote(note)
    fun clearConversationHistory() = preferences.clearHistory()

    // ---- Internal Pipeline ----

    private fun startWakeWordMonitoring() {
        scope.launch {
            audioOwnership.acquire(MicOwner.WAKE_WORD) { prev ->
                if (prev == MicOwner.LIVE_CONVERSATION) {
                    audioRecorder.stop()
                }
            }
            val started = wakeWordEngine.startListening { phrase ->
                scope.launch {
                    if (!_uiState.value.isLiveSessionActive) {
                        startLiveSession(triggerPhrase = phrase)
                    }
                }
            }
            if (started) {
                UltronForegroundService.start(appContext, "Standby — listening for \"Hey Ultron\"")
                _uiState.update { it.copy(assistantState = AssistantState.STANDBY) }
            }
        }
    }

    private fun startLiveAudioPipeline() {
        audioPlayer.start { err ->
            _uiState.update { it.copy(errorBanner = err) }
        }
        val recStarted = audioRecorder.start(
            scope = scope,
            onAudioChunk = { pcm16k ->
                if (liveClient.isReady) {
                    liveClient.sendPcmAudioChunk(pcm16k)
                }
            },
            onError = { err ->
                _uiState.update { it.copy(errorBanner = err) }
            }
        )
        if (!recStarted) {
            _uiState.update {
                it.copy(
                    assistantState = AssistantState.CONNECTION_FAILED,
                    errorBanner = "Microphone could not start. Check permissions or other apps."
                )
            }
        }
    }

    private fun scheduleReconnect() {
        if (reconnectAttempts >= MAX_RECONNECT_ATTEMPTS) {
            stopLiveSession(resumeWakeWord = true, keepErrorBanner = true)
            _uiState.update {
                it.copy(errorBanner = "Connection lost after $MAX_RECONNECT_ATTEMPTS retries. Tap mic to reconnect.")
            }
            return
        }
        reconnectAttempts++
        val delayMs = (1000L * (1 shl reconnectAttempts.coerceAtMost(4))).coerceAtMost(12_000L)
        _uiState.update {
            it.copy(
                connectionState = ConnectionState.RECONNECTING,
                assistantState = AssistantState.CONNECTING,
                errorBanner = "Reconnecting ($reconnectAttempts/$MAX_RECONNECT_ATTEMPTS)..."
            )
        }
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(delayMs)
            val key = secureStorage.getGeminiApiKey() ?: return@launch
            if (_uiState.value.isLiveSessionActive) {
                liveClient.connect(key, preferences.settings.value)
            }
        }
    }

    private fun startSilenceWatchdog() {
        silenceTimerJob?.cancel()
        silenceTimerJob = scope.launch {
            while (_uiState.value.isLiveSessionActive) {
                delay(5000)
                val timeoutMs = preferences.settings.value.silenceTimeoutSeconds * 1000L
                val idleMs = System.currentTimeMillis() - lastActivityTimeMs
                if (idleMs > timeoutMs && !audioPlayer.isPlaying.value) {
                    _uiState.update { it.copy(lastToolStatus = "Session paused after silence timeout.") }
                    stopLiveSession(resumeWakeWord = true)
                    break
                }
            }
        }
    }

    private fun flushUserTranscript() {
        val text = userTranscriptBuffer.toString().trim()
        userTranscriptBuffer.clear()
        if (text.isNotEmpty()) {
            preferences.appendMessage(
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    role = ChatMessage.Role.USER,
                    text = text
                )
            )
        }
    }

    private fun flushAssistantTranscript() {
        val text = assistantTranscriptBuffer.toString().trim()
        assistantTranscriptBuffer.clear()
        if (text.isNotEmpty()) {
            preferences.appendMessage(
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    role = ChatMessage.Role.ASSISTANT,
                    text = text
                )
            )
        }
    }

    private fun registerNetworkMonitor() {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                _uiState.update { it.copy(isNetworkAvailable = true) }
            }

            override fun onLost(network: Network) {
                val online = checkCurrentNetwork()
                _uiState.update {
                    it.copy(
                        isNetworkAvailable = online,
                        errorBanner = if (!online && it.isLiveSessionActive) {
                            "Internet connection lost."
                        } else {
                            it.errorBanner
                        }
                    )
                }
            }
        }
        connectivityCallback = callback
        try {
            val req = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(req, callback)
        } catch (_: Exception) {
        }
    }

    private fun checkCurrentNetwork(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun release() {
        voicePreviewPlayer.cancel()
        stopLiveSession(resumeWakeWord = false)
        wakeWordEngine.release()
        connectivityCallback?.let { cb ->
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            try { cm?.unregisterNetworkCallback(cb) } catch (_: Exception) {}
        }
    }

    companion object {
        private const val TAG = "UltronSessionCtrl"
        private const val MAX_RECONNECT_ATTEMPTS = 4
    }
}
