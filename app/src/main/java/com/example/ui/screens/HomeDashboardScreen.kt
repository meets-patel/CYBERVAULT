package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.CredentialCategory
import com.example.domain.model.VaultEntry
import com.example.ui.components.AnimatedSecurityScoreRing
import com.example.ui.components.CategoryBadge
import com.example.ui.components.CyberLogoHeader
import com.example.ui.components.GlassCard
import com.example.ui.components.MeetPatelCreditFooter
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CyberDeepBlue
import com.example.ui.theme.CyberSkyBlue
import com.example.ui.theme.CyberSkyBlueSoft
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SecurityCritical
import com.example.ui.theme.SecuritySafe
import com.example.ui.theme.SecurityWarning
import com.example.viewmodel.CyberVaultUiState

@Composable
fun HomeDashboardScreen(
    state: CyberVaultUiState,
    onAddCredential: () -> Unit,
    onLoadDemoVault: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenEntryDetail: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val health = state.healthReport
    val weakCount = health.weakEntries.size
    val reusedCount = health.reusedGroups.values.sumOf { it.size }
    val breachedCount = health.breachedEntries.size
    val alertTotal = weakCount + reusedCount + breachedCount + state.settings.failedMasterAttempts
    val displayedScore = if (state.activeEntries.isEmpty()) 98 else health.securityScore

    val totalPasswords = state.activeEntries.count { it.hasPasswordSecret }
    val totalNotes = state.activeEntries.count { it.category == CredentialCategory.SECURE_NOTE }
    val totalCards = state.activeEntries.count { it.category == CredentialCategory.CARD }
    val recentEntries = state.activeEntries.sortedByDescending { it.updatedAt }.take(5)

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header: CYBERVAULT Logo + Welcome + Notification Bell + Profile Avatar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CyberLogoHeader(subtitle = "Welcome back")
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.80f),
                                border = BorderStroke(1.dp, Color.White),
                                shadowElevation = 4.dp
                            ) {
                                IconButton(
                                    onClick = onOpenNotifications,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .testTag("dashboard_notifications_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Notifications,
                                        contentDescription = "Notifications",
                                        tint = cs.onBackground,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            if (alertTotal > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 6.dp, end = 6.dp)
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(SecurityCritical)
                                )
                            }
                        }

                        Surface(
                            onClick = onOpenProfile,
                            shape = CircleShape,
                            color = Color.Transparent,
                            border = BorderStroke(1.5.dp, Color.White),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("dashboard_profile_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(CyberSkyBlueSoft, CyberSkyBlue, CyberDeepBlue)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = "User Profile",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Large Frosted Glass Security Score Card
            item {
                GlassCard(
                    accentBorder = true,
                    cornerRadius = 26.dp,
                    contentPadding = 20.dp,
                    onClick = onOpenSecurity,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_security_score_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            StatusPill(
                                text = when {
                                    displayedScore >= 90 -> "Excellent Protection"
                                    displayedScore >= 75 -> "Strong Security"
                                    else -> "Action Recommended"
                                },
                                color = if (displayedScore >= 75) cs.primary else SecurityWarning
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Security Score",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onBackground
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (alertTotal == 0) {
                                    "Your vault is protected with zero-knowledge AES-256-GCM encryption."
                                } else {
                                    "$alertTotal security alert(s) detected. Tap to inspect and harden."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        AnimatedSecurityScoreRing(
                            score = displayedScore,
                            size = 122.dp,
                            strokeWidth = 9.dp,
                            modifier = Modifier.testTag("dashboard_score_ring")
                        )
                    }
                }
            }

            // 3 Statistics Glass Cards: Total Passwords, Secure Notes, Saved Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardStatGlassCard(
                        icon = Icons.Filled.Key,
                        value = "$totalPasswords",
                        label = "Passwords",
                        accent = CyberSkyBlue,
                        onClick = onOpenVault,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardStatGlassCard(
                        icon = Icons.Filled.Description,
                        value = "$totalNotes",
                        label = "Notes",
                        accent = SecurityWarning,
                        onClick = onOpenVault,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardStatGlassCard(
                        icon = Icons.Filled.CreditCard,
                        value = "$totalCards",
                        label = "Cards",
                        accent = CyberDeepBlue,
                        onClick = onOpenVault,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Security Alerts Glass Card
            item {
                SectionHeader(
                    title = "Security Alerts",
                    actionLabel = "View All",
                    onActionClick = onOpenSecurity
                )
                Spacer(modifier = Modifier.height(10.dp))
                GlassCard(
                    onClick = onOpenSecurity,
                    contentPadding = 16.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_alerts_card")
                ) {
                    if (alertTotal == 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = SecuritySafe.copy(alpha = 0.14f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = SecuritySafe,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "No threats detected",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = cs.onBackground
                                )
                                Text(
                                    text = "All passwords are strong and unique.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = cs.onSurfaceVariant
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (weakCount > 0) {
                                AlertSummaryRow(
                                    title = "$weakCount Weak Password(s)",
                                    subtitle = "Rotate to 18+ character random passwords",
                                    tint = SecurityCritical
                                )
                            }
                            if (reusedCount > 0) {
                                AlertSummaryRow(
                                    title = "$reusedCount Reused Password(s)",
                                    subtitle = "Duplicate passwords increase takeover risk",
                                    tint = SecurityWarning
                                )
                            }
                            if (breachedCount > 0) {
                                AlertSummaryRow(
                                    title = "$breachedCount Exposed Password(s)",
                                    subtitle = "Detected via k-Anonymity breach scan",
                                    tint = SecurityCritical
                                )
                            }
                            if (state.settings.failedMasterAttempts > 0) {
                                AlertSummaryRow(
                                    title = "${state.settings.failedMasterAttempts} Failed Login Attempt(s)",
                                    subtitle = "Inspect Security Activity History",
                                    tint = SecurityWarning
                                )
                            }
                        }
                    }
                }
            }

            // Recent Activity
            item {
                SectionHeader(
                    title = "Recent Activity",
                    actionLabel = if (state.activeEntries.isNotEmpty()) "View Vault" else null,
                    onActionClick = onOpenVault
                )
            }

            if (recentEntries.isEmpty()) {
                item {
                    GlassCard(accentBorder = true, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Your Encrypted Vault is Ready",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Add your own credentials or load encrypted demo records (Google, YouTube, Bank, Wi-Fi, GitHub, AWS, SSH, VPN) to explore every screen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onAddCredential,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("empty_dashboard_add_button")
                            ) {
                                Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Item")
                            }
                            OutlinedButton(
                                onClick = onLoadDemoVault,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("load_demo_vault_button")
                            ) {
                                Text("Demo Data", color = cs.primary)
                            }
                        }
                    }
                }
            } else {
                items(recentEntries, key = { it.id }) { entry ->
                    RecentActivityCard(
                        entry = entry,
                        onClick = { onOpenEntryDetail(entry.id) }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                MeetPatelCreditFooter(modifier = Modifier.testTag("home_credit_footer"))
            }
        }

        // Blue Circular Floating Action Button (+)
        FloatingActionButton(
            onClick = onAddCredential,
            shape = CircleShape,
            containerColor = cs.primary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 18.dp)
                .testTag("dashboard_add_fab")
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = stringResource(R.string.cd_add_credential)
            )
        }
    }
}

