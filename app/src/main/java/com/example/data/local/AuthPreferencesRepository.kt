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
import com.example.domain.model.VaultSettings
import com.example.domain.model.VaultThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray

private val Context.cyberVaultDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cybervault_auth_config"
)

data class AuthKeyMaterial(
    val masterSaltB64: String?,
    val masterVerifier: String?,
    val masterWrappedDek: String?,
    val recoverySaltB64: String?,
    val recoveryWrappedDek: String?,
    val pinSaltB64: String?,
    val pinVerifier: String?,
    val pinWrappedDek: String?,
    val biometricWrappedDek: String?
)

class AuthPreferencesRepository(private val context: Context) {

    private object Keys {
        val INITIALIZED = booleanPreferencesKey("vault_initialized")
        val MASTER_SALT = stringPreferencesKey("master_salt")
        val MASTER_VERIFIER = stringPreferencesKey("master_verifier")
        val MASTER_WRAPPED_DEK = stringPreferencesKey("master_wrapped_dek")
        val RECOVERY_SALT = stringPreferencesKey("recovery_salt")
        val RECOVERY_WRAPPED_DEK = stringPreferencesKey("recovery_wrapped_dek")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val PIN_VERIFIER = stringPreferencesKey("pin_verifier")
        val PIN_WRAPPED_DEK = stringPreferencesKey("pin_wrapped_dek")
        val BIOMETRIC_WRAPPED_DEK = stringPreferencesKey("biometric_wrapped_dek")

        val FINGERPRINT_ENABLED = booleanPreferencesKey("fingerprint_enabled")
        val FACE_AUTH_ENABLED = booleanPreferencesKey("face_auth_enabled")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val AUTO_LOCK_SECONDS = intPreferencesKey("auto_lock_seconds")
        val CLIPBOARD_CLEAR_SECONDS = intPreferencesKey("clipboard_clear_seconds")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val BLOCK_SCREENSHOTS = booleanPreferencesKey("block_screenshots")
        val SECURITY_ALERTS = booleanPreferencesKey("security_alerts")
        val LAST_AUDIT_TS = longPreferencesKey("last_audit_ts")
        val FAILED_PIN_ATTEMPTS = intPreferencesKey("failed_pin_attempts")
        val PIN_LOCKOUT_UNTIL = longPreferencesKey("pin_lockout_until")
        val FAILED_MASTER_ATTEMPTS = intPreferencesKey("failed_master_attempts")
        val MASTER_LOCKOUT_UNTIL = longPreferencesKey("master_lockout_until")
        val LAST_FAILED_LOGIN_MS = longPreferencesKey("last_failed_login_ms")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val REQUIRE_BIOMETRIC_REVEAL = booleanPreferencesKey("require_biometric_reveal")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val LANGUAGE = stringPreferencesKey("language")
        val CUSTOM_CATEGORIES = stringPreferencesKey("custom_categories")
    }

    val settingsFlow: Flow<VaultSettings> = context.cyberVaultDataStore.data.map { prefs ->
        VaultSettings(
            isVaultInitialized = prefs[Keys.INITIALIZED] ?: false,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: (prefs[Keys.INITIALIZED] ?: false),
            fingerprintEnabled = prefs[Keys.FINGERPRINT_ENABLED] ?: false,
            faceAuthEnabled = prefs[Keys.FACE_AUTH_ENABLED] ?: false,
            pinEnabled = prefs[Keys.PIN_ENABLED] ?: false,
            requireBiometricReveal = prefs[Keys.REQUIRE_BIOMETRIC_REVEAL] ?: true,
            autoLockSeconds = prefs[Keys.AUTO_LOCK_SECONDS] ?: 300,
            clipboardClearSeconds = prefs[Keys.CLIPBOARD_CLEAR_SECONDS] ?: 30,
            themeMode = VaultThemeMode.fromName(prefs[Keys.THEME_MODE] ?: VaultThemeMode.FROST_GLASS.name),
            blockScreenshots = prefs[Keys.BLOCK_SCREENSHOTS] ?: false,
            securityAlertsEnabled = prefs[Keys.SECURITY_ALERTS] ?: true,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            language = prefs[Keys.LANGUAGE] ?: "English",
            lastAuditTimestamp = prefs[Keys.LAST_AUDIT_TS] ?: 0L,
            failedPinAttempts = prefs[Keys.FAILED_PIN_ATTEMPTS] ?: 0,
            pinLockoutUntilMs = prefs[Keys.PIN_LOCKOUT_UNTIL] ?: 0L,
            failedMasterAttempts = prefs[Keys.FAILED_MASTER_ATTEMPTS] ?: 0,
            masterLockoutUntilMs = prefs[Keys.MASTER_LOCKOUT_UNTIL] ?: 0L,
            lastFailedLoginMs = prefs[Keys.LAST_FAILED_LOGIN_MS] ?: 0L,
            customCategories = decodeCategories(prefs[Keys.CUSTOM_CATEGORIES])
        )
    }

