package com.example.data.repository

import com.example.crypto.CryptoEngine
import com.example.crypto.VaultSessionManager
import com.example.data.local.AuthPreferencesRepository
import com.example.data.local.EncryptedVaultEntryEntity
import com.example.data.local.SecurityEventDao
import com.example.data.local.SecurityEventEntity
import com.example.data.local.VaultEntryDao
import com.example.data.local.VaultFolderDao
import com.example.data.local.VaultFolderEntity
import com.example.domain.model.CredentialCategory
import com.example.domain.model.SecurityEvent
import com.example.domain.model.SecuritySeverity
import com.example.domain.model.VaultEntry
import com.example.domain.model.VaultFolder
import com.example.domain.model.VaultSettings
import com.example.domain.model.VaultThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

sealed class AuthResult {
    data object Success : AuthResult()
    data class Error(val message: String) : AuthResult()
}

class VaultRepository(
    private val entryDao: VaultEntryDao,
    private val folderDao: VaultFolderDao,
    private val eventDao: SecurityEventDao,
    private val authPrefs: AuthPreferencesRepository
) {
    val settingsFlow: Flow<VaultSettings> = authPrefs.settingsFlow

    val foldersFlow: Flow<List<VaultFolder>> = folderDao.observeFolders().map { list ->
        list.map { VaultFolder(it.id, it.name, it.description, it.iconKey, it.createdAt) }
    }

    val securityEventsFlow: Flow<List<SecurityEvent>> = eventDao.observeEvents().map { list ->
        list.map {
            SecurityEvent(
                id = it.id,
                action = it.action,
                detail = it.detail,
                severity = runCatching { SecuritySeverity.valueOf(it.severity) }.getOrDefault(SecuritySeverity.INFO),
                timestamp = it.timestamp
            )
        }
    }

    val activeEntriesFlow: Flow<List<VaultEntry>> = combine(
        entryDao.observeActiveEntries(),
        VaultSessionManager.isUnlocked
    ) { entities, unlocked ->
        if (!unlocked) return@combine emptyList()
        val dek = VaultSessionManager.getDekOrNull() ?: return@combine emptyList()
        try {
            entities.mapNotNull { entity -> decryptEntity(entity, dek) }
        } finally {
            CryptoEngine.wipe(dek)
        }
    }

    val trashedEntriesFlow: Flow<List<VaultEntry>> = combine(
        entryDao.observeTrashedEntries(),
        VaultSessionManager.isUnlocked
    ) { entities, unlocked ->
        if (!unlocked) return@combine emptyList()
        val dek = VaultSessionManager.getDekOrNull() ?: return@combine emptyList()
        try {
            entities.mapNotNull { entity -> decryptEntity(entity, dek) }
        } finally {
            CryptoEngine.wipe(dek)
        }
    }

    suspend fun initializeMasterVault(masterPassword: String): Result<String> = withContext(Dispatchers.Default) {
        runCatching {
            require(masterPassword.length >= 8) { "Master password must be at least 8 characters." }

            val dek = CryptoEngine.generateVaultDek()
            val masterSalt = CryptoEngine.generateSalt()
            val masterChars = masterPassword.toCharArray()
            val masterKek = CryptoEngine.deriveKeyArgon2id(masterChars, masterSalt)

            val recoveryKey = CryptoEngine.generateRecoveryKey()
            val recoverySalt = CryptoEngine.generateSalt()
            val recoveryChars = recoveryKey.replace("-", "").uppercase().toCharArray()
            val recoveryKek = CryptoEngine.deriveKeyArgon2id(recoveryChars, recoverySalt)

            try {
                val masterVerifier = CryptoEngine.computeKeyVerifier(masterKek)
                val masterWrappedDek = CryptoEngine.encryptAesGcm(dek, masterKek)
                val recoveryWrappedDek = CryptoEngine.encryptAesGcm(dek, recoveryKek)

                authPrefs.saveMasterCredentials(
                    masterSaltB64 = CryptoEngine.encodeBase64(masterSalt),
                    masterVerifier = masterVerifier,
                    masterWrappedDek = masterWrappedDek,
                    recoverySaltB64 = CryptoEngine.encodeBase64(recoverySalt),
                    recoveryWrappedDek = recoveryWrappedDek
                )

                ensureDefaultFolders()
                VaultSessionManager.unlock(dek)
                logEvent(
                    action = "Vault Initialized",
                    detail = "AES-256-GCM vault created with Argon2id key derivation & recovery key.",
                    severity = SecuritySeverity.SUCCESS
                )
                recoveryKey
            } finally {
                CryptoEngine.wipe(masterChars)
                CryptoEngine.wipe(recoveryChars)
                CryptoEngine.wipe(masterKek)
                CryptoEngine.wipe(recoveryKek)
                CryptoEngine.wipe(dek)
            }
        }
    }

    suspend fun unlockWithMasterPassword(masterPassword: String): AuthResult = withContext(Dispatchers.Default) {
        val settings = authPrefs.settingsFlow.first()
        val now = System.currentTimeMillis()
        if (settings.masterLockoutUntilMs > now) {
            val waitSec = ((settings.masterLockoutUntilMs - now) / 1000L).coerceAtLeast(1)
            return@withContext AuthResult.Error("Too many failed login attempts. Try again in ${waitSec}s.")
        }

        val material = authPrefs.getKeyMaterial()
        val saltB64 = material.masterSaltB64
        val verifier = material.masterVerifier
        val wrappedDek = material.masterWrappedDek
        if (saltB64 == null || verifier == null || wrappedDek == null) {
            return@withContext AuthResult.Error("Vault is not initialized.")
        }

        val chars = masterPassword.toCharArray()
        val salt = CryptoEngine.decodeBase64(saltB64)
        val kek = CryptoEngine.deriveKeyArgon2id(chars, salt)
        try {
            val candidateVerifier = CryptoEngine.computeKeyVerifier(kek)
            if (!CryptoEngine.constantTimeEquals(candidateVerifier, verifier)) {
                val attempts = settings.failedMasterAttempts + 1
                val lockoutUntil = if (attempts >= 5) now + 30_000L else 0L
                authPrefs.recordMasterAttempt(attempts, lockoutUntil, now)
                logEvent(
                    action = "Failed Login Attempt #$attempts",
                    detail = "Invalid master password rejected by Argon2id verifier.",
                    severity = if (attempts >= 3) SecuritySeverity.CRITICAL else SecuritySeverity.WARNING
                )
                return@withContext if (attempts >= 5) {
                    AuthResult.Error("5 failed attempts recorded. Vault locked for 30 seconds.")
                } else {
                    AuthResult.Error("Incorrect master password ($attempts/5 failed attempts).")
                }
            }
            val dek = CryptoEngine.decryptAesGcm(wrappedDek, kek)
            try {
                if (settings.failedMasterAttempts > 0) {
                    authPrefs.recordMasterAttempt(0, 0L, 0L)
                }
                ensureDefaultFolders()
                VaultSessionManager.unlock(dek)
                logEvent(
                    action = "Vault Unlocked",
                    detail = "Authenticated with Master Password (Argon2id).",
                    severity = SecuritySeverity.SUCCESS
                )
                AuthResult.Success
            } finally {
                CryptoEngine.wipe(dek)
            }
        } catch (_: Exception) {
            AuthResult.Error("Decryption failed. Verify your master password.")
        } finally {
            CryptoEngine.wipe(chars)
            CryptoEngine.wipe(kek)
        }
    }

    suspend fun verifyMasterPasswordOnly(masterPassword: String): Boolean = withContext(Dispatchers.Default) {
        val material = authPrefs.getKeyMaterial()
        val saltB64 = material.masterSaltB64 ?: return@withContext false
        val verifier = material.masterVerifier ?: return@withContext false
        val chars = masterPassword.toCharArray()
        val kek = CryptoEngine.deriveKeyArgon2id(chars, CryptoEngine.decodeBase64(saltB64))
        try {
            CryptoEngine.constantTimeEquals(CryptoEngine.computeKeyVerifier(kek), verifier)
        } finally {
            CryptoEngine.wipe(chars)
            CryptoEngine.wipe(kek)
        }
    }

    suspend fun recoverVaultWithKey(recoveryKey: String, newMasterPassword: String): AuthResult =
        withContext(Dispatchers.Default) {
            if (newMasterPassword.length < 8) {
                return@withContext AuthResult.Error("New master password must be at least 8 characters.")
            }
            val material = authPrefs.getKeyMaterial()
            val recSaltB64 = material.recoverySaltB64
            val recWrappedDek = material.recoveryWrappedDek
            if (recSaltB64 == null || recWrappedDek == null) {
                return@withContext AuthResult.Error("Recovery key material not available.")
            }

            val normalized = recoveryKey.replace("-", "").replace(" ", "").uppercase()
            val recChars = normalized.toCharArray()
            val recSalt = CryptoEngine.decodeBase64(recSaltB64)
            val recKek = CryptoEngine.deriveKeyArgon2id(recChars, recSalt)
            try {
                val dek = CryptoEngine.decryptAesGcm(recWrappedDek, recKek)
                val newSalt = CryptoEngine.generateSalt()
                val newChars = newMasterPassword.toCharArray()
                val newKek = CryptoEngine.deriveKeyArgon2id(newChars, newSalt)
                try {
                    authPrefs.saveMasterCredentials(
                        masterSaltB64 = CryptoEngine.encodeBase64(newSalt),
                        masterVerifier = CryptoEngine.computeKeyVerifier(newKek),
                        masterWrappedDek = CryptoEngine.encryptAesGcm(dek, newKek)
                    )
                    VaultSessionManager.unlock(dek)
                    logEvent(
                        action = "Vault Recovered",
                        detail = "Master password rotated using cryptographic recovery key.",
                        severity = SecuritySeverity.WARNING
                    )
                    AuthResult.Success
                } finally {
                    CryptoEngine.wipe(newChars)
                    CryptoEngine.wipe(newKek)
                    CryptoEngine.wipe(dek)
                }
            } catch (_: Exception) {
                logEvent(
                    action = "Recovery Rejected",
                    detail = "Invalid recovery key provided.",
                    severity = SecuritySeverity.CRITICAL
                )
                AuthResult.Error("Invalid recovery key. Check all 24 characters.")
            } finally {
                CryptoEngine.wipe(recChars)
                CryptoEngine.wipe(recKek)
            }
        }

    suspend fun changeMasterPassword(currentPassword: String, newPassword: String): AuthResult =
        withContext(Dispatchers.Default) {
            if (newPassword.length < 8) {
                return@withContext AuthResult.Error("New master password must be at least 8 characters.")
            }
            val material = authPrefs.getKeyMaterial()
            val saltB64 = material.masterSaltB64 ?: return@withContext AuthResult.Error("Vault uninitialized.")
            val verifier = material.masterVerifier ?: return@withContext AuthResult.Error("Vault uninitialized.")
            val wrappedDek = material.masterWrappedDek ?: return@withContext AuthResult.Error("Vault uninitialized.")

            val curChars = currentPassword.toCharArray()
            val curKek = CryptoEngine.deriveKeyArgon2id(curChars, CryptoEngine.decodeBase64(saltB64))
            try {
                if (!CryptoEngine.constantTimeEquals(CryptoEngine.computeKeyVerifier(curKek), verifier)) {
                    return@withContext AuthResult.Error("Current master password is incorrect.")
                }
                val dek = CryptoEngine.decryptAesGcm(wrappedDek, curKek)
                val newSalt = CryptoEngine.generateSalt()
                val newChars = newPassword.toCharArray()
                val newKek = CryptoEngine.deriveKeyArgon2id(newChars, newSalt)
                try {
                    authPrefs.saveMasterCredentials(
                        masterSaltB64 = CryptoEngine.encodeBase64(newSalt),
                        masterVerifier = CryptoEngine.computeKeyVerifier(newKek),
                        masterWrappedDek = CryptoEngine.encryptAesGcm(dek, newKek)
                    )
                    logEvent(
                        action = "Master Password Rotated",
                        detail = "Vault DEK re-wrapped with fresh Argon2id salt & verifier.",
                        severity = SecuritySeverity.SUCCESS
                    )
                    AuthResult.Success
                } finally {
                    CryptoEngine.wipe(newChars)
                    CryptoEngine.wipe(newKek)
                    CryptoEngine.wipe(dek)
                }
            } catch (_: Exception) {
                AuthResult.Error("Failed to update master password.")
            } finally {
                CryptoEngine.wipe(curChars)
                CryptoEngine.wipe(curKek)
            }
        }

    suspend fun configurePin(pin: String): AuthResult = withContext(Dispatchers.Default) {
        if (pin.length !in 4..8 || !pin.all { it.isDigit() }) {
            return@withContext AuthResult.Error("PIN must be 4 to 8 digits.")
        }
        val dek = VaultSessionManager.getDekOrNull()
            ?: return@withContext AuthResult.Error("Unlock vault first to configure PIN.")
        val pinSalt = CryptoEngine.generateSalt()
        val pinChars = pin.toCharArray()
        val pinKek = CryptoEngine.deriveKeyArgon2id(pinChars, pinSalt)
        try {
            authPrefs.savePinCredentials(
                pinSaltB64 = CryptoEngine.encodeBase64(pinSalt),
                pinVerifier = CryptoEngine.computeKeyVerifier(pinKek),
                pinWrappedDek = CryptoEngine.encryptAesGcm(dek, pinKek)
            )
            logEvent("Security PIN Configured", "Argon2id-wrapped PIN unlock enabled.", SecuritySeverity.INFO)
            AuthResult.Success
        } finally {
            CryptoEngine.wipe(pinChars)
            CryptoEngine.wipe(pinKek)
            CryptoEngine.wipe(dek)
        }
    }

    suspend fun disablePin() {
        authPrefs.disablePin()
        logEvent("Security PIN Disabled", "PIN key wrapper removed from local store.", SecuritySeverity.INFO)
    }

    suspend fun unlockWithPin(pin: String): AuthResult = withContext(Dispatchers.Default) {
        val settings = authPrefs.settingsFlow.first()
        val now = System.currentTimeMillis()
        if (settings.pinLockoutUntilMs > now) {
            val waitSec = ((settings.pinLockoutUntilMs - now) / 1000L).coerceAtLeast(1)
            return@withContext AuthResult.Error("PIN temporarily locked. Wait ${waitSec}s or use Master Password.")
        }

        val material = authPrefs.getKeyMaterial()
        val saltB64 = material.pinSaltB64
        val verifier = material.pinVerifier
        val wrappedDek = material.pinWrappedDek
        if (saltB64 == null || verifier == null || wrappedDek == null) {
            return@withContext AuthResult.Error("PIN unlock is not configured.")
        }

        val pinChars = pin.toCharArray()
        val pinKek = CryptoEngine.deriveKeyArgon2id(pinChars, CryptoEngine.decodeBase64(saltB64))
        try {
            if (!CryptoEngine.constantTimeEquals(CryptoEngine.computeKeyVerifier(pinKek), verifier)) {
                val attempts = settings.failedPinAttempts + 1
                val lockoutUntil = if (attempts >= 5) now + 60_000L else 0L
                authPrefs.recordPinAttempt(attempts, lockoutUntil)
                logEvent(
                    "Invalid PIN Attempt",
                    "Failed PIN verification ($attempts/5).",
                    if (attempts >= 5) SecuritySeverity.CRITICAL else SecuritySeverity.WARNING
                )
                return@withContext if (attempts >= 5) {
                    AuthResult.Error("Too many failed PIN attempts. Locked for 60 seconds.")
                } else {
                    AuthResult.Error("Incorrect PIN (${5 - attempts} attempts remaining).")
                }
            }
            val dek = CryptoEngine.decryptAesGcm(wrappedDek, pinKek)
            try {
                authPrefs.recordPinAttempt(0, 0L)
                VaultSessionManager.unlock(dek)
                logEvent("Vault Unlocked", "Authenticated via Security PIN.", SecuritySeverity.SUCCESS)
                AuthResult.Success
            } finally {
                CryptoEngine.wipe(dek)
            }
        } catch (_: Exception) {
            AuthResult.Error("PIN decryption error.")
        } finally {
            CryptoEngine.wipe(pinChars)
            CryptoEngine.wipe(pinKek)
        }
    }

    suspend fun setBiometricEnabled(fingerprint: Boolean, face: Boolean): AuthResult =
        withContext(Dispatchers.Default) {
            try {
                val shouldWrap = fingerprint || face
                val wrapped = if (shouldWrap) {
                    val dek = VaultSessionManager.getDekOrNull()
                        ?: return@withContext AuthResult.Error("Vault must be unlocked first.")
                    try {
                        CryptoEngine.wrapDekWithAndroidKeystore(dek)
                    } finally {
                        CryptoEngine.wipe(dek)
                    }
                } else {
                    null
                }
                authPrefs.saveBiometricDek(wrapped, fingerprint, face)
                val modes = buildList {
                    if (fingerprint) add("Fingerprint")
                    if (face) add("Face")
                }.joinToString(" & ").ifBlank { "Disabled" }
                logEvent(
                    "Biometric Auth Updated",
                    "Android Keystore biometric wrapper set to: $modes.",
                    SecuritySeverity.INFO
                )
                AuthResult.Success
            } catch (e: Exception) {
                AuthResult.Error("Android Keystore unavailable: ${e.message ?: "Hardware error"}")
            }
        }

    suspend fun unlockWithBiometricKeystore(): AuthResult = withContext(Dispatchers.Default) {
        val material = authPrefs.getKeyMaterial()
        val wrapped = material.biometricWrappedDek
            ?: return@withContext AuthResult.Error("Biometric unlock key not enrolled. Unlock with Master Password once.")
        try {
            val dek = CryptoEngine.unwrapDekWithAndroidKeystore(wrapped)
            try {
                VaultSessionManager.unlock(dek)
                logEvent(
                    "Vault Unlocked",
                    "DEK unwrapped from Android Keystore after biometric verification.",
                    SecuritySeverity.SUCCESS
                )
                AuthResult.Success
            } finally {
                CryptoEngine.wipe(dek)
            }
        } catch (_: Exception) {
            AuthResult.Error("Keystore key invalidated. Please unlock with Master Password.")
        }
    }

    fun lockVault() {
        VaultSessionManager.lock()
    }

    suspend fun saveEntry(entry: VaultEntry) = withContext(Dispatchers.Default) {
        val dek = VaultSessionManager.requireDek()
        try {
            val now = System.currentTimeMillis()
            val updated = entry.copy(updatedAt = now)
            val entity = encryptEntry(updated, dek)
            entryDao.upsert(entity)
            logEvent(
                action = "Credential Saved",
                detail = "Encrypted '${entry.title}' (${entry.category.shortLabel}) with AES-256-GCM.",
                severity = SecuritySeverity.INFO
            )
        } finally {
            CryptoEngine.wipe(dek)
        }
    }

    suspend fun toggleFavorite(entry: VaultEntry) {
        saveEntry(entry.copy(favorite = !entry.favorite))
    }

    suspend fun updateBreachResult(entry: VaultEntry, breachCount: Int) {
        val dek = VaultSessionManager.getDekOrNull() ?: return
        try {
            val entity = encryptEntry(entry.copy(breachCount = breachCount), dek)
            entryDao.upsert(entity)
        } finally {
            CryptoEngine.wipe(dek)
        }
    }

    suspend fun moveToTrash(entry: VaultEntry) {
        entryDao.softDelete(entry.id, System.currentTimeMillis())
        logEvent("Moved to Secure Trash", "'${entry.title}' scheduled for deletion.", SecuritySeverity.WARNING)
    }

    suspend fun restoreFromTrash(entry: VaultEntry) {
        entryDao.restore(entry.id, System.currentTimeMillis())
        logEvent("Restored from Trash", "'${entry.title}' restored to vault.", SecuritySeverity.INFO)
    }

    suspend fun permanentlyDelete(entry: VaultEntry) {
        entryDao.hardDelete(entry.id)
        logEvent("Permanently Wiped", "'${entry.title}' purged from encrypted database.", SecuritySeverity.WARNING)
    }

    suspend fun emptyTrash() {
        entryDao.emptyTrash()
        logEvent("Secure Trash Emptied", "All trashed credentials permanently wiped.", SecuritySeverity.WARNING)
    }

    suspend fun createVaultFolder(name: String, description: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val folder = VaultFolderEntity(
            id = UUID.randomUUID().toString(),
            name = trimmed,
            description = description.trim().ifEmpty { "Custom encrypted vault" },
            iconKey = "folder",
            createdAt = System.currentTimeMillis()
        )
        folderDao.upsert(folder)
        logEvent("Vault Created", "Created isolated vault '$trimmed'.", SecuritySeverity.INFO)
    }

    suspend fun deleteVaultFolder(folderId: String) {
        if (folderId == "personal") return
        folderDao.delete(folderId)
        logEvent("Vault Removed", "Deleted custom vault container.", SecuritySeverity.WARNING)
    }

    suspend fun updateAutoLock(seconds: Int) {
        authPrefs.updateAutoLock(seconds)
        logEvent("Auto-Lock Updated", "Session auto-lock set to ${seconds}s.", SecuritySeverity.INFO)
    }

    suspend fun updateClipboardClear(seconds: Int) {
        authPrefs.updateClipboardClear(seconds)
    }

    suspend fun updateTheme(mode: VaultThemeMode) {
        authPrefs.updateTheme(mode)
    }

    suspend fun updateBlockScreenshots(enabled: Boolean) {
        authPrefs.updateBlockScreenshots(enabled)
        logEvent(
            "Screen Capture Policy",
            if (enabled) "FLAG_SECURE enabled." else "FLAG_SECURE disabled.",
            SecuritySeverity.INFO
        )
    }

    suspend fun updateSecurityAlerts(enabled: Boolean) {
        authPrefs.updateSecurityAlerts(enabled)
    }

    suspend fun addCustomCategory(name: String): Boolean = authPrefs.addCustomCategory(name)

    suspend fun removeCustomCategory(name: String) = authPrefs.removeCustomCategory(name)

    suspend fun markOnboardingCompleted() = authPrefs.markOnboardingCompleted()

    suspend fun updateRequireBiometricReveal(enabled: Boolean) {
        authPrefs.updateRequireBiometricReveal(enabled)
        logEvent(
            "Sensitive Reveal Policy",
            if (enabled) "Biometric re-authentication required before revealing secrets." else "Direct secret reveal enabled.",
            SecuritySeverity.INFO
        )
    }

    suspend fun updateHapticFeedback(enabled: Boolean) = authPrefs.updateHapticFeedback(enabled)

    suspend fun updateLanguage(language: String) = authPrefs.updateLanguage(language)

    suspend fun recordAuditCompleted(score: Int) {
        authPrefs.updateLastAuditTimestamp(System.currentTimeMillis())
        logEvent(
            "Security Audit Completed",
            "Vault posture scored $score/100.",
            if (score >= 80) SecuritySeverity.SUCCESS else SecuritySeverity.WARNING
        )
    }

    suspend fun logEvent(action: String, detail: String, severity: SecuritySeverity = SecuritySeverity.INFO) {
        eventDao.insert(
            SecurityEventEntity(
                id = UUID.randomUUID().toString(),
                action = action,
                detail = detail,
                severity = severity.name,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    /**
     * Produces an AES-256-GCM + Argon2id encrypted JSON backup file.
     * Never exports plaintext credentials.
     */
    suspend fun exportEncryptedBackup(backupPassword: String): Result<String> = withContext(Dispatchers.Default) {
        runCatching {
            require(backupPassword.length >= 6) { "Backup passphrase must be at least 6 characters." }
            val dek = VaultSessionManager.requireDek()
            val salt = CryptoEngine.generateSalt()
            val chars = backupPassword.toCharArray()
            val backupKey = CryptoEngine.deriveKeyArgon2id(chars, salt)
            try {
                val allEntities = entryDao.getAllEntriesOnce()
                val entries = allEntities.mapNotNull { decryptEntity(it, dek) }
                val folders = folderDao.observeFolders().first()

                val payloadObj = JSONObject().apply {
                    put("exportedAt", System.currentTimeMillis())
                    put("entryCount", entries.size)
                    put("folders", JSONArray().apply {
                        folders.forEach { f ->
                            put(JSONObject().apply {
                                put("id", f.id)
                                put("name", f.name)
                                put("description", f.description)
                                put("iconKey", f.iconKey)
                                put("createdAt", f.createdAt)
                            })
                        }
                    })
                    put("entries", JSONArray().apply {
                        entries.forEach { e -> put(entryToJson(e)) }
                    })
                }

                val encryptedPayload = CryptoEngine.encryptString(payloadObj.toString(), backupKey)
                val envelope = JSONObject().apply {
                    put("format", "CYBERVAULT_ENCRYPTED_BACKUP")
                    put("version", 1)
                    put("kdf", "Argon2id")
                    put("cipher", "AES-256-GCM")
                    put("salt", CryptoEngine.encodeBase64(salt))
                    put("ciphertext", encryptedPayload)
                }
                logEvent(
                    "Encrypted Backup Exported",
                    "Exported ${entries.size} records in AES-256-GCM archive.",
                    SecuritySeverity.INFO
                )
                envelope.toString(2)
            } finally {
                CryptoEngine.wipe(chars)
                CryptoEngine.wipe(backupKey)
                CryptoEngine.wipe(dek)
            }
        }
    }

    suspend fun importEncryptedBackup(jsonString: String, backupPassword: String): Result<Int> =
        withContext(Dispatchers.Default) {
            runCatching {
                val envelope = JSONObject(jsonString)
                require(envelope.optString("format") == "CYBERVAULT_ENCRYPTED_BACKUP") {
                    "Unsupported backup file format."
                }
                val salt = CryptoEngine.decodeBase64(envelope.getString("salt"))
                val ciphertext = envelope.getString("ciphertext")
                val chars = backupPassword.toCharArray()
                val backupKey = CryptoEngine.deriveKeyArgon2id(chars, salt)
                val dek = VaultSessionManager.requireDek()
                try {
                    val plaintext = CryptoEngine.decryptString(ciphertext, backupKey)
                    val root = JSONObject(plaintext)

                    val foldersArr = root.optJSONArray("folders")
                    if (foldersArr != null) {
                        for (i in 0 until foldersArr.length()) {
                            val obj = foldersArr.getJSONObject(i)
                            folderDao.upsert(
                                VaultFolderEntity(
                                    id = obj.getString("id"),
                                    name = obj.getString("name"),
                                    description = obj.optString("description", ""),
                                    iconKey = obj.optString("iconKey", "folder"),
                                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                                )
                            )
                        }
                    }

                    val entriesArr = root.optJSONArray("entries") ?: JSONArray()
                    val entities = mutableListOf<EncryptedVaultEntryEntity>()
                    for (i in 0 until entriesArr.length()) {
                        val entry = jsonToEntry(entriesArr.getJSONObject(i))
                        entities.add(encryptEntry(entry, dek))
                    }
                    entryDao.upsertAll(entities)
                    logEvent(
                        "Encrypted Backup Restored",
                        "Decrypted and imported ${entities.size} credentials.",
                        SecuritySeverity.SUCCESS
                    )
                    entities.size
                } finally {
                    CryptoEngine.wipe(chars)
                    CryptoEngine.wipe(backupKey)
                    CryptoEngine.wipe(dek)
                }
            }
        }

    /**
     * Parses Bitwarden / 1Password / Chrome / generic CSV files and encrypts every record into Room.
     */
    suspend fun importFromCsv(csvContent: String, targetVaultId: String = "personal"): Result<Int> =
        withContext(Dispatchers.Default) {
            runCatching {
                val lines = csvContent.lineSequence().filter { it.isNotBlank() }.toList()
                require(lines.size >= 2) { "CSV must contain a header row and at least one credential row." }
                val headers = parseCsvRow(lines.first()).map { it.trim().lowercase() }

                val titleIdx = headers.indexOfFirst { it in listOf("name", "title", "service", "account") }
                val urlIdx = headers.indexOfFirst { it in listOf("url", "website", "login_uri", "uri", "domain") }
                val userIdx = headers.indexOfFirst { it in listOf("username", "login_username", "email", "user") }
                val passIdx = headers.indexOfFirst { it in listOf("password", "login_password", "pass", "secret") }
                val notesIdx = headers.indexOfFirst { it in listOf("notes", "note", "comments") }
                val totpIdx = headers.indexOfFirst { it in listOf("totp", "login_totp", "otp") }

                val dek = VaultSessionManager.requireDek()
                try {
                    val toInsert = mutableListOf<EncryptedVaultEntryEntity>()
                    for (i in 1 until lines.size) {
                        val cols = parseCsvRow(lines[i])
                        val title = cols.getOrNull(titleIdx)?.trim().orEmpty()
                        val url = cols.getOrNull(urlIdx)?.trim().orEmpty()
                        val username = cols.getOrNull(userIdx)?.trim().orEmpty()
                        val password = cols.getOrNull(passIdx)?.trim().orEmpty()
                        val notes = cols.getOrNull(notesIdx)?.trim().orEmpty()
                        val totp = cols.getOrNull(totpIdx)?.trim().orEmpty()

                        if (title.isBlank() && url.isBlank() && username.isBlank()) continue
                        val entry = VaultEntry(
                            vaultId = targetVaultId,
                            title = title.ifBlank { url.removePrefix("https://").removePrefix("http://").substringBefore("/") },
                            category = CredentialCategory.WEBSITE,
                            username = username,
                            password = password,
                            url = url,
                            notes = notes,
                            totpSecret = totp
                        )
                        toInsert.add(encryptEntry(entry, dek))
                    }
                    entryDao.upsertAll(toInsert)
                    logEvent(
                        "CSV Vault Import",
                        "Imported & encrypted ${toInsert.size} credentials from CSV.",
                        SecuritySeverity.SUCCESS
                    )
                    toInsert.size
                } finally {
                    CryptoEngine.wipe(dek)
                }
            }
        }

    /**
     * Used by CyberVaultAutofillService when the vault is actively unlocked in memory.
     */
    suspend fun getDecryptedActiveEntriesSnapshot(): List<VaultEntry> = withContext(Dispatchers.Default) {
        val dek = VaultSessionManager.getDekOrNull() ?: return@withContext emptyList()
        try {
            entryDao.getAllEntriesOnce()
                .filter { it.deletedAt == null }
                .mapNotNull { decryptEntity(it, dek) }
        } finally {
            CryptoEngine.wipe(dek)
        }
    }

    private suspend fun ensureDefaultFolders() {
        if (folderDao.count() == 0) {
            val now = System.currentTimeMillis()
            folderDao.upsertAll(
                listOf(
                    VaultFolderEntity("personal", "Personal", "Daily logins, banking & personal identity", "shield", now),
                    VaultFolderEntity("work", "Work & Enterprise", "Corporate SSO, VPN & productivity", "business", now + 1),
                    VaultFolderEntity("infra", "Infrastructure", "SSH keys, servers, databases & API tokens", "terminal", now + 2)
                )
            )
        }
    }

    private fun encryptEntry(entry: VaultEntry, dek: ByteArray): EncryptedVaultEntryEntity {
        val payloadJson = entryToJson(entry).toString()
        val ciphertext = CryptoEngine.encryptString(payloadJson, dek)
        return EncryptedVaultEntryEntity(
            id = entry.id,
            vaultId = entry.vaultId,
            category = entry.category.name,
            isFavorite = entry.favorite,
            encryptedPayload = ciphertext,
            createdAt = entry.createdAt,
            updatedAt = entry.updatedAt,
            deletedAt = entry.deletedAt
        )
    }

    private fun decryptEntity(entity: EncryptedVaultEntryEntity, dek: ByteArray): VaultEntry? {
        return runCatching {
            val jsonStr = CryptoEngine.decryptString(entity.encryptedPayload, dek)
            val parsed = jsonToEntry(JSONObject(jsonStr))
            parsed.copy(
                id = entity.id,
                vaultId = entity.vaultId,
                deletedAt = entity.deletedAt,
                createdAt = entity.createdAt,
                updatedAt = entity.updatedAt
            )
        }.getOrNull()
    }

    private fun entryToJson(entry: VaultEntry): JSONObject = JSONObject().apply {
        put("id", entry.id)
        put("vaultId", entry.vaultId)
        put("title", entry.title)
        put("category", entry.category.name)
        put("customCategory", entry.customCategory)
        put("username", entry.username)
        put("email", entry.email)
        put("password", entry.password)
        put("url", entry.url)
        put("notes", entry.notes)
        put("tags", JSONArray().apply { entry.tags.forEach { put(it) } })
        put("totpSecret", entry.totpSecret)
        put("favorite", entry.favorite)
        put("createdAt", entry.createdAt)
        put("updatedAt", entry.updatedAt)
        put("breachCount", entry.breachCount)
        put("customFields", JSONObject().apply {
            entry.customFields.forEach { (k, v) -> put(k, v) }
        })
    }

    private fun jsonToEntry(obj: JSONObject): VaultEntry {
        val customObj = obj.optJSONObject("customFields")
        val customMap = mutableMapOf<String, String>()
        if (customObj != null) {
            val keys = customObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                customMap[key] = customObj.optString(key, "")
            }
        }
        val tagsArr = obj.optJSONArray("tags")
        val tagsList = buildList {
            if (tagsArr != null) {
                for (i in 0 until tagsArr.length()) {
                    val t = tagsArr.optString(i).trim()
                    if (t.isNotEmpty()) add(t)
                }
            }
        }
        return VaultEntry(
            id = obj.optString("id", UUID.randomUUID().toString()),
            vaultId = obj.optString("vaultId", "personal"),
            title = obj.optString("title", "Untitled"),
            category = CredentialCategory.fromName(obj.optString("category", CredentialCategory.WEBSITE.name)),
            customCategory = obj.optString("customCategory", ""),
            username = obj.optString("username", ""),
            email = obj.optString("email", ""),
            password = obj.optString("password", ""),
            url = obj.optString("url", ""),
            notes = obj.optString("notes", ""),
            tags = tagsList,
            totpSecret = obj.optString("totpSecret", ""),
            favorite = obj.optBoolean("favorite", false),
            customFields = customMap,
            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
            breachCount = obj.optInt("breachCount", -1)
        )
    }

    private fun parseCsvRow(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    current.append('"')
                    i++
                }
                c == '"' -> inQuotes = !inQuotes
                c == ',' && !inQuotes -> {
                    result.add(current.toString())
                    current.clear()
                }
                else -> current.append(c)
            }
            i++
        }
        result.add(current.toString())
        return result
    }
}
