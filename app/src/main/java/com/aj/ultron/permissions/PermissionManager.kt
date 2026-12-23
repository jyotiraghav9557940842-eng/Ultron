package com.aj.ultron.permissions

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.core.content.ContextCompat
import com.aj.ultron.data.PhoneControlStatus
import com.aj.ultron.tools.UltronAccessibilityService

class PermissionManager(private val context: Context) {

    fun isGranted(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun hasMicrophonePermission(): Boolean = isGranted(Manifest.permission.RECORD_AUDIO)

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            isGranted(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            true
        }
    }

    fun hasContactsPermission(): Boolean = isGranted(Manifest.permission.READ_CONTACTS)

    fun hasCallPermission(): Boolean = isGranted(Manifest.permission.CALL_PHONE)

    fun hasSmsPermission(): Boolean = isGranted(Manifest.permission.SEND_SMS)

    fun hasCameraPermission(): Boolean = isGranted(Manifest.permission.CAMERA)

    fun isAccessibilityServiceEnabled(): Boolean {
        val manager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
            ?: return false
        val expectedComponent = ComponentName(context, UltronAccessibilityService::class.java)

        val enabledServices = try {
            manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        } catch (_: Exception) {
            emptyList()
        }

        val foundInManager = enabledServices.any { info ->
            val serviceInfo = info.resolveInfo?.serviceInfo ?: return@any false
            serviceInfo.packageName == expectedComponent.packageName &&
                serviceInfo.name == expectedComponent.className
        }
        if (foundInManager) return true

        val settingValue = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        return settingValue.split(':').any { raw ->
            ComponentName.unflattenFromString(raw) == expectedComponent
        }
    }

    fun isIgnoringBatteryOptimizations(): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return false
        return powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun snapshot(): PhoneControlStatus = PhoneControlStatus(
        microphoneGranted = hasMicrophonePermission(),
        contactsGranted = hasContactsPermission(),
        callPhoneGranted = hasCallPermission(),
        sendSmsGranted = hasSmsPermission(),
        cameraGranted = hasCameraPermission(),
        notificationsGranted = hasNotificationPermission(),
        accessibilityEnabled = isAccessibilityServiceEnabled(),
        batteryUnrestricted = isIgnoringBatteryOptimizations()
    )

    fun openAccessibilitySettings() {
        safeStartActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    fun openAppDetailsSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
        safeStartActivity(intent)
    }

    fun openBatteryOptimizationSettings() {
        val requestIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        if (!safeStartActivity(requestIntent)) {
            safeStartActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    fun openNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
        if (!safeStartActivity(intent)) {
            openAppDetailsSettings()
        }
    }

    private fun safeStartActivity(intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
