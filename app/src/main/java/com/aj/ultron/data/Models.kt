package com.aj.ultron.data

import com.google.gson.annotations.SerializedName

enum class AssistantState(val statusLabel: String, val subtitle: String) {
    SYSTEM_ONLINE("SYSTEM ONLINE", "Ready for voice or wake phrase"),
    STANDBY("STANDBY", "Say \"Hey Ultron\" or tap the mic"),
    CONNECTING("CONNECTING", "Establishing Gemini Live link..."),
    LISTENING("LISTENING", "Speak naturally in Hindi, English or Hinglish"),
    THINKING("THINKING", "Processing request & phone context..."),
    SPEAKING("SPEAKING", "AJ ULTRON responding live"),
    CONNECTION_FAILED("CONNECTION FAILED", "Check internet connection & API key")
}

enum class ConnectionState(val label: String) {
    DISCONNECTED("OFFLINE"),
    CONNECTING("CONNECTING"),
    CONNECTED("ONLINE"),
    RECONNECTING("RECONNECTING"),
    FAILED("LINK ERROR")
}

enum class UltronVoice(
    val voiceId: String,
    val displayName: String,
    val characterTag: String,
    val description: String
) {
    AOEDE("Aoede", "Aoede", "Breezy", "Smooth, warm and natural conversational flow"),
    CHARON("Charon", "Charon", "Deep", "Composed, informative and grounded presence"),
    KORE("Kore", "Kore", "Firm", "Sharp, confident and balanced — AJ ULTRON default"),
    FENRIR("Fenrir", "Fenrir", "Bold", "Energetic, expressive and commanding tone"),
    PUCK("Puck", "Puck", "Upbeat", "Friendly, quick and witty everyday companion"),
    LEDA("Leda", "Leda", "Youthful", "Light, crisp and clear modern articulation"),
    ORUS("Orus", "Orus", "Executive", "Decisive, calm and professional assistant tone"),
    ZEPHYR("Zephyr", "Zephyr", "Bright", "Polished, airy and effortless clarity");

    companion object {
        fun fromId(id: String?): UltronVoice =
            entries.firstOrNull { it.voiceId.equals(id, ignoreCase = true) } ?: KORE
    }
}

enum class UltronThemePreset(
    val id: String,
    val displayName: String,
    val description: String
) {
    ULTRON_BLUE("ultron_blue", "Ultron Blue", "Electric cyan & ultraviolet neural core"),
    IRON_MAN_RED_GOLD("iron_man_red_gold", "Iron Man Red Gold", "Arc-reactor gold & hot-rod crimson armor"),
    HULK_GREEN("hulk_green", "Hulk Green", "Gamma emerald & radioactive lime surge"),
    THANOS_PURPLE("thanos_purple", "Thanos Purple", "Titan royal purple & infinity gold glow"),
    CAPTAIN_AMERICA_BLUE_RED("captain_america_blue_red", "Captain America Blue Red", "Vibranium blue & heroic shield crimson"),
    THOR_LIGHTNING("thor_lightning", "Thor Lightning", "Asgardian thunder cyan & storm electric blue"),
    BLACK_PANTHER_VIOLET("black_panther_violet", "Black Panther Violet", "Kinetic vibranium violet & stealth silver"),
    SPIDER_MAN_RED_BLUE("spider_man_red_blue", "Spider-Man Red Blue", "Web-slinger crimson & midnight suit blue"),
    DOCTOR_STRANGE_ORANGE("doctor_strange_orange", "Doctor Strange Orange", "Mystic eldritch orange & sanctum gold"),
    LOKI_EMERALD("loki_emerald", "Loki Emerald", "Enchanted emerald green & Asgard gold"),
    CYBERPUNK_PINK("cyberpunk_pink", "Cyberpunk Pink", "Neon magenta & hyper-cyan night city"),
    MATRIX_GREEN("matrix_green", "Matrix Green", "Digital terminal green on pure void black"),
    LAVA_FIRE("lava_fire", "Lava Fire", "Magma ember orange & molten amber flare"),
    ICE_FROST("ice_frost", "Ice Frost", "Cryo ice white & glacier sky blue"),
    PURE_GOLD("pure_gold", "Pure Gold", "Liquid 24K gold & warm champagne telemetry");

    companion object {
        fun fromId(id: String?): UltronThemePreset = when (id) {
            "cyber_cyan" -> ULTRON_BLUE
            "violet_matrix" -> BLACK_PANTHER_VIOLET
            "ice_stealth" -> ICE_FROST
            else -> entries.firstOrNull { it.id == id } ?: ULTRON_BLUE
        }
    }
}

enum class AssistantLanguage(
    val id: String,
    val displayName: String,
    val promptDirective: String
) {
    AUTO("auto", "Auto Detect", "Automatically detect whether the user speaks Hindi, English, or Hinglish and mirror their natural style seamlessly."),
    ENGLISH("english", "English", "Respond primarily in crisp, natural English unless the user explicitly asks for another language."),
    HINDI("hindi", "Hindi (हिंदी)", "Respond in natural, clear Hindi while keeping technical terms easy to understand."),
    HINGLISH("hinglish", "Hinglish", "Respond in natural conversational Hinglish (Hindi + English mix in Roman/natural phrasing).");

    companion object {
        fun fromId(id: String?): AssistantLanguage =
            entries.firstOrNull { it.id == id } ?: AUTO
    }
}

