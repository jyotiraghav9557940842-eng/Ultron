package com.aj.ultron.audio

import com.aj.ultron.data.AppSettings
import com.aj.ultron.data.UltronVoice
import com.aj.ultron.live.GeminiLiveClient
import com.aj.ultron.live.GeminiLiveEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Generates a short real voice preview using Gemini Live BidiGenerateContent
 * so users hear the exact selected prebuilt voice instead of fake placeholder audio.
 */
class VoicePreviewPlayer {

    private var previewJob: Job? = null
    private var previewClient: GeminiLiveClient? = null
    private var previewPlayer: PcmAudioPlayer? = null

    fun playPreview(
        scope: CoroutineScope,
        apiKey: String?,
        baseSettings: AppSettings,
        voice: UltronVoice,
        onStatus: (String?) -> Unit,
        onFinished: () -> Unit
    ) {
        cancel()

        if (apiKey.isNullOrBlank()) {
            onStatus("Add your Gemini API key in Settings to preview ${voice.displayName}.")
            onFinished()
            return
        }

        val client = GeminiLiveClient()
        val player = PcmAudioPlayer().apply {
            setVolumeGainPercent(baseSettings.voiceVolumePercent)
        }
        previewClient = client
        previewPlayer = player

        if (!player.start { onStatus(it) }) {
            onFinished()
            return
        }

        onStatus("Connecting preview for ${voice.displayName}...")

        previewJob = scope.launch(Dispatchers.IO) {
            var completed = false

            val collector = launch {
                client.events.collect { event ->
                    when (event) {
                        GeminiLiveEvent.SetupComplete -> {
                            onStatus("Playing ${voice.displayName} voice...")
                            client.sendTextTurn(
                                "Say in one confident short sentence: Hello, I am AJ ULTRON, created by AJ Sir. This is the ${voice.displayName} voice.",
                                endOfTurn = true
                            )
                        }
                        is GeminiLiveEvent.AudioChunk -> {
                            player.enqueue(event.pcm24kBytes)
                        }
                        GeminiLiveEvent.TurnComplete -> {
                            // Allow buffered audio tail to play out naturally
                            delay(1400)
                            completed = true
                            onStatus("Preview finished: ${voice.displayName}")
                            cleanup()
                            onFinished()
                        }
                        is GeminiLiveEvent.Error -> {
                            completed = true
                            onStatus(event.message)
                            cleanup()
                            onFinished()
                        }
                        is GeminiLiveEvent.Disconnected -> {
                            if (!completed) {
                                onStatus("Preview ended.")
                                cleanup()
                                onFinished()
                            }
                        }
                        else -> Unit
                    }
                }
            }

            client.connect(
                apiKey = apiKey,
                settings = baseSettings.copy(selectedVoice = voice)
            )

            // Hard safety timeout so preview never hangs
            delay(18000)
            if (!completed) {
                collector.cancel()
                onStatus("Voice preview timed out.")
                cleanup()
                onFinished()
            }
        }
    }

    fun cancel() {
        previewJob?.cancel()
        previewJob = null
        cleanup()
    }

    private fun cleanup() {
        previewClient?.disconnect(sendNormalClose = true)
        previewClient = null
        previewPlayer?.stop()
        previewPlayer = null
    }
}
