package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Screenshot
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.domain.model.VaultThemeMode
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.glassTextFieldColors
import com.example.ui.theme.SecurityCritical
import com.example.ui.theme.SecuritySafe
import com.example.viewmodel.CyberVaultUiState
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    state: CyberVaultUiState,
    onToggleBiometric: (Boolean, Boolean) -> Unit,
    onConfigurePin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onChangeMasterPassword: (String, String, (Boolean, String) -> Unit) -> Unit,
    onUpdateAutoLock: (Int) -> Unit,
    onUpdateClipboardClear: (Int) -> Unit,
    onUpdateRequireBiometricReveal: (Boolean) -> Unit,
    onUpdateTheme: (VaultThemeMode) -> Unit,
    onUpdateBlockScreenshots: (Boolean) -> Unit,
    onUpdateSecurityAlerts: (Boolean) -> Unit,
    onUpdateHapticFeedback: (Boolean) -> Unit,
    onUpdateLanguage: (String) -> Unit,
    onExportEncryptedBackup: suspend (String) -> Result<String>,
    onImportEncryptedBackup: (String, String) -> Unit,
    onImportCsv: (String) -> Unit,
    onOpenSecureTrash: () -> Unit,
    onOpenSecurityHistory: () -> Unit,
    onPostStatus: (String) -> Unit,
    onLockNow: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showImportBackupDialog by remember { mutableStateOf(false) }
    var pendingExportJson by remember { mutableStateOf<String?>(null) }
    var pendingImportBackupText by remember { mutableStateOf<String?>(null) }
    var infoModalTitle by remember { mutableStateOf<String?>(null) }
    var infoModalBody by remember { mutableStateOf("") }

    // Zero-permission SAF Export Encrypted JSON
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val payload = pendingExportJson
        pendingExportJson = null
        if (uri != null && payload != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(payload.toByteArray()) }
                onPostStatus("Encrypted backup saved.")
            }.onFailure { onPostStatus("Failed to write backup file.") }
        }
    }

    // Zero-permission SAF Restore Encrypted JSON
    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!text.isNullOrBlank()) {
                    pendingImportBackupText = text
                    showImportBackupDialog = true
                }
            }.onFailure { onPostStatus("Could not read backup file.") }
        }
    }

    // Zero-permission SAF Import CSV
    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val csv = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!csv.isNullOrBlank()) onImportCsv(csv)
            }.onFailure { onPostStatus("Could not read CSV file.") }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = cs.onBackground
            )
            Text(
                text = "Security, preferences, data management & autofill",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }

        // SECTION 1: SECURITY
        item {
            SectionHeader(title = "Security")
            Spacer(modifier = Modifier.height(10.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SimpleSettingSwitch(
                    icon = Icons.Filled.Fingerprint,
                    title = "Fingerprint Authentication",
                    subtitle = state.biometricCapabilities.statusMessage,
                    checked = state.settings.fingerprintEnabled,
                    onCheckedChange = { on -> onToggleBiometric(on, state.settings.faceAuthEnabled) },
                    testTag = "settings_fingerprint_switch"
                )
                Spacer(modifier = Modifier.height(12.dp))
                SimpleSettingSwitch(
                    icon = Icons.Filled.Face,
                    title = "Face Authentication",
                    subtitle = "Android BiometricPrompt face unlock",
                    checked = state.settings.faceAuthEnabled,
                    onCheckedChange = { on -> onToggleBiometric(state.settings.fingerprintEnabled, on) },
                    testTag = "settings_face_switch"
                )
                Spacer(modifier = Modifier.height(12.dp))
                SimpleSettingSwitch(
                    icon = Icons.Filled.Shield,
                    title = "Re-authentication on Reveal",
                    subtitle = "Require biometric or password check before revealing secrets",
                    checked = state.settings.requireBiometricReveal,
                    onCheckedChange = onUpdateRequireBiometricReveal,
                    testTag = "settings_reauth_switch"
                )
                Spacer(modifier = Modifier.height(12.dp))
                SimpleSettingSwitch(
                    icon = Icons.Filled.Screenshot,
                    title = "Block Screenshots",
                    subtitle = "Apply FLAG_SECURE to hide vault captures",
                    checked = state.settings.blockScreenshots,
                    onCheckedChange = onUpdateBlockScreenshots,
                    testTag = "settings_flag_secure_switch"
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { showChangePasswordDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("settings_change_master_button")
                    ) {
                        Icon(Icons.Filled.Key, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Master Pass")
                    }
                    OutlinedButton(
                        onClick = { showPinDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("settings_pin_button")
                    ) {
                        Icon(Icons.Filled.Pin, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (state.settings.pinEnabled) "PIN: On" else "Set PIN")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text("Auto-Lock Duration", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(8.dp))
                val lockOptions = listOf(60 to "1m", 300 to "5m", 900 to "15m", 0 to "Off")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(lockOptions) { (sec, label) ->
                        val selected = state.settings.autoLockSeconds == sec
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateAutoLock(sec) },
                            label = { Text(label) },
                            shape = RoundedCornerShape(14.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color.White.copy(alpha = 0.78f),
                                selectedContainerColor = cs.primary,
                                selectedLabelColor = Color.White
                            ),
                            border = BorderStroke(1.dp, if (selected) cs.primary else Color(0xFFCCE0FA))
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text("Clipboard Auto-Clear", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(8.dp))
                val clipOptions = listOf(15 to "15s", 30 to "30s", 60 to "60s", 0 to "Off")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(clipOptions) { (sec, label) ->
                        val selected = state.settings.clipboardClearSeconds == sec
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateClipboardClear(sec) },
                            label = { Text(label) },
                            shape = RoundedCornerShape(14.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color.White.copy(alpha = 0.78f),
                                selectedContainerColor = cs.primary,
                                selectedLabelColor = Color.White
                            ),
                            border = BorderStroke(1.dp, if (selected) cs.primary else Color(0xFFCCE0FA))
                        )
                    }
                }
            }
        }

        // SECTION 2: PREFERENCES
        item {
            SectionHeader(title = "Preferences")
            Spacer(modifier = Modifier.height(10.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Palette, null, tint = cs.primary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("White & Blue Light Theme", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(VaultThemeMode.entries) { mode ->
                        val selected = state.settings.themeMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateTheme(mode) },
                            label = { Text(mode.displayName) },
                            shape = RoundedCornerShape(14.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color.White.copy(alpha = 0.78f),
                                selectedContainerColor = cs.primary,
                                selectedLabelColor = Color.White
                            ),
                            border = BorderStroke(1.dp, if (selected) cs.primary else Color(0xFFCCE0FA)),
                            modifier = Modifier.testTag("settings_theme_${mode.name.lowercase()}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                SimpleSettingSwitch(
                    icon = Icons.Filled.Notifications,
                    title = "Security Notifications",
                    subtitle = "Alerts for weak, reused & failed logins",
                    checked = state.settings.securityAlertsEnabled,
                    onCheckedChange = onUpdateSecurityAlerts,
                    testTag = "settings_notifications_switch"
                )
                Spacer(modifier = Modifier.height(12.dp))
                SimpleSettingSwitch(
                    icon = Icons.Filled.Vibration,
                    title = "Haptic Feedback",
                    subtitle = "Subtle tactile confirmation on vault actions",
                    checked = state.settings.hapticFeedbackEnabled,
                    onCheckedChange = onUpdateHapticFeedback,
                    testTag = "settings_haptic_switch"
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Language, null, tint = cs.primary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Language", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                val languages = listOf("English", "Hindi", "Spanish", "German")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(languages) { lang ->
                        val selected = state.settings.language == lang
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateLanguage(lang) },
                            label = { Text(lang) },
                            shape = RoundedCornerShape(14.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color.White.copy(alpha = 0.78f),
                                selectedContainerColor = cs.primary,
                                selectedLabelColor = Color.White
                            ),
                            border = BorderStroke(1.dp, if (selected) cs.primary else Color(0xFFCCE0FA))
                        )
                    }
                }
            }
        }

        // SECTION 3: DATA MANAGEMENT & AUTOFILL
        item {
            SectionHeader(title = "Data Management & Autofill")
            Spacer(modifier = Modifier.height(10.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CloudOff, null, tint = SecuritySafe, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Offline Mode Active", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("100% local Room + AES-256 storage", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                    }
                    StatusPill("Offline", SecuritySafe)
                }

                Spacer(modifier = Modifier.height(14.dp))
                OutlinedButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            runCatching {
                                val intent = Intent(Settings.ACTION_REQUEST_SET_AUTOFILL_SERVICE).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                context.startActivity(intent)
                            }.onFailure { onPostStatus("Open Android Settings -> Passwords & Autofill.") }
                        } else {
                            onPostStatus("Android Autofill requires Android 8.0+.")
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_autofill_button")
                ) {
                    Icon(Icons.Filled.VerifiedUser, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Enable Android Autofill & Browser Sync")
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { showExportDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Icon(Icons.Filled.Upload, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export JSON")
                    }
                    OutlinedButton(
                        onClick = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Icon(Icons.Filled.Download, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restore")
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { importCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*")) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Text("Import CSV")
                    }
                    OutlinedButton(
                        onClick = onOpenSecureTrash,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Icon(Icons.Filled.DeleteOutline, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Trash (${state.trashedEntries.size})")
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenSecurityHistory,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Icon(Icons.Filled.History, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Security Activity History (${state.securityEvents.size})")
                }
            }
        }

        // SECTION 4: ABOUT & R&D BY MEET PATEL
        item {
            SectionHeader(title = "About")
            Spacer(modifier = Modifier.height(10.dp))
            GlassCard(
                contentPadding = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_about_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("CYBERVAULT", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("R&D by Meet Patel", style = MaterialTheme.typography.labelLarge, color = cs.primary)
                        Text("Version 1.0.0 • Zero-Knowledge Architecture", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                    Icon(Icons.Filled.Info, null, tint = cs.primary)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(
                        onClick = {
                            infoModalTitle = "Privacy Policy"
                            infoModalBody = "CYBERVAULT operates strictly offline-first with zero-knowledge AES-256-GCM encryption and Argon2id key derivation. Your master password, biometric data, and credentials are never stored in plaintext and never transmitted to any AI or cloud server."
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Privacy Policy") }
                    TextButton(
                        onClick = {
                            infoModalTitle = "Terms & Conditions"
                            infoModalBody = "CYBERVAULT encrypts all vault records exclusively on your device. Keep your 24-character Recovery Key stored safely offline; lost master passwords cannot be recovered without it."
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Terms") }
                }
            }
        }

        // Lock Vault Now
        item {
            OutlinedButton(
                onClick = onLockNow,
                border = BorderStroke(1.2.dp, SecurityCritical.copy(alpha = 0.45f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White.copy(alpha = 0.80f),
                    contentColor = SecurityCritical
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("settings_lock_vault_button"),
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(Icons.Filled.Lock, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Lock Vault Now")
            }
        }
    }

    if (showChangePasswordDialog) {
        ChangePasswordModal(
            onDismiss = { showChangePasswordDialog = false },
            onSubmit = { cur, newPass, cb -> onChangeMasterPassword(cur, newPass, cb) }
        )
    }

    if (showPinDialog) {
        ConfigurePinModal(
            pinEnabled = state.settings.pinEnabled,
            onDismiss = { showPinDialog = false },
            onSavePin = { pin -> onConfigurePin(pin); showPinDialog = false },
            onDisablePin = { onDisablePin(); showPinDialog = false }
        )
    }

    if (showExportDialog) {
        BackupPassphraseModal(
            title = "Export Encrypted Backup",
            actionLabel = "Encrypt & Save",
            onDismiss = { showExportDialog = false },
            onConfirm = { pass ->
                showExportDialog = false
                scope.launch {
                    onExportEncryptedBackup(pass)
                        .onSuccess { json ->
                            pendingExportJson = json
                            exportLauncher.launch("cybervault-backup-encrypted.json")
                        }
                        .onFailure { e -> onPostStatus(e.message ?: "Export failed.") }
                }
            }
        )
    }

    if (showImportBackupDialog && pendingImportBackupText != null) {
        BackupPassphraseModal(
            title = "Decrypt Backup Archive",
            actionLabel = "Restore Vault",
            onDismiss = { showImportBackupDialog = false; pendingImportBackupText = null },
            onConfirm = { pass ->
                val raw = pendingImportBackupText!!
                showImportBackupDialog = false
                pendingImportBackupText = null
                onImportEncryptedBackup(raw, pass)
            }
        )
    }

    if (infoModalTitle != null) {
        AlertDialog(
            onDismissRequest = { infoModalTitle = null },
            containerColor = Color(0xFFF7FAFF),
            title = { Text(infoModalTitle!!) },
            text = { Text(infoModalBody, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = { Button(onClick = { infoModalTitle = null }) { Text("Done") } }
        )
    }
}

@Composable
private fun SimpleSettingSwitch(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = Modifier.testTag(testTag))
    }
}

@Composable
private fun ConfigurePinModal(
    pinEnabled: Boolean,
    onDismiss: () -> Unit,
    onSavePin: (String) -> Unit,
    onDisablePin: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFFF7FAFF),
        title = { Text(if (pinEnabled) "Manage PIN Lock" else "Set Security PIN") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Enter a 4–8 digit PIN wrapped with Argon2id.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pin = it },
                    label = { Text("4–8 Digit PIN") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = glassTextFieldColors()
                )
                if (pinEnabled) {
                    TextButton(onClick = onDisablePin) {
                        Text("Disable PIN Lock", color = SecurityCritical)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSavePin(pin) }, enabled = pin.length >= 4) { Text("Save PIN") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun BackupPassphraseModal(
    title: String,
    actionLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var pass by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFFF7FAFF),
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = pass,
                onValueChange = { pass = it },
                label = { Text("Backup Passphrase (6+ chars)") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = glassTextFieldColors()
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(pass) }, enabled = pass.length >= 6) { Text(actionLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ChangePasswordModal(
    onDismiss: () -> Unit,
    onSubmit: (String, String, (Boolean, String) -> Unit) -> Unit
) {
    var current by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFFF7FAFF),
        title = { Text("Change Master Password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = current,
                    onValueChange = { current = it; error = null },
                    label = { Text("Current Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = glassTextFieldColors()
                )
                OutlinedTextField(
                    value = newPass,
                    onValueChange = { newPass = it; error = null },
                    label = { Text("New Password (8+ chars)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = glassTextFieldColors()
                )
                OutlinedTextField(
                    value = confirm,
                    onValueChange = { confirm = it; error = null },
                    label = { Text("Confirm New Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = glassTextFieldColors()
                )
                if (error != null) {
                    Text(error!!, style = MaterialTheme.typography.bodySmall, color = SecurityCritical)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (newPass != confirm) {
                        error = "Passwords do not match."
                    } else {
                        onSubmit(current, newPass) { ok, msg ->
                            if (ok) onDismiss() else error = msg
                        }
                    }
                },
                enabled = current.isNotBlank() && newPass.length >= 8
            ) { Text("Update") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
