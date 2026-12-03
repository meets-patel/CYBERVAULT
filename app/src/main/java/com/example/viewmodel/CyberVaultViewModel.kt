package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.crypto.BiometricAuthHelper
import com.example.crypto.BiometricCapabilities
import com.example.crypto.VaultSessionManager
import com.example.data.local.AuthPreferencesRepository
import com.example.data.local.CyberVaultDatabase
import com.example.data.repository.AuthResult
import com.example.data.repository.VaultRepository
import com.example.domain.model.CredentialCategory
import com.example.domain.model.SecurityEvent
import com.example.domain.model.SecuritySeverity
import com.example.domain.model.VaultEntry
import com.example.domain.model.VaultFolder
import com.example.domain.model.VaultSettings
import com.example.domain.model.VaultThemeMode
import com.example.security.BreachCheckResult
import com.example.security.BreachChecker
import com.example.security.ClipboardCountdownState
import com.example.security.GeneratedSshKeyPair
import com.example.security.PasswordEngine
import com.example.security.PhishingAnalysis
import com.example.security.PhishingDetector
import com.example.security.SecureClipboardManager
import com.example.security.SshKeyGenerator
import com.example.security.SshKeyType
import com.example.security.VaultHealthReport
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CyberVaultUiState(
    val isLoading: Boolean = true,
    val isVaultInitialized: Boolean = false,
    val isUnlocked: Boolean = false,
    val settings: VaultSettings = VaultSettings(),
    val biometricCapabilities: BiometricCapabilities = BiometricCapabilities(false, false, false, ""),
    val folders: List<VaultFolder> = emptyList(),
    val activeEntries: List<VaultEntry> = emptyList(),
    val trashedEntries: List<VaultEntry> = emptyList(),
    val securityEvents: List<SecurityEvent> = emptyList(),
    val healthReport: VaultHealthReport = PasswordEngine.analyzeVaultHealth(emptyList()),
    val clipboardState: ClipboardCountdownState = ClipboardCountdownState(),
    val pendingRecoveryKey: String? = null,
    val authBusy: Boolean = false,
    val authError: String? = null,
    val statusMessage: String? = null,
    val isScanningBreaches: Boolean = false,
    val breachScanProgress: String = ""
)

class CyberVaultViewModel(application: Application) : AndroidViewModel(application) {

    private val database = CyberVaultDatabase.getInstance(application)
    private val authPrefs = AuthPreferencesRepository(application)
    private val repository = VaultRepository(
        entryDao = database.vaultEntryDao(),
        folderDao = database.vaultFolderDao(),
        eventDao = database.securityEventDao(),
        authPrefs = authPrefs
    )
    private val clipboardManager = SecureClipboardManager(application, viewModelScope)

    private val _pendingRecoveryKey = MutableStateFlow<String?>(null)
    private val _authBusy = MutableStateFlow(false)
    private val _authError = MutableStateFlow<String?>(null)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _isScanningBreaches = MutableStateFlow(false)
    private val _breachScanProgress = MutableStateFlow("")

    private val _singleBreachResult = MutableStateFlow<BreachCheckResult?>(null)
    val singleBreachResult: StateFlow<BreachCheckResult?> = _singleBreachResult.asStateFlow()

    private val _phishingResult = MutableStateFlow<PhishingAnalysis?>(null)
    val phishingResult: StateFlow<PhishingAnalysis?> = _phishingResult.asStateFlow()

    private val _lastGeneratedSsh = MutableStateFlow<GeneratedSshKeyPair?>(null)
    val lastGeneratedSsh: StateFlow<GeneratedSshKeyPair?> = _lastGeneratedSsh.asStateFlow()

    private val biometricCaps = BiometricAuthHelper.checkCapabilities(application)

    private val coreDataFlow = combine(
        repository.settingsFlow,
        VaultSessionManager.isUnlocked,
        repository.foldersFlow,
        repository.activeEntriesFlow,
        repository.trashedEntriesFlow
    ) { settings, unlocked, folders, active, trashed ->
        CoreSnapshot(settings, unlocked, folders, active, trashed)
    }

