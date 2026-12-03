package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.CredentialCategory
import com.example.domain.model.VaultEntry
import com.example.security.PasswordEngine
import com.example.security.TotpEngine
import com.example.ui.components.CategoryBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StrengthProgressBar
import com.example.ui.components.glassTextFieldColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SecurityCritical
import com.example.ui.theme.SecurityWarning
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun CredentialDetailScreen(
    entry: VaultEntry,
    requireBiometricReveal: Boolean,
    onRequestSensitiveVerification: (title: String, subtitle: String, onVerified: () -> Unit, onFallbackRequired: () -> Unit) -> Unit,
    onVerifyMasterPasswordFallback: (password: String, onResult: (Boolean) -> Unit) -> Unit,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
    onCopy: (String, String) -> Unit
) {
    BackHandler(onBack = onBack)
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current

    var revealSecret by remember { mutableStateOf(false) }
    var showReAuthDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(entry.totpSecret) {
        if (entry.totpSecret.isNotBlank()) {
            while (true) {
                nowMs = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }

    val totpState = remember(entry.totpSecret, nowMs) {
        if (entry.totpSecret.isNotBlank()) TotpEngine.generateCode(entry.totpSecret, nowMs) else null
    }
    val strength = remember(entry.password) {
        if (entry.hasPasswordSecret) PasswordEngine.evaluateStrength(entry.password) else null
    }

    val triggerRevealToggle: () -> Unit = {
        if (revealSecret) {
            revealSecret = false
        } else if (!requireBiometricReveal) {
            revealSecret = true
        } else {
            onRequestSensitiveVerification(
                "Verify Identity",
                "Authenticate to reveal sensitive credential data",
                { revealSecret = true },
                { showReAuthDialog = true }
            )
        }
    }

    val dateFormatter = remember { SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Action Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, Color.White)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_navigate_back))
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, Color.White)
                ) {
                    Row {
                        IconButton(onClick = onToggleFavorite, modifier = Modifier.testTag("detail_fav_button")) {
                            Icon(
                                imageVector = if (entry.favorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                                contentDescription = stringResource(R.string.cd_favorite),
                                tint = if (entry.favorite) SecurityWarning else cs.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onEdit, modifier = Modifier.testTag("detail_edit_button")) {
                            Icon(Icons.Filled.Edit, "Edit", tint = cs.primary)
                        }
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("detail_delete_button")
                        ) {
                            Icon(Icons.Filled.Delete, "Delete", tint = SecurityCritical)
                        }
                    }
                }
            }
        }

        // Title Header Glass Card
        item {
            GlassCard(accentBorder = true, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryBadge(
                        category = entry.category,
                        size = 56.dp,
                        customCategory = entry.customCategory
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(entry.displayCategoryLabel, cs.primary)
                            if (requireBiometricReveal) {
                                StatusPill("Biometric Protected", cs.secondary)
                            }
                        }
                    }
                }
                if (entry.tags.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(entry.tags) { tag ->
                            StatusPill("#$tag", cs.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Live TOTP Card if configured
        if (totpState != null) {
            item {
                GlassCard(accentBorder = true, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("2FA TOTP Code", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = totpState.formattedCode,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 2.sp
                                ),
                                color = cs.primary
                            )
                            Text(
                                text = "Refreshes in ${totpState.remainingSeconds}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onCopy("TOTP Code", totpState.code) }) {
                            Icon(Icons.Filled.ContentCopy, "Copy TOTP", tint = cs.primary)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { totpState.progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = cs.primary
                    )
                }
            }
        }

        // Credentials Glass Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                if (entry.username.isNotBlank()) {
                    DetailCopyRow(
                        label = when (entry.category) {
                            CredentialCategory.WIFI -> "Wi-Fi Network (SSID)"
                            CredentialCategory.CARD -> "Cardholder Name"
                            CredentialCategory.IDENTITY -> "Full Name"
                            else -> "Username"
                        },
                        value = entry.username,
                        masked = false,
                        onCopy = { onCopy("Username", entry.username) }
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }

                if (entry.email.isNotBlank() && entry.email != entry.username) {
                    DetailCopyRow(
                        label = "Email Address",
                        value = entry.email,
                        masked = false,
                        onCopy = { onCopy("Email", entry.email) }
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }

                if (entry.password.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (entry.category) {
                                    CredentialCategory.WIFI -> "Wi-Fi Password"
                                    CredentialCategory.API_KEY -> "Secret Token / API Key"
                                    CredentialCategory.SSH -> "SSH Private Key / Passphrase"
                                    CredentialCategory.CARD -> "Card PIN"
                                    else -> "Password"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (revealSecret) entry.password else "••••••••••••••",
                                style = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = cs.primary
                            )
                        }
                        IconButton(
                            onClick = triggerRevealToggle,
                            modifier = Modifier.testTag("detail_reveal_button")
                        ) {
                            Icon(
                                imageVector = if (revealSecret) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = stringResource(R.string.cd_toggle_password_visibility),
                                tint = cs.primary
                            )
                        }
                        IconButton(
                            onClick = { onCopy("Password", entry.password) },
                            modifier = Modifier.testTag("detail_copy_secret_button")
                        ) {
                            Icon(Icons.Filled.ContentCopy, stringResource(R.string.cd_copy_secret), tint = cs.primary)
                        }
                    }

                    if (strength != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        StrengthProgressBar(score = strength.score, label = "${strength.level.label} (${strength.crackTimeEstimate})")
                    }
                }

                if (entry.url.isNotBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Website URL", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = entry.url,
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.primary
                            )
                        }
                        IconButton(onClick = { onCopy("Website URL", entry.url) }) {
                            Icon(Icons.Filled.ContentCopy, "Copy URL", tint = cs.primary, modifier = Modifier.size(20.dp))
                        }
                        IconButton(
                            onClick = {
                                val normalized = if (entry.url.startsWith("http://") || entry.url.startsWith("https://")) {
                                    entry.url
                                } else {
                                    "https://${entry.url}"
                                }
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
                                }
                            },
                            modifier = Modifier.testTag("detail_open_website_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, "Open Website", tint = cs.primary, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                entry.customFields.filter { it.value.isNotBlank() }.forEach { (key, value) ->
                    Spacer(modifier = Modifier.height(14.dp))
                    val sensitive = key.contains("cvv", true) || key.contains("card", true) ||
                        key.contains("document", true) || key.contains("secret", true)
                    DetailCopyRow(
                        label = key.replaceFirstChar { it.uppercase() },
                        value = value,
                        masked = sensitive && !revealSecret,
                        onCopy = { onCopy(key, value) }
                    )
                }
            }
        }

        // Secure Notes / Notes Card (biometric-gated for Secure Notes)
        if (entry.notes.isNotBlank()) {
            item {
                val isProtectedNote = entry.category == CredentialCategory.SECURE_NOTE && requireBiometricReveal && !revealSecret
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (entry.category == CredentialCategory.SECURE_NOTE) "Encrypted Note" else "Notes",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        if (entry.category == CredentialCategory.SECURE_NOTE) {
                            TextButton(onClick = triggerRevealToggle) {
                                Icon(
                                    if (revealSecret) Icons.Filled.VisibilityOff else Icons.Filled.Fingerprint,
                                    null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (revealSecret) "Hide" else "Verify to Reveal")
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isProtectedNote) "••••••••••••••••••••••••••••••••\nProtected by biometric verification." else entry.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        }

        // Metadata Dates Card
        item {
            GlassCard(contentPadding = 14.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Created", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        Text(dateFormatter.format(Date(entry.createdAt)), style = MaterialTheme.typography.bodySmall)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Last Modified", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        Text(dateFormatter.format(Date(entry.updatedAt)), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showReAuthDialog) {
        MasterPasswordReAuthDialog(
            onDismiss = { showReAuthDialog = false },
            onVerify = { pass, cb ->
                onVerifyMasterPasswordFallback(pass) { valid ->
                    if (valid) {
                        revealSecret = true
                        showReAuthDialog = false
                    }
                    cb(valid)
                }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = Color(0xFFF7FAFF),
            title = { Text("Move to Secure Trash?") },
            text = { Text("'${entry.title}' will be moved to Secure Trash. You can restore or permanently wipe it from Settings.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SecurityCritical)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MasterPasswordReAuthDialog(
    onDismiss: () -> Unit,
    onVerify: (String, (Boolean) -> Unit) -> Unit
) {
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFFF7FAFF),
        icon = { Icon(Icons.Filled.Lock, null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Re-Authentication Required") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Confirm your master password to reveal protected secrets.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; error = null },
                    label = { Text("Master Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    shape = RoundedCornerShape(14.dp),
                    colors = glassTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error!!, style = MaterialTheme.typography.bodySmall, color = SecurityCritical)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onVerify(password) { ok ->
                        if (!ok) error = "Incorrect master password."
                    }
                },
                enabled = password.isNotBlank()
            ) { Text("Verify") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun DetailCopyRow(
    label: String,
    value: String,
    masked: Boolean,
    onCopy: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (masked) "••••••••••••" else value,
                style = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                color = cs.onBackground
            )
        }
        IconButton(onClick = onCopy) {
            Icon(Icons.Filled.ContentCopy, "Copy $label", tint = cs.primary, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun CredentialEditorScreen(
    existingEntry: VaultEntry?,
    defaultVaultId: String,
    customCategories: List<String> = emptyList(),
    initialCategory: CredentialCategory? = null,
    initialCustomCategory: String = "",
    onAddCustomCategory: (String) -> Unit = {},
    onBack: () -> Unit,
    onSave: (VaultEntry) -> Unit
) {
    BackHandler(onBack = onBack)
    val cs = MaterialTheme.colorScheme

    var title by remember { mutableStateOf(existingEntry?.title ?: "") }
    var category by remember {
        mutableStateOf(existingEntry?.category ?: initialCategory ?: CredentialCategory.WEBSITE)
    }
    var selectedCustomCategory by remember {
        mutableStateOf(existingEntry?.customCategory?.ifBlank { "" } ?: initialCustomCategory)
    }
    var showNewCategoryModal by remember { mutableStateOf(false) }
    var newCategoryDraft by remember { mutableStateOf("") }

    var username by remember { mutableStateOf(existingEntry?.username ?: "") }
    var email by remember { mutableStateOf(existingEntry?.email ?: "") }
    var password by remember { mutableStateOf(existingEntry?.password ?: "") }
    var url by remember { mutableStateOf(existingEntry?.url ?: "") }
    var totpSecret by remember { mutableStateOf(existingEntry?.totpSecret ?: "") }
    var tagsInput by remember { mutableStateOf(existingEntry?.tags?.joinToString(", ") ?: "") }
    var notes by remember { mutableStateOf(existingEntry?.notes ?: "") }
    var favorite by remember { mutableStateOf(existingEntry?.favorite ?: false) }

    // Category-specific extra fields
    var cardNumber by remember { mutableStateOf(existingEntry?.customFields?.get("cardNumber") ?: "") }
    var cardExpiry by remember { mutableStateOf(existingEntry?.customFields?.get("expiry") ?: "") }
    var cardCvv by remember { mutableStateOf(existingEntry?.customFields?.get("cvv") ?: "") }
    var hostOrServer by remember { mutableStateOf(existingEntry?.customFields?.get("host") ?: existingEntry?.customFields?.get("server") ?: "") }
    var protocolOrSecurity by remember { mutableStateOf(existingEntry?.customFields?.get("protocol") ?: existingEntry?.customFields?.get("security") ?: "") }
    var documentNumber by remember { mutableStateOf(existingEntry?.customFields?.get("documentNumber") ?: "") }
    var country by remember { mutableStateOf(existingEntry?.customFields?.get("country") ?: "") }

    var validationError by remember { mutableStateOf<String?>(null) }
    var showPassword by remember { mutableStateOf(false) }
    val strength = remember(password) { PasswordEngine.evaluateStrength(password) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, Color.White)
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_navigate_back))
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (existingEntry == null) "Add Credential" else "Edit Credential",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
                IconButton(onClick = { favorite = !favorite }) {
                    Icon(
                        imageVector = if (favorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                        contentDescription = stringResource(R.string.cd_favorite),
                        tint = if (favorite) SecurityWarning else cs.onSurfaceVariant
                    )
                }
            }
        }

        // Full 13 Built-In Categories + Custom Categories + New Category Chip
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CredentialCategory.entries) { cat ->
                    val isSelected = selectedCustomCategory.isBlank() && category == cat
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            category = cat
                            selectedCustomCategory = ""
                        },
                        label = { Text(cat.shortLabel) },
                        shape = RoundedCornerShape(16.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color.White.copy(alpha = 0.78f),
                            selectedContainerColor = cs.primary,
                            selectedLabelColor = Color.White
                        ),
                        border = BorderStroke(1.dp, if (isSelected) cs.primary else Color(0xFFCCE0FA)),
                        modifier = Modifier.testTag("editor_cat_${cat.name.lowercase()}")
                    )
                }

                items(customCategories, key = { "editor_custom_$it" }) { customCat ->
                    val isSelected = selectedCustomCategory.equals(customCat, ignoreCase = true)
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedCustomCategory = customCat
                            category = CredentialCategory.WEBSITE
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Filled.Label,
                                contentDescription = null,
                                tint = if (isSelected) Color.White else cs.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(customCat) },
                        shape = RoundedCornerShape(16.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color.White.copy(alpha = 0.78f),
                            selectedContainerColor = cs.primary,
                            selectedLabelColor = Color.White
                        ),
                        border = BorderStroke(1.dp, if (isSelected) cs.primary else cs.primary.copy(alpha = 0.35f))
                    )
                }

                item(key = "editor_add_category") {
                    FilterChip(
                        selected = false,
                        onClick = { showNewCategoryModal = true },
                        leadingIcon = {
                            Icon(Icons.Filled.Add, null, tint = cs.primary, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("New Category", color = cs.primary) },
                        shape = RoundedCornerShape(16.dp),
                        colors = FilterChipDefaults.filterChipColors(containerColor = cs.primaryContainer),
                        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.35f)),
                        modifier = Modifier.testTag("editor_add_category_chip")
                    )
                }
            }
        }

        // Glass Form Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; validationError = null },
                    label = { Text("Account Title *") },
                    isError = validationError != null && title.isBlank(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = glassTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_title_input")
                )

                if (validationError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = SecurityCritical)
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (category != CredentialCategory.SECURE_NOTE) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = {
                            Text(
                                when (category) {
                                    CredentialCategory.WIFI -> "Wi-Fi Name (SSID)"
                                    CredentialCategory.CARD -> "Cardholder Name"
                                    CredentialCategory.IDENTITY -> "Full Legal Name"
                                    else -> "Username"
                                }
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = glassTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_username_input")
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                if (category in listOf(
                        CredentialCategory.WEBSITE,
                        CredentialCategory.EMAIL,
                        CredentialCategory.SOCIAL,
                        CredentialCategory.BANKING,
                        CredentialCategory.IDENTITY
                    )
                ) {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Address") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = glassTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_email_input")
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                if (category != CredentialCategory.SECURE_NOTE && category != CredentialCategory.IDENTITY) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = {
                            Text(
                                when (category) {
                                    CredentialCategory.WIFI -> "Wi-Fi Password"
                                    CredentialCategory.CARD -> "Card PIN"
                                    CredentialCategory.API_KEY -> "API Key / Secret Token"
                                    CredentialCategory.SSH -> "SSH Passphrase / Private Key"
                                    else -> "Password"
                                }
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = glassTextFieldColors(),
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            Row {
                                IconButton(
                                    onClick = { password = PasswordEngine.generatePassword(length = 20) },
                                    modifier = Modifier.testTag("editor_generate_password_button")
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, "Generate strong password", tint = cs.primary)
                                }
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        stringResource(R.string.cd_toggle_password_visibility)
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_password_input")
                    )
                    if (password.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        StrengthProgressBar(score = strength.score, label = strength.level.label)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                if (category in listOf(
                        CredentialCategory.WEBSITE,
                        CredentialCategory.EMAIL,
                        CredentialCategory.SOCIAL,
                        CredentialCategory.BANKING,
                        CredentialCategory.API_KEY
                    )
                ) {
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text(if (category == CredentialCategory.API_KEY) "API Endpoint URL" else "Website URL") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = glassTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_url_input")
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Category-Specific Fields
                when (category) {
                    CredentialCategory.CARD -> {
                        OutlinedTextField(
                            value = cardNumber,
                            onValueChange = { cardNumber = it },
                            label = { Text("Card Number") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = glassTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = cardExpiry,
                                onValueChange = { cardExpiry = it },
                                label = { Text("MM/YY") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = glassTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = cardCvv,
                                onValueChange = { cardCvv = it },
                                label = { Text("CVV") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = glassTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    CredentialCategory.SSH, CredentialCategory.SERVER, CredentialCategory.DATABASE, CredentialCategory.VPN -> {
                        OutlinedTextField(
                            value = hostOrServer,
                            onValueChange = { hostOrServer = it },
                            label = { Text(if (category == CredentialCategory.VPN) "VPN Server Address" else "Host / IP : Port") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = glassTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = protocolOrSecurity,
                            onValueChange = { protocolOrSecurity = it },
                            label = { Text(if (category == CredentialCategory.VPN) "Protocol (WireGuard / OpenVPN)" else "Key Type / Engine") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = glassTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    CredentialCategory.WIFI -> {
                        OutlinedTextField(
                            value = protocolOrSecurity,
                            onValueChange = { protocolOrSecurity = it },
                            label = { Text("Security (WPA3 / WPA2)") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = glassTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    CredentialCategory.IDENTITY -> {
                        OutlinedTextField(
                            value = documentNumber,
                            onValueChange = { documentNumber = it },
                            label = { Text("Passport / ID Number") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = glassTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = country,
                            onValueChange = { country = it },
                            label = { Text("Country / Issuing Authority") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = glassTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    else -> Unit
                }

                if (category in listOf(CredentialCategory.WEBSITE, CredentialCategory.EMAIL, CredentialCategory.SOCIAL, CredentialCategory.BANKING)) {
                    OutlinedTextField(
                        value = totpSecret,
                        onValueChange = { totpSecret = it },
                        label = { Text("2FA TOTP Secret / otpauth URI (Optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = glassTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                OutlinedTextField(
                    value = tagsInput,
                    onValueChange = { tagsInput = it },
                    label = { Text("Tags (comma separated)") },
                    placeholder = { Text("Work, 2FA, Important") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = glassTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(if (category == CredentialCategory.SECURE_NOTE) "Secure Note Content *" else "Notes") },
                    minLines = if (category == CredentialCategory.SECURE_NOTE) 5 else 2,
                    shape = RoundedCornerShape(16.dp),
                    colors = glassTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_notes_input")
                )
            }
        }

        // Save & Cancel Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(0.4f)
                        .height(54.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        if (title.trim().isEmpty()) {
                            validationError = "Please enter an account title."
                            return@Button
                        }
                        if (category == CredentialCategory.SECURE_NOTE && notes.trim().isEmpty()) {
                            validationError = "Please enter your secure note content."
                            return@Button
                        }
                        val customFields = buildMap {
                            if (category == CredentialCategory.CARD) {
                                if (cardNumber.isNotBlank()) put("cardNumber", cardNumber.trim())
                                if (cardExpiry.isNotBlank()) put("expiry", cardExpiry.trim())
                                if (cardCvv.isNotBlank()) put("cvv", cardCvv.trim())
                            }
                            if (category == CredentialCategory.WIFI) {
                                if (username.isNotBlank()) put("ssid", username.trim())
                                if (protocolOrSecurity.isNotBlank()) put("security", protocolOrSecurity.trim())
                            }
                            if (category in listOf(CredentialCategory.SSH, CredentialCategory.SERVER, CredentialCategory.DATABASE)) {
                                if (hostOrServer.isNotBlank()) put("host", hostOrServer.trim())
                                if (protocolOrSecurity.isNotBlank()) put("keyType", protocolOrSecurity.trim())
                            }
                            if (category == CredentialCategory.VPN) {
                                if (hostOrServer.isNotBlank()) put("server", hostOrServer.trim())
                                if (protocolOrSecurity.isNotBlank()) put("protocol", protocolOrSecurity.trim())
                            }
                            if (category == CredentialCategory.IDENTITY) {
                                if (documentNumber.isNotBlank()) put("documentNumber", documentNumber.trim())
                                if (country.isNotBlank()) put("country", country.trim())
                            }
                        }
                        val parsedTags = tagsInput.split(",")
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .distinct()

                        onSave(
                            VaultEntry(
                                id = existingEntry?.id ?: UUID.randomUUID().toString(),
                                vaultId = existingEntry?.vaultId ?: defaultVaultId,
                                title = title.trim(),
                                category = category,
                                customCategory = selectedCustomCategory.trim(),
                                username = username.trim(),
                                email = email.trim(),
                                password = password,
                                url = url.trim(),
                                notes = notes.trim(),
                                tags = parsedTags,
                                totpSecret = totpSecret.trim(),
                                favorite = favorite,
                                customFields = customFields,
                                createdAt = existingEntry?.createdAt ?: System.currentTimeMillis(),
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(0.6f)
                        .height(54.dp)
                        .testTag("editor_save_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Filled.Save, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save Credential")
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showNewCategoryModal) {
        AlertDialog(
            onDismissRequest = { showNewCategoryModal = false },
            containerColor = Color(0xFFF7FAFF),
            title = { Text("New Category") },
            text = {
                OutlinedTextField(
                    value = newCategoryDraft,
                    onValueChange = { if (it.length <= 24) newCategoryDraft = it },
                    label = { Text("Category Name") },
                    placeholder = { Text("e.g. Work, Crypto, Gaming") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = glassTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleaned = newCategoryDraft.trim()
                        if (cleaned.isNotEmpty()) {
                            onAddCustomCategory(cleaned)
                            selectedCustomCategory = cleaned
                            category = CredentialCategory.WEBSITE
                            newCategoryDraft = ""
                            showNewCategoryModal = false
                        }
                    },
                    enabled = newCategoryDraft.trim().isNotEmpty()
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showNewCategoryModal = false }) { Text("Cancel") }
            }
        )
    }
}
