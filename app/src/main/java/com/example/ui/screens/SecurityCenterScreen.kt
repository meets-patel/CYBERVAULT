package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.SecuritySeverity
import com.example.domain.model.VaultEntry
import com.example.ui.components.AnimatedSecurityScoreRing
import com.example.ui.components.CategoryBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StrengthProgressBar
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SecurityCritical
import com.example.ui.theme.SecuritySafe
import com.example.ui.theme.SecurityWarning
import com.example.viewmodel.CyberVaultUiState

@Composable
fun SecurityCenterScreen(
    state: CyberVaultUiState,
    onRunBreachAudit: () -> Unit,
    onOpenEntryDetail: (String) -> Unit,
    onOpenSecurityHistory: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val health = state.healthReport
    val reusedList = health.reusedGroups.values.flatten().distinctBy { it.id }
    val score = if (state.activeEntries.isEmpty()) 98 else health.securityScore
    val strongPercent = if (health.totalPasswordEntries == 0) 100 else {
        ((health.strongCount * 100) / health.totalPasswordEntries).coerceIn(0, 100)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Security Center",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = cs.onBackground
            )
            Text(
                text = "Real-time cryptographic posture & password hygiene audit",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }

        // Overall Security Score Hero Card
        item {
            GlassCard(accentBorder = true, cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        StatusPill(
                            text = if (score >= 85) "Vault Hardened" else "Needs Attention",
                            color = if (score >= 85) cs.primary else SecurityWarning
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Security Audit",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${health.totalPasswordEntries} credentials monitored locally. Failed login attempts: ${state.settings.failedMasterAttempts}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    AnimatedSecurityScoreRing(score = score, size = 122.dp, strokeWidth = 9.dp)
                }

                Spacer(modifier = Modifier.height(16.dp))
                StrengthProgressBar(
                    score = strongPercent,
                    label = "Password Health (${health.strongCount}/${health.totalPasswordEntries} strong)"
                )

                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onRunBreachAudit,
                    enabled = !state.isScanningBreaches,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("security_run_audit_button")
                ) {
                    if (state.isScanningBreaches) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(state.breachScanProgress.ifBlank { "Scanning k-Anonymity..." })
                    } else {
                        Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Run k-Anonymity Breach Audit")
                    }
                }
            }
        }

        // 4 Glass Metric Tiles: Weak, Reused, Old (>90d), Exposed
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SecurityMetricTile(
                        title = "Weak",
                        count = health.weakEntries.size,
                        color = if (health.weakEntries.isEmpty()) SecuritySafe else SecurityCritical,
                        modifier = Modifier.weight(1f)
                    )
                    SecurityMetricTile(
                        title = "Reused",
                        count = reusedList.size,
                        color = if (reusedList.isEmpty()) SecuritySafe else SecurityWarning,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SecurityMetricTile(
                        title = "Old (90d+)",
                        count = health.oldEntries.size,
                        color = if (health.oldEntries.isEmpty()) SecuritySafe else SecurityWarning,
                        modifier = Modifier.weight(1f)
                    )
                    SecurityMetricTile(
                        title = "Exposed",
                        count = health.breachedEntries.size,
                        color = if (health.breachedEntries.isEmpty()) SecuritySafe else SecurityCritical,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Actionable Weak / Reused / Exposed Credentials
        val flagged = (health.breachedEntries + health.weakEntries + reusedList + health.oldEntries)
            .distinctBy { it.id }

        if (flagged.isNotEmpty()) {
            item {
                SectionHeader(title = "Credentials to Strengthen")
            }
            items(flagged.take(6), key = { "flag_${it.id}" }) { entry ->
                val badge = when {
                    entry.breachCount > 0 -> "Exposed" to SecurityCritical
                    entry in health.weakEntries -> "Weak" to SecurityCritical
                    entry in reusedList -> "Reused" to SecurityWarning
                    else -> "Old (90d+)" to SecurityWarning
                }
                FlaggedCredentialRow(
                    entry = entry,
                    badgeLabel = badge.first,
                    badgeColor = badge.second,
                    onClick = { onOpenEntryDetail(entry.id) }
                )
            }
        }

        // Security Recommendations
        item {
            SectionHeader(title = "Security Recommendations")
            Spacer(modifier = Modifier.height(10.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    health.recommendations.forEach { rec ->
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = if (flagged.isEmpty()) Icons.Filled.CheckCircle else Icons.Filled.Security,
                                contentDescription = null,
                                tint = if (flagged.isEmpty()) SecuritySafe else cs.primary,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(rec, style = MaterialTheme.typography.bodyMedium, color = cs.onBackground)
                        }
                    }
                }
            }
        }

        // Recent Security Events (including Failed Login Tracking)
        item {
            SectionHeader(
                title = "Recent Security Events",
                actionLabel = "Full History",
                onActionClick = onOpenSecurityHistory
            )
            Spacer(modifier = Modifier.height(10.dp))
            GlassCard(
                onClick = onOpenSecurityHistory,
                modifier = Modifier.fillMaxWidth()
            ) {
                val recentEvents = state.securityEvents.take(4)
                if (recentEvents.isEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.History, null, tint = cs.primary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("No security events recorded yet.", style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        recentEvents.forEach { ev ->
                            val tint = when (ev.severity) {
                                SecuritySeverity.CRITICAL -> SecurityCritical
                                SecuritySeverity.WARNING -> SecurityWarning
                                SecuritySeverity.SUCCESS -> SecuritySafe
                                SecuritySeverity.INFO -> cs.primary
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = tint.copy(alpha = 0.14f),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (ev.severity == SecuritySeverity.CRITICAL || ev.severity == SecuritySeverity.WARNING) {
                                                Icons.Filled.Warning
                                            } else {
                                                Icons.Filled.CheckCircle
                                            },
                                            contentDescription = null,
                                            tint = tint,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ev.action,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = ev.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = formatRelativeTime(ev.timestamp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SecurityMetricTile(
    title: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(
        contentPadding = 14.dp,
        cornerRadius = 18.dp,
        modifier = modifier
    ) {
        Text(
            text = "$count",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFamily = JetBrainsMonoFontFamily
            ),
            color = color
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun FlaggedCredentialRow(
    entry: VaultEntry,
    badgeLabel: String,
    badgeColor: Color,
    onClick: () -> Unit
) {
    GlassCard(
        onClick = onClick,
        contentPadding = 14.dp,
        cornerRadius = 18.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryBadge(entry.category, customCategory = entry.customCategory)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.primarySubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(badgeLabel, badgeColor)
            Spacer(modifier = Modifier.width(4.dp))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