    suspend fun getKeyMaterial(): AuthKeyMaterial {
        val prefs = context.cyberVaultDataStore.data.first()
        return AuthKeyMaterial(
            masterSaltB64 = prefs[Keys.MASTER_SALT],
            masterVerifier = prefs[Keys.MASTER_VERIFIER],
            masterWrappedDek = prefs[Keys.MASTER_WRAPPED_DEK],
            recoverySaltB64 = prefs[Keys.RECOVERY_SALT],
            recoveryWrappedDek = prefs[Keys.RECOVERY_WRAPPED_DEK],
            pinSaltB64 = prefs[Keys.PIN_SALT],
            pinVerifier = prefs[Keys.PIN_VERIFIER],
            pinWrappedDek = prefs[Keys.PIN_WRAPPED_DEK],
            biometricWrappedDek = prefs[Keys.BIOMETRIC_WRAPPED_DEK]
        )
    }

    suspend fun saveMasterCredentials(
        masterSaltB64: String,
        masterVerifier: String,
        masterWrappedDek: String,
        recoverySaltB64: String? = null,
        recoveryWrappedDek: String? = null
    ) {
        context.cyberVaultDataStore.edit { prefs ->
            prefs[Keys.INITIALIZED] = true
            prefs[Keys.MASTER_SALT] = masterSaltB64
            prefs[Keys.MASTER_VERIFIER] = masterVerifier
            prefs[Keys.MASTER_WRAPPED_DEK] = masterWrappedDek
            if (recoverySaltB64 != null && recoveryWrappedDek != null) {
                prefs[Keys.RECOVERY_SALT] = recoverySaltB64
                prefs[Keys.RECOVERY_WRAPPED_DEK] = recoveryWrappedDek
            }
        }
    }

    suspend fun savePinCredentials(
        pinSaltB64: String,
        pinVerifier: String,
        pinWrappedDek: String
    ) {
        context.cyberVaultDataStore.edit { prefs ->
            prefs[Keys.PIN_SALT] = pinSaltB64
            prefs[Keys.PIN_VERIFIER] = pinVerifier
            prefs[Keys.PIN_WRAPPED_DEK] = pinWrappedDek
            prefs[Keys.PIN_ENABLED] = true
            prefs[Keys.FAILED_PIN_ATTEMPTS] = 0
            prefs[Keys.PIN_LOCKOUT_UNTIL] = 0L
        }
    }

    suspend fun disablePin() {
        context.cyberVaultDataStore.edit { prefs ->
            prefs.remove(Keys.PIN_SALT)
            prefs.remove(Keys.PIN_VERIFIER)
            prefs.remove(Keys.PIN_WRAPPED_DEK)
            prefs[Keys.PIN_ENABLED] = false
            prefs[Keys.FAILED_PIN_ATTEMPTS] = 0
            prefs[Keys.PIN_LOCKOUT_UNTIL] = 0L
        }
    }

