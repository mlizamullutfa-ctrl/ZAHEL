package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
import android.util.Base64

private val Context.zanellDataStore: DataStore<Preferences> by preferencesDataStore(name = "zanell_preferences")

enum class ThemeMode(val label: String) {
    SYSTEM("Ikuti Sistem"),
    LIGHT("Terang"),
    DARK("Gelap");

    companion object {
        fun fromString(value: String?): ThemeMode {
            return entries.firstOrNull { it.name == value } ?: SYSTEM
        }
    }
}

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val privacyMode: Boolean = false,
    val autoLockSeconds: Int = 60,
    val lastBackupTimestamp: Long = 0L,
    val geminiApiKey: String = "",
    val isDefaultPin: Boolean = true,
    val sampleDataSeeded: Boolean = false
) {
    val hasGeminiApiKey: Boolean
        get() = geminiApiKey.trim().isNotEmpty()
}

class ZanellPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PRIVACY_MODE = booleanPreferencesKey("privacy_mode")
        val AUTO_LOCK_SECONDS = intPreferencesKey("auto_lock_seconds")
        val LAST_BACKUP_TS = longPreferencesKey("last_backup_ts")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val PIN_HASH = stringPreferencesKey("vault_pin_hash")
        val PIN_SALT = stringPreferencesKey("vault_pin_salt")
        val IS_DEFAULT_PIN = booleanPreferencesKey("is_default_pin")
        val SAMPLE_SEEDED = booleanPreferencesKey("sample_seeded")
    }

    val settingsFlow: Flow<UserSettings> = context.zanellDataStore.data.map { prefs ->
        UserSettings(
            themeMode = ThemeMode.fromString(prefs[Keys.THEME_MODE]),
            privacyMode = prefs[Keys.PRIVACY_MODE] ?: false,
            autoLockSeconds = prefs[Keys.AUTO_LOCK_SECONDS] ?: 60,
            lastBackupTimestamp = prefs[Keys.LAST_BACKUP_TS] ?: 0L,
            geminiApiKey = prefs[Keys.GEMINI_API_KEY] ?: "",
            isDefaultPin = prefs[Keys.IS_DEFAULT_PIN] ?: true,
            sampleDataSeeded = prefs[Keys.SAMPLE_SEEDED] ?: false
        )
    }

    suspend fun ensureDefaultPinInitialized() {
        context.zanellDataStore.edit { prefs ->
            if (prefs[Keys.PIN_HASH].isNullOrEmpty() || prefs[Keys.PIN_SALT].isNullOrEmpty()) {
                val salt = generateSalt()
                prefs[Keys.PIN_SALT] = salt
                prefs[Keys.PIN_HASH] = hashPin("123456", salt)
                prefs[Keys.IS_DEFAULT_PIN] = true
            }
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        ensureDefaultPinInitialized()
        val prefs = context.zanellDataStore.data.first()
        val savedHash = prefs[Keys.PIN_HASH] ?: return false
        val salt = prefs[Keys.PIN_SALT] ?: return false
        val candidateHash = hashPin(pin, salt)
        return constantTimeEquals(savedHash, candidateHash)
    }

    suspend fun updatePin(currentPin: String, newPin: String): Result<Unit> {
        if (newPin.length !in 4..6 || !newPin.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("PIN baru harus terdiri dari 4 sampai 6 angka."))
        }
        if (!verifyPin(currentPin)) {
            return Result.failure(IllegalArgumentException("PIN saat ini tidak sesuai."))
        }
        val salt = generateSalt()
        val newHash = hashPin(newPin, salt)
        context.zanellDataStore.edit { prefs ->
            prefs[Keys.PIN_SALT] = salt
            prefs[Keys.PIN_HASH] = newHash
            prefs[Keys.IS_DEFAULT_PIN] = (newPin == "123456")
        }
        return Result.success(Unit)
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.zanellDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setPrivacyMode(enabled: Boolean) {
        context.zanellDataStore.edit { it[Keys.PRIVACY_MODE] = enabled }
    }

    suspend fun togglePrivacyMode() {
        context.zanellDataStore.edit {
            val current = it[Keys.PRIVACY_MODE] ?: false
            it[Keys.PRIVACY_MODE] = !current
        }
    }

    suspend fun setAutoLockSeconds(seconds: Int) {
        context.zanellDataStore.edit { it[Keys.AUTO_LOCK_SECONDS] = seconds.coerceAtLeast(0) }
    }

    suspend fun setLastBackupTimestamp(timestamp: Long) {
        context.zanellDataStore.edit { it[Keys.LAST_BACKUP_TS] = timestamp }
    }

    suspend fun setGeminiApiKey(apiKey: String) {
        context.zanellDataStore.edit { it[Keys.GEMINI_API_KEY] = apiKey.trim() }
    }

    suspend fun getGeminiApiKeyOnce(): String {
        return context.zanellDataStore.data.first()[Keys.GEMINI_API_KEY]?.trim() ?: ""
    }

    suspend fun markSampleSeeded() {
        context.zanellDataStore.edit { it[Keys.SAMPLE_SEEDED] = true }
    }

    suspend fun isSampleSeededOnce(): Boolean {
        return context.zanellDataStore.data.first()[Keys.SAMPLE_SEEDED] ?: false
    }

    private fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    private fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$salt:$pin:zanell_v1".toByteArray(Charsets.UTF_8)
        val hashed = digest.digest(input)
        return Base64.encodeToString(hashed, Base64.NO_WRAP)
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        val aBytes = a.toByteArray(Charsets.UTF_8)
        val bBytes = b.toByteArray(Charsets.UTF_8)
        if (aBytes.size != bBytes.size) return false
        var diff = 0
        for (i in aBytes.indices) {
            diff = diff or (aBytes[i].toInt() xor bBytes[i].toInt())
        }
        return diff == 0
    }
}
