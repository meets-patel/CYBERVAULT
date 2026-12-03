package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Password
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.VaultEntry
import com.example.ui.components.AnimatedSecurityScoreRing
import com.example.ui.components.CategoryBadge
import com.example.ui.components.CyberLogoHeader
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SecurityCritical
import com.example.ui.theme.SecuritySafe
import com.example.ui.theme.SecurityWarning
import com.example.viewmodel.CyberVaultUiState

@Composable
fun HomeDashboardScreen(
    state: CyberVaultUiState,
    onLockVault: () -> Unit,
    onAddCredential: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenGenerator: () -> Unit,
    onOpenEntryDetail: (String) -> Unit,
    onCopyPassword: (VaultEntry) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val health = state.healthReport
    val issueCount = health.weakEntries.size + health.reusedGroups.values.sumOf { it.size }
    val recentEntries = state.activeEntries.take(5)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Minimal Frosted Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CyberLogoHeader()
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.78f),
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.2.dp, Color.White)
                ) {
                    IconButton(
                        onClick = onLockVault,
                        modifier = Modifier.testTag("dashboard_lock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = stringResource(R.string.cd_lock_vault),
                            tint = cs.primary
                        )
                    }
                }
            }
        }

        // Liquid Glass Hero Vault Health Card
        item {
            val heroShape = RoundedCornerShape(28.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 14.dp,
                        shape = heroShape,
                        ambientColor = cs.primary.copy(alpha = 0.16f),
                        spotColor = cs.primary.copy(alpha = 0.20f)
                    ),
                shape = heroShape,
                color = Color.Transparent,
                border = BorderStroke(
                    1.4.dp,
                    Brush.linearGradient(
                        listOf(Color.White, cs.primary.copy(alpha = 0.32f), Color.White)
                    )
                )
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_cyber_ice_hero_1796280700327),
                        contentDescription = stringResource(R.string.cd_hero_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .alpha(0.50f)
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.78f),
                                        Color(0xFFEAF4FF).copy(alpha = 0.56f)
                                    )
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            StatusPill(
                                text = if (issueCount == 0) "Vault Protected" else "$issueCount Needs Review",
                                color = if (issueCount == 0) cs.primary else SecurityWarning
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Security Score",
                                style = MaterialTheme.typography.headlineMedium,
                                color = cs.onBackground
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${state.activeEntries.size} saved items • AES-256",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                                SimpleStat(
                                    value = "${health.strongCount}",
                                    label = "Strong",
                                    color = SecuritySafe
                                )
                                SimpleStat(
                                    value = "$issueCount",
                                    label = "Alerts",
                                    color = if (issueCount == 0) cs.onSurfaceVariant else SecurityCritical
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        AnimatedSecurityScoreRing(
                            score = health.securityScore,
                            size = 118.dp,
                            strokeWidth = 9.dp,
                            modifier = Modifier
                                .clickable(onClick = onOpenGenerator)
                                .testTag("dashboard_score_ring")
                        )
                    }
                }
            }
        }

        // Two Clean Frosted Action Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassQuickCard(
                    icon = Icons.Filled.Add,
                    title = "Add Login",
                    subtitle = "Save encrypted item",
                    onClick = onAddCredential,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_add")
                )
                GlassQuickCard(
                    icon = Icons.Filled.Password,
                    title = "Generator",
                    subtitle = "Strong passwords",
                    onClick = onOpenGenerator,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_generator")
                )
            }
        }

        // Recently Added Credentials
        item {
            SectionHeader(
                title = "Recent",
                actionLabel = if (state.activeEntries.isNotEmpty()) "See All" else null,
                onActionClick = onOpenVault
            )
        }

        if (recentEntries.isEmpty()) {
            item {
                GlassCard(accentBorder = true, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Your Vault is Empty",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Add your logins, cards, Wi-Fi passwords, or private notes. Everything stays encrypted on your device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onAddCredential,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("empty_dashboard_add_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add First Password")
                        }
                    }
                }
            }
        } else {
            items(recentEntries, key = { it.id }) { entry ->
                GlassCard(
                    onClick = { onOpenEntryDetail(entry.id) },
                    contentPadding = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recent_entry_${entry.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CategoryBadge(category = entry.category)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleMedium,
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
                        if (entry.password.isNotBlank()) {
                            IconButton(
                                onClick = { onCopyPassword(entry) },
                                modifier = Modifier.testTag("recent_copy_${entry.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy_secret),
                                    tint = cs.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(92.dp)) }
    }
}

@Composable
private fun SimpleStat(value: String, label: String, color: Color) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GlassQuickCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    GlassCard(
        onClick = onClick,
        contentPadding = 16.dp,
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier.size(40.dp),
            shape = RoundedCornerShape(12.dp),
            color = cs.primary.copy(alpha = 0.13f),
            border = BorderStroke(1.dp, Color.White)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = cs.primary, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
    }
}
