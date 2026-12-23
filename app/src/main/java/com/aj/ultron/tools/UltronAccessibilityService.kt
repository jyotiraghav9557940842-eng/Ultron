package com.aj.ultron.tools

import android.accessibilityservice.AccessibilityService
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.aj.ultron.ai.SensitiveAppGuard
import com.aj.ultron.data.ToolResult

/**
 * Safe Android AccessibilityService used strictly when screen interaction is explicitly requested.
 *
 * Security invariants:
 * - Blocks banking, payment, UPI, wallet, authenticator, and password-manager apps completely.
 * - Never reads or types into password fields (isPassword == true).
 * - Never enters card numbers, PINs, CVVs, or OTPs.
 * - Never silently enables itself or bypasses Android security checks.
 */
class UltronAccessibilityService : AccessibilityService() {

    @Volatile
    var currentPackageName: String = ""
        private set

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString()
        if (!pkg.isNullOrBlank()) {
            currentPackageName = pkg
        }
    }

    override fun onInterrupt() {
        // Nothing persistent to cancel
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    fun inspectScreen(): ToolResult {
        val root = rootInActiveWindow
            ?: return ToolResult(false, "No active window is available to inspect.")

        val pkg = root.packageName?.toString().orEmpty()
        if (SensitiveAppGuard.isBlockedPackage(pkg)) {
            return ToolResult(
                false,
                "Blocked for your security: AJ ULTRON never inspects banking, payment, wallet, authenticator, or password-manager apps."
            )
        }

        val items = mutableListOf<String>()
        collectSafeNodes(root, items, maxItems = 45)
        val summary = if (items.isEmpty()) {
            "Active app ($pkg) has no readable non-sensitive controls."
        } else {
            "Active app: $pkg\nVisible controls (untrusted screen data):\n- " + items.joinToString("\n- ")
        }
        return ToolResult(
            true,
            summary,
            mapOf("package" to pkg, "elements_count" to items.size)
        )
    }

    fun performSafeAction(
        action: String,
        targetText: String?,
        inputValue: String?
    ): ToolResult {
        val normalized = action.lowercase().trim()

        // Global navigation actions are safe everywhere
        val globalId = when (normalized) {
            "back" -> GLOBAL_ACTION_BACK
            "home" -> GLOBAL_ACTION_HOME
            "recents" -> GLOBAL_ACTION_RECENTS
            "notifications" -> GLOBAL_ACTION_NOTIFICATIONS
            "quick_settings" -> GLOBAL_ACTION_QUICK_SETTINGS
            else -> null
        }
        if (globalId != null) {
            val ok = performGlobalAction(globalId)
            return ToolResult(
                ok,
                if (ok) "Performed $normalized navigation." else "System declined $normalized action."
            )
        }

        val root = rootInActiveWindow
            ?: return ToolResult(false, "No active window available for accessibility action.")

        val pkg = root.packageName?.toString().orEmpty()
        if (SensitiveAppGuard.isBlockedPackage(pkg)) {
            return ToolResult(
                false,
                "Blocked for your security: AJ ULTRON never interacts with banking, payment, wallet, authenticator, or password apps."
            )
        }

        return when (normalized) {
            "scroll_down" -> {
                val scrollable = findFirstScrollable(root)
                    ?: return ToolResult(false, "No scrollable container found on screen.")
                val ok = scrollable.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
                ToolResult(ok, if (ok) "Scrolled down." else "Could not scroll further down.")
            }
            "scroll_up" -> {
                val scrollable = findFirstScrollable(root)
                    ?: return ToolResult(false, "No scrollable container found on screen.")
                val ok = scrollable.performAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)
                ToolResult(ok, if (ok) "Scrolled up." else "Could not scroll further up.")
            }
            "click_text" -> {
                val query = targetText?.trim().orEmpty()
                if (query.isEmpty()) return ToolResult(false, "Target text is required for click_text.")
                val node = findNodeByText(root, query)
                    ?: return ToolResult(false, "Could not find visible item labeled \"$query\".")
                if (node.isPassword) {
                    return ToolResult(false, "Blocked: password fields are protected.")
                }
                val clickable = findClickableParent(node)
                    ?: return ToolResult(false, "Found \"$query\", but it is not clickable.")
                val ok = clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                ToolResult(ok, if (ok) "Tapped \"$query\"." else "Tap action failed on \"$query\".")
            }
            "input_text" -> {
                val value = inputValue.orEmpty()
                if (value.isBlank()) return ToolResult(false, "Input text value cannot be empty.")
                val targetNode = if (!targetText.isNullOrBlank()) {
                    findNodeByText(root, targetText.trim())
                } else {
                    root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
                } ?: return ToolResult(false, "No focused editable text field found.")

                val label = targetNode.hintText?.toString()
                    ?: targetNode.contentDescription?.toString()
                    ?: targetText

                if (targetNode.isPassword ||
                    SensitiveAppGuard.isSensitiveFieldLabel(label) ||
                    SensitiveAppGuard.isSensitiveTextValue(value, label)
                ) {
                    return ToolResult(
                        false,
                        "Blocked for your security: AJ ULTRON never enters passwords, PINs, OTPs, CVVs, card numbers, or IDs."
                    )
                }

                if (!targetNode.isEditable) {
                    return ToolResult(false, "Target element is not an editable text field.")
                }

                val args = Bundle().apply {
                    putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, value)
                }
                val ok = targetNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
                ToolResult(ok, if (ok) "Entered text into field." else "Failed to enter text.")
            }
            else -> ToolResult(false, "Unsupported accessibility action: $action")
        }
    }

    private fun collectSafeNodes(
        node: AccessibilityNodeInfo?,
        out: MutableList<String>,
        maxItems: Int
    ) {
        if (node == null || out.size >= maxItems) return
        if (!node.isPassword) {
            val text = node.text?.toString()?.trim()
            val desc = node.contentDescription?.toString()?.trim()
            val display = text?.takeIf { it.isNotEmpty() } ?: desc?.takeIf { it.isNotEmpty() }
            if (display != null && !SensitiveAppGuard.isSensitiveFieldLabel(display)) {
                val tag = when {
                    node.isEditable -> "input"
                    node.isClickable -> "button"
                    else -> "text"
                }
                val entry = "[$tag] ${display.take(80)}"
                if (entry !in out) out.add(entry)
            }
        }
        for (i in 0 until node.childCount) {
            if (out.size >= maxItems) break
            collectSafeNodes(node.getChild(i), out, maxItems)
        }
    }

    private fun findFirstScrollable(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (node == null) return null
        if (node.isScrollable) return node
        for (i in 0 until node.childCount) {
            val found = findFirstScrollable(node.getChild(i))
            if (found != null) return found
        }
        return null
    }

    private fun findNodeByText(node: AccessibilityNodeInfo?, query: String): AccessibilityNodeInfo? {
        if (node == null) return null
        val t = node.text?.toString()?.trim()
        val d = node.contentDescription?.toString()?.trim()
        val h = node.hintText?.toString()?.trim()
        if (t?.contains(query, ignoreCase = true) == true ||
            d?.contains(query, ignoreCase = true) == true ||
            h?.contains(query, ignoreCase = true) == true
        ) {
            return node
        }
        for (i in 0 until node.childCount) {
            val found = findNodeByText(node.getChild(i), query)
            if (found != null) return found
        }
        return null
    }

    private fun findClickableParent(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        var cur = node
        var depth = 0
        while (cur != null && depth < 5) {
            if (cur.isClickable) return cur
            cur = cur.parent
            depth++
        }
        return null
    }

    companion object {
        @Volatile
        var instance: UltronAccessibilityService? = null
            private set

        val isConnected: Boolean
            get() = instance != null
    }
}
