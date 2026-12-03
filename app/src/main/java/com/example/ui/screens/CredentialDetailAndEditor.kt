package com.example.ui.screens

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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.CredentialCategory
import com.example.domain.model.VaultEntry
import com.example.security.PasswordEngine
import com.example.ui.components.CategoryBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StrengthProgressBar
import com.example.ui.components.glassTextFieldColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SecurityCritical
import com.example.ui.theme.SecurityWarning
import java.util.UUID

private val CuratedCategories = listOf(
    CredentialCategory.WEBSITE,
    CredentialCategory.EMAIL,
    CredentialCategory.BANKING,
    CredentialCategory.CARD,
    CredentialCategory.WIFI,
    CredentialCategory.SECURE_NOTE
)

@Composable
fun CredentialDetailScreen(
    entry: VaultEntry,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
    onCopy: (String, String) -> Unit
) {
    BackHandler(onBack = onBack)
    val cs = MaterialTheme.colorScheme
    var revealSecret by remember { mutableStateOf(false) }

    val strength = remember(entry.password) {
        if (entry.hasPasswordSecret) PasswordEngine.evaluateStrength(entry.password) else null
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Minimal Top Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, Color.White)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_navigate_back))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.78f),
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
                            IconButton(onClick = onDelete, modifier = Modifier.testTag("detail_delete_button")) {
                                Icon(Icons.Filled.Delete, "Delete", tint = SecurityCritical)
                            }
                        }
                    }
                }
            }
        }

        // Title Header Card
        item {
            GlassCard(accentBorder = true, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryBadge(entry.category, size = 54.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.title, style = MaterialTheme.typography.headlineSmall)
                        Spacer(modifier = Modifier.height(6.dp))
                        StatusPill(entry.category.displayName, cs.primary)
                    }
                }
            }
        }

        // Credentials Glass Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                if (entry.username.isNotBlank()) {
                    DetailCopyRow(
                        label = if (entry.category == CredentialCategory.WIFI) "Network Name (SSID)" else "Username / Email",
                        value = entry.username,
                        masked = false,
                        onCopy = { onCopy("Username", entry.username) }
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                if (entry.password.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (entry.category == CredentialCategory.WIFI) "Wi-Fi Password" else "Password",
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (revealSecret) entry.password else "••••••••••••",
                                style = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = cs.primary
                            )
                        }
                        IconButton(
                            onClick = { revealSecret = !revealSecret },
                            modifier = Modifier.testTag("detail_reveal_button")
                        ) {
                            Icon(
                                imageVector = if (revealSecret) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = stringResource(R.string.cd_toggle_password_visibility)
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
                        Spacer(modifier = Modifier.height(14.dp))
                        StrengthProgressBar(score = strength.score, label = strength.level.label)
                    }
                }

                if (entry.url.isNotBlank()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    DetailCopyRow(
                        label = "Website",
                        value = entry.url,
                        masked = false,
                        onCopy = { onCopy("Website", entry.url) }
                    )
                }

                entry.customFields.filter { it.value.isNotBlank() }.forEach { (key, value) ->
                    Spacer(modifier = Modifier.height(14.dp))
                    val sensitive = key.contains("cvv", true) || key.contains("card", true)
                    DetailCopyRow(
                        label = key.replaceFirstChar { it.uppercase() },
                        value = value,
                        masked = sensitive && !revealSecret,
                        onCopy = { onCopy(key, value) }
                    )
                }
            }
        }

        if (entry.notes.isNotBlank()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Notes", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(entry.notes, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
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
    onBack: () -> Unit,
    onSave: (VaultEntry) -> Unit
) {
    BackHandler(onBack = onBack)
    val cs = MaterialTheme.colorScheme

    var title by remember { mutableStateOf(existingEntry?.title ?: "") }
    var category by remember {
        mutableStateOf(
            if (existingEntry?.category in CuratedCategories) existingEntry!!.category else CredentialCategory.WEBSITE
        )
    }
    var username by remember { mutableStateOf(existingEntry?.username ?: "") }
    var password by remember { mutableStateOf(existingEntry?.password ?: "") }
    var url by remember { mutableStateOf(existingEntry?.url ?: "") }
    var notes by remember { mutableStateOf(existingEntry?.notes ?: "") }
    var favorite by remember { mutableStateOf(existingEntry?.favorite ?: false) }

    var cardNumber by remember { mutableStateOf(existingEntry?.customFields?.get("cardNumber") ?: "") }
    var cardExpiry by remember { mutableStateOf(existingEntry?.customFields?.get("expiry") ?: "") }
    var cardCvv by remember { mutableStateOf(existingEntry?.customFields?.get("cvv") ?: "") }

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
                        color = Color.White.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, Color.White)
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_navigate_back))
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (existingEntry == null) "New Item" else "Edit Item",
                        style = MaterialTheme.typography.headlineSmall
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

        // Clean 6-Category Selector
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CuratedCategories) { cat ->
                    val isSelected = category == cat
                    FilterChip(
                        selected = isSelected,
                        onClick = { category = cat },
                        label = { Text(cat.shortLabel) },
                        shape = RoundedCornerShape(16.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color.White.copy(alpha = 0.65f),
                            selectedContainerColor = cs.primary,
                            selectedLabelColor = Color.White
                        ),
                        border = BorderStroke(1.dp, if (isSelected) cs.primary else Color.White),
                        modifier = Modifier.testTag("editor_cat_${cat.name.lowercase()}")
                    )
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = glassTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_title_input")
                )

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
                                    else -> "Username / Email"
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

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = {
                            Text(
                                when (category) {
                                    CredentialCategory.WIFI -> "Wi-Fi Password"
                                    CredentialCategory.CARD -> "Card PIN"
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
                                    onClick = { password = PasswordEngine.generatePassword(length = 18) },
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

                if (category in listOf(CredentialCategory.WEBSITE, CredentialCategory.EMAIL, CredentialCategory.BANKING)) {
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text("Website URL") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = glassTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_url_input")
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                if (category == CredentialCategory.CARD) {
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

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(if (category == CredentialCategory.SECURE_NOTE) "Private Note" else "Notes") },
                    minLines = if (category == CredentialCategory.SECURE_NOTE) 5 else 2,
                    shape = RoundedCornerShape(16.dp),
                    colors = glassTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_notes_input")
                )
            }
        }

        item {
            Button(
                onClick = {
                    val customFields = buildMap {
                        if (category == CredentialCategory.CARD) {
                            if (cardNumber.isNotBlank()) put("cardNumber", cardNumber.trim())
                            if (cardExpiry.isNotBlank()) put("expiry", cardExpiry.trim())
                            if (cardCvv.isNotBlank()) put("cvv", cardCvv.trim())
                        }
                    }
                    onSave(
                        VaultEntry(
                            id = existingEntry?.id ?: UUID.randomUUID().toString(),
                            vaultId = existingEntry?.vaultId ?: defaultVaultId,
                            title = title.trim().ifBlank { category.displayName },
                            category = category,
                            username = username.trim(),
                            password = password,
                            url = url.trim(),
                            notes = notes.trim(),
                            favorite = favorite,
                            customFields = customFields,
                            createdAt = existingEntry?.createdAt ?: System.currentTimeMillis(),
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                },
                enabled = title.isNotBlank() || notes.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("editor_save_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Filled.Save, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save to Vault")
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
