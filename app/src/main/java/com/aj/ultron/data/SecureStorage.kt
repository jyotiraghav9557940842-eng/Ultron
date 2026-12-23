package com.aj.ultron.data

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.io.File

/**
 * Encrypted credential vault backed by Android Keystore + EncryptedSharedPreferences.
 * Never logs raw API keys and recovers gracefully if Keystore material is invalidated.
 */
class SecureStorage(context: Context) {

    private val appContext = context.applicationContext
    private val prefsName = "ultron_secure_prefs"
    private val keyGeminiApi = "gemini_api_key"

    private val prefs: SharedPreferences? by lazy { createEncryptedPrefs() }

    private fun createEncryptedPrefs(): SharedPreferences? {
        return try {
            buildEncryptedPrefs()
        } catch (e: Exception) {
            Log.w(TAG, "Encrypted storage unavailable, attempting safe reset: ${e.javaClass.simpleName}")
            try {
                // Remove corrupted encrypted preferences file and retry once.
                val prefsFile = File(appContext.filesDir.parentFile, "shared_prefs/$prefsName.xml")
                if (prefsFile.exists()) prefsFile.delete()
                buildEncryptedPrefs()
            } catch (retryError: Exception) {
                Log.e(TAG, "Failed to initialize encrypted storage: ${retryError.javaClass.simpleName}")
                null
            }
        }
    }

    private fun buildEncryptedPrefs(): SharedPreferences {
        val spec = KeyGenParameterSpec.Builder(
            MasterKey.DEFAULT_MASTER_KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()

        val masterKey = MasterKey.Builder(appContext)
            .setKeyGenParameterSpec(spec)
            .build()

        return EncryptedSharedPreferences.create(
            appContext,
            prefsName,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun isAvailable(): Boolean = prefs != null

    fun saveGeminiApiKey(apiKey: String): Boolean {
        val cleaned = apiKey.trim()
        val store = prefs ?: return false
        return if (cleaned.isEmpty()) {
            store.edit().remove(keyGeminiApi).commit()
        } else {
            store.edit().putString(keyGeminiApi, cleaned).commit()
        }
    }

    fun getGeminiApiKey(): String? {
        val value = prefs?.getString(keyGeminiApi, null)?.trim()
        return value?.takeIf { it.isNotEmpty() }
    }

    fun hasGeminiApiKey(): Boolean = getGeminiApiKey() != null

    fun clearGeminiApiKey(): Boolean {
        return prefs?.edit()?.remove(keyGeminiApi)?.commit() ?: false
    }

    /**
     * Returns a non-sensitive display mask (e.g., "•••••••8xQ2") for UI status only.
     */
    fun getMaskedApiKey(): String {
        val key = getGeminiApiKey() ?: return ""
        return if (key.length <= 6) {
            "•".repeat(key.length)
        } else {
            "••••••••••${key.takeLast(4)}"
        }
    }

    companion object {
        private const val TAG = "UltronSecureStorage"
    }
}
