package com.aj.ultron.tools

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.CalendarContract
import com.aj.ultron.data.ToolResult
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class ProductivityTool(private val context: Context) {

    fun setAlarm(hour: Int, minute: Int, label: String?): ToolResult {
        if (hour !in 0..23 || minute !in 0..59) {
            return ToolResult(false, "Invalid alarm time: $hour:$minute. Hour must be 0-23, minute 0-59.")
        }
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour)
                putExtra(AlarmClock.EXTRA_MINUTES, minute)
                putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                if (!label.isNullOrBlank()) {
                    putExtra(AlarmClock.EXTRA_MESSAGE, label.trim())
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            val formatted = String.format(Locale.US, "%02d:%02d", hour, minute)
            ToolResult(true, "Alarm set for $formatted${if (!label.isNullOrBlank()) " ($label)" else ""}.")
        } catch (e: Exception) {
            ToolResult(false, "Could not set alarm: ${e.message ?: "Clock app unavailable"}")
        }
    }

    fun setTimer(durationSeconds: Int, label: String?): ToolResult {
        if (durationSeconds <= 0) {
            return ToolResult(false, "Timer duration must be greater than 0 seconds.")
        }
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(AlarmClock.EXTRA_LENGTH, durationSeconds)
                putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                if (!label.isNullOrBlank()) {
                    putExtra(AlarmClock.EXTRA_MESSAGE, label.trim())
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            val readable = if (durationSeconds >= 60) {
                val mins = durationSeconds / 60
                val secs = durationSeconds % 60
                if (secs > 0) "${mins}m ${secs}s" else "${mins} minute(s)"
            } else {
                "$durationSeconds second(s)"
            }
            ToolResult(true, "Timer started for $readable.")
        } catch (e: Exception) {
            ToolResult(false, "Could not start timer: ${e.message ?: "Clock app unavailable"}")
        }
    }

    fun getDateTime(): ToolResult {
        val now = Date()
        val tz = TimeZone.getDefault()
        val dateStr = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(now)
        val timeStr = SimpleDateFormat("hh:mm:ss a", Locale.getDefault()).format(now)
        return ToolResult(
            true,
            "It is $timeStr on $dateStr (${tz.id}).",
            mapOf("date" to dateStr, "time" to timeStr, "timezone" to tz.id)
        )
    }

    fun createCalendarEventConfirmed(
        title: String,
        startTimeIso: String,
        durationMinutes: Int,
        description: String?,
        location: String?
    ): ToolResult {
        val startMillis = parseIsoLocalMillis(startTimeIso)
            ?: return ToolResult(
                false,
                "Could not parse event start time \"$startTimeIso\". Use format YYYY-MM-DDTHH:MM."
            )
        val endMillis = startMillis + (durationMinutes.coerceAtLeast(5) * 60_000L)

        return try {
            val intent = Intent(Intent.ACTION_INSERT).apply {
                data = CalendarContract.Events.CONTENT_URI
                putExtra(CalendarContract.Events.TITLE, title.trim())
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
                if (!description.isNullOrBlank()) {
                    putExtra(CalendarContract.Events.DESCRIPTION, description.trim())
                }
                if (!location.isNullOrBlank()) {
                    putExtra(CalendarContract.Events.EVENT_LOCATION, location.trim())
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ToolResult(true, "Opened Calendar to save \"$title\".")
        } catch (e: Exception) {
            ToolResult(false, "Could not open Calendar app: ${e.message}")
        }
    }

    fun openWebsite(url: String): ToolResult {
        val cleaned = url.trim()
        if (cleaned.isEmpty()) return ToolResult(false, "URL cannot be empty.")
        val normalized = if (cleaned.startsWith("http://") || cleaned.startsWith("https://")) {
            cleaned
        } else {
            "https://$cleaned"
        }
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ToolResult(true, "Opened $normalized.")
        } catch (e: Exception) {
            ToolResult(false, "Failed to open website: ${e.message}")
        }
    }

    fun webSearch(query: String): ToolResult {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return ToolResult(false, "Search query cannot be empty.")
        return try {
            val uri = Uri.parse("https://www.google.com/search?q=${Uri.encode(cleaned)}")
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ToolResult(true, "Searching the web for \"$cleaned\".")
        } catch (e: Exception) {
            ToolResult(false, "Failed to launch web search: ${e.message}")
        }
    }

    private fun parseIsoLocalMillis(raw: String): Long? {
        val formats = listOf(
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd'T'HH:mm",
            "yyyy-MM-dd HH:mm"
        )
        for (pattern in formats) {
            try {
                val parser = SimpleDateFormat(pattern, Locale.US)
                parser.isLenient = false
                val parsed = parser.parse(raw.trim())
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return null
    }
}
