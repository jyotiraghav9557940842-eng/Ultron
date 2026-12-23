package com.aj.ultron.tools

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import com.aj.ultron.data.ToolResult

class AppLauncherTool(private val context: Context) {

    private val knownAliases = mapOf(
        "youtube" to "com.google.android.youtube",
        "yt" to "com.google.android.youtube",
        "instagram" to "com.instagram.android",
        "insta" to "com.instagram.android",
        "chrome" to "com.android.chrome",
        "browser" to "com.android.chrome",
        "whatsapp" to "com.whatsapp",
        "spotify" to "com.spotify.music",
        "maps" to "com.google.android.apps.maps",
        "google maps" to "com.google.android.apps.maps",
        "gmail" to "com.google.android.gm",
        "mail" to "com.google.android.gm",
        "settings" to "com.android.settings"
    )

    fun openApp(appNameOrPackage: String): ToolResult {
        val raw = appNameOrPackage.trim()
        if (raw.isEmpty()) {
            return ToolResult(false, "Please specify which app to open.")
        }

        val normalized = raw.lowercase()
        if (normalized == "settings" || normalized == "device settings") {
            return try {
                val intent = Intent(Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                ToolResult(true, "Opened Settings.")
            } catch (e: Exception) {
                ToolResult(false, "Failed to open Settings: ${e.message}")
            }
        }

        val pm = context.packageManager

        // 1. Direct package name or known alias
        val candidatePackage = knownAliases[normalized] ?: raw.takeIf { it.contains('.') }
        if (candidatePackage != null) {
            val launchIntent = pm.getLaunchIntentForPackage(candidatePackage)
            if (launchIntent != null) {
                return launch(launchIntent, raw, candidatePackage)
            }
        }

        // 2. Dynamic fuzzy search across launchable installed apps
        val mainIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = try {
            pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
        } catch (_: Exception) {
            emptyList()
        }

        val exactMatch = resolveInfos.firstOrNull {
            it.loadLabel(pm).toString().equals(raw, ignoreCase = true)
        }
        val partialMatch = exactMatch ?: resolveInfos.firstOrNull {
            it.loadLabel(pm).toString().contains(raw, ignoreCase = true)
        }

        if (partialMatch != null) {
            val pkg = partialMatch.activityInfo.packageName
            val label = partialMatch.loadLabel(pm).toString()
            val intent = pm.getLaunchIntentForPackage(pkg)
                ?: return ToolResult(false, "Found $label, but it has no launchable activity.")
            return launch(intent, label, pkg)
        }

        return ToolResult(
            success = false,
            message = "Could not find an installed app matching \"$raw\"."
        )
    }

    private fun launch(intent: Intent, label: String, pkg: String): ToolResult {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            ToolResult(
                success = true,
                message = "Opened $label.",
                data = mapOf("package" to pkg, "app" to label)
            )
        } catch (e: Exception) {
            ToolResult(false, "Failed to launch $label: ${e.message ?: "Restricted by system"}")
        }
    }
}