enum class ResponseStyle(val id: String, val displayName: String, val directive: String) {
    CONCISE("concise", "Concise (Recommended)", "Keep replies crisp, direct, and ideally 1 to 2 short spoken sentences."),
    BALANCED("balanced", "Balanced", "Give clear, helpful answers without rambling — concise by default, thorough when asked."),
    DETAILED("detailed", "Detailed", "Provide richer explanations when helpful while staying structured and easy to listen to.");

    companion object {
        fun fromId(id: String?): ResponseStyle =
            entries.firstOrNull { it.id == id } ?: CONCISE
    }
}

enum class LiveModelOption(val modelId: String, val displayName: String, val note: String) {
    GEMINI_4_LIVE("gemini-4-live", "gemini-4-live (Default)", "Default free-tier compatible BidiGenerateContent model"),
    GEMINI_LIVE_1("gemini-live-1", "gemini-live-1 (GA)", "Production model with full tool calling");

    companion object {
        fun fromId(id: String?): LiveModelOption =
            entries.firstOrNull { it.modelId == id } ?: GEMINI_4_LIVE
    }
}

enum class WakeWordState(val label: String) {
    DISABLED("Off"),
    MODEL_MISSING("Model Needed"),
    DOWNLOADING("Downloading"),
    UNPACKING("Preparing"),
    LISTENING("Active (Offline)"),
    PAUSED_FOR_LIVE("Paused (Live Mic)"),
    ERROR("Engine Error")
}

data class AppSettings(
    val selectedVoice: UltronVoice = UltronVoice.KORE,
    val wakeWordEnabled: Boolean = false,
    val themePreset: UltronThemePreset = UltronThemePreset.ULTRON_BLUE,
    val language: AssistantLanguage = AssistantLanguage.AUTO,
    val responseStyle: ResponseStyle = ResponseStyle.CONCISE,
    val liveModel: LiveModelOption = LiveModelOption.GEMINI_4_LIVE,
    val voiceVolumePercent: Int = 180,
    val autoReconnect: Boolean = true,
    val silenceTimeoutSeconds: Int = 90,
    val saveHistory: Boolean = true,
    val playToolFeedbackChime: Boolean = false,
    val personalityNote: String = ""
)

data class ChatMessage(
    @SerializedName("id") val id: String,
    @SerializedName("role") val role: Role,
    @SerializedName("text") val text: String,
    @SerializedName("timestamp") val timestamp: Long = System.currentTimeMillis(),
    @SerializedName("toolName") val toolName: String? = null
) {
    enum class Role { USER, ASSISTANT, SYSTEM, TOOL }
}

data class PendingConfirmation(
    val id: String,
    val title: String,
    val detail: String,
    val actionLabel: String,
    val riskTag: String,
    val onConfirmAction: suspend () -> ToolResult
)

data class ToolResult(
    val success: Boolean,
    val message: String,
    val data: Map<String, Any?> = emptyMap()
)

data class PhoneControlStatus(
    val microphoneGranted: Boolean = false,
    val contactsGranted: Boolean = false,
    val callPhoneGranted: Boolean = false,
    val sendSmsGranted: Boolean = false,
    val cameraGranted: Boolean = false,
    val notificationsGranted: Boolean = false,
    val accessibilityEnabled: Boolean = false,
    val batteryUnrestricted: Boolean = false
)

data class UltronUiState(
    val assistantState: AssistantState = AssistantState.SYSTEM_ONLINE,
    val connectionState: ConnectionState = ConnectionState.DISCONNECTED,
    val wakeWordState: WakeWordState = WakeWordState.DISABLED,
    val wakeWordStatusDetail: String = "",
    val wakeWordDownloadProgress: Float = 0f,
    val isLiveSessionActive: Boolean = false,
    val isMicMuted: Boolean = false,
    val hasApiKey: Boolean = false,
    val apiKeyMasked: String = "",
    val audioLevel: Float = 0f,
    val spectrumBands: List<Float> = List(32) { 0f },
    val liveUserTranscript: String = "",
    val liveAssistantTranscript: String = "",
    val lastToolStatus: String? = null,
    val errorBanner: String? = null,
    val settings: AppSettings = AppSettings(),
    val permissionStatus: PhoneControlStatus = PhoneControlStatus(),
    val messages: List<ChatMessage> = emptyList(),
    val pendingConfirmation: PendingConfirmation? = null,
    val previewingVoiceId: String? = null,
    val voicePreviewMessage: String? = null,
    val apiTestResult: String? = null,
    val isTestingApi: Boolean = false,
    val activeVoiceName: String = UltronVoice.KORE.displayName,
    val isNetworkAvailable: Boolean = true
)
