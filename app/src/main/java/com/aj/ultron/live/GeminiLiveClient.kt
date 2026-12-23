package com.aj.ultron.live

import android.util.Base64
import android.util.Log
import com.aj.ultron.ai.UltronSystemPrompt
import com.aj.ultron.ai.UltronToolDefinitions
import com.aj.ultron.data.AppSettings
import com.aj.ultron.data.ToolResult
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Real-time bidirectional WebSocket client for Gemini Live API (BidiGenerateContent v1beta).
 * Handles text & binary frames, setup handshake, 16kHz PCM input streaming,
 * 24kHz PCM audio output, live transcriptions, tool calls, and barge-in interruption.
 *
 * Security: API keys are NEVER logged or included in error messages.
 */
class GeminiLiveClient(
    private val okHttpClient: OkHttpClient = defaultHttpClient()
) {
    private val gson = Gson()
    private val _events = MutableSharedFlow<GeminiLiveEvent>(extraBufferCapacity = 128)
    val events: SharedFlow<GeminiLiveEvent> = _events.asSharedFlow()

    @Volatile
    private var webSocket: WebSocket? = null
    private val isConnectedFlag = AtomicBoolean(false)
    private val isSetupCompleteFlag = AtomicBoolean(false)
    private val isClosingManually = AtomicBoolean(false)

    val isConnected: Boolean get() = isConnectedFlag.get()
    val isReady: Boolean get() = isSetupCompleteFlag.get()

    fun connect(
        apiKey: String,
        settings: AppSettings,
        seedContextText: String? = null
    ) {
        val cleanedKey = apiKey.trim()
        if (cleanedKey.isEmpty()) {
            _events.tryEmit(GeminiLiveEvent.Error("Gemini API key is missing. Add it in Settings.", isFatal = true))
            return
        }

        disconnect(sendNormalClose = true)
        isClosingManually.set(false)
        isSetupCompleteFlag.set(false)

        val url = "$WS_BASE_URL?key=$cleanedKey"
        val request = Request.Builder()
            .url(url)
            .build()

        Log.d(TAG, "Opening Gemini Live WebSocket using model=${settings.liveModel.modelId}, voice=${settings.selectedVoice.voiceId}")

        webSocket = okHttpClient.newWebSocket(request, object : WebSocketListener() {

            override fun onOpen(webSocket: WebSocket, response: Response) {
                isConnectedFlag.set(true)
                _events.tryEmit(GeminiLiveEvent.SocketOpened)
                val setupPayload = buildSetupPayload(settings)
                val sent = webSocket.send(gson.toJson(setupPayload))
                if (!sent) {
                    _events.tryEmit(GeminiLiveEvent.Error("Failed to send Gemini Live setup packet.", isFatal = true))
                } else if (!seedContextText.isNullOrBlank()) {
                    // Stored until setupComplete arrives by controller, or ignored if blank.
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleIncomingJson(text)
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                val decoded = bytes.string(StandardCharsets.UTF_8)
                handleIncomingJson(decoded)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                isConnectedFlag.set(false)
                isSetupCompleteFlag.set(false)
                val safeReason = sanitizeErrorText(reason)
                if (!isClosingManually.get()) {
                    _events.tryEmit(GeminiLiveEvent.Disconnected(code, safeReason))
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                isConnectedFlag.set(false)
                isSetupCompleteFlag.set(false)
                if (isClosingManually.get()) return

                val httpCode = response?.code
                val msg = when (httpCode) {
                    400 -> "Bad request to Gemini Live. Verify model (${settings.liveModel.modelId}) and settings."
                    401, 403 -> "Invalid or unauthorized Gemini API key. Please check Settings."
                    404 -> "Selected Gemini Live model not found (${settings.liveModel.modelId})."
                    429 -> "Gemini API rate limit or quota reached. Try again shortly."
                    else -> sanitizeErrorText(t.message ?: "Unable to connect to Gemini Live.")
                }
                val isFatal = httpCode in listOf(400, 401, 403, 404)
                Log.w(TAG, "Gemini Live socket failure (http=$httpCode, fatal=$isFatal): $msg")
                _events.tryEmit(GeminiLiveEvent.Error(msg, isFatal = isFatal))
            }
        })
    }

    fun sendPcmAudioChunk(pcm16kBytes: ByteArray): Boolean {
        if (!isSetupCompleteFlag.get()) return false
        val ws = webSocket ?: return false
        val base64 = Base64.encodeToString(pcm16kBytes, Base64.NO_WRAP)

        val chunk = JsonObject().apply {
            addProperty("mimeType", "audio/pcm;rate=16000")
            addProperty("data", base64)
        }
        val mediaChunks = JsonArray().apply { add(chunk) }
        val realtimeInput = JsonObject().apply {
            add("mediaChunks", mediaChunks)
        }
        val payload = JsonObject().apply {
            add("realtimeInput", realtimeInput)
        }
        return ws.send(gson.toJson(payload))
    }

    fun sendTextTurn(text: String, endOfTurn: Boolean = true): Boolean {
        if (!isSetupCompleteFlag.get()) return false
        val ws = webSocket ?: return false
        val parts = JsonArray().apply {
            add(JsonObject().apply { addProperty("text", text) })
        }
        val turn = JsonObject().apply {
            addProperty("role", "user")
            add("parts", parts)
        }
        val turns = JsonArray().apply { add(turn) }
        val clientContent = JsonObject().apply {
            add("turns", turns)
            addProperty("turnComplete", endOfTurn)
        }
        val payload = JsonObject().apply {
            add("clientContent", clientContent)
        }
        return ws.send(gson.toJson(payload))
    }

    fun sendSeedContext(contextSummary: String): Boolean {
        return sendTextTurn(
            text = "Recent conversation context (do not repeat verbatim; continue seamlessly): $contextSummary",
            endOfTurn = false
        )
    }

    fun sendToolResponses(responses: List<Pair<LiveFunctionCall, ToolResult>>): Boolean {
        val ws = webSocket ?: return false
        val fnResponses = JsonArray()
        for ((call, result) in responses) {
            val outputObj = JsonObject().apply {
                addProperty("success", result.success)
                addProperty("message", result.message)
                if (result.data.isNotEmpty()) {
                    add("data", gson.toJsonTree(result.data))
                }
            }
            val respWrapper = JsonObject().apply {
                add("output", outputObj)
            }
            val item = JsonObject().apply {
                addProperty("id", call.id)
                addProperty("name", call.name)
                add("response", respWrapper)
            }
            fnResponses.add(item)
        }
        val toolResponse = JsonObject().apply {
            add("functionResponses", fnResponses)
        }
        val payload = JsonObject().apply {
            add("toolResponse", toolResponse)
        }
        return ws.send(gson.toJson(payload))
    }

    fun disconnect(sendNormalClose: Boolean = true) {
        isClosingManually.set(true)
        isSetupCompleteFlag.set(false)
        isConnectedFlag.set(false)
        val ws = webSocket
        webSocket = null
        if (ws != null) {
            try {
                if (sendNormalClose) ws.close(1000, "Session ended") else ws.cancel()
            } catch (_: Exception) {
                // Ignore close race
            }
        }
    }

    private fun buildSetupPayload(settings: AppSettings): JsonObject {
        val prebuilt = JsonObject().apply {
            addProperty("voiceName", settings.selectedVoice.voiceId)
        }
        val voiceConfig = JsonObject().apply {
            add("prebuiltVoiceConfig", prebuilt)
        }
        val speechConfig = JsonObject().apply {
            add("voiceConfig", voiceConfig)
        }
        val modalities = JsonArray().apply { add("AUDIO") }

        val generationConfig = JsonObject().apply {
            add("responseModalities", modalities)
            add("speechConfig", speechConfig)
            addProperty("temperature", 0.7)
        }

        val systemInstruction = JsonObject().apply {
            val parts = JsonArray().apply {
                add(JsonObject().apply { addProperty("text", UltronSystemPrompt.build(settings)) })
            }
            add("parts", parts)
        }

        val setup = JsonObject().apply {
            addProperty("model", "models/${settings.liveModel.modelId}")
            add("generationConfig", generationConfig)
            add("systemInstruction", systemInstruction)
            add("tools", UltronToolDefinitions.buildToolsArray())
            add("inputAudioTranscription", JsonObject())
            add("outputAudioTranscription", JsonObject())
        }

        return JsonObject().apply {
            add("setup", setup)
        }
    }

    private fun handleIncomingJson(raw: String) {
        try {
            val root = JsonParser.parseString(raw).asJsonObject

            if (root.has("setupComplete")) {
                isSetupCompleteFlag.set(true)
                _events.tryEmit(GeminiLiveEvent.SetupComplete)
                return
            }

            if (root.has("error")) {
                val errObj = root.getAsJsonObject("error")
                val errMsg = sanitizeErrorText(errObj?.get("message")?.asString ?: "Gemini Live API error.")
                _events.tryEmit(GeminiLiveEvent.Error(errMsg, isFatal = false))
                return
            }

            if (root.has("toolCall")) {
                val toolCallObj = root.getAsJsonObject("toolCall")
                val arr = toolCallObj?.getAsJsonArray("functionCalls")
                if (arr != null && arr.size() > 0) {
                    val calls = arr.mapNotNull { elem ->
                        val obj = elem.asJsonObject
                        val name = obj.get("name")?.asString ?: return@mapNotNull null
                        val id = obj.get("id")?.asString ?: name
                        val args = obj.getAsJsonObject("args") ?: JsonObject()
                        LiveFunctionCall(id = id, name = name, args = args)
                    }
                    if (calls.isNotEmpty()) {
                        _events.tryEmit(GeminiLiveEvent.ToolCallRequest(calls))
                    }
                }
            }

            if (root.has("serverContent")) {
                val sc = root.getAsJsonObject("serverContent") ?: return

                if (sc.get("interrupted")?.asBoolean == true) {
                    _events.tryEmit(GeminiLiveEvent.Interrupted)
                }

                sc.getAsJsonObject("inputTranscription")?.get("text")?.asString
                    ?.takeIf { it.isNotBlank() }
                    ?.let { _events.tryEmit(GeminiLiveEvent.InputTranscript(it)) }

                sc.getAsJsonObject("outputTranscription")?.get("text")?.asString
                    ?.takeIf { it.isNotBlank() }
                    ?.let { _events.tryEmit(GeminiLiveEvent.OutputTranscript(it)) }

                val modelTurn = sc.getAsJsonObject("modelTurn")
                val parts = modelTurn?.getAsJsonArray("parts")
                if (parts != null) {
                    for (partElem in parts) {
                        val part = partElem.asJsonObject ?: continue

                        val inlineData = part.getAsJsonObject("inlineData")
                        if (inlineData != null) {
                            val mime = inlineData.get("mimeType")?.asString ?: ""
                            val dataB64 = inlineData.get("data")?.asString
                            if (!dataB64.isNullOrEmpty() && mime.startsWith("audio/pcm")) {
                                val pcmBytes = Base64.decode(dataB64, Base64.DEFAULT)
                                _events.tryEmit(GeminiLiveEvent.AudioChunk(pcmBytes))
                            }
                        }

                        part.get("text")?.asString
                            ?.takeIf { it.isNotBlank() }
                            ?.let { _events.tryEmit(GeminiLiveEvent.TextResponse(it)) }
                    }
                }

                if (sc.get("turnComplete")?.asBoolean == true) {
                    _events.tryEmit(GeminiLiveEvent.TurnComplete)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Malformed Gemini Live payload ignored: ${e.javaClass.simpleName}")
        }
    }

    private fun sanitizeErrorText(raw: String): String {
        return raw
            .replace(Regex("key=[A-Za-z0-9_\\-]+"), "key=[REDACTED]")
            .replace(Regex("AIza[A-Za-z0-9_\\-]{20,}"), "[REDACTED_KEY]")
            .ifBlank { "Connection interrupted." }
    }

    companion object {
        private const val TAG = "GeminiLiveClient"
        const val WS_BASE_URL =
            "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent"

        fun defaultHttpClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(0, TimeUnit.MILLISECONDS) // Required for long-lived WebSocket streams
                .pingInterval(20, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build()
        }
    }
}
