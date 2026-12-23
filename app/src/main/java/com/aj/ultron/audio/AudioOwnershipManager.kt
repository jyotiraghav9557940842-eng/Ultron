package com.aj.ultron.audio

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class MicOwner {
    NONE,
    WAKE_WORD,
    LIVE_CONVERSATION
}

/**
 * Guarantees that only ONE component owns Android's microphone hardware at any instant.
 * Prevents conflicts between offline Vosk wake word listening and Gemini Live 16kHz PCM capture.
 */
class AudioOwnershipManager {

    private val mutex = Mutex()
    private val _currentOwner = MutableStateFlow(MicOwner.NONE)
    val currentOwner: StateFlow<MicOwner> = _currentOwner.asStateFlow()

    suspend fun acquire(owner: MicOwner, onReleasePrevious: (suspend (MicOwner) -> Unit)? = null): Boolean {
        return mutex.withLock {
            val prev = _currentOwner.value
            if (prev == owner) return@withLock true
            if (prev != MicOwner.NONE && onReleasePrevious != null) {
                onReleasePrevious(prev)
            }
            _currentOwner.value = owner
            true
        }
    }

    suspend fun release(owner: MicOwner) {
        mutex.withLock {
            if (_currentOwner.value == owner) {
                _currentOwner.value = MicOwner.NONE
            }
        }
    }

    fun isOwnedBy(owner: MicOwner): Boolean = _currentOwner.value == owner
}
