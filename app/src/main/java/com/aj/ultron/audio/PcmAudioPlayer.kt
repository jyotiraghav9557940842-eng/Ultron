package com.aj.ultron.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.audiofx.LoudnessEnhancer
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Low-latency streaming player for 24 kHz mono 16-bit PCM responses from Gemini Live.
 *
 * Uses USAGE_MEDIA + CONTENT_TYPE_SPEECH so output plays loudly through the media speaker
 * instead of being compressed down to the quiet voice-call stream.
 * Applies configurable software gain (50%–250%, default 180%) with a soft-knee limiter
 * to prevent clipping, plus an optional LoudnessEnhancer with safe fallback.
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
    @Volatile
    private var loudnessEnhancer: LoudnessEnhancer? = null
    @Volatile
    private var gainFactor: Float = DEFAULT_GAIN_FACTOR

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private val _spectrumBands = MutableStateFlow(List(BAND_COUNT) { 0f })
    val spectrumBands: StateFlow<List<Float>> = _spectrumBands.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    fun setVolumeGainPercent(percent: Int) {
        val clamped = percent.coerceIn(MIN_VOLUME_PERCENT, MAX_VOLUME_PERCENT)
        gainFactor = clamped / 100f
        updateLoudnessEnhancerGain()
    }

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
                        .setUsage(AudioAttributes.USAGE_MEDIA)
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
        attachLoudnessEnhancerSafely(track.audioSessionId)
        isRunning.set(true)
        isInterrupting.set(false)
        track.play()

        playbackThread = Thread({
            var idleCount = 0
            var boostBuffer = ByteArray(0)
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

                    if (boostBuffer.size < chunk.size) {
                        boostBuffer = ByteArray(chunk.size)
                    }
                    val writeBytes = applyGainWithLimiter(chunk, boostBuffer, gainFactor)

                    val currentTrack = audioTrack ?: break
                    if (currentTrack.playState != AudioTrack.PLAYSTATE_PLAYING) {
                        currentTrack.play()
                    }
                    var offset = 0
                    while (offset < writeBytes && isRunning.get() && !isInterrupting.get()) {
                        val written = currentTrack.write(boostBuffer, offset, writeBytes - offset)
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

        releaseLoudnessEnhancerSafely()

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

    /**
     * Applies software gain to 16-bit little-endian mono PCM with a smooth soft-knee
     * tanh limiter above the knee threshold so boosted speech never harshly clips.
     */
    private fun applyGainWithLimiter(src: ByteArray, dst: ByteArray, gain: Float): Int {
        val sampleCount = src.size / 2
        val byteLen = sampleCount * 2
        for (i in 0 until sampleCount) {
            val lo = src[i * 2].toInt() and 0xFF
            val hi = src[i * 2 + 1].toInt()
            val sample = ((hi shl 8) or lo).toShort().toFloat()
            val boosted = sample * gain

            val limited = when {
                boosted > LIMITER_KNEE -> {
                    val excess = (boosted - LIMITER_KNEE) / LIMITER_HEADROOM
                    LIMITER_KNEE + LIMITER_HEADROOM * tanh(excess.toDouble()).toFloat()
                }
                boosted < -LIMITER_KNEE -> {
                    val excess = (-boosted - LIMITER_KNEE) / LIMITER_HEADROOM
                    -(LIMITER_KNEE + LIMITER_HEADROOM * tanh(excess.toDouble()).toFloat())
                }
                else -> boosted
            }

            val outSample = limited.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            dst[i * 2] = (outSample and 0xFF).toByte()
            dst[i * 2 + 1] = ((outSample shr 8) and 0xFF).toByte()
        }
        return byteLen
    }

    private fun attachLoudnessEnhancerSafely(audioSessionId: Int) {
        releaseLoudnessEnhancerSafely()
        try {
            if (audioSessionId <= 0) return
            val enhancer = LoudnessEnhancer(audioSessionId)
            val gainMb = computeEnhancerGainMb(gainFactor)
            enhancer.setTargetGain(gainMb)
            enhancer.enabled = gainMb > 0
            loudnessEnhancer = enhancer
        } catch (t: Throwable) {
            Log.w(TAG, "LoudnessEnhancer unavailable, continuing with software gain: ${t.javaClass.simpleName}")
            loudnessEnhancer = null
        }
    }

    private fun updateLoudnessEnhancerGain() {
        val enhancer = loudnessEnhancer ?: return
        try {
            val gainMb = computeEnhancerGainMb(gainFactor)
            enhancer.setTargetGain(gainMb)
            enhancer.enabled = gainMb > 0
        } catch (t: Throwable) {
            Log.w(TAG, "Failed updating LoudnessEnhancer: ${t.javaClass.simpleName}")
        }
    }

    private fun releaseLoudnessEnhancerSafely() {
        val enhancer = loudnessEnhancer
        loudnessEnhancer = null
        if (enhancer != null) {
            try {
                enhancer.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun computeEnhancerGainMb(gain: Float): Int {
        // Only engage hardware loudness boost above 100%, gently scaled up to +750 mB (+7.5 dB).
        return ((gain - 1f) * 500f).roundToInt().coerceIn(0, MAX_ENHANCER_GAIN_MB)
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
                val sample = ((hi shl 8) or lo).toShort().toInt()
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
        const val MIN_VOLUME_PERCENT = 50
        const val MAX_VOLUME_PERCENT = 250
        const val DEFAULT_VOLUME_PERCENT = 180
        private const val DEFAULT_GAIN_FACTOR = DEFAULT_VOLUME_PERCENT / 100f
        private const val LIMITER_KNEE = 24576f
        private const val LIMITER_HEADROOM = 8191f
        private const val MAX_ENHANCER_GAIN_MB = 750
        private const val BAND_COUNT = 32
    }
}
