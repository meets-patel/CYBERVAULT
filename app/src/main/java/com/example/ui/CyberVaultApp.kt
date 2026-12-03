package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.CredentialCategory
import com.example.ui.components.ClipboardAutoClearBanner
import com.example.ui.components.CyberGlassBackdrop
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CredentialDetailScreen
import com.example.ui.screens.CredentialEditorScreen
import com.example.ui.screens.CyberToolsScreen
import com.example.ui.screens.CyberVaultOnboardingScreen
import com.example.ui.screens.CyberVaultSplashScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.NotificationCenterScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RecoveryKeyOnboardingScreen
import com.example.ui.screens.SecureTrashScreen
import com.example.ui.screens.SecurityActivityHistoryScreen
import com.example.ui.screens.SecurityCenterScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.CyberVaultTheme
import com.example.viewmodel.CyberVaultViewModel

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home),
    VAULT("Vault", Icons.Filled.Lock, Icons.Outlined.Lock),
    SECURITY("Security", Icons.Filled.Security, Icons.Outlined.Security),
    TOOLS("Tools", Icons.Filled.Build, Icons.Outlined.Build),
    SETTINGS("Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
}

private sealed class OverlayRoute {
    data object None : OverlayRoute()
    data class Detail(val entryId: String) : OverlayRoute()
    data class Editor(
        val entryId: String?,
        val defaultVaultId: String,
        val defaultCategory: CredentialCategory? = null,
        val defaultCustomCategory: String = ""
    ) : OverlayRoute()
    data object Notifications : OverlayRoute()
    data object Profile : OverlayRoute()
    data object SecurityHistory : OverlayRoute()
    data object SecureTrash : OverlayRoute()
}

