package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VaultEntryDao {
    @Query("SELECT * FROM encrypted_vault_entries WHERE deletedAt IS NULL ORDER BY updatedAt DESC")
    fun observeActiveEntries(): Flow<List<EncryptedVaultEntryEntity>>

    @Query("SELECT * FROM encrypted_vault_entries WHERE deletedAt IS NOT NULL ORDER BY deletedAt DESC")
    fun observeTrashedEntries(): Flow<List<EncryptedVaultEntryEntity>>

    @Query("SELECT * FROM encrypted_vault_entries")
    suspend fun getAllEntriesOnce(): List<EncryptedVaultEntryEntity>

    @Query("SELECT * FROM encrypted_vault_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): EncryptedVaultEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: EncryptedVaultEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<EncryptedVaultEntryEntity>)

    @Query("UPDATE encrypted_vault_entries SET deletedAt = :deletedAt, updatedAt = :deletedAt WHERE id = :id")
    suspend fun softDelete(id: String, deletedAt: Long)

    @Query("UPDATE encrypted_vault_entries SET deletedAt = NULL, updatedAt = :restoredAt WHERE id = :id")
    suspend fun restore(id: String, restoredAt: Long)

    @Query("DELETE FROM encrypted_vault_entries WHERE id = :id")
    suspend fun hardDelete(id: String)

    @Query("DELETE FROM encrypted_vault_entries WHERE deletedAt IS NOT NULL")
    suspend fun emptyTrash()

    @Query("DELETE FROM encrypted_vault_entries")
    suspend fun deleteAll()
}

@Dao
interface VaultFolderDao {
    @Query("SELECT * FROM vault_folders ORDER BY createdAt ASC")
    fun observeFolders(): Flow<List<VaultFolderEntity>>

    @Query("SELECT COUNT(*) FROM vault_folders")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(folder: VaultFolderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(folders: List<VaultFolderEntity>)

    @Query("DELETE FROM vault_folders WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface SecurityEventDao {
    @Query("SELECT * FROM security_events ORDER BY timestamp DESC LIMIT 100")
    fun observeEvents(): Flow<List<SecurityEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: SecurityEventEntity)

    @Query("DELETE FROM security_events")
    suspend fun clearAll()
}
