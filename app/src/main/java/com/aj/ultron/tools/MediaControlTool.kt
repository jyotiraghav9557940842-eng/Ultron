package com.aj.ultron.tools

import android.content.Context
import android.media.AudioManager
import android.os.SystemClock
import android.view.KeyEvent
import com.aj.ultron.data.ToolResult
import kotlin.math.roundToInt

class MediaControlTool(context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun handleMediaAction(action: String): ToolResult {
        val keyCode = when (action.lowercase().trim()) {
            "play" -> KeyEvent.KEYCODE_MEDIA_PLAY
            "pause" -> KeyEvent.KEYCODE_MEDIA_PAUSE
            "resume" -> KeyEvent.KEYCODE_MEDIA_PLAY
            "toggle" -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
            "next", "skip" -> KeyEvent.KEYCODE_MEDIA_NEXT
            "previous", "prev" -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
            "stop" -> KeyEvent.KEYCODE_MEDIA_STOP
            else -> return ToolResult(false, "Unsupported media action: $action")
        }

        return try {
            val eventTime = SystemClock.uptimeMillis()
            val downEvent = KeyEvent(eventTime, eventTime, KeyEvent.ACTION_DOWN, keyCode, 0)
            val upEvent = KeyEvent(eventTime, eventTime + 20, KeyEvent.ACTION_UP, keyCode, 0)
            audioManager.dispatchMediaKeyEvent(downEvent)
            audioManager.dispatchMediaKeyEvent(upEvent)
            ToolResult(true, "Media command executed: ${action.lowercase()}.")
        } catch (e: Exception) {
            ToolResult(false, "Failed to dispatch media control: ${e.message}")
        }
    }

    fun setVolume(stream: String, levelPercent: Int?, direction: String?): ToolResult {
        val streamType = when (stream.lowercase().trim()) {
            "media", "music" -> AudioManager.STREAM_MUSIC
            "ring", "ringer" -> AudioManager.STREAM_RING
            "alarm" -> AudioManager.STREAM_ALARM
            "call", "voice" -> AudioManager.STREAM_VOICE_CALL
            "notification", "notifications" -> AudioManager.STREAM_NOTIFICATION
            else -> AudioManager.STREAM_MUSIC
        }

        return try {
            val max = audioManager.getStreamMaxVolume(streamType).coerceAtLeast(1)

            if (levelPercent != null) {
                val clamped = levelPercent.coerceIn(0, 100)
                val targetIndex = ((clamped / 100f) * max).roundToInt().coerceIn(0, max)
                audioManager.setStreamVolume(streamType, targetIndex, AudioManager.FLAG_SHOW_UI)
                return ToolResult(
                    true,
                    "Set ${stream.lowercase()} volume to $clamped%.",
                    mapOf("stream" to stream, "level_percent" to clamped)
                )
            }

            when (direction?.lowercase()?.trim()) {
                "up" -> {
                    audioManager.adjustStreamVolume(
                        streamType,
                        AudioManager.ADJUST_RAISE,
                        AudioManager.FLAG_SHOW_UI
                    )
                    ToolResult(true, "Increased ${stream.lowercase()} volume.")
                }
                "down" -> {
                    audioManager.adjustStreamVolume(
                        streamType,
                        AudioManager.ADJUST_LOWER,
                        AudioManager.FLAG_SHOW_UI
                    )
                    ToolResult(true, "Decreased ${stream.lowercase()} volume.")
                }
                "mute" -> {
                    audioManager.adjustStreamVolume(
                        streamType,
                        AudioManager.ADJUST_MUTE,
                        AudioManager.FLAG_SHOW_UI
                    )
                    ToolResult(true, "Muted ${stream.lowercase()} volume.")
                }
                "unmute" -> {
                    audioManager.adjustStreamVolume(
                        streamType,
                        AudioManager.ADJUST_UNMUTE,
                        AudioManager.FLAG_SHOW_UI
                    )
                    ToolResult(true, "Unmuted ${stream.lowercase()} volume.")
                }
                else -> {
                    val current = audioManager.getStreamVolume(streamType)
                    val pct = ((current.toFloat() / max) * 100).roundToInt()
                    ToolResult(true, "Current ${stream.lowercase()} volume is $pct%.")
                }
            }
        } catch (e: SecurityException) {
            ToolResult(false, "Do Not Disturb or system policy blocked changing $stream volume.")
        } catch (e: Exception) {
            ToolResult(false, "Failed to change volume: ${e.message}")
        }
    }
}
