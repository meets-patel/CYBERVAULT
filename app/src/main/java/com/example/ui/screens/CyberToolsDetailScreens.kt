package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.domain.model.CredentialCategory
import com.example.security.BreachCheckResult
import com.example.security.PhishingAnalysis
import com.example.security.PhishingRiskLevel
import com.example.ui.components.CategoryBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.components.glassTextFieldColors
import com.example.ui.theme.SecurityCritical
import com.example.ui.theme.SecuritySafe
import com.example.ui.theme.SecurityWarning
import com.example.viewmodel.CyberVaultUiState

@Composable
fun ApiKeyVaultToolScreen(
    state: CyberVaultUiState,
    onBack: () -> Unit,
    onAddApiKey: () -> Unit,
    onCopy: (String, String) -> Unit,
    onOpenEntryDetail: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val apiEntries = remember(state.activeEntries) {
        state.activeEntries.filter { it.category == CredentialCategory.API_KEY }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ToolTopBar("API Key Vault", onBack) }
        item {
            Button(
                onClick = onAddApiKey,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add API Key / Secret Token")
            }
        }
        if (apiEntries.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("No API Keys Stored", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Store cloud IAM keys, webhook secrets, and service tokens encrypted locally.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        } else {
            items(apiEntries, key = { it.id }) { entry ->
                GlassCard(
                    onClick = { onOpenEntryDetail(entry.id) },
                    contentPadding = 14.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        CategoryBadge(entry.category)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(entry.primarySubtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                        if (entry.password.isNotBlank()) {
                            IconButton(onClick = { onCopy("${entry.title} API Key", entry.password) }) {
                                Icon(Icons.Filled.ContentCopy, "Copy API Key", tint = cs.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SecurityAuditToolScreen(
    state: CyberVaultUiState,
    onBack: () -> Unit,
    onRunFullBreachAudit: () -> Unit,
    onOpenEntryDetail: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val h = state.healthReport

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ToolTopBar("Security Audit Report", onBack) }
        item {
            GlassCard(accentBorder = true, modifier = Modifier.fillMaxWidth()) {
                Text("Vault Cryptographic Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(10.dp))
                AuditRow("Encryption Cipher", "AES-256-GCM (Local Keystore)")
                AuditRow("Key Derivation", "Argon2id (Memory-Hard KDF)")
                AuditRow("Failed Master Logins", "${state.settings.failedMasterAttempts}")
                AuditRow("Weak Passwords", "${h.weakEntries.size}")
                AuditRow("Reused Password Groups", "${h.reusedGroups.size}")
                AuditRow("Old Passwords (90d+)", "${h.oldEntries.size}")
                AuditRow("Insecure HTTP URLs", "${h.httpInsecureEntries.size}")
                AuditRow("Missing 2FA Accounts", "${h.missing2faEntries.size}")
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onRunFullBreachAudit,
                    enabled = !state.isScanningBreaches,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(if (state.isScanningBreaches) "Auditing..." else "Run Live Breach Audit")
                }
            }
        }
        items(h.httpInsecureEntries, key = { "http_${it.id}" }) { entry ->
            GlassCard(onClick = { onOpenEntryDetail(entry.id) }, contentPadding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(entry.url, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                    StatusPill("HTTP", SecurityWarning)
                }
            }
        }
    }
}

@Composable
private fun AuditRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().height(30.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun BreachCheckerToolScreen(
    isScanning: Boolean,
    result: BreachCheckResult?,
    onBack: () -> Unit,
    onCheck: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var candidate by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { ToolTopBar("Password Breach Checker", onBack) }
        item {
            GlassCard(accentBorder = true, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Zero-Knowledge k-Anonymity Lookup",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Only the first 5 characters of the SHA-1 hash are sent over HTTPS. Your password never leaves this device. Works offline against local high-risk hashes too.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = candidate,
                    onValueChange = { candidate = it },
                    label = { Text("Password to check") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    shape = RoundedCornerShape(14.dp),
                    colors = glassTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { onCheck(candidate) },
                    enabled = !isScanning && candidate.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Checking...")
                    } else {
                        Icon(Icons.Filled.Shield, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Check Breach Exposure")
                    }
                }
                if (result != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    StatusPill(
                        text = if (result.isBreached) "Exposed (${result.exposureCount}x)" else "No Breach Detected",
                        color = if (result.isBreached) SecurityCritical else SecuritySafe
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(result.statusNote, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun SecureNotesToolScreen(
    state: CyberVaultUiState,
    onBack: () -> Unit,
    onCreateNote: () -> Unit,
    onOpenEntryDetail: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    var favoritesOnly by remember { mutableStateOf(false) }

    val notes = remember(state.activeEntries, query, favoritesOnly) {
        state.activeEntries.filter {
            it.category == CredentialCategory.SECURE_NOTE &&
                (!favoritesOnly || it.favorite) &&
                (query.isBlank() || it.title.contains(query, true) || it.notes.contains(query, true))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ToolTopBar("Secure Notes", onBack) }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search encrypted notes...") },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = cs.primary) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = glassTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = favoritesOnly,
                    onClick = { favoritesOnly = !favoritesOnly },
                    leadingIcon = { Icon(Icons.Filled.Star, null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Favorites") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = cs.primary,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White
                    )
                )
                Button(onClick = onCreateNote, shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Note")
                }
            }
        }
        if (notes.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("No Secure Notes Found", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Create encrypted notes protected by biometric verification before revealing content.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        } else {
            items(notes, key = { it.id }) { note ->
                GlassCard(onClick = { onOpenEntryDetail(note.id) }, contentPadding = 16.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CategoryBadge(CredentialCategory.SECURE_NOTE)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(note.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "Tap to verify & view protected note",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HealthAnalyzerToolScreen(
    state: CyberVaultUiState,
    phishingResult: PhishingAnalysis?,
    onBack: () -> Unit,
    onAnalyzePhishing: (String) -> Unit,
    onOpenEntryDetail: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var urlInput by remember { mutableStateOf("") }
    val wifiEntries = remember(state.activeEntries) {
        state.activeEntries.filter { it.category == CredentialCategory.WIFI }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { ToolTopBar("Health & Phishing Analyzer", onBack) }
        item {
            GlassCard(accentBorder = true, modifier = Modifier.fillMaxWidth()) {
                Text("Phishing Domain Inspector", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("Paste login URL to verify") },
                    placeholder = { Text("https://accounts.google.com") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = glassTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { onAnalyzePhishing(urlInput) },
                    enabled = urlInput.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Inspect URL")
                }
                if (phishingResult != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    val riskColor = when (phishingResult.riskLevel) {
                        PhishingRiskLevel.SAFE -> SecuritySafe
                        PhishingRiskLevel.SUSPICIOUS -> SecurityWarning
                        PhishingRiskLevel.HIGH_RISK -> SecurityCritical
                    }
                    StatusPill("${phishingResult.riskLevel.label} (Score ${phishingResult.riskScore})", riskColor)
                    Spacer(modifier = Modifier.height(6.dp))
                    phishingResult.warnings.forEach { reason ->
                        Text("• $reason", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                }
            }
        }

        if (wifiEntries.isNotEmpty()) {
            item {
                Text("Saved Wi-Fi Networks", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            items(wifiEntries, key = { it.id }) { wifi ->
                GlassCard(onClick = { onOpenEntryDetail(wifi.id) }, contentPadding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Wifi, null, tint = cs.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(wifi.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(wifi.primarySubtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
