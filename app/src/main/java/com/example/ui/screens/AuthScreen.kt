package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.security.PasswordEngine
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StrengthProgressBar
import com.example.ui.components.glassTextFieldColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SecurityCritical
import com.example.viewmodel.CyberVaultUiState

@Composable
fun AuthScreen(
    state: CyberVaultUiState,
    onSetupMasterPassword: (String, String) -> Unit,
    onUnlockMasterPassword: (String) -> Unit,
    onUnlockPin: (String) -> Unit,
    onRequestBiometric: () -> Unit,
    onRecoverVault: (String, String, String) -> Unit,
    onClearError: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var recoveryMode by remember { mutableStateOf(false) }
    var masterPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var recoveryKeyInput by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    val strength = remember(masterPassword) { PasswordEngine.evaluateStrength(masterPassword) }
    val biometricEnabled = state.settings.fingerprintEnabled || state.settings.faceAuthEnabled

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_cyber_ice_hero_1796280700327),
            contentDescription = stringResource(R.string.cd_hero_banner),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .alpha(0.50f)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.35f), Color.Transparent)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(26.dp))

            // Frosted Crystal Cyber Shield Logo
            Surface(
                modifier = Modifier
                    .size(90.dp)
                    .shadow(14.dp, RoundedCornerShape(26.dp), ambientColor = cs.primary.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(26.dp),
                color = Color(0xFFEAF4FF),
                border = BorderStroke(1.6.dp, Color.White)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_cybervault_ice_emblem_1796280699437),
                    contentDescription = stringResource(R.string.cd_cybervault_emblem),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "CyberVault",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.4.sp
                ),
                color = cs.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            StatusPill(text = "AES-256 • Argon2id Encrypted", color = cs.primary)

            Spacer(modifier = Modifier.height(28.dp))

            Box(modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
                GlassCard(accentBorder = true, contentPadding = 22.dp, modifier = Modifier.fillMaxWidth()) {
                    if (!state.isVaultInitialized) {
                        Text(
                            text = "Create Master Password",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Encrypts your vault locally on this device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(18.dp))

                        OutlinedTextField(
                            value = masterPassword,
                            onValueChange = { masterPassword = it; onClearError() },
                            label = { Text("Master Password") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = glassTextFieldColors(),
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(
                                    onClick = { showPassword = !showPassword },
                                    modifier = Modifier.testTag("auth_toggle_visibility")
                                ) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = stringResource(R.string.cd_toggle_password_visibility)
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("setup_master_password_input")
                        )

                        if (masterPassword.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            StrengthProgressBar(score = strength.score, label = strength.level.label)
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it; onClearError() },
                            label = { Text("Confirm Password") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = glassTextFieldColors(),
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("setup_confirm_password_input")
                        )

                        if (state.authError != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            AuthErrorBanner(state.authError)
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = { onSetupMasterPassword(masterPassword, confirmPassword) },
                            enabled = !state.authBusy && masterPassword.length >= 8,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("create_vault_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            if (state.authBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = cs.onPrimary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Creating Vault...")
                            } else {
                                Icon(Icons.Filled.Shield, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Create Vault")
                            }
                        }
                    } else if (!recoveryMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Unlock Vault", style = MaterialTheme.typography.headlineSmall)
                                Text(
                                    "Enter your master password to continue",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Filled.Lock, null, tint = cs.primary, modifier = Modifier.size(22.dp))
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        OutlinedTextField(
                            value = masterPassword,
                            onValueChange = { masterPassword = it; onClearError() },
                            label = { Text("Master Password") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = glassTextFieldColors(),
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = stringResource(R.string.cd_toggle_password_visibility)
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("unlock_master_password_input")
                        )

                        if (state.authError != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            AuthErrorBanner(state.authError)
                        }

                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = { onUnlockMasterPassword(masterPassword) },
                            enabled = !state.authBusy && masterPassword.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("unlock_vault_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            if (state.authBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = cs.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Unlocking...")
                            } else {
                                Text("Unlock")
                            }
                        }

                        if (biometricEnabled && state.biometricCapabilities.canAuthenticate) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = onRequestBiometric,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("biometric_unlock_button"),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.45f))
                            ) {
                                Icon(
                                    imageVector = if (state.settings.faceAuthEnabled && !state.settings.fingerprintEnabled) {
                                        Icons.Filled.Face
                                    } else {
                                        Icons.Filled.Fingerprint
                                    },
                                    contentDescription = null,
                                    tint = cs.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Unlock with Biometrics", color = cs.primary)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            TextButton(
                                onClick = { recoveryMode = true; onClearError() },
                                modifier = Modifier.testTag("unlock_mode_recovery")
                            ) {
                                Text("Forgot password? Use Recovery Key", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    } else {
                        Text("Recover Vault", style = MaterialTheme.typography.headlineSmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Enter your 24-character recovery key and choose a new master password.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedTextField(
                            value = recoveryKeyInput,
                            onValueChange = { recoveryKeyInput = it.uppercase(); onClearError() },
                            label = { Text("Recovery Key") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = glassTextFieldColors(),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recovery_key_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = masterPassword,
                            onValueChange = { masterPassword = it; onClearError() },
                            label = { Text("New Master Password") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = glassTextFieldColors(),
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recovery_new_password_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it; onClearError() },
                            label = { Text("Confirm Password") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = glassTextFieldColors(),
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recovery_confirm_password_input")
                        )
                        if (state.authError != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            AuthErrorBanner(state.authError)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { onRecoverVault(recoveryKeyInput, masterPassword, confirmPassword) },
                            enabled = !state.authBusy && recoveryKeyInput.length >= 16 && masterPassword.length >= 8,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("recovery_submit_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("Recover & Reset Password")
                        }
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            TextButton(onClick = { recoveryMode = false; onClearError() }) {
                                Text("Back to Unlock")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecoveryKeyOnboardingScreen(
    recoveryKey: String,
    onCopyKey: () -> Unit,
    onConfirmSaved: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = cs.primary,
            modifier = Modifier.size(54.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Save Your Recovery Key",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Keep this key somewhere safe offline. It unlocks your vault if you forget your password.",
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(22.dp))

        GlassCard(
            accentBorder = true,
            contentPadding = 20.dp,
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.28f))
            ) {
                Text(
                    text = recoveryKey,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        letterSpacing = 1.4.sp
                    ),
                    color = cs.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedButton(
                onClick = onCopyKey,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("copy_recovery_key_button")
            ) {
                Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Copy Key")
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onConfirmSaved,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_recovery_key_saved_button")
            ) {
                Text("Continue to Vault")
            }
        }
    }
}

@Composable
private fun AuthErrorBanner(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = SecurityCritical.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, SecurityCritical.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Warning, null, tint = SecurityCritical, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(message, style = MaterialTheme.typography.bodySmall, color = SecurityCritical)
        }
    }
}