    private val metaFlow = combine(
        repository.securityEventsFlow,
        clipboardManager.state,
        _pendingRecoveryKey,
        _authBusy,
        _authError
    ) { events, clip, recovery, busy, err ->
        MetaSnapshot(events, clip, recovery, busy, err)
    }

    val uiState: StateFlow<CyberVaultUiState> = combine(
        coreDataFlow,
        metaFlow,
        _statusMessage,
        _isScanningBreaches,
        _breachScanProgress
    ) { core, meta, statusMsg, scanning, progress ->
        CyberVaultUiState(
            isLoading = false,
            isVaultInitialized = core.settings.isVaultInitialized,
            isUnlocked = core.unlocked,
            settings = core.settings,
            biometricCapabilities = biometricCaps,
            folders = core.folders,
            activeEntries = core.active,
            trashedEntries = core.trashed,
            securityEvents = meta.events,
            healthReport = PasswordEngine.analyzeVaultHealth(core.active),
            clipboardState = meta.clip,
            pendingRecoveryKey = meta.recovery,
            authBusy = meta.busy,
            authError = meta.err,
            statusMessage = statusMsg,
            isScanningBreaches = scanning,
            breachScanProgress = progress
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CyberVaultUiState(biometricCapabilities = biometricCaps)
    )

    init {
        // Periodic auto-lock watchdog
        viewModelScope.launch {
            while (true) {
                delay(5000L)
                val timeout = uiState.value.settings.autoLockSeconds
                if (VaultSessionManager.shouldAutoLock(timeout)) {
                    repository.lockVault()
                    repository.logEvent(
                        "Session Auto-Locked",
                        "Inactivity timeout (${timeout}s) wiped DEK from RAM.",
                        SecuritySeverity.INFO
                    )
                }
            }
        }
    }

    fun onUserInteraction() {
        VaultSessionManager.touch()
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun postAuthError(message: String) {
        _authError.value = message
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun postStatusMessage(message: String) {
        _statusMessage.value = message
    }

    fun acknowledgeRecoveryKey() {
        _pendingRecoveryKey.value = null
    }

    fun setupMasterPassword(password: String, confirm: String) {
        if (password.length < 8) {
            _authError.value = "Master password must be at least 8 characters."
            return
        }
        if (password != confirm) {
            _authError.value = "Master passwords do not match."
            return
        }
        viewModelScope.launch {
            _authBusy.value = true
            _authError.value = null
            repository.initializeMasterVault(password)
                .onSuccess { recoveryKey ->
                    _pendingRecoveryKey.value = recoveryKey
                    _statusMessage.value = "AES-256-GCM vault initialized."
                }
                .onFailure { e ->
                    _authError.value = e.message ?: "Failed to initialize vault."
                }
            _authBusy.value = false
        }
    }

    fun unlockWithMasterPassword(password: String) {
        if (password.isBlank()) {
            _authError.value = "Enter your master password."
            return
        }
        viewModelScope.launch {
            _authBusy.value = true
            _authError.value = null
            when (val res = repository.unlockWithMasterPassword(password)) {
                is AuthResult.Success -> _statusMessage.value = "Vault decrypted in memory."
                is AuthResult.Error -> _authError.value = res.message
            }
            _authBusy.value = false
        }
    }

    fun unlockWithPin(pin: String) {
        viewModelScope.launch {
            _authBusy.value = true
            _authError.value = null
            when (val res = repository.unlockWithPin(pin)) {
                is AuthResult.Success -> _statusMessage.value = "Vault unlocked via PIN."
                is AuthResult.Error -> _authError.value = res.message
            }
            _authBusy.value = false
        }
    }

    fun unlockAfterBiometricPrompt() {
        viewModelScope.launch {
            _authBusy.value = true
            _authError.value = null
            when (val res = repository.unlockWithBiometricKeystore()) {
                is AuthResult.Success -> _statusMessage.value = "Biometric unlock verified."
                is AuthResult.Error -> _authError.value = res.message
            }
            _authBusy.value = false
        }
    }

    fun recoverWithKey(recoveryKey: String, newPassword: String, confirmPassword: String) {
        if (newPassword != confirmPassword) {
            _authError.value = "New passwords do not match."
            return
        }
        viewModelScope.launch {
            _authBusy.value = true
            _authError.value = null
            when (val res = repository.recoverVaultWithKey(recoveryKey, newPassword)) {
                is AuthResult.Success -> _statusMessage.value = "Vault recovered & master password rotated."
                is AuthResult.Error -> _authError.value = res.message
            }
            _authBusy.value = false
        }
    }

    fun lockVaultNow() {
        clipboardManager.clearNow()
        repository.lockVault()
        viewModelScope.launch {
            repository.logEvent("Vault Locked Manually", "DEK wiped from volatile memory.", SecuritySeverity.INFO)
        }
    }

    fun saveEntry(entry: VaultEntry) {
        viewModelScope.launch {
            repository.saveEntry(entry)
            _statusMessage.value = "'${entry.title}' encrypted & saved."
        }
    }

    fun toggleFavorite(entry: VaultEntry) {
        viewModelScope.launch { repository.toggleFavorite(entry) }
    }

    fun moveToTrash(entry: VaultEntry) {
        viewModelScope.launch {
            repository.moveToTrash(entry)
            _statusMessage.value = "'${entry.title}' moved to Secure Trash."
        }
    }

    fun restoreFromTrash(entry: VaultEntry) {
        viewModelScope.launch {
            repository.restoreFromTrash(entry)
            _statusMessage.value = "'${entry.title}' restored to vault."
        }
    }

    fun permanentlyDelete(entry: VaultEntry) {
        viewModelScope.launch {
            repository.permanentlyDelete(entry)
            _statusMessage.value = "Credential permanently wiped."
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            repository.emptyTrash()
            _statusMessage.value = "Secure Trash emptied."
        }
    }

    fun createVaultFolder(name: String, description: String) {
        viewModelScope.launch {
            repository.createVaultFolder(name, description)
            _statusMessage.value = "Vault '$name' created."
        }
    }

    fun deleteVaultFolder(id: String) {
        viewModelScope.launch { repository.deleteVaultFolder(id) }
    }

    fun copyToSecureClipboard(label: String, secret: String) {
        if (secret.isBlank()) return
        val timeout = uiState.value.settings.clipboardClearSeconds
        clipboardManager.copySensitive(label, secret, timeout)
        viewModelScope.launch {
            repository.logEvent("Clipboard Copy", "Copied $label (auto-wipe in ${timeout}s).", SecuritySeverity.INFO)
        }
    }

    fun clearClipboardNow() {
        clipboardManager.clearNow()
        _statusMessage.value = "Clipboard wiped."
    }

    fun runSingleBreachCheck(password: String) {
        viewModelScope.launch {
            _isScanningBreaches.value = true
            _singleBreachResult.value = BreachChecker.checkPassword(password)
            _isScanningBreaches.value = false
        }
    }

    fun runFullVaultBreachAudit() {
        val entries = uiState.value.activeEntries.filter { it.hasPasswordSecret }
        if (entries.isEmpty()) {
            _statusMessage.value = "Add password entries before running a breach audit."
            return
        }
        viewModelScope.launch {
            _isScanningBreaches.value = true
            var exposedFound = 0
            entries.forEachIndexed { idx, entry ->
                _breachScanProgress.value = "Checking ${idx + 1}/${entries.size} via k-Anonymity..."
                val result = BreachChecker.checkPassword(entry.password)
                repository.updateBreachResult(entry, result.exposureCount)
                if (result.isBreached) exposedFound++
            }
            val updatedScore = PasswordEngine.analyzeVaultHealth(uiState.value.activeEntries).securityScore
            repository.recordAuditCompleted(updatedScore)
            _isScanningBreaches.value = false
            _breachScanProgress.value = ""
            _statusMessage.value = if (exposedFound > 0) {
                "Audit complete: $exposedFound compromised password(s) detected."
            } else {
                "Audit complete: 0 compromised passwords detected."
            }
        }
    }

    fun analyzePhishingUrl(url: String) {
        _phishingResult.value = PhishingDetector.analyze(url)
    }

    fun generateSshKeyPair(type: SshKeyType, label: String, saveToVault: Boolean, vaultId: String = "infra") {
        viewModelScope.launch {
            val pair = SshKeyGenerator.generate(type, label.ifBlank { "cybervault@device" })
            _lastGeneratedSsh.value = pair
            if (saveToVault) {
                val entry = VaultEntry(
                    vaultId = vaultId,
                    title = label.ifBlank { "${type.algoLabel} Key" },
                    category = CredentialCategory.SSH,
                    username = "root",
                    password = pair.privateKeyPem,
                    customFields = mapOf(
                        "keyType" to type.displayName,
                        "publicKey" to pair.publicKeyOpenSsh,
                        "fingerprint" to pair.fingerprintSha256
                    ),
                    notes = "Generated locally by CyberVault cryptographic SSH generator."
                )
                repository.saveEntry(entry)
                _statusMessage.value = "${type.displayName} keypair saved to SSH Vault."
            } else {
                repository.logEvent("SSH Key Generated", "Generated ${type.displayName} (${pair.fingerprintSha256}).")
            }
        }
    }

    fun toggleBiometric(fingerprint: Boolean, face: Boolean) {
        viewModelScope.launch {
            when (val res = repository.setBiometricEnabled(fingerprint, face)) {
                is AuthResult.Success -> _statusMessage.value = "Biometric settings updated."
                is AuthResult.Error -> _statusMessage.value = res.message
            }
        }
    }

    fun configurePin(pin: String) {
        viewModelScope.launch {
            when (val res = repository.configurePin(pin)) {
                is AuthResult.Success -> _statusMessage.value = "Security PIN enabled."
                is AuthResult.Error -> _statusMessage.value = res.message
            }
        }
    }

    fun disablePin() {
        viewModelScope.launch {
            repository.disablePin()
            _statusMessage.value = "Security PIN disabled."
        }
    }

    fun changeMasterPassword(current: String, newPass: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            when (val res = repository.changeMasterPassword(current, newPass)) {
                is AuthResult.Success -> {
                    _statusMessage.value = "Master password changed successfully."
                    onResult(true, "Master password updated.")
                }
                is AuthResult.Error -> onResult(false, res.message)
            }
        }
    }

    fun updateAutoLock(seconds: Int) = viewModelScope.launch {
        repository.updateAutoLock(seconds)
        _statusMessage.value = "Auto-lock updated."
    }

    fun updateClipboardClear(seconds: Int) = viewModelScope.launch {
        repository.updateClipboardClear(seconds)
        _statusMessage.value = "Clipboard wipe timer updated."
    }

    fun updateTheme(mode: VaultThemeMode) = viewModelScope.launch {
        repository.updateTheme(mode)
    }

    fun updateBlockScreenshots(enabled: Boolean) = viewModelScope.launch {
        repository.updateBlockScreenshots(enabled)
        _statusMessage.value = if (enabled) "Screenshot blocking enabled." else "Screenshot blocking disabled."
    }

    fun updateSecurityAlerts(enabled: Boolean) = viewModelScope.launch {
        repository.updateSecurityAlerts(enabled)
    }

    suspend fun exportEncryptedBackupJson(backupPassphrase: String): Result<String> =
        repository.exportEncryptedBackup(backupPassphrase)

    fun importEncryptedBackupJson(jsonContent: String, backupPassphrase: String) {
        viewModelScope.launch {
            repository.importEncryptedBackup(jsonContent, backupPassphrase)
                .onSuccess { count -> _statusMessage.value = "Restored $count encrypted credentials." }
                .onFailure { e -> _statusMessage.value = e.message ?: "Backup decryption failed." }
        }
    }

    fun importCsv(csvContent: String, vaultId: String = "personal") {
        viewModelScope.launch {
            repository.importFromCsv(csvContent, vaultId)
                .onSuccess { count -> _statusMessage.value = "Imported & encrypted $count credentials from CSV." }
                .onFailure { e -> _statusMessage.value = e.message ?: "CSV import failed." }
        }
    }

    private data class CoreSnapshot(
        val settings: VaultSettings,
        val unlocked: Boolean,
        val folders: List<VaultFolder>,
        val active: List<VaultEntry>,
        val trashed: List<VaultEntry>
    )

    private data class MetaSnapshot(
        val events: List<SecurityEvent>,
        val clip: ClipboardCountdownState,
        val recovery: String?,
        val busy: Boolean,
        val err: String?
    )
}
