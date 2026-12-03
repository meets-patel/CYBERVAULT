package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        EncryptedVaultEntryEntity::class,
        VaultFolderEntity::class,
        SecurityEventEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class CyberVaultDatabase : RoomDatabase() {
    abstract fun vaultEntryDao(): VaultEntryDao
    abstract fun vaultFolderDao(): VaultFolderDao
    abstract fun securityEventDao(): SecurityEventDao

    companion object {
        @Volatile
        private var INSTANCE: CyberVaultDatabase? = null

        fun getInstance(context: Context): CyberVaultDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CyberVaultDatabase::class.java,
                    "cybervault_encrypted.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
