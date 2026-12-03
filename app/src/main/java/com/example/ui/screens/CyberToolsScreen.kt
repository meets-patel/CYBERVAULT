package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.PhonelinkLock
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.CredentialCategory
import com.example.domain.model.VaultEntry
import com.example.security.BreachCheckResult
import com.example.security.GeneratedSshKeyPair
import com.example.security.PasswordEngine
import com.example.security.PhishingAnalysis
import com.example.security.SshKeyType
import com.example.security.TotpEngine
import com.example.ui.components.GlassCard
import com.example.ui.components.QrScannerDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.StrengthProgressBar
import com.example.ui.components.glassTextFieldColors
import com.example.ui.theme.CyberDeepBlue
import com.example.ui.theme.CyberSkyBlue
import com.example.ui.theme.CyberSkyBlueSoft
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SecuritySafe
import com.example.ui.theme.SecurityWarning
import com.example.viewmodel.CyberVaultUiState
import kotlinx.coroutines.delay

enum class CyberToolType(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
) {
    PASSWORD_GENERATOR("Password Generator", "Cryptographic random & passphrases", Icons.Filled.Password, CyberSkyBlue),
    STRENGTH_CHECKER("Strength Checker", "Entropy bits & crack time", Icons.Filled.Speed, CyberDeepBlue),
    TOTP_AUTH("TOTP Authenticator", "Live 2FA 6-digit codes", Icons.Filled.PhonelinkLock, Color(0xFF0284C7)),
    QR_SCANNER("QR Code Scanner", "Scan 2FA otpauth:// QR", Icons.Filled.QrCodeScanner, Color(0xFF2563EB)),
    SSH_KEY_VAULT("SSH Key Vault", "Ed25519 / RSA keypair tool", Icons.Filled.Terminal, Color(0xFF1D4ED8)),
    API_KEY_VAULT("API Key Vault", "Tokens & secret endpoints", Icons.Filled.Key, Color(0xFF4F46E5)),
    SECURITY_AUDIT("Security Audit", "Full vulnerability report", Icons.Filled.Security, CyberSkyBlue),
    BREACH_CHECKER("Breach Checker", "Zero-knowledge k-Anonymity", Icons.Filled.Shield, SecuritySafe),
    SECURE_NOTES("Secure Notes", "Biometric-gated private notes", Icons.Filled.Description, SecurityWarning),
    HEALTH_ANALYZER("Health Analyzer", "Phishing, Wi-Fi & hygiene", Icons.Filled.HealthAndSafety, CyberSkyBlueSoft)
}

