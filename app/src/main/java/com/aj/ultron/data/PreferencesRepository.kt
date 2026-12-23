package com.aj.ultron.data

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages non-secret app preferences and user-controlled conversation history.
 */
class PreferencesRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _history = MutableStateFlow(loadHistory())
    val history: StateFlow<List<ChatMessage>> = _history.asStateFlow()

    private fun loadSettings(): AppSettings {
        return AppSettings(
            selectedVoice = UltronVoice.fromId(prefs.getString(KEY_VOICE, UltronVoice.KORE.voiceId)),
            wakeWordEnabled = prefs.getBoolean(KEY_WAKE_WORD, false),
            themePreset = UltronThemePreset.fromId(prefs.getString(KEY_THEME, UltronThemePreset.ULTRON_BLUE.id)),
            language = AssistantLanguage.fromId(prefs.getString(KEY_LANGUAGE, AssistantLanguage.AUTO.id)),
            responseStyle = ResponseStyle.fromId(prefs.getString(KEY_RESPONSE_STYLE, ResponseStyle.CONCISE.id)),
            liveModel = LiveModelOption.fromId(prefs.getString(KEY_LIVE_MODEL, LiveModelOption.GEMINI_4_LIVE.modelId)),
            voiceVolumePercent = prefs.getInt(KEY_VOICE_VOLUME, DEFAULT_VOICE_VOLUME_PERCENT).coerceIn(50, 250),
            autoReconnect = prefs.getBoolean(KEY_AUTO_RECONNECT, true),
            silenceTimeoutSeconds = prefs.getInt(KEY_SILENCE_TIMEOUT, 90).coerceIn(30, 300),
            saveHistory = prefs.getBoolean(KEY_SAVE_HISTORY, true),
            playToolFeedbackChime = prefs.getBoolean(KEY_TOOL_CHIME, false),
            personalityNote = prefs.getString(KEY_PERSONALITY_NOTE, "") ?: ""
        )
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        prefs.edit()
            .putString(KEY_VOICE, updated.selectedVoice.voiceId)
            .putBoolean(KEY_WAKE_WORD, updated.wakeWordEnabled)
            .putString(KEY_THEME, updated.themePreset.id)
            .putString(KEY_LANGUAGE, updated.language.id)
            .putString(KEY_RESPONSE_STYLE, updated.responseStyle.id)
            .putString(KEY_LIVE_MODEL, updated.liveModel.modelId)
            .putInt(KEY_VOICE_VOLUME, updated.voiceVolumePercent.coerceIn(50, 250))
            .putBoolean(KEY_AUTO_RECONNECT, updated.autoReconnect)
            .putInt(KEY_SILENCE_TIMEOUT, updated.silenceTimeoutSeconds)
            .putBoolean(KEY_SAVE_HISTORY, updated.saveHistory)
            .putBoolean(KEY_TOOL_CHIME, updated.playToolFeedbackChime)
            .putString(KEY_PERSONALITY_NOTE, updated.personalityNote)
            .apply()

        if (!updated.saveHistory) {
            // Leave existing history untouched until user explicitly clears it.
        }
    }

    fun setVoice(voice: UltronVoice) = updateSettings { it.copy(selectedVoice = voice) }
    fun setWakeWordEnabled(enabled: Boolean) = updateSettings { it.copy(wakeWordEnabled = enabled) }
    fun setThemePreset(preset: UltronThemePreset) = updateSettings { it.copy(themePreset = preset) }
    fun setLanguage(language: AssistantLanguage) = updateSettings { it.copy(language = language) }
    fun setResponseStyle(style: ResponseStyle) = updateSettings { it.copy(responseStyle = style) }
    fun setLiveModel(model: LiveModelOption) = updateSettings { it.copy(liveModel = model) }
    fun setVoiceVolumePercent(percent: Int) = updateSettings { it.copy(voiceVolumePercent = percent.coerceIn(50, 250)) }
    fun setAutoReconnect(enabled: Boolean) = updateSettings { it.copy(autoReconnect = enabled) }
    fun setSilenceTimeout(seconds: Int) = updateSettings { it.copy(silenceTimeoutSeconds = seconds.coerceIn(30, 300)) }
    fun setSaveHistory(enabled: Boolean) = updateSettings { it.copy(saveHistory = enabled) }
    fun setPersonalityNote(note: String) = updateSettings { it.copy(personalityNote = note.take(400)) }

    private fun loadHistory(): List<ChatMessage> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<ChatMessage>>() {}.type
            gson.fromJson<List<ChatMessage>>(raw, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun appendMessage(message: ChatMessage) {
        if (!_settings.value.saveHistory) return
        val next = (_history.value + message).takeLast(MAX_HISTORY_ITEMS)
        _history.value = next
        persistHistory(next)
    }

    fun clearHistory() {
        _history.value = emptyList()
        prefs.edit().remove(KEY_HISTORY).apply()
    }

    private fun persistHistory(messages: List<ChatMessage>) {
        prefs.edit().putString(KEY_HISTORY, gson.toJson(messages)).apply()
    }

    companion object {
        private const val PREFS_NAME = "ultron_app_prefs"
        private const val KEY_VOICE = "selected_voice"
        private const val KEY_WAKE_WORD = "wake_word_enabled"
        private const val KEY_THEME = "theme_preset"
        private const val KEY_LANGUAGE = "assistant_language"
        private const val KEY_RESPONSE_STYLE = "response_style"
        private const val KEY_LIVE_MODEL = "live_model"
        private const val KEY_VOICE_VOLUME = "voice_volume_percent"
        private const val DEFAULT_VOICE_VOLUME_PERCENT = 180
        private const val KEY_AUTO_RECONNECT = "auto_reconnect"
        private const val KEY_SILENCE_TIMEOUT = "silence_timeout_sec"
        private const val KEY_SAVE_HISTORY = "save_history"
        private const val KEY_TOOL_CHIME = "tool_chime"
        private const val KEY_PERSONALITY_NOTE = "personality_note"
        private const val KEY_HISTORY = "conversation_history_json"
        private const val MAX_HISTORY_ITEMS = 150
    }
}
