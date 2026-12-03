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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.CredentialCategory
import com.example.domain.model.VaultEntry
import com.example.ui.components.CategoryBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.glassTextFieldColors
import com.example.ui.theme.SecurityWarning
import com.example.viewmodel.CyberVaultUiState

private enum class SimpleVaultFilter(val label: String) {
    ALL("All"),
    FAVORITES("Favorites"),
    LOGINS("Logins"),
    BANKING("Banking"),
    CARDS("Cards"),
    WIFI("Wi-Fi"),
    NOTES("Notes")
}

@Composable
fun VaultScreen(
    state: CyberVaultUiState,
    onAddCredential: (String) -> Unit,
    onOpenEntryDetail: (String) -> Unit,
    onToggleFavorite: (VaultEntry) -> Unit,
    onCopyPassword: (VaultEntry) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(SimpleVaultFilter.ALL) }

    val filteredEntries = remember(state.activeEntries, searchQuery, selectedFilter) {
        state.activeEntries.filter { entry ->
            val matchFilter = when (selectedFilter) {
                SimpleVaultFilter.ALL -> true
                SimpleVaultFilter.FAVORITES -> entry.favorite
                SimpleVaultFilter.LOGINS -> entry.category in listOf(
                    CredentialCategory.WEBSITE,
                    CredentialCategory.EMAIL,
                    CredentialCategory.SOCIAL
                )
                SimpleVaultFilter.BANKING -> entry.category == CredentialCategory.BANKING
                SimpleVaultFilter.CARDS -> entry.category == CredentialCategory.CARD
                SimpleVaultFilter.WIFI -> entry.category == CredentialCategory.WIFI
                SimpleVaultFilter.NOTES -> entry.category == CredentialCategory.SECURE_NOTE
            }
            val q = searchQuery.trim().lowercase()
            val matchQuery = q.isEmpty() ||
                entry.title.lowercase().contains(q) ||
                entry.username.lowercase().contains(q) ||
                entry.url.lowercase().contains(q) ||
                entry.notes.lowercase().contains(q)
            matchFilter && matchQuery
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Simple Clean Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Text(
                    text = "Vault",
                    style = MaterialTheme.typography.headlineMedium,
                    color = cs.onBackground
                )
                Text(
                    text = "${filteredEntries.size} encrypted items",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }

            // Frosted Glass Search Pill
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search passwords, cards, notes...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = cs.primary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(22.dp),
                colors = glassTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .testTag("vault_search_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Clean Curated Filter Pills
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SimpleVaultFilter.entries) { filter ->
                    val isSelected = selectedFilter == filter
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.label) },
                        shape = RoundedCornerShape(16.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color.White.copy(alpha = 0.65f),
                            selectedContainerColor = cs.primary,
                            selectedLabelColor = Color.White,
                            labelColor = cs.onBackground
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) cs.primary else Color.White.copy(alpha = 0.92f)
                        ),
                        modifier = Modifier.testTag("vault_filter_${filter.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (filteredEntries.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GlassCard(accentBorder = true) {
                        Text(
                            text = if (state.activeEntries.isEmpty()) "No Saved Items Yet" else "No Results Found",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Tap + below to add a login, card, Wi-Fi password, or private note.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 18.dp,
                        end = 18.dp,
                        top = 4.dp,
                        bottom = 110.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredEntries, key = { it.id }) { entry ->
                        GlassCard(
                            onClick = { onOpenEntryDetail(entry.id) },
                            contentPadding = 14.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vault_item_card_${entry.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryBadge(entry.category)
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
                                IconButton(
                                    onClick = { onToggleFavorite(entry) },
                                    modifier = Modifier.testTag("vault_fav_${entry.id}")
                                ) {
                                    Icon(
                                        imageVector = if (entry.favorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                                        contentDescription = stringResource(R.string.cd_favorite),
                                        tint = if (entry.favorite) SecurityWarning else cs.onSurfaceVariant
                                    )
                                }
                                if (entry.password.isNotBlank()) {
                                    IconButton(
                                        onClick = { onCopyPassword(entry) },
                                        modifier = Modifier.testTag("vault_copy_${entry.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = stringResource(R.string.cd_copy_secret),
                                            tint = cs.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { onAddCredential("personal") },
            shape = CircleShape,
            containerColor = cs.primary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 18.dp)
                .testTag("vault_add_fab")
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = stringResource(R.string.cd_add_credential)
            )
        }
    }
}