@Composable
fun CyberToolsScreen(
    state: CyberVaultUiState,
    singleBreachResult: BreachCheckResult?,
    phishingResult: PhishingAnalysis?,
    lastGeneratedSsh: GeneratedSshKeyPair?,
    onCopy: (String, String) -> Unit,
    onSaveEntry: (VaultEntry) -> Unit,
    onOpenEntryDetail: (String) -> Unit,
    onCreateCategoryEntry: (CredentialCategory) -> Unit,
    onRunSingleBreachCheck: (String) -> Unit,
    onRunFullBreachAudit: () -> Unit,
    onAnalyzePhishing: (String) -> Unit,
    onGenerateSshKey: (SshKeyType, String, Boolean) -> Unit
) {
    var activeTool by remember { mutableStateOf<CyberToolType?>(null) }
    var showQrScanner by remember { mutableStateOf(false) }

    if (activeTool != null) {
        BackHandler { activeTool = null }
        when (activeTool!!) {
            CyberToolType.PASSWORD_GENERATOR -> PasswordGeneratorToolScreen(
                onBack = { activeTool = null },
                onCopy = onCopy
            )
            CyberToolType.STRENGTH_CHECKER -> StrengthCheckerToolScreen(
                onBack = { activeTool = null }
            )
            CyberToolType.TOTP_AUTH -> TotpAuthenticatorToolScreen(
                state = state,
                onBack = { activeTool = null },
                onCopy = onCopy,
                onSaveEntry = onSaveEntry,
                onOpenQrScanner = { showQrScanner = true }
            )
            CyberToolType.QR_SCANNER -> TotpAuthenticatorToolScreen(
                state = state,
                onBack = { activeTool = null },
                onCopy = onCopy,
                onSaveEntry = onSaveEntry,
                onOpenQrScanner = { showQrScanner = true },
                autoOpenScanner = true
            )
            CyberToolType.SSH_KEY_VAULT -> SshKeyVaultToolScreen(
                state = state,
                lastGeneratedSsh = lastGeneratedSsh,
                onBack = { activeTool = null },
                onGenerateSshKey = onGenerateSshKey,
                onCopy = onCopy,
                onOpenEntryDetail = onOpenEntryDetail
            )
            CyberToolType.API_KEY_VAULT -> ApiKeyVaultToolScreen(
                state = state,
                onBack = { activeTool = null },
                onAddApiKey = { onCreateCategoryEntry(CredentialCategory.API_KEY) },
                onCopy = onCopy,
                onOpenEntryDetail = onOpenEntryDetail
            )
            CyberToolType.SECURITY_AUDIT -> SecurityAuditToolScreen(
                state = state,
                onBack = { activeTool = null },
                onRunFullBreachAudit = onRunFullBreachAudit,
                onOpenEntryDetail = onOpenEntryDetail
            )
            CyberToolType.BREACH_CHECKER -> BreachCheckerToolScreen(
                isScanning = state.isScanningBreaches,
                result = singleBreachResult,
                onBack = { activeTool = null },
                onCheck = onRunSingleBreachCheck
            )
            CyberToolType.SECURE_NOTES -> SecureNotesToolScreen(
                state = state,
                onBack = { activeTool = null },
                onCreateNote = { onCreateCategoryEntry(CredentialCategory.SECURE_NOTE) },
                onOpenEntryDetail = onOpenEntryDetail
            )
            CyberToolType.HEALTH_ANALYZER -> HealthAnalyzerToolScreen(
                state = state,
                phishingResult = phishingResult,
                onBack = { activeTool = null },
                onAnalyzePhishing = onAnalyzePhishing,
                onOpenEntryDetail = onOpenEntryDetail
            )
        }
    } else {
        val cs = MaterialTheme.colorScheme
        val toolPairs = remember { CyberToolType.entries.chunked(2) }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Cybersecurity Tools",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onBackground
                )
                Text(
                    text = "10 dedicated cryptographic utilities powered locally",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            items(toolPairs) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { tool ->
                        ToolGridCard(
                            tool = tool,
                            onClick = {
                                if (tool == CyberToolType.QR_SCANNER) {
                                    activeTool = CyberToolType.TOTP_AUTH
                                    showQrScanner = true
                                } else {
                                    activeTool = tool
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    if (showQrScanner) {
        QrScannerDialog(
            onDismiss = { showQrScanner = false },
            onQrScanned = { scanned ->
                val parsed = TotpEngine.parseOtpAuthUri(scanned)
                if (parsed != null) {
                    onSaveEntry(
                        VaultEntry(
                            title = parsed.issuer.ifBlank { parsed.accountName.ifBlank { "2FA Account" } },
                            category = CredentialCategory.WEBSITE,
                            username = parsed.accountName,
                            totpSecret = scanned,
                            notes = "Added via CyberVault QR TOTP Scanner."
                        )
                    )
                }
                showQrScanner = false
            }
        )
    }
}

@Composable
private fun ToolGridCard(
    tool: CyberToolType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    GlassCard(
        onClick = onClick,
        contentPadding = 16.dp,
        cornerRadius = 22.dp,
        modifier = modifier.testTag("tool_card_${tool.name.lowercase()}")
    ) {
        Surface(
            modifier = Modifier.size(44.dp),
            shape = RoundedCornerShape(14.dp),
            color = tool.accent.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, Color.White)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(tool.icon, null, tint = tool.accent, modifier = Modifier.size(22.dp))
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = tool.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = cs.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = tool.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ToolTopBar(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.White.copy(alpha = 0.84f),
            border = BorderStroke(1.dp, Color.White)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("tool_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun PasswordGeneratorToolScreen(
    onBack: () -> Unit,
    onCopy: (String, String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var passphraseMode by remember { mutableStateOf(false) }
    var length by remember { mutableFloatStateOf(20f) }
    var wordCount by remember { mutableFloatStateOf(5f) }
    var upper by remember { mutableStateOf(true) }
    var lower by remember { mutableStateOf(true) }
    var digits by remember { mutableStateOf(true) }
    var symbols by remember { mutableStateOf(true) }
    var excludeAmbiguous by remember { mutableStateOf(false) }

    fun nextPassword(): String = if (passphraseMode) {
        PasswordEngine.generatePassphrase(wordCount = wordCount.toInt())
    } else {
        PasswordEngine.generatePassword(
            length = length.toInt(),
            includeUpper = upper,
            includeLower = lower,
            includeDigits = digits,
            includeSymbols = symbols,
            excludeAmbiguous = excludeAmbiguous
        )
    }

    var generated by remember { mutableStateOf(nextPassword()) }
    val strength = remember(generated) { PasswordEngine.evaluateStrength(generated) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { ToolTopBar("Password Generator", onBack) }
        item {
            GlassCard(accentBorder = true, modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !passphraseMode,
                        onClick = { passphraseMode = false; generated = nextPassword() },
                        label = { Text("Random") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cs.primary,
                            selectedLabelColor = Color.White
                        )
                    )
                    FilterChip(
                        selected = passphraseMode,
                        onClick = { passphraseMode = true; generated = nextPassword() },
                        label = { Text("Passphrase") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cs.primary,
                            selectedLabelColor = Color.White
                        )
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = generated,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 18.sp
                        ),
                        color = cs.primary,
                        modifier = Modifier.padding(16.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                StrengthProgressBar(
                    score = strength.score,
                    label = "${strength.level.label} • ${strength.entropyBits.toInt()} bits • ${strength.crackTimeEstimate}"
                )

                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onCopy("Generated Password", generated) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy")
                    }
                    OutlinedButton(
                        onClick = { generated = nextPassword() },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Regenerate")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                if (!passphraseMode) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Length", style = MaterialTheme.typography.titleSmall)
                        Text("${length.toInt()} chars", color = cs.primary, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = length,
                        onValueChange = { length = it; generated = nextPassword() },
                        valueRange = 8f..64f
                    )
                    ToggleOptionRow("Uppercase (A–Z)", upper) { upper = it; generated = nextPassword() }
                    ToggleOptionRow("Lowercase (a–z)", lower) { lower = it; generated = nextPassword() }
                    ToggleOptionRow("Numbers (0–9)", digits) { digits = it; generated = nextPassword() }
                    ToggleOptionRow("Special Characters", symbols) { symbols = it; generated = nextPassword() }
                    ToggleOptionRow("Exclude Ambiguous (0O1lI)", excludeAmbiguous) {
                        excludeAmbiguous = it; generated = nextPassword()
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Word Count", style = MaterialTheme.typography.titleSmall)
                        Text("${wordCount.toInt()} words", color = cs.primary, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = wordCount,
                        onValueChange = { wordCount = it; generated = nextPassword() },
                        valueRange = 3f..10f,
                        steps = 6
                    )
                }
            }
        }
    }
}

@Composable
private fun ToggleOptionRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun StrengthCheckerToolScreen(onBack: () -> Unit) {
    var input by remember { mutableStateOf("") }
    val report = remember(input) { PasswordEngine.evaluateStrength(input) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { ToolTopBar("Password Strength Checker", onBack) }
        item {
            GlassCard(accentBorder = true, modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("Enter password to inspect locally") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = glassTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(14.dp))
                StrengthProgressBar(score = report.score, label = report.level.label)
                Spacer(modifier = Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Entropy", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${report.entropyBits.toInt()} bits", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Offline GPU Crack Time", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(report.crackTimeEstimate, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                report.findings.forEach { finding ->
                    Text("• $finding", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }
}

@Composable
private fun TotpAuthenticatorToolScreen(
    state: CyberVaultUiState,
    onBack: () -> Unit,
    onCopy: (String, String) -> Unit,
    onSaveEntry: (VaultEntry) -> Unit,
    onOpenQrScanner: () -> Unit,
    autoOpenScanner: Boolean = false
) {
    val cs = MaterialTheme.colorScheme
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var issuer by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (autoOpenScanner) onOpenQrScanner()
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val totpEntries = remember(state.activeEntries) {
        state.activeEntries.filter { it.totpSecret.isNotBlank() }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { ToolTopBar("TOTP Authenticator", onBack) }

        item {
            GlassCard(accentBorder = true, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Add 2FA Account", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedButton(onClick = onOpenQrScanner, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Filled.QrCodeScanner, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Scan QR")
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = issuer,
                    onValueChange = { issuer = it },
                    label = { Text("Account Name (e.g. GitHub)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = glassTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = secret,
                    onValueChange = { secret = it },
                    label = { Text("Base32 Secret or otpauth:// URI") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = glassTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        if (TotpEngine.parseOtpAuthUri(secret) != null) {
                            onSaveEntry(
                                VaultEntry(
                                    title = issuer.trim().ifBlank { "2FA Token" },
                                    category = CredentialCategory.WEBSITE,
                                    totpSecret = secret.trim()
                                )
                            )
                            issuer = ""
                            secret = ""
                        }
                    },
                    enabled = TotpEngine.parseOtpAuthUri(secret) != null,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save TOTP Token")
                }
            }
        }

        if (totpEntries.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("No 2FA Tokens Yet", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Scan a QR code or paste a Base32 secret above to generate live RFC 6238 codes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        } else {
            items(totpEntries, key = { it.id }) { entry ->
                val codeState = TotpEngine.generateCode(entry.totpSecret, nowMs)
                if (codeState != null) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(entry.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = codeState.formattedCode,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 2.sp
                                    ),
                                    color = cs.primary
                                )
                                Text(
                                    text = "Expires in ${codeState.remainingSeconds}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onCopy("${entry.title} 2FA", codeState.code) }) {
                                Icon(Icons.Filled.ContentCopy, "Copy code", tint = cs.primary)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { codeState.progress },
                            modifier = Modifier.fillMaxWidth(),
                            color = cs.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SshKeyVaultToolScreen(
    state: CyberVaultUiState,
    lastGeneratedSsh: GeneratedSshKeyPair?,
    onBack: () -> Unit,
    onGenerateSshKey: (SshKeyType, String, Boolean) -> Unit,
    onCopy: (String, String) -> Unit,
    onOpenEntryDetail: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var selectedType by remember { mutableStateOf(SshKeyType.ED25519) }
    var label by remember { mutableStateOf("prod-server@cybervault") }
    val sshEntries = remember(state.activeEntries) {
        state.activeEntries.filter { it.category in listOf(CredentialCategory.SSH, CredentialCategory.SERVER) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { ToolTopBar("SSH Key Vault", onBack) }
        item {
            GlassCard(accentBorder = true, modifier = Modifier.fillMaxWidth()) {
                Text("Generate Cryptographic SSH Keypair", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SshKeyType.entries.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text(t.algoLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cs.primary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Key Comment / Host Label") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = glassTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { onGenerateSshKey(selectedType, label, true) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Generate & Save to Encrypted Vault")
                }

                if (lastGeneratedSsh != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("SHA-256 Fingerprint", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    Text(
                        lastGeneratedSsh.fingerprintSha256,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = cs.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onCopy("SSH Public Key", lastGeneratedSsh.publicKeyOpenSsh) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy OpenSSH Public Key")
                    }
                }
            }
        }

        items(sshEntries, key = { it.id }) { entry ->
            GlassCard(
                onClick = { onOpenEntryDetail(entry.id) },
                contentPadding = 14.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(entry.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(entry.primarySubtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }
    }
}