    suspend fun recordPinAttempt(failedAttempts: Int, lockoutUntilMs: Long) {
        context.cyberVaultDataStore.edit { prefs ->
            prefs[Keys.FAILED_PIN_ATTEMPTS] = failedAttempts
            prefs[Keys.PIN_LOCKOUT_UNTIL] = lockoutUntilMs
        }
    }

    suspend fun saveBiometricDek(wrappedDek: String?, fingerprint: Boolean, face: Boolean) {
        context.cyberVaultDataStore.edit { prefs ->
            if (wrappedDek != null && (fingerprint || face)) {
                prefs[Keys.BIOMETRIC_WRAPPED_DEK] = wrappedDek
            } else if (!fingerprint && !face) {
                prefs.remove(Keys.BIOMETRIC_WRAPPED_DEK)
            }
            prefs[Keys.FINGERPRINT_ENABLED] = fingerprint
            prefs[Keys.FACE_AUTH_ENABLED] = face
        }
    }

    suspend fun updateAutoLock(seconds: Int) {
        context.cyberVaultDataStore.edit { it[Keys.AUTO_LOCK_SECONDS] = seconds }
    }

    suspend fun updateClipboardClear(seconds: Int) {
        context.cyberVaultDataStore.edit { it[Keys.CLIPBOARD_CLEAR_SECONDS] = seconds }
    }

    suspend fun updateTheme(theme: VaultThemeMode) {
        context.cyberVaultDataStore.edit { it[Keys.THEME_MODE] = theme.name }
    }

    suspend fun updateBlockScreenshots(enabled: Boolean) {
        context.cyberVaultDataStore.edit { it[Keys.BLOCK_SCREENSHOTS] = enabled }
    }

    suspend fun updateSecurityAlerts(enabled: Boolean) {
        context.cyberVaultDataStore.edit { it[Keys.SECURITY_ALERTS] = enabled }
    }

    suspend fun updateLastAuditTimestamp(timestamp: Long) {
        context.cyberVaultDataStore.edit { it[Keys.LAST_AUDIT_TS] = timestamp }
    }

    suspend fun markOnboardingCompleted() {
        context.cyberVaultDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = true }
    }

    suspend fun updateRequireBiometricReveal(enabled: Boolean) {
        context.cyberVaultDataStore.edit { it[Keys.REQUIRE_BIOMETRIC_REVEAL] = enabled }
    }

    suspend fun updateHapticFeedback(enabled: Boolean) {
        context.cyberVaultDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun updateLanguage(language: String) {
        context.cyberVaultDataStore.edit { it[Keys.LANGUAGE] = language }
    }

    suspend fun recordMasterAttempt(failedAttempts: Int, lockoutUntilMs: Long, timestampMs: Long) {
        context.cyberVaultDataStore.edit { prefs ->
            prefs[Keys.FAILED_MASTER_ATTEMPTS] = failedAttempts
            prefs[Keys.MASTER_LOCKOUT_UNTIL] = lockoutUntilMs
            if (failedAttempts > 0) {
                prefs[Keys.LAST_FAILED_LOGIN_MS] = timestampMs
            }
        }
    }

    suspend fun addCustomCategory(name: String): Boolean {
        val cleaned = name.trim()
        if (cleaned.isEmpty()) return false
        var added = false
        context.cyberVaultDataStore.edit { prefs ->
            val current = decodeCategories(prefs[Keys.CUSTOM_CATEGORIES]).toMutableList()
            if (current.none { it.equals(cleaned, ignoreCase = true) }) {
                current.add(cleaned)
                prefs[Keys.CUSTOM_CATEGORIES] = encodeCategories(current)
                added = true
            }
        }
        return added
    }

    suspend fun removeCustomCategory(name: String) {
        context.cyberVaultDataStore.edit { prefs ->
            val updated = decodeCategories(prefs[Keys.CUSTOM_CATEGORIES])
                .filterNot { it.equals(name, ignoreCase = true) }
            prefs[Keys.CUSTOM_CATEGORIES] = encodeCategories(updated)
        }
    }

    private fun decodeCategories(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotEmpty()) add(v)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeCategories(list: List<String>): String {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        return arr.toString()
    }
}
