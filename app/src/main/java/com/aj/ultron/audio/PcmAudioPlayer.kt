package com.aj.ultron.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Low-latency streaming player for 24 kHz mono 16-bit PCM responses from Gemini Live.
 * Supports instantaneous barge-in interruption and exposes real-time playback waveform metrics.
 */
class PcmAudioPlayer(
    private val sampleRateHz: Int = DEFAULT_SAMPLE_RATE
) {
    private val queue = LinkedBlockingQueue<ByteArray>(256)
    private val isRunning = AtomicBoolean(false)
    private val isInterrupting = AtomicBoolean(false)
    private var playbackThread: Thread? = null
    @Volatile
    private var audioTrack: AudioTrack? = null

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private val _spectrumBands = MutableStateFlow(List(BAND_COUNT) { 0f })
    val spectrumBands: StateFlow<List<Float>> = _spectrumBands.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    fun start(onError: ((String) -> Unit)? = null): Boolean {
        if (isRunning.get()) return true

        val minBuffer = AudioTrack.getMinBufferSize(
            sampleRateHz,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuffer <= 0) {
            onError?.invoke("Audio output does not support $sampleRateHz Hz PCM.")
            return false
        }

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRateHz)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBuffer * 3, 9600))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (e: Exception) {
            Log.e(TAG, "AudioTrack creation failed: ${e.javaClass.simpleName}")
            onError?.invoke("Audio playback engine failed to initialize.")
            return false
        }

        if (track.state != AudioTrack.STATE_INITIALIZED) {
            track.release()
            onError?.invoke("Speaker output unavailable.")
            return false
        }

        audioTrack = track
        isRunning.set(true)
        isInterrupting.set(false)
        track.play()

        playbackThread = Thread({
            var idleCount = 0
            try {
                while (isRunning.get()) {
                    val chunk = queue.poll(60, TimeUnit.MILLISECONDS)
                    if (chunk == null) {
                        idleCount++
                        if (idleCount >= 4) {
                            _isPlaying.value = false
                            _amplitude.value = 0f
                            _spectrumBands.value = List(BAND_COUNT) { 0f }
                        }
                        continue
                    }

                    idleCount = 0
                    if (isInterrupting.get()) continue

                    _isPlaying.value = true
                    computeVisualizerMetrics(chunk)

                    val currentTrack = audioTrack ?: break
                    if (currentTrack.playState != AudioTrack.PLAYSTATE_PLAYING) {
                        currentTrack.play()
                    }
                    var offset = 0
                    while (offset < chunk.size && isRunning.get() && !isInterrupting.get()) {
                        val written = currentTrack.write(chunk, offset, chunk.size - offset)
                        if (written <= 0) {
                            Log.w(TAG, "AudioTrack write error code=$written")
                            break
                        }
                        offset += written
                    }
                }
            } catch (_: InterruptedException) {
                // Clean thread exit
            } catch (e: Exception) {
                Log.w(TAG, "Playback error: ${e.javaClass.simpleName}")
                onError?.invoke("Audio playback interrupted.")
            } finally {
                _isPlaying.value = false
                _amplitude.value = 0f
                _spectrumBands.value = List(BAND_COUNT) { 0f }
            }
        }, "UltronPcmPlayer").apply {
            isDaemon = true
            start()
        }

        return true
    }

    fun enqueue(pcmBytes: ByteArray) {
        if (!isRunning.get() || pcmBytes.isEmpty()) return
        isInterrupting.set(false)
        if (!queue.offer(pcmBytes)) {
            queue.poll()
            queue.offer(pcmBytes)
        }
    }

    /**
     * Immediately halts current AI speech on user barge-in while keeping the track ready.
     */
    fun interrupt() {
        isInterrupting.set(true)
        queue.clear()
        val track = audioTrack
        if (track != null) {
            try {
                track.pause()
                track.flush()
                track.play()
            } catch (_: Exception) {
            }
        }
        _isPlaying.value = false
        _amplitude.value = 0f
        _spectrumBands.value = List(BAND_COUNT) { 0f }
    }

    fun stop() {
        isRunning.set(false)
        isInterrupting.set(true)
        queue.clear()
        playbackThread?.interrupt()
        playbackThread = null

        val track = audioTrack
        audioTrack = null
        if (track != null) {
            try {
                track.pause()
                track.flush()
                track.stop()
            } catch (_: Exception) {
            }
            try {
                track.release()
            } catch (_: Exception) {
            }
        }
        _isPlaying.value = false
        _amplitude.value = 0f
        _spectrumBands.value = List(BAND_COUNT) { 0f }
    }

    private fun computeVisualizerMetrics(pcm: ByteArray) {
        val sampleCount = pcm.size / 2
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
            bands[b] = (avg * 3.5f).coerceIn(0f, 1f)
        }

        val rms = sqrt(sumSq / sampleCount).toFloat()
        _amplitude.value = (rms * 3.6f).coerceIn(0f, 1f)
        _spectrumBands.value = bands
    }

    companion object {
        private const val TAG = "PcmAudioPlayer"
        const val DEFAULT_SAMPLE_RATE = 24000
        private const val BAND_COUNT = 32
    }
}
