package com.aj.ultron.tools

import android.content.Context
import com.aj.ultron.data.PendingConfirmation
import com.aj.ultron.data.ToolResult
import com.aj.ultron.live.LiveFunctionCall
import com.aj.ultron.permissions.PermissionManager
import com.google.gson.JsonObject
import java.util.UUID

/**
 * Central executor mapping Gemini Live tool calls to real Android APIs.
 * High-risk actions (calls, SMS sending, calendar events) pause and request
 * explicit user confirmation via UI modal before executing.
 */
class PhoneToolExecutor(
    context: Context,
    private val permissionManager: PermissionManager,
    private val onRequestConfirmation: (PendingConfirmation) -> Unit
) {
    private val appLauncher = AppLauncherTool(context)
    private val communication = CommunicationTool(context, permissionManager)
    private val media = MediaControlTool(context)
    private val device = DeviceControlTool(context)
    private val productivity = ProductivityTool(context)

    fun execute(call: LiveFunctionCall): ToolResult {
        val args = call.args
        return when (call.name) {
            "open_app" -> appLauncher.openApp(args.string("app_name"))

            "find_contact" -> communication.findContacts(args.string("query"))

            "initiate_call" -> {
                val number = args.string("phone_number")
                val name = args.optString("contact_name")
                if (number.isBlank()) {
                    ToolResult(false, "Phone number is required to place a call.")
                } else {
                    val label = name?.takeIf { it.isNotBlank() } ?: number
                    onRequestConfirmation(
                        PendingConfirmation(
                            id = UUID.randomUUID().toString(),
                            title = "Confirm Phone Call",
                            detail = "Call $label ($number)?",
                            actionLabel = "Call Now",
                            riskTag = "CALL",
                            onConfirmAction = { communication.executeConfirmedCall(number, name) }
                        )
                    )
                    ToolResult(
                        success = true,
                        message = "Awaiting explicit user confirmation on screen before calling $label ($number)."
                    )
                }
            }

            "prepare_message" -> communication.prepareMessage(
                recipient = args.string("recipient"),
                message = args.string("message"),
                channel = args.optString("channel") ?: "sms"
            )

            "send_sms" -> {
                val number = args.string("phone_number")
                val name = args.optString("contact_name")
                val body = args.string("message")
                if (number.isBlank() || body.isBlank()) {
                    ToolResult(false, "Both phone_number and message are required.")
                } else {
                    val label = name?.takeIf { it.isNotBlank() } ?: number
                    onRequestConfirmation(
                        PendingConfirmation(
                            id = UUID.randomUUID().toString(),
                            title = "Confirm Send SMS",
                            detail = "To: $label ($number)\nMessage: \"$body\"",
                            actionLabel = "Send SMS",
                            riskTag = "MESSAGE",
                            onConfirmAction = { communication.executeConfirmedSms(number, body, name) }
                        )
                    )
                    ToolResult(
                        success = true,
                        message = "Awaiting explicit user confirmation on screen before sending SMS to $label."
                    )
                }
            }

            "media_control" -> media.handleMediaAction(args.string("action"))

            "set_volume" -> media.setVolume(
                stream = args.optString("stream") ?: "media",
                levelPercent = args.optInt("level_percent"),
                direction = args.optString("direction")
            )

            "set_flashlight" -> device.setFlashlight(args.optBoolean("enabled") ?: true)

            "open_device_settings" -> device.openDeviceSettings(args.string("section"))

            "set_alarm" -> productivity.setAlarm(
                hour = args.optInt("hour") ?: -1,
                minute = args.optInt("minute") ?: -1,
                label = args.optString("label")
            )

            "set_timer" -> productivity.setTimer(
                durationSeconds = args.optInt("duration_seconds") ?: 0,
                label = args.optString("label")
            )

            "get_date_time" -> productivity.getDateTime()

            "create_calendar_event" -> {
                val title = args.string("title")
                val startIso = args.string("start_time_iso")
                val duration = args.optInt("duration_minutes") ?: 60
                val desc = args.optString("description")
                val loc = args.optString("location")
                if (title.isBlank() || startIso.isBlank()) {
                    ToolResult(false, "Both title and start_time_iso are required.")
                } else {
                    onRequestConfirmation(
                        PendingConfirmation(
                            id = UUID.randomUUID().toString(),
                            title = "Confirm Calendar Event",
                            detail = "Event: $title\nStart: $startIso ($duration min)${if (!loc.isNullOrBlank()) "\nLocation: $loc" else ""}",
                            actionLabel = "Create Event",
                            riskTag = "CALENDAR",
                            onConfirmAction = {
                                productivity.createCalendarEventConfirmed(title, startIso, duration, desc, loc)
                            }
                        )
                    )
                    ToolResult(
                        success = true,
                        message = "Awaiting explicit user confirmation on screen to create calendar event \"$title\"."
                    )
                }
            }

            "open_website" -> productivity.openWebsite(args.string("url"))

            "web_search" -> productivity.webSearch(args.string("query"))

            "inspect_current_screen" -> {
                val svc = UltronAccessibilityService.instance
                    ?: return ToolResult(
                        false,
                        "Accessibility Phone Control is disabled. Ask the user to enable it in Settings -> Phone Control."
                    )
                svc.inspectScreen()
            }

            "accessibility_action" -> {
                val svc = UltronAccessibilityService.instance
                    ?: return ToolResult(
                        false,
                        "Accessibility Phone Control is disabled. Ask the user to enable it in Settings -> Phone Control."
                    )
                svc.performSafeAction(
                    action = args.string("action"),
                    targetText = args.optString("target_text"),
                    inputValue = args.optString("input_value")
                )
            }

            else -> ToolResult(false, "Unknown tool requested: ${call.name}")
        }
    }

    private fun JsonObject.string(key: String): String =
        if (has(key) && !get(key).isJsonNull) get(key).asString else ""

    private fun JsonObject.optString(key: String): String? =
        if (has(key) && !get(key).isJsonNull) get(key).asString else null

    private fun JsonObject.optInt(key: String): Int? =
        if (has(key) && !get(key).isJsonNull) try { get(key).asInt } catch (_: Exception) { null } else null

    private fun JsonObject.optBoolean(key: String): Boolean? =
        if (has(key) && !get(key).isJsonNull) try { get(key).asBoolean } catch (_: Exception) { null } else null
}
