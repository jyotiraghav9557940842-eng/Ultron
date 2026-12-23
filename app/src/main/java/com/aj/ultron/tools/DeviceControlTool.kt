package com.aj.ultron.tools

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.provider.Settings
import com.aj.ultron.data.ToolResult

class DeviceControlTool(private val context: Context) {

    fun setFlashlight(enabled: Boolean): ToolResult {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return ToolResult(false, "Camera service is unavailable on this device.")

        return try {
            val flashCameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                    chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            } ?: cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }

            if (flashCameraId == null) {
                return ToolResult(false, "No flashlight hardware detected on this device.")
            }

            cameraManager.setTorchMode(flashCameraId, enabled)
            ToolResult(
                true,
                if (enabled) "Flashlight turned ON." else "Flashlight turned OFF.",
                mapOf("flashlight" to enabled)
            )
        } catch (e: Exception) {
            ToolResult(false, "Could not toggle flashlight: ${e.message ?: "Camera may be in use"}")
        }
    }

    fun openDeviceSettings(section: String): ToolResult {
        val action = when (section.lowercase().trim()) {
            "wifi", "wi-fi" -> Settings.ACTION_WIFI_SETTINGS
            "bluetooth", "bt" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "display", "screen" -> Settings.ACTION_DISPLAY_SETTINGS
            "notifications", "notification" -> Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS
            "sound", "audio", "volume" -> Settings.ACTION_SOUND_SETTINGS
            "battery" -> Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS
            "apps", "applications" -> Settings.ACTION_APPLICATION_SETTINGS
            "accessibility" -> Settings.ACTION_ACCESSIBILITY_SETTINGS
            "main", "settings" -> Settings.ACTION_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }

        return try {
            val intent = Intent(action).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ToolResult(true, "Opened $section settings.")
        } catch (_: Exception) {
            try {
                val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
                ToolResult(true, "Opened main Settings (direct $section screen unavailable on this device).")
            } catch (e: Exception) {
                ToolResult(false, "Could not open Settings: ${e.message}")
            }
        }
    }
}
