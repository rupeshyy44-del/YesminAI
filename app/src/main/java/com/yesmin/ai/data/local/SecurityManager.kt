package com.yesmin.ai.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SecurityManager(context: Context) {

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val securePrefs: SharedPreferences = EncryptedSharedPreferences.create(
        context,
        "yesmin_secure_vault",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    private val settingsPrefs: SharedPreferences =
        context.getSharedPreferences("yesmin_settings", Context.MODE_PRIVATE)

    fun saveApiKey(apiKey: String) {
        securePrefs.edit().putString(KEY_GEMINI_API, apiKey.trim()).apply()
    }

    fun getApiKey(): String {
        return securePrefs.getString(KEY_GEMINI_API, "") ?: ""
    }

    fun hasApiKey(): Boolean = getApiKey().isNotBlank()

    var selectedModel: String
        get() = settingsPrefs.getString("gemini_model", "gemini-2.5-flash") ?: "gemini-2.5-flash"
        set(value) = settingsPrefs.edit().putString("gemini_model", value).apply()

    var userName: String
        get() = settingsPrefs.getString("user_name", "Baby") ?: "Baby"
        set(value) = settingsPrefs.edit().putString("user_name", value).apply()

    var preferredLanguage: String
        get() = settingsPrefs.getString("preferred_language", "Hinglish") ?: "Hinglish"
        set(value) = settingsPrefs.edit().putString("preferred_language", value).apply()

    companion object {
        private const val KEY_GEMINI_API = "gemini_api_key"
    }
}
