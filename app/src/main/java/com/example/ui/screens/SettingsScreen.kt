package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Screenshot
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.domain.model.VaultThemeMode
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.glassTextFieldColors
import com.example.ui.theme.SecurityCritical
import com.example.viewmodel.CyberVaultUiState

@Composable
fun SettingsScreen(
    state: CyberVaultUiState,
    onToggleBiometric: (Boolean, Boolean) -> Unit,
    onChangeMasterPassword: (String, String, (Boolean, String) -> Unit) -> Unit,
    onUpdateAutoLock: (Int) -> Unit,
    onUpdateClipboardClear: (Int) -> Unit,
    onUpdateTheme: (VaultThemeMode) -> Unit,
    onUpdateBlockScreenshots: (Boolean) -> Unit,
    onLockNow: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    val biometricOn = state.settings.fingerprintEnabled || state.settings.faceAuthEnabled

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineMedium, color = cs.onBackground)
            Text(
                text = "Security, privacy, and glass appearance",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }

        // Security Group
        item {
            SectionHeader(title = "Security")
            Spacer(modifier = Modifier.height(10.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SimpleSettingSwitch(
                    icon = Icons.Filled.Fingerprint,
                    title = "Biometric Unlock",
                    subtitle = "Use Fingerprint or Face ID to unlock",
                    checked = biometricOn,
                    onCheckedChange = { enabled -> onToggleBiometric(enabled, enabled) },
                    testTag = "settings_fingerprint_switch"
                )
                Spacer(modifier = Modifier.height(12.dp))
                SimpleSettingSwitch(
                    icon = Icons.Filled.Screenshot,
                    title = "Block Screenshots",
                    subtitle = "Hide vault from screen capture",
                    checked = state.settings.blockScreenshots,
                    onCheckedChange = onUpdateBlockScreenshots,
                    testTag = "settings_flag_secure_switch"
                )
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedButton(
                    onClick = { showChangePasswordDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_change_master_button")
                ) {
                    Icon(Icons.Filled.Key, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Change Master Password")
                }
            }
        }

        // Auto-Lock & Clipboard Group
        item {
            SectionHeader(title = "Privacy Timers")
            Spacer(modifier = Modifier.height(10.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Auto-Lock Vault", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(8.dp))
                val lockOptions = listOf(60 to "1 min", 300 to "5 min", 900 to "15 min", 0 to "Off")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(lockOptions) { (sec, label) ->
                        val selected = state.settings.autoLockSeconds == sec
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateAutoLock(sec) },
                            label = { Text(label) },
                            shape = RoundedCornerShape(14.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color.White.copy(alpha = 0.65f),
                                selectedContainerColor = cs.primary,
                                selectedLabelColor = Color.White
                            ),
                            border = BorderStroke(1.dp, if (selected) cs.primary else Color.White),
                            modifier = Modifier.testTag("settings_autolock_$sec")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text("Clear Copied Passwords", style = MaterialTheme.typography.titleSmall)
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
                                containerColor = Color.White.copy(alpha = 0.65f),
                                selectedContainerColor = cs.primary,
                                selectedLabelColor = Color.White
                            ),
                            border = BorderStroke(1.dp, if (selected) cs.primary else Color.White)
                        )
                    }
                }
            }
        }

        // Glass Theme Selector
        item {
            SectionHeader(title = "Glass Theme")
            Spacer(modifier = Modifier.height(10.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Palette, null, tint = cs.primary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("White & Light Blue Tint", style = MaterialTheme.typography.titleSmall)
                }
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(VaultThemeMode.entries) { mode ->
                        val selected = state.settings.themeMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateTheme(mode) },
                            label = { Text(mode.displayName) },
                            shape = RoundedCornerShape(14.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color.White.copy(alpha = 0.65f),
                                selectedContainerColor = cs.primary,
                                selectedLabelColor = Color.White
                            ),
                            border = BorderStroke(1.dp, if (selected) cs.primary else Color.White),
                            modifier = Modifier.testTag("settings_theme_${mode.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Lock Now
        item {
            OutlinedButton(
                onClick = onLockNow,
                border = BorderStroke(1.2.dp, SecurityCritical.copy(alpha = 0.45f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White.copy(alpha = 0.65f),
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
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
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
