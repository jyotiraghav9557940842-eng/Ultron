package com.aj.ultron.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Streams 16 kHz mono 16-bit PCM microphone audio with echo cancellation & live visualizer metrics.
 */
class PcmAudioRecorder {

    private var audioRecord: AudioRecord? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var gainControl: AutomaticGainControl? = null
    private var recordingJob: Job? = null

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private val _spectrumBands = MutableStateFlow(List(BAND_COUNT) { 0f })
    val spectrumBands: StateFlow<List<Float>> = _spectrumBands.asStateFlow()

    @Volatile
    private var muted = false

    val isRecording: Boolean get() = recordingJob?.isActive == true

    fun setMuted(isMuted: Boolean) {
        muted = isMuted
        if (isMuted) {
            _amplitude.value = 0f
            _spectrumBands.value = List(BAND_COUNT) { 0f }
        }
    }

    @SuppressLint("MissingPermission")
    fun start(
        scope: CoroutineScope,
        onAudioChunk: (ByteArray) -> Unit,
        onError: (String) -> Unit
    ): Boolean {
        stop()

        val minBuf = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)
        if (minBuf <= 0) {
            onError("Microphone hardware returned invalid buffer size for 16 kHz PCM.")
            return false
        }

        val bufferSize = maxOf(minBuf * 2, CHUNK_BYTES * 4)

        val record = try {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                SAMPLE_RATE,
                CHANNEL_CONFIG,
                AUDIO_FORMAT,
                bufferSize
            )
        } catch (e: Exception) {
            Log.e(TAG, "AudioRecord creation failed: ${e.javaClass.simpleName}")
            onError("Unable to open microphone. Check microphone permission.")
            return false
        }

        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            onError("Microphone failed to initialize. Another app may be using it.")
            return false
        }

        audioRecord = record
        attachAudioEffects(record.audioSessionId)

        try {
            record.startRecording()
        } catch (e: Exception) {
            stop()
            onError("Microphone could not start recording: ${e.message ?: "Hardware busy"}")
            return false
        }

        recordingJob = scope.launch(Dispatchers.IO) {
            val readBuffer = ByteArray(CHUNK_BYTES)
            try {
                while (isActive) {
                    val bytesRead = record.read(readBuffer, 0, readBuffer.size)
                    if (bytesRead > 0) {
                        if (!muted) {
                            val chunk = readBuffer.copyOf(bytesRead)
                            computeVisualizerMetrics(chunk, bytesRead)
                            onAudioChunk(chunk)
                        }
                    } else if (bytesRead == AudioRecord.ERROR_INVALID_OPERATION ||
                        bytesRead == AudioRecord.ERROR_BAD_VALUE
                    ) {
                        onError("Microphone stream interrupted.")
                        break
                    }
                }
            } catch (e: Exception) {
                if (isActive) {
                    Log.w(TAG, "Recorder loop ended: ${e.javaClass.simpleName}")
                    onError("Audio capture error occurred.")
                }
            } finally {
                _amplitude.value = 0f
                _spectrumBands.value = List(BAND_COUNT) { 0f }
            }
        }
        return true
    }

    fun stop() {
        recordingJob?.cancel()
        recordingJob = null

        releaseAudioEffects()

        val record = audioRecord
        audioRecord = null
        if (record != null) {
            try {
                if (record.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    record.stop()
                }
            } catch (_: Exception) {
            }
            try {
                record.release()
            } catch (_: Exception) {
            }
        }

        _amplitude.value = 0f
        _spectrumBands.value = List(BAND_COUNT) { 0f }
    }

    private fun attachAudioEffects(sessionId: Int) {
        try {
            if (AcousticEchoCanceler.isAvailable()) {
                echoCanceler = AcousticEchoCanceler.create(sessionId)?.apply { enabled = true }
            }
            if (NoiseSuppressor.isAvailable()) {
                noiseSuppressor = NoiseSuppressor.create(sessionId)?.apply { enabled = true }
            }
            if (AutomaticGainControl.isAvailable()) {
                gainControl = AutomaticGainControl.create(sessionId)?.apply { enabled = true }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Optional audio effects unavailable: ${e.javaClass.simpleName}")
        }
    }

    private fun releaseAudioEffects() {
        try { echoCanceler?.release() } catch (_: Exception) {}
        try { noiseSuppressor?.release() } catch (_: Exception) {}
        try { gainControl?.release() } catch (_: Exception) {}
        echoCanceler = null
        noiseSuppressor = null
        gainControl = null
    }

    private fun computeVisualizerMetrics(pcm: ByteArray, length: Int) {
        val sampleCount = length / 2
        if (sampleCount <= 0) return

        var sumSq = 0.0
        val bands = MutableList(BAND_COUNT) { 0f }
        val step = maxOf(1, sampleCount / BAND_COUNT)

        for (b in 0 until BAND_COUNT) {
            var bandSum = 0f
            var count = 0
            val start = b * step
            val end = min(sampleCount, start + step)
            for (i in start until end) {
                val lo = pcm[i * 2].toInt() and 0xFF
                val hi = pcm[i * 2 + 1].toInt()
                val sample = (hi shl 8) or lo
                val norm = abs(sample) / 32768f
                bandSum += norm
                sumSq += (norm * norm)
                count++
            }
            val avg = if (count > 0) bandSum / count else 0f
            bands[b] = (avg * 3.8f).coerceIn(0f, 1f)
        }

        val rms = sqrt(sumSq / sampleCount).toFloat()
        _amplitude.value = (rms * 4.2f).coerceIn(0f, 1f)
        _spectrumBands.value = bands
    }

    companion object {
        private const val TAG = "PcmAudioRecorder"
        const val SAMPLE_RATE = 16000
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
        // ~100ms chunks at 16 kHz, 16-bit mono = 3200 bytes
        private const val CHUNK_BYTES = 3200
        private const val BAND_COUNT = 32
    }
}
