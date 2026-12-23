package com.aj.ultron.tools

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.telephony.SmsManager
import com.aj.ultron.data.ToolResult
import com.aj.ultron.permissions.PermissionManager

class CommunicationTool(
    private val context: Context,
    private val permissionManager: PermissionManager
) {

    fun findContacts(query: String): ToolResult {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) {
            return ToolResult(false, "Please provide a contact name to search.")
        }
        if (!permissionManager.hasContactsPermission()) {
            return ToolResult(
                success = false,
                message = "Contacts permission is not granted. Enable it in Phone Control settings."
            )
        }

        val matches = mutableListOf<Map<String, String>>()
        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?"
        val selectionArgs = arrayOf("%$cleaned%")

        return try {
            context.contentResolver.query(
                uri,
                projection,
                selection,
                selectionArgs,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val seen = mutableSetOf<String>()
                while (cursor.moveToNext() && matches.size < 8) {
                    val name = cursor.getString(nameIdx)?.trim().orEmpty()
                    val num = cursor.getString(numIdx)?.trim().orEmpty()
                    val key = "$name|$num"
                    if (name.isNotEmpty() && num.isNotEmpty() && seen.add(key)) {
                        matches.add(mapOf("name" to name, "phone_number" to num))
                    }
                }
            }

            if (matches.isEmpty()) {
                ToolResult(true, "No contacts matched \"$cleaned\".", mapOf("matches" to emptyList<Any>()))
            } else {
                ToolResult(
                    success = true,
                    message = "Found ${matches.size} matching contact(s).",
                    data = mapOf("matches" to matches)
                )
            }
        } catch (e: Exception) {
            ToolResult(false, "Failed to query contacts: ${e.message ?: "Access denied"}")
        }
    }

    /**
     * Executes a phone call ONLY after explicit user confirmation inside the UI.
     */
    fun executeConfirmedCall(phoneNumber: String, displayName: String?): ToolResult {
        val number = phoneNumber.trim()
        if (number.isEmpty()) return ToolResult(false, "Phone number is empty.")

        val targetUri = Uri.parse("tel:${Uri.encode(number)}")
        return if (permissionManager.hasCallPermission()) {
            try {
                val intent = Intent(Intent.ACTION_CALL, targetUri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                val label = displayName?.takeIf { it.isNotBlank() } ?: number
                ToolResult(true, "Calling $label now.")
            } catch (e: Exception) {
                ToolResult(false, "Unable to place call: ${e.message ?: "Call blocked"}")
            }
        } else {
            try {
                val dialIntent = Intent(Intent.ACTION_DIAL, targetUri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(dialIntent)
                ToolResult(
                    true,
                    "Opened dialer with $number (grant Call Phone permission in Phone Control for direct calling)."
                )
            } catch (e: Exception) {
                ToolResult(false, "Unable to open phone dialer: ${e.message}")
            }
        }
    }

    /**
     * Opens messaging app with pre-filled draft without auto-sending.
     */
    fun prepareMessage(recipient: String, message: String, channel: String): ToolResult {
        val body = message.trim()
        if (body.isEmpty()) return ToolResult(false, "Message text is empty.")

        val resolvedNumber = resolveNumberIfContactName(recipient)
        val normalizedChannel = channel.lowercase()

        if (normalizedChannel == "whatsapp") {
            return try {
                val digits = resolvedNumber.filter { it.isDigit() }
                val uri = if (digits.length >= 8) {
                    Uri.parse("https://api.whatsapp.com/send?phone=$digits&text=${Uri.encode(body)}")
                } else {
                    Uri.parse("https://api.whatsapp.com/send?text=${Uri.encode(body)}")
                }
                val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                    setPackage("com.whatsapp")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                ToolResult(true, "Prepared message in WhatsApp. Please review and tap Send yourself.")
            } catch (_: Exception) {
                prepareSmsDraft(resolvedNumber, body)
            }
        }

        return prepareSmsDraft(resolvedNumber, body)
    }

    private fun prepareSmsDraft(phoneNumber: String, body: String): ToolResult {
        return try {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(phoneNumber)}")).apply {
                putExtra("sms_body", body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ToolResult(true, "Prepared SMS draft to $phoneNumber. Review and send when ready.")
        } catch (e: Exception) {
            ToolResult(false, "Could not open messaging app: ${e.message}")
        }
    }

    /**
     * Executes SMS send ONLY after explicit user confirmation inside the UI.
     */
    @Suppress("DEPRECATION")
    fun executeConfirmedSms(phoneNumber: String, message: String, displayName: String?): ToolResult {
        if (!permissionManager.hasSmsPermission()) {
            return ToolResult(
                false,
                "SMS permission not granted. Opening draft instead."
            ).also { prepareSmsDraft(phoneNumber, message) }
        }
        return try {
            val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                SmsManager.getDefault()
            } ?: return ToolResult(false, "SMS service is unavailable on this device.")

            val parts = smsManager.divideMessage(message)
            if (parts.size > 1) {
                smsManager.sendMultipartTextMessage(phoneNumber, null, parts, null, null)
            } else {
                smsManager.sendTextMessage(phoneNumber, null, message, null, null)
            }
            val label = displayName?.takeIf { it.isNotBlank() } ?: phoneNumber
            ToolResult(true, "SMS sent to $label.")
        } catch (e: Exception) {
            ToolResult(false, "Failed to send SMS: ${e.message ?: "Carrier/permission error"}")
        }
    }

    private fun resolveNumberIfContactName(input: String): String {
        val trimmed = input.trim()
        if (trimmed.any { it.isDigit() } && trimmed.count { it.isDigit() } >= 5) {
            return trimmed
        }
        val result = findContacts(trimmed)
        @Suppress("UNCHECKED_CAST")
        val matches = result.data["matches"] as? List<Map<String, String>>
        return matches?.firstOrNull()?.get("phone_number") ?: trimmed
    }
}
