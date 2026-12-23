package com.aj.ultron.ai

import com.google.gson.JsonArray
import com.google.gson.JsonObject

/**
 * Gemini Live BidiGenerateContent function declarations for real Android device actions.
 */
object UltronToolDefinitions {

    fun buildToolsArray(): JsonArray {
        val declarations = JsonArray().apply {
            add(
                function(
                    name = "open_app",
                    description = "Launch an installed Android application by common name or package name (e.g., YouTube, Instagram, Chrome, Settings, WhatsApp, Camera, Maps, Spotify).",
                    properties = mapOf(
                        "app_name" to prop("string", "Display name or package name of the app to open.")
                    ),
                    required = listOf("app_name")
                )
            )
            add(
                function(
                    name = "find_contact",
                    description = "Search the user's contacts by name to retrieve matching names and phone numbers.",
                    properties = mapOf(
                        "query" to prop("string", "Name or partial name of the contact to search.")
                    ),
                    required = listOf("query")
                )
            )
            add(
                function(
                    name = "initiate_call",
                    description = "Initiate a phone call. Always triggers explicit user confirmation inside the app before dialing directly.",
                    properties = mapOf(
                        "contact_name" to prop("string", "Optional contact name for display."),
                        "phone_number" to prop("string", "Phone number to call.")
                    ),
                    required = listOf("phone_number")
                )
            )
            add(
                function(
                    name = "prepare_message",
                    description = "Prepare an SMS or WhatsApp message draft and open the messaging app without auto-sending.",
                    properties = mapOf(
                        "recipient" to prop("string", "Phone number or contact name."),
                        "message" to prop("string", "Message body text."),
                        "channel" to prop("string", "Messaging app channel: 'sms' or 'whatsapp'.", listOf("sms", "whatsapp"))
                    ),
                    required = listOf("recipient", "message")
                )
            )
            add(
                function(
                    name = "send_sms",
                    description = "Send an SMS message. Always requires explicit user confirmation inside AJ ULTRON before sending.",
                    properties = mapOf(
                        "phone_number" to prop("string", "Destination phone number."),
                        "contact_name" to prop("string", "Optional recipient name for display."),
                        "message" to prop("string", "Text message body.")
                    ),
                    required = listOf("phone_number", "message")
                )
            )
            add(
                function(
                    name = "media_control",
                    description = "Control currently playing media playback.",
                    properties = mapOf(
                        "action" to prop(
                            "string",
                            "Media action to execute.",
                            listOf("play", "pause", "resume", "toggle", "next", "previous", "stop")
                        )
                    ),
                    required = listOf("action")
                )
            )
            add(
                function(
                    name = "set_volume",
                    description = "Adjust or set Android audio stream volume.",
                    properties = mapOf(
                        "stream" to prop("string", "Audio stream type.", listOf("media", "ring", "alarm", "call", "notification")),
                        "level_percent" to prop("integer", "Target volume percentage from 0 to 100."),
                        "direction" to prop("string", "Relative adjustment if level_percent is omitted.", listOf("up", "down", "mute", "unmute"))
                    ),
                    required = listOf("stream")
                )
            )
            add(
                function(
                    name = "set_flashlight",
                    description = "Turn the device camera flashlight torch on or off.",
                    properties = mapOf(
                        "enabled" to prop("boolean", "True to turn flashlight ON, false to turn OFF.")
                    ),
                    required = listOf("enabled")
                )
            )
            add(
                function(
                    name = "open_device_settings",
                    description = "Open a specific Android system settings screen.",
                    properties = mapOf(
                        "section" to prop(
                            "string",
                            "System settings panel to open.",
                            listOf("wifi", "bluetooth", "display", "notifications", "sound", "battery", "main", "apps", "accessibility")
                        )
                    ),
                    required = listOf("section")
                )
            )
            add(
                function(
                    name = "set_alarm",
                    description = "Create an alarm in the device Clock app.",
                    properties = mapOf(
                        "hour" to prop("integer", "Hour in 24-hour format (0 to 23)."),
                        "minute" to prop("integer", "Minute (0 to 59)."),
                        "label" to prop("string", "Optional alarm message or label.")
                    ),
                    required = listOf("hour", "minute")
                )
            )
            add(
                function(
                    name = "set_timer",
                    description = "Start a countdown timer in the device Clock app.",
                    properties = mapOf(
                        "duration_seconds" to prop("integer", "Duration in seconds."),
                        "label" to prop("string", "Optional timer label.")
                    ),
                    required = listOf("duration_seconds")
                )
            )
            add(
                function(
                    name = "get_date_time",
                    description = "Get the current local date, day of week, time, and timezone from the Android device.",
                    properties = emptyMap(),
                    required = emptyList()
                )
            )
            add(
                function(
                    name = "create_calendar_event",
                    description = "Create a calendar event. Always requires explicit user confirmation inside AJ ULTRON.",
                    properties = mapOf(
                        "title" to prop("string", "Event title."),
                        "description" to prop("string", "Optional event description."),
                        "location" to prop("string", "Optional event location."),
                        "start_time_iso" to prop("string", "Start time in ISO-8601 local format e.g. 2026-12-24T15:30"),
                        "duration_minutes" to prop("integer", "Duration in minutes (default 60).")
                    ),
                    required = listOf("title", "start_time_iso")
                )
            )
            add(
                function(
                    name = "open_website",
                    description = "Open an HTTPS website URL in the default browser.",
                    properties = mapOf(
                        "url" to prop("string", "URL to open (e.g., https://example.com).")
                    ),
                    required = listOf("url")
                )
            )
            add(
                function(
                    name = "web_search",
                    description = "Perform a web search in the default browser.",
                    properties = mapOf(
                        "query" to prop("string", "Search query text.")
                    ),
                    required = listOf("query")
                )
            )
            add(
                function(
                    name = "inspect_current_screen",
                    description = "Read a safe structured summary of visible elements on the current screen using AccessibilityService. Blocked for banking, payment, wallet, authenticator, and password apps.",
                    properties = emptyMap(),
                    required = emptyList()
                )
            )
            add(
                function(
                    name = "accessibility_action",
                    description = "Perform ONE safe AccessibilityService UI action after inspecting the screen (global navigation, scroll, click by text, or safe non-sensitive text input).",
                    properties = mapOf(
                        "action" to prop(
                            "string",
                            "Single accessibility action.",
                            listOf("back", "home", "recents", "notifications", "quick_settings", "scroll_down", "scroll_up", "click_text", "input_text")
                        ),
                        "target_text" to prop("string", "Visible label/text of the button or field for click_text."),
                        "input_value" to prop("string", "Non-sensitive text to type for input_text (never passwords/PINs/CVVs).")
                    ),
                    required = listOf("action")
                )
            )
        }

        val toolObj = JsonObject().apply {
            add("functionDeclarations", declarations)
        }
        return JsonArray().apply { add(toolObj) }
    }

    private fun function(
        name: String,
        description: String,
        properties: Map<String, JsonObject>,
        required: List<String>
    ): JsonObject {
        val propsObj = JsonObject()
        properties.forEach { (k, v) -> propsObj.add(k, v) }

        val params = JsonObject().apply {
            addProperty("type", "OBJECT")
            add("properties", propsObj)
            if (required.isNotEmpty()) {
                val reqArr = JsonArray()
                required.forEach { reqArr.add(it) }
                add("required", reqArr)
            }
        }

        return JsonObject().apply {
            addProperty("name", name)
            addProperty("description", description)
            add("parameters", params)
        }
    }

    private fun prop(
        type: String,
        description: String,
        enumValues: List<String>? = null
    ): JsonObject {
        return JsonObject().apply {
            addProperty("type", type.uppercase())
            addProperty("description", description)
            if (!enumValues.isNullOrEmpty()) {
                val arr = JsonArray()
                enumValues.forEach { arr.add(it) }
                add("enum", arr)
            }
        }
    }
}
