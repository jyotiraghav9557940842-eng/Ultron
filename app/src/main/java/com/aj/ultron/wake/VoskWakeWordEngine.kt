package com.aj.ultron.wake

import android.content.Context
import android.util.Log
import com.aj.ultron.data.WakeWordState
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import org.vosk.android.StorageService
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

/**
 * Offline wake word engine powered by Vosk Android.
 *
 * Guarantees:
 * - Strictly checks FINALIZED recognition results (onResult / onFinalResult), NEVER partial results.
 * - Uses restricted wake phrase grammar for high precision and low false triggers.
 * - Supports bundled asset model (`assets/model-en-us`) OR explicit user-initiated download
 *   of `vosk-model-small-en-us-0.15` into internal app storage.
 */
class VoskWakeWordEngine(
    private val context: Context
) : RecognitionListener {

    private val appContext = context.applicationContext
    private var model: Model? = null
    private var speechService: SpeechService? = null
    private var onWakeDetected: ((String) -> Unit)? = null
    private var lastTriggerTimeMs: Long = 0L

    private val _state = MutableStateFlow(WakeWordState.DISABLED)
    val state: StateFlow<WakeWordState> = _state.asStateFlow()

    private val _detail = MutableStateFlow("Disabled")
    val detail: StateFlow<String> = _detail.asStateFlow()

    private val _downloadProgress = MutableStateFlow(0f)
    val downloadProgress: StateFlow<Float> = _downloadProgress.asStateFlow()

    val isModelInstalled: Boolean
        get() = File(appContext.filesDir, "$MODEL_DIR_NAME/conf").exists()

    private fun hasBundledAssetModel(): Boolean {
        return try {
            val entries = appContext.assets.list(ASSET_MODEL_NAME)
            !entries.isNullOrEmpty()
        } catch (_: Exception) {
            false
        }
    }

    fun startListening(onWakeWord: (phrase: String) -> Unit): Boolean {
        onWakeDetected = onWakeWord

        if (speechService != null) {
            _state.value = WakeWordState.LISTENING
            _detail.value = "Listening offline for \"Hey Ultron\", \"OK Ultron\", or \"Ultron\""
            return true
        }

        val readyModel = model
        if (readyModel != null) {
            return startRecognizer(readyModel)
        }

        if (isModelInstalled) {
            return try {
                _state.value = WakeWordState.UNPACKING
                _detail.value = "Loading offline Vosk model..."
                val dir = File(appContext.filesDir, MODEL_DIR_NAME)
                val loaded = Model(dir.absolutePath)
                model = loaded
                startRecognizer(loaded)
            } catch (e: Exception) {
                Log.e(TAG, "Failed loading Vosk model: ${e.javaClass.simpleName}")
                _state.value = WakeWordState.ERROR
                _detail.value = "Offline model failed to load: ${e.message ?: "corrupted files"}"
                false
            }
        }

        if (hasBundledAssetModel()) {
            _state.value = WakeWordState.UNPACKING
            _detail.value = "Unpacking offline wake word model..."
            StorageService.unpack(
                appContext,
                ASSET_MODEL_NAME,
                MODEL_DIR_NAME,
                { loadedModel ->
                    model = loadedModel
                    startRecognizer(loadedModel)
                },
                { exception ->
                    Log.e(TAG, "Vosk asset unpack failed: ${exception.message}")
                    _state.value = WakeWordState.ERROR
                    _detail.value = "Failed unpacking wake word model."
                }
            )
            return true
        }

        _state.value = WakeWordState.MODEL_MISSING
        _detail.value = "Offline Vosk model (~40 MB) not installed yet. Download it in Settings."
        return false
    }

    private fun startRecognizer(loadedModel: Model): Boolean {
        return try {
            val grammarJson = """["hey ultron", "ok ultron", "okay ultron", "ultron", "[unk]"]"""
            val recognizer = Recognizer(loadedModel, SAMPLE_RATE, grammarJson)
            val service = SpeechService(recognizer, SAMPLE_RATE)
            service.startListening(this)
            speechService = service
            _state.value = WakeWordState.LISTENING
            _detail.value = "Listening offline for \"Hey Ultron\", \"OK Ultron\", or \"Ultron\""
            true
        } catch (e: Exception) {
            Log.e(TAG, "SpeechService start failed: ${e.javaClass.simpleName}")
            _state.value = WakeWordState.ERROR
            _detail.value = "Wake word microphone could not start: ${e.message ?: "busy"}"
            false
        }
    }

    fun pauseForLiveSession() {
        stopListeningOnly()
        _state.value = WakeWordState.PAUSED_FOR_LIVE
        _detail.value = "Paused while Gemini Live owns the microphone"
    }

    fun disable() {
        stopListeningOnly()
        _state.value = WakeWordState.DISABLED
        _detail.value = "Wake word detection disabled"
    }

    fun stopListeningOnly() {
        val svc = speechService
        speechService = null
        if (svc != null) {
            try {
                svc.stop()
                svc.shutdown()
            } catch (_: Exception) {
            }
        }
    }

    fun release() {
        stopListeningOnly()
        try {
            model?.close()
        } catch (_: Exception) {
        }
        model = null
    }

    /**
     * Explicit user-triggered download & safe extraction of the lightweight Vosk English model.
     */
    suspend fun downloadAndInstallModel(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            _state.value = WakeWordState.DOWNLOADING
            _downloadProgress.value = 0f
            _detail.value = "Downloading offline Vosk model (~40 MB)..."

            val client = OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(90, TimeUnit.SECONDS)
                .build()

            val request = Request.Builder().url(DEFAULT_MODEL_URL).build()
            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                throw IllegalStateException("Download failed (HTTP ${response.code})")
            }

            val body = response.body ?: throw IllegalStateException("Empty download response")
            val totalBytes = body.contentLength()
            val zipFile = File(appContext.cacheDir, "vosk_model_download.zip")

            body.byteStream().use { input ->
                FileOutputStream(zipFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var downloaded = 0L
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (totalBytes > 0) {
                            _downloadProgress.value = (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                        }
                    }
                }
            }

            _state.value = WakeWordState.UNPACKING
            _downloadProgress.value = 1f
            _detail.value = "Extracting offline wake word model..."

            val targetDir = File(appContext.filesDir, MODEL_DIR_NAME)
            if (targetDir.exists()) targetDir.deleteRecursively()
            targetDir.mkdirs()
            val targetCanonical = targetDir.canonicalPath + File.separator

            ZipInputStream(BufferedInputStream(zipFile.inputStream())).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    // Strip top-level folder (vosk-model-small-en-us-0.15/...)
                    val relativePath = entry.name.substringAfter('/', missingDelimiterValue = "")
                    if (relativePath.isNotEmpty()) {
                        val outFile = File(targetDir, relativePath)
                        if (!outFile.canonicalPath.startsWith(targetCanonical)) {
                            throw SecurityException("Blocked unsafe zip entry path.")
                        }
                        if (entry.isDirectory) {
                            outFile.mkdirs()
                        } else {
                            outFile.parentFile?.mkdirs()
                            FileOutputStream(outFile).use { out ->
                                zis.copyTo(out)
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            zipFile.delete()

            // Verify model loads cleanly
            val loaded = Model(targetDir.absolutePath)
            model?.close()
            model = loaded
            _state.value = WakeWordState.DISABLED
            _detail.value = "Offline Vosk model installed and ready."
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Vosk model download failed: ${e.message}")
            _state.value = WakeWordState.ERROR
            _detail.value = "Model install failed: ${e.message ?: "Network error"}"
            Result.failure(e)
        }
    }

    // ---- Vosk RecognitionListener ----

    override fun onPartialResult(hypothesis: String?) {
        // INTENTIONALLY IGNORED to prevent false wake triggers on partial hypotheses.
    }

    override fun onResult(hypothesis: String?) {
        handleFinalizedHypothesis(hypothesis)
    }

    override fun onFinalResult(hypothesis: String?) {
        handleFinalizedHypothesis(hypothesis)
    }

    override fun onError(exception: Exception?) {
        Log.w(TAG, "Vosk listener error: ${exception?.message}")
        _state.value = WakeWordState.ERROR
        _detail.value = "Wake engine error: ${exception?.message ?: "Microphone issue"}"
    }

    override fun onTimeout() {
        // Vosk timed out cleanly; keep listening seamlessly.
    }

    private fun handleFinalizedHypothesis(hypothesisJson: String?) {
        if (hypothesisJson.isNullOrBlank()) return
        val text = try {
            JsonParser.parseString(hypothesisJson)
                .asJsonObject
                .get("text")
                ?.asString
                ?.lowercase()
                ?.trim()
                ?: return
        } catch (_: Exception) {
            return
        }

        if (text.isEmpty()) return

        val matchedPhrase = when {
            text.contains("hey ultron") -> "Hey Ultron"
            text.contains("ok ultron") || text.contains("okay ultron") -> "OK Ultron"
            text == "ultron" || Regex("\\bultron\\b").containsMatchIn(text) -> "Ultron"
            else -> null
        } ?: return

        val now = System.currentTimeMillis()
        if (now - lastTriggerTimeMs < TRIGGER_COOLDOWN_MS) return
        lastTriggerTimeMs = now

        Log.d(TAG, "Finalized wake phrase detected: $matchedPhrase")
        onWakeDetected?.invoke(matchedPhrase)
    }

    companion object {
        private const val TAG = "VoskWakeWordEngine"
        private const val SAMPLE_RATE = 16000.0f
        private const val ASSET_MODEL_NAME = "model-en-us"
        private const val MODEL_DIR_NAME = "vosk_model_en_us"
        private const val TRIGGER_COOLDOWN_MS = 2500L
        private const val DEFAULT_MODEL_URL =
            "https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip"
    }
}