@Composable
private fun DashboardStatGlassCard(
    icon: ImageVector,
    value: String,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    GlassCard(
        onClick = onClick,
        contentPadding = 14.dp,
        cornerRadius = 20.dp,
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier.size(36.dp),
            shape = RoundedCornerShape(12.dp),
            color = accent.copy(alpha = 0.12f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFamily = JetBrainsMonoFontFamily
            ),
            color = cs.onBackground
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AlertSummaryRow(title: String, subtitle: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = CircleShape,
            color = tint.copy(alpha = 0.13f),
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Warning, null, tint = tint, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RecentActivityCard(
    entry: VaultEntry,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    GlassCard(
        onClick = onClick,
        contentPadding = 14.dp,
        cornerRadius = 20.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("recent_entry_${entry.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryBadge(
                category = entry.category,
                customCategory = entry.customCategory
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.primarySubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatRelativeTime(entry.updatedAt),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = cs.onSurfaceVariant
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open item",
                    tint = cs.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

fun formatRelativeTime(timestampMs: Long): String {
    val diff = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
    val mins = diff / 60_000L
    val hours = diff / 3_600_000L
    val days = diff / 86_400_000L
    return when {
        mins < 1 -> "Just now"
        mins < 60 -> "${mins}m ago"
        hours < 24 -> "${hours}h ago"
        days < 30 -> "${days}d ago"
        else -> "${days / 30}mo ago"
    }
}
