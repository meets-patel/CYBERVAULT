package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Stores ONLY encrypted credential payloads in Room SQLite.
 * Sensitive fields (title, username, password, URL, TOTP, SSH private key, card number, notes)
 * are AES-256-GCM encrypted in [encryptedPayload] and never stored in plaintext.
 */
@Entity(tableName = "encrypted_vault_entries")
data class EncryptedVaultEntryEntity(
    @PrimaryKey val id: String,
    val vaultId: String,
    val category: String,
    val isFavorite: Boolean,
    val encryptedPayload: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?
)

@Entity(tableName = "vault_folders")
data class VaultFolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val iconKey: String,
    val createdAt: Long
)

@Entity(tableName = "security_events")
data class SecurityEventEntity(
    @PrimaryKey val id: String,
    val action: String,
    val detail: String,
    val severity: String,
    val timestamp: Long
)
