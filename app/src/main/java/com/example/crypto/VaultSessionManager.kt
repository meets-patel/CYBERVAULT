package com.example.crypto

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Holds the decrypted 256-bit Data Encryption Key (DEK) strictly in volatile memory
 * while the vault is unlocked, and zeroes it out on lock or auto-lock timeout.
 */
object VaultSessionManager {

    @Volatile
    private var activeDek: ByteArray? = null

    @Volatile
    private var lastActivityMs: Long = System.currentTimeMillis()

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    @Synchronized
    fun unlock(dek: ByteArray) {
        CryptoEngine.wipe(activeDek)
        activeDek = dek.copyOf()
        lastActivityMs = System.currentTimeMillis()
        _isUnlocked.value = true
    }

    @Synchronized
    fun requireDek(): ByteArray {
        val key = activeDek ?: throw IllegalStateException("Vault is locked")
        return key.copyOf()
    }

    @Synchronized
    fun getDekOrNull(): ByteArray? = activeDek?.copyOf()

    fun touch() {
        if (_isUnlocked.value) {
            lastActivityMs = System.currentTimeMillis()
        }
    }

    fun shouldAutoLock(timeoutSeconds: Int): Boolean {
        if (!_isUnlocked.value || timeoutSeconds <= 0) return false
        val elapsedMs = System.currentTimeMillis() - lastActivityMs
        return elapsedMs >= timeoutSeconds * 1000L
    }

    @Synchronized
    fun lock() {
        CryptoEngine.wipe(activeDek)
        activeDek = null
        _isUnlocked.value = false
    }
}
