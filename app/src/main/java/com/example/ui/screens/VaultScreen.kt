package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.CredentialCategory
import com.example.domain.model.VaultEntry
import com.example.ui.components.CategoryBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.glassTextFieldColors
import com.example.ui.theme.CyberDeepBlue
import com.example.ui.theme.CyberSkyBlue
import com.example.ui.theme.CyberSkyBlueSoft
import com.example.ui.theme.SecurityCritical
import com.example.ui.theme.SecurityWarning
import com.example.viewmodel.CyberVaultUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class BuiltInVaultFilter(val label: String) {
    ALL("All"),
    FAVORITES("Favorites"),
    WEB("Web"),
    APPS("Apps"),
    FINANCE("Finance"),
    SOCIAL("Social"),
    EMAIL("Email"),
    SERVERS("Servers"),
    WIFI("Wi-Fi"),
    NOTES("Notes"),
    IDENTITY("Identity")
}

private enum class VaultSortMode(val label: String) {
    RECENT("Recently Updated"),
    ALPHA("Title (A–Z)"),
    FAVORITES_FIRST("Favorites First")
}

private sealed class VaultFilterSelection {
    data class BuiltIn(val filter: BuiltInVaultFilter) : VaultFilterSelection()
    data class Custom(val name: String) : VaultFilterSelection()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultScreen(
    state: CyberVaultUiState,
    onAddCredential: (vaultId: String, initialCustomCategory: String) -> Unit,
    onLoadDemoVault: () -> Unit,
    onAddCustomCategory: (String) -> Unit,
    onRemoveCustomCategory: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenEntryDetail: (String) -> Unit,
    onToggleFavorite: (VaultEntry) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember {
        mutableStateOf<VaultFilterSelection>(VaultFilterSelection.BuiltIn(BuiltInVaultFilter.ALL))
    }
    var sortMode by remember { mutableStateOf(VaultSortMode.RECENT) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }

    val customCategories = state.settings.customCategories
    val effectiveFilter = remember(selectedFilter, customCategories) {
        if (selectedFilter is VaultFilterSelection.Custom &&
            customCategories.none { it.equals((selectedFilter as VaultFilterSelection.Custom).name, ignoreCase = true) }
        ) {
            VaultFilterSelection.BuiltIn(BuiltInVaultFilter.ALL)
        } else {
            selectedFilter
        }
    }

    val filteredEntries = remember(state.activeEntries, searchQuery, effectiveFilter, sortMode) {
        val base = state.activeEntries.filter { entry ->
            val matchFilter = when (effectiveFilter) {
                is VaultFilterSelection.Custom ->
                    entry.customCategory.equals(effectiveFilter.name, ignoreCase = true)
                is VaultFilterSelection.BuiltIn -> when (effectiveFilter.filter) {
                    BuiltInVaultFilter.ALL -> true
                    BuiltInVaultFilter.FAVORITES -> entry.favorite
                    BuiltInVaultFilter.WEB -> entry.category == CredentialCategory.WEBSITE
                    BuiltInVaultFilter.APPS -> entry.category in listOf(
                        CredentialCategory.API_KEY,
                        CredentialCategory.VPN
                    )
                    BuiltInVaultFilter.FINANCE -> entry.category in listOf(
                        CredentialCategory.BANKING,
                        CredentialCategory.CARD
                    )
                    BuiltInVaultFilter.SOCIAL -> entry.category == CredentialCategory.SOCIAL
                    BuiltInVaultFilter.EMAIL -> entry.category == CredentialCategory.EMAIL
                    BuiltInVaultFilter.SERVERS -> entry.category in listOf(
                        CredentialCategory.SSH,
                        CredentialCategory.SERVER,
                        CredentialCategory.DATABASE
                    )
                    BuiltInVaultFilter.WIFI -> entry.category == CredentialCategory.WIFI
                    BuiltInVaultFilter.NOTES -> entry.category == CredentialCategory.SECURE_NOTE
                    BuiltInVaultFilter.IDENTITY -> entry.category == CredentialCategory.IDENTITY
                }
            }
            val q = searchQuery.trim().lowercase()
            val matchQuery = q.isEmpty() ||
                entry.title.lowercase().contains(q) ||
                entry.username.lowercase().contains(q) ||
                entry.email.lowercase().contains(q) ||
                entry.url.lowercase().contains(q) ||
                entry.notes.lowercase().contains(q) ||
                entry.customCategory.lowercase().contains(q) ||
                entry.tags.any { it.lowercase().contains(q) }
            matchFilter && matchQuery
        }
        when (sortMode) {
            VaultSortMode.RECENT -> base.sortedByDescending { it.updatedAt }
            VaultSortMode.ALPHA -> base.sortedBy { it.title.lowercase() }
            VaultSortMode.FAVORITES_FIRST -> base.sortedWith(
                compareByDescending<VaultEntry> { it.favorite }.thenByDescending { it.updatedAt }
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header: Password Vault + Notification + Profile
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Password Vault",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onBackground
                    )
                    Text(
                        text = "${filteredEntries.size} encrypted items • ${sortMode.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.80f),
                            border = BorderStroke(1.dp, Color.White),
                            shadowElevation = 3.dp
                        ) {
                            IconButton(
                                onClick = { sortMenuExpanded = true },
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("vault_sort_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Sort,
                                    contentDescription = "Sort credentials",
                                    tint = cs.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false }
                        ) {
                            VaultSortMode.entries.forEach { mode ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = mode.label,
                                            fontWeight = if (sortMode == mode) FontWeight.Bold else FontWeight.Normal,
                                            color = if (sortMode == mode) cs.primary else cs.onBackground
                                        )
                                    },
                                    onClick = {
                                        sortMode = mode
                                        sortMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.80f),
                        border = BorderStroke(1.dp, Color.White),
                        shadowElevation = 3.dp
                    ) {
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                Icons.Filled.Notifications,
                                contentDescription = "Notifications",
                                tint = cs.onBackground,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenProfile,
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.5.dp, Color.White),
                        shadowElevation = 3.dp,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(listOf(CyberSkyBlueSoft, CyberSkyBlue, CyberDeepBlue))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Person, "Profile", tint = Color.White, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }

            // Rounded Glass Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search by title, username or website...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = cs.primary) },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                        IconButton(
                            onClick = { showAddCategoryDialog = true },
                            modifier = Modifier.testTag("vault_add_category_button")
                        ) {
                            Icon(
                                Icons.Filled.CreateNewFolder,
                                contentDescription = "Manage Categories",
                                tint = cs.primary
                            )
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

            // Category Filter Chips (Built-in + Custom + Add Category)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(BuiltInVaultFilter.entries) { filter ->
                    val isSelected = effectiveFilter == VaultFilterSelection.BuiltIn(filter)
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedFilter = VaultFilterSelection.BuiltIn(filter) },
                        label = { Text(filter.label) },
                        shape = RoundedCornerShape(16.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color.White.copy(alpha = 0.78f),
                            selectedContainerColor = cs.primary,
                            selectedLabelColor = Color.White,
                            labelColor = cs.onBackground
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) cs.primary else Color(0xFFCCE0FA)
                        ),
                        modifier = Modifier.testTag("vault_filter_${filter.name.lowercase()}")
                    )
                }

                items(customCategories, key = { "custom_$it" }) { catName ->
                    val isSelected = effectiveFilter == VaultFilterSelection.Custom(catName)
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedFilter = VaultFilterSelection.Custom(catName) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Label,
                                contentDescription = null,
                                tint = if (isSelected) Color.White else cs.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(catName) },
                        shape = RoundedCornerShape(16.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color.White.copy(alpha = 0.78f),
                            selectedContainerColor = cs.primary,
                            selectedLabelColor = Color.White,
                            labelColor = cs.onBackground
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) cs.primary else cs.primary.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.testTag("vault_custom_filter_${catName.lowercase()}")
                    )
                }

                item(key = "add_category_chip") {
                    FilterChip(
                        selected = false,
                        onClick = { showAddCategoryDialog = true },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Add Category", color = cs.primary) },
                        shape = RoundedCornerShape(16.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = cs.primaryContainer
                        ),
                        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.32f)),
                        modifier = Modifier.testTag("vault_add_category_chip")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = {
                    scope.launch {
                        isRefreshing = true
                        delay(500L)
                        isRefreshing = false
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                if (filteredEntries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        GlassCard(accentBorder = true) {
                            val emptyTitle = when (effectiveFilter) {
                                is VaultFilterSelection.Custom -> "No items in ${effectiveFilter.name}"
                                else -> if (state.activeEntries.isEmpty()) "No Saved Items Yet" else "No Matching Items"
                            }
                            Text(
                                text = emptyTitle,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tap + below to add credentials, or load sample encrypted demo records.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                            if (state.activeEntries.isEmpty()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                OutlinedButton(
                                    onClick = onLoadDemoVault,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Load Demo Vault (12 Items)")
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 18.dp,
                            end = 18.dp,
                            top = 4.dp,
                            bottom = 112.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredEntries, key = { it.id }) { entry ->
                            GlassCard(
                                onClick = { onOpenEntryDetail(entry.id) },
                                contentPadding = 14.dp,
                                cornerRadius = 20.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("vault_item_card_${entry.id}")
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
                                            text = if (entry.customCategory.isNotBlank() && entry.username.isNotBlank()) {
                                                "${entry.username} • ${entry.customCategory}"
                                            } else {
                                                entry.primarySubtitle
                                            },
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
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Open credential details",
                                        tint = cs.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                val activeCustom = (effectiveFilter as? VaultFilterSelection.Custom)?.name ?: ""
                onAddCredential("personal", activeCustom)
            },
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

    if (showAddCategoryDialog) {
        AddCategoryDialog(
            existingCategories = customCategories,
            onDismiss = { showAddCategoryDialog = false },
            onAdd = { name ->
                onAddCustomCategory(name)
                selectedFilter = VaultFilterSelection.Custom(name.trim())
                showAddCategoryDialog = false
            },
            onDelete = { name -> onRemoveCustomCategory(name) }
        )
    }
}

@Composable
private fun AddCategoryDialog(
    existingCategories: List<String>,
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var categoryName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFFF7FAFF),
        title = { Text("Manage Vault Categories") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Create custom categories like Work, Crypto, Gaming, or Travel.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                OutlinedTextField(
                    value = categoryName,
                    onValueChange = { if (it.length <= 24) categoryName = it },
                    label = { Text("Category Name") },
                    placeholder = { Text("e.g. Work, Crypto, Travel") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = glassTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_category_name_input")
                )

                if (existingCategories.isNotEmpty()) {
                    Text(
                        text = "Your Custom Categories",
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onBackground
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        existingCategories.forEach { cat ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.22f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Filled.Label,
                                            contentDescription = null,
                                            tint = cs.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(cat, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    IconButton(
                                        onClick = { onDelete(cat) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete $cat",
                                            tint = SecurityCritical,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(categoryName.trim()) },
                enabled = categoryName.trim().isNotEmpty(),
                modifier = Modifier.testTag("confirm_add_category_button")
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