@Composable
fun CyberVaultApp(
    viewModel: CyberVaultViewModel,
    onRequestBiometricPrompt: () -> Unit,
    onVerifyBiometricSensitiveAction: (
        title: String,
        subtitle: String,
        onVerified: () -> Unit,
        onFallbackRequired: () -> Unit
    ) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val singleBreach by viewModel.singleBreachResult.collectAsStateWithLifecycle()
    val phishingResult by viewModel.phishingResult.collectAsStateWithLifecycle()
    val lastGeneratedSsh by viewModel.lastGeneratedSsh.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showSplash by remember { mutableStateOf(true) }
    var selectedTab by remember { mutableStateOf(MainTab.HOME) }
    var overlay by remember { mutableStateOf<OverlayRoute>(OverlayRoute.None) }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    LaunchedEffect(state.isUnlocked) {
        if (!state.isUnlocked) {
            overlay = OverlayRoute.None
        }
    }

    CyberVaultTheme(themeMode = state.settings.themeMode) {
        CyberGlassBackdrop {
            when {
                showSplash || state.isLoading -> {
                    CyberVaultSplashScreen(onFinished = { showSplash = false })
                }

                !state.settings.onboardingCompleted && !state.isVaultInitialized -> {
                    CyberVaultOnboardingScreen(onComplete = viewModel::completeOnboarding)
                }

                !state.isUnlocked -> {
                    AuthScreen(
                        state = state,
                        onSetupMasterPassword = viewModel::setupMasterPassword,
                        onUnlockMasterPassword = viewModel::unlockWithMasterPassword,
                        onUnlockPin = viewModel::unlockWithPin,
                        onRequestBiometric = onRequestBiometricPrompt,
                        onRecoverVault = viewModel::recoverWithKey,
                        onClearError = viewModel::clearAuthError
                    )
                }

                state.pendingRecoveryKey != null -> {
                    RecoveryKeyOnboardingScreen(
                        recoveryKey = state.pendingRecoveryKey!!,
                        onCopyKey = {
                            viewModel.copyToSecureClipboard("Recovery Key", state.pendingRecoveryKey!!)
                        },
                        onConfirmSaved = viewModel::acknowledgeRecoveryKey
                    )
                }

                else -> {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useNavigationRail = maxWidth >= 700.dp

                        val contentBody: @Composable (Modifier) -> Unit = { bodyModifier ->
                            Column(modifier = bodyModifier.fillMaxSize()) {
                                ClipboardAutoClearBanner(
                                    state = state.clipboardState,
                                    onClearNow = viewModel::clearClipboardNow
                                )

                                Box(modifier = Modifier.weight(1f)) {
                                    when (val route = overlay) {
                                        is OverlayRoute.Detail -> {
                                            val entry = state.activeEntries.firstOrNull { it.id == route.entryId }
                                            if (entry != null) {
                                                CredentialDetailScreen(
                                                    entry = entry,
                                                    requireBiometricReveal = state.settings.requireBiometricReveal,
                                                    onRequestSensitiveVerification = onVerifyBiometricSensitiveAction,
                                                    onVerifyMasterPasswordFallback = viewModel::verifyMasterPasswordForReveal,
                                                    onBack = { overlay = OverlayRoute.None },
                                                    onEdit = { overlay = OverlayRoute.Editor(entry.id, entry.vaultId) },
                                                    onToggleFavorite = { viewModel.toggleFavorite(entry) },
                                                    onDelete = {
                                                        viewModel.moveToTrash(entry)
                                                        overlay = OverlayRoute.None
                                                    },
                                                    onCopy = viewModel::copyToSecureClipboard
                                                )
                                            } else {
                                                overlay = OverlayRoute.None
                                            }
                                        }

                                        is OverlayRoute.Editor -> {
                                            val existing = route.entryId?.let { id ->
                                                state.activeEntries.firstOrNull { it.id == id }
                                            }
                                            CredentialEditorScreen(
                                                existingEntry = existing,
                                                defaultVaultId = route.defaultVaultId,
                                                customCategories = state.settings.customCategories,
                                                initialCategory = route.defaultCategory,
                                                initialCustomCategory = route.defaultCustomCategory,
                                                onAddCustomCategory = viewModel::addCustomCategory,
                                                onBack = { overlay = OverlayRoute.None },
                                                onSave = { saved ->
                                                    viewModel.saveEntry(saved)
                                                    overlay = OverlayRoute.None
                                                }
                                            )
                                        }

                                        OverlayRoute.Notifications -> NotificationCenterScreen(
                                            state = state,
                                            onBack = { overlay = OverlayRoute.None },
                                            onOpenSecurity = {
                                                overlay = OverlayRoute.None
                                                selectedTab = MainTab.SECURITY
                                            },
                                            onOpenHistory = { overlay = OverlayRoute.SecurityHistory }
                                        )

                                        OverlayRoute.Profile -> ProfileScreen(
                                            state = state,
                                            onBack = { overlay = OverlayRoute.None },
                                            onLockVault = viewModel::lockVaultNow,
                                            onOpenSecurityHistory = { overlay = OverlayRoute.SecurityHistory },
                                            onOpenSecureTrash = { overlay = OverlayRoute.SecureTrash }
                                        )

                                        OverlayRoute.SecurityHistory -> SecurityActivityHistoryScreen(
                                            state = state,
                                            onBack = { overlay = OverlayRoute.None }
                                        )

                                        OverlayRoute.SecureTrash -> SecureTrashScreen(
                                            trashedEntries = state.trashedEntries,
                                            onBack = { overlay = OverlayRoute.None },
                                            onRestore = viewModel::restoreFromTrash,
                                            onPermanentDelete = viewModel::permanentlyDelete,
                                            onEmptyTrash = viewModel::emptyTrash
                                        )

                                        OverlayRoute.None -> {
                                            when (selectedTab) {
                                                MainTab.HOME -> HomeDashboardScreen(
                                                    state = state,
                                                    onAddCredential = {
                                                        overlay = OverlayRoute.Editor(null, "personal")
                                                    },
                                                    onLoadDemoVault = viewModel::loadDemoVaultEntries,
                                                    onOpenVault = { selectedTab = MainTab.VAULT },
                                                    onOpenSecurity = { selectedTab = MainTab.SECURITY },
                                                    onOpenNotifications = { overlay = OverlayRoute.Notifications },
                                                    onOpenProfile = { overlay = OverlayRoute.Profile },
                                                    onOpenEntryDetail = { id ->
                                                        overlay = OverlayRoute.Detail(id)
                                                    }
                                                )

                                                MainTab.VAULT -> VaultScreen(
                                                    state = state,
                                                    onAddCredential = { vaultId, initialCustomCat ->
                                                        overlay = OverlayRoute.Editor(
                                                            entryId = null,
                                                            defaultVaultId = vaultId,
                                                            defaultCustomCategory = initialCustomCat
                                                        )
                                                    },
                                                    onLoadDemoVault = viewModel::loadDemoVaultEntries,
                                                    onAddCustomCategory = viewModel::addCustomCategory,
                                                    onRemoveCustomCategory = viewModel::removeCustomCategory,
                                                    onOpenNotifications = { overlay = OverlayRoute.Notifications },
                                                    onOpenProfile = { overlay = OverlayRoute.Profile },
                                                    onOpenEntryDetail = { id ->
                                                        overlay = OverlayRoute.Detail(id)
                                                    },
                                                    onToggleFavorite = viewModel::toggleFavorite
                                                )

                                                MainTab.SECURITY -> SecurityCenterScreen(
                                                    state = state,
                                                    onRunBreachAudit = viewModel::runFullVaultBreachAudit,
                                                    onOpenEntryDetail = { id -> overlay = OverlayRoute.Detail(id) },
                                                    onOpenSecurityHistory = { overlay = OverlayRoute.SecurityHistory }
                                                )

                                                MainTab.TOOLS -> CyberToolsScreen(
                                                    state = state,
                                                    singleBreachResult = singleBreach,
                                                    phishingResult = phishingResult,
                                                    lastGeneratedSsh = lastGeneratedSsh,
                                                    onCopy = viewModel::copyToSecureClipboard,
                                                    onSaveEntry = viewModel::saveEntry,
                                                    onOpenEntryDetail = { id -> overlay = OverlayRoute.Detail(id) },
                                                    onCreateCategoryEntry = { cat ->
                                                        overlay = OverlayRoute.Editor(
                                                            entryId = null,
                                                            defaultVaultId = "personal",
                                                            defaultCategory = cat
                                                        )
                                                    },
                                                    onRunSingleBreachCheck = viewModel::runSingleBreachCheck,
                                                    onRunFullBreachAudit = viewModel::runFullVaultBreachAudit,
                                                    onAnalyzePhishing = viewModel::analyzePhishingUrl,
                                                    onGenerateSshKey = { type, label, save ->
                                                        viewModel.generateSshKeyPair(type, label, save)
                                                    }
                                                )

                                                MainTab.SETTINGS -> SettingsScreen(
                                                    state = state,
                                                    onToggleBiometric = viewModel::toggleBiometric,
                                                    onConfigurePin = viewModel::configurePin,
                                                    onDisablePin = viewModel::disablePin,
                                                    onChangeMasterPassword = viewModel::changeMasterPassword,
                                                    onUpdateAutoLock = viewModel::updateAutoLock,
                                                    onUpdateClipboardClear = viewModel::updateClipboardClear,
                                                    onUpdateRequireBiometricReveal = viewModel::updateRequireBiometricReveal,
                                                    onUpdateTheme = viewModel::updateTheme,
                                                    onUpdateBlockScreenshots = viewModel::updateBlockScreenshots,
                                                    onUpdateSecurityAlerts = viewModel::updateSecurityAlerts,
                                                    onUpdateHapticFeedback = viewModel::updateHapticFeedback,
                                                    onUpdateLanguage = viewModel::updateLanguage,
                                                    onExportEncryptedBackup = viewModel::exportEncryptedBackupJson,
                                                    onImportEncryptedBackup = viewModel::importEncryptedBackupJson,
                                                    onImportCsv = { csv -> viewModel.importCsv(csv) },
                                                    onOpenSecureTrash = { overlay = OverlayRoute.SecureTrash },
                                                    onOpenSecurityHistory = { overlay = OverlayRoute.SecurityHistory },
                                                    onPostStatus = viewModel::postStatusMessage,
                                                    onLockNow = viewModel::lockVaultNow
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (useNavigationRail) {
                            Scaffold(
                                containerColor = Color.Transparent,
                                snackbarHost = { SnackbarHost(snackbarHostState) },
                                contentWindowInsets = WindowInsets.safeDrawing
                            ) { innerPadding ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                ) {
                                    if (overlay == OverlayRoute.None) {
                                        NavigationRail(
                                            containerColor = Color.White.copy(alpha = 0.80f),
                                            modifier = Modifier.fillMaxHeight()
                                        ) {
                                            MainTab.entries.forEach { tab ->
                                                NavigationRailItem(
                                                    selected = selectedTab == tab,
                                                    onClick = {
                                                        viewModel.onUserInteraction()
                                                        selectedTab = tab
                                                    },
                                                    icon = {
                                                        Icon(
                                                            imageVector = if (selectedTab == tab) tab.selectedIcon else tab.unselectedIcon,
                                                            contentDescription = tab.label
                                                        )
                                                    },
                                                    label = { Text(tab.label) },
                                                    modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
                                                )
                                            }
                                        }
                                    }
                                    contentBody(Modifier.weight(1f))
                                }
                            }
                        } else {
                            Scaffold(
                                containerColor = Color.Transparent,
                                snackbarHost = { SnackbarHost(snackbarHostState) },
                                contentWindowInsets = WindowInsets.safeDrawing,
                                bottomBar = {
                                    if (overlay == OverlayRoute.None) {
                                        FloatingLiquidGlassBar(
                                            selectedTab = selectedTab,
                                            onSelect = { tab ->
                                                viewModel.onUserInteraction()
                                                selectedTab = tab
                                            }
                                        )
                                    }
                                }
                            ) { innerPadding ->
                                contentBody(Modifier.padding(innerPadding))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingLiquidGlassBar(
    selectedTab: MainTab,
    onSelect: (MainTab) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val pillShape = RoundedCornerShape(30.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 16.dp,
                    shape = pillShape,
                    ambientColor = Color(0xFF2864B4).copy(alpha = 0.16f),
                    spotColor = Color(0xFF2864B4).copy(alpha = 0.20f)
                ),
            shape = pillShape,
            color = Color.Transparent,
            border = BorderStroke(
                1.3.dp,
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.96f),
                        cs.primary.copy(alpha = 0.24f),
                        Color.White.copy(alpha = 0.92f)
                    )
                )
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.86f),
                                Color(0xFFEAF3FF).copy(alpha = 0.78f)
                            )
                        )
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                if (selected) {
                                    cs.primary.copy(alpha = 0.13f)
                                } else {
                                    Color.Transparent
                                }
                            )
                            .clickable { onSelect(tab) }
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                            .testTag("nav_bar_${tab.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = if (selected) cs.primary else cs.onSurfaceVariant,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) cs.primary else cs.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
