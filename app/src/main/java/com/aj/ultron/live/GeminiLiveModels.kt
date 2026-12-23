package com.aj.ultron.live

import com.google.gson.JsonObject

data class LiveFunctionCall(
    val id: String,
    val name: String,
    val args: JsonObject
)

sealed interface GeminiLiveEvent {
    data object SocketOpened : GeminiLiveEvent
    data object SetupComplete : GeminiLiveEvent
    data class AudioChunk(val pcm24kBytes: ByteArray) : GeminiLiveEvent
    data class InputTranscript(val text: String) : GeminiLiveEvent
    data class OutputTranscript(val text: String) : GeminiLiveEvent
    data class TextResponse(val text: String) : GeminiLiveEvent
    data class ToolCallRequest(val calls: List<LiveFunctionCall>) : GeminiLiveEvent
    data object Interrupted : GeminiLiveEvent
    data object TurnComplete : GeminiLiveEvent
    data class Error(val message: String, val isFatal: Boolean = false) : GeminiLiveEvent
    data class Disconnected(val code: Int, val reason: String) : GeminiLiveEvent
}
