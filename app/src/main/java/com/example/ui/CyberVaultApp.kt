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
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Password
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
import com.example.ui.components.ClipboardAutoClearBanner
import com.example.ui.components.CyberGlassBackdrop
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CredentialDetailScreen
import com.example.ui.screens.CredentialEditorScreen
import com.example.ui.screens.GeneratorHealthScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.RecoveryKeyOnboardingScreen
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
    GENERATOR("Generator", Icons.Filled.Password, Icons.Outlined.Password),
    SETTINGS("Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
}

private sealed class OverlayRoute {
    data object None : OverlayRoute()
    data class Detail(val entryId: String) : OverlayRoute()
    data class Editor(val entryId: String?, val defaultVaultId: String) : OverlayRoute()
}

@Composable
fun CyberVaultApp(
    viewModel: CyberVaultViewModel,
    onRequestBiometricPrompt: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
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
                                                onBack = { overlay = OverlayRoute.None },
                                                onSave = { saved ->
                                                    viewModel.saveEntry(saved)
                                                    overlay = OverlayRoute.None
                                                }
                                            )
                                        }

                                        OverlayRoute.None -> {
                                            when (selectedTab) {
                                                MainTab.HOME -> HomeDashboardScreen(
                                                    state = state,
                                                    onLockVault = viewModel::lockVaultNow,
                                                    onAddCredential = {
                                                        overlay = OverlayRoute.Editor(null, "personal")
                                                    },
                                                    onOpenVault = { selectedTab = MainTab.VAULT },
                                                    onOpenGenerator = { selectedTab = MainTab.GENERATOR },
                                                    onOpenEntryDetail = { id ->
                                                        overlay = OverlayRoute.Detail(id)
                                                    },
                                                    onCopyPassword = { entry ->
                                                        viewModel.copyToSecureClipboard("${entry.title} Password", entry.password)
                                                    }
                                                )

                                                MainTab.VAULT -> VaultScreen(
                                                    state = state,
                                                    onAddCredential = { vaultId ->
                                                        overlay = OverlayRoute.Editor(null, vaultId)
                                                    },
                                                    onOpenEntryDetail = { id ->
                                                        overlay = OverlayRoute.Detail(id)
                                                    },
                                                    onToggleFavorite = viewModel::toggleFavorite,
                                                    onCopyPassword = { entry ->
                                                        viewModel.copyToSecureClipboard("${entry.title} Password", entry.password)
                                                    }
                                                )

                                                MainTab.GENERATOR -> GeneratorHealthScreen(
                                                    state = state,
                                                    onCopy = viewModel::copyToSecureClipboard,
                                                    onOpenEntryDetail = { id ->
                                                        overlay = OverlayRoute.Detail(id)
                                                    }
                                                )

                                                MainTab.SETTINGS -> SettingsScreen(
                                                    state = state,
                                                    onToggleBiometric = viewModel::toggleBiometric,
                                                    onChangeMasterPassword = viewModel::changeMasterPassword,
                                                    onUpdateAutoLock = viewModel::updateAutoLock,
                                                    onUpdateClipboardClear = viewModel::updateClipboardClear,
                                                    onUpdateTheme = viewModel::updateTheme,
                                                    onUpdateBlockScreenshots = viewModel::updateBlockScreenshots,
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
                                            containerColor = Color.White.copy(alpha = 0.72f),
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

/**
 * Enhanced iPhone Liquid Glass floating pill navigation bar for 4 clean destinations.
 */
@Composable
private fun FloatingLiquidGlassBar(
    selectedTab: MainTab,
    onSelect: (MainTab) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val pillShape = RoundedCornerShape(32.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 18.dp,
                    shape = pillShape,
                    ambientColor = cs.primary.copy(alpha = 0.18f),
                    spotColor = cs.primary.copy(alpha = 0.24f)
                ),
            shape = pillShape,
            color = Color.Transparent,
            border = BorderStroke(
                1.4.dp,
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.98f),
                        cs.primary.copy(alpha = 0.28f),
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
                                Color.White.copy(alpha = 0.80f),
                                Color(0xFFEAF4FF).copy(alpha = 0.72f)
                            )
                        )
                    )
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                if (selected) {
                                    Brush.verticalGradient(
                                        listOf(
                                            cs.primary.copy(alpha = 0.18f),
                                            cs.primary.copy(alpha = 0.10f)
                                        )
                                    )
                                } else {
                                    Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                                }
                            )
                            .clickable { onSelect(tab) }
                            .padding(vertical = 8.dp, horizontal = 6.dp)
                            .testTag("nav_bar_${tab.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = if (selected) cs.primary else cs.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                letterSpacing = 0.1.sp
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
