package com.example.crypto

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import org.bouncycastle.crypto.generators.Argon2BytesGenerator
import org.bouncycastle.crypto.params.Argon2Parameters
import org.bouncycastle.util.encoders.Base64
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Arrays
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Core zero-knowledge cryptographic engine for CyberVault.
 * - Argon2id (RFC 9106) key derivation via BouncyCastle
 * - AES-256-GCM authenticated encryption with fresh 96-bit SecureRandom IVs
 * - Android Keystore hardware-backed AES-256-GCM wrapping key for biometric unlock
 */
object CryptoEngine {

    private const val AES_ALGORITHM = "AES"
    private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_IV_LENGTH_BYTES = 12
    private const val GCM_TAG_LENGTH_BITS = 128
    private const val KEY_LENGTH_BYTES = 32 // 256-bit

    // Tuned Argon2id parameters: memory-hard (16 MiB), 2 passes, 1 lane — strong & responsive on mobile
    private const val ARGON2_MEMORY_KB = 16 * 1024
    private const val ARGON2_ITERATIONS = 2
    private const val ARGON2_PARALLELISM = 1

    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEYSTORE_ALIAS = "cybervault_hw_wrap_key_v1"

    private val secureRandom = SecureRandom()

    fun generateRandomBytes(length: Int): ByteArray {
        val bytes = ByteArray(length)
        secureRandom.nextBytes(bytes)
        return bytes
    }

    fun generateVaultDek(): ByteArray = generateRandomBytes(KEY_LENGTH_BYTES)

    fun generateSalt(): ByteArray = generateRandomBytes(16)

    /**
     * Generates a human-transcribable 24-character cryptographic recovery key
     * (~120 bits of entropy) formatted as 6 groups of 4 unambiguous Base32 chars.
     */
    fun generateRecoveryKey(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val groups = (0 until 6).map {
            buildString {
                repeat(4) {
                    append(alphabet[secureRandom.nextInt(alphabet.length)])
                }
            }
        }
        return groups.joinToString("-")
    }

    /**
     * Derives a 256-bit key using Argon2id (RFC 9106).
     */
    fun deriveKeyArgon2id(
        secret: CharArray,
        salt: ByteArray,
        memoryKb: Int = ARGON2_MEMORY_KB,
        iterations: Int = ARGON2_ITERATIONS
    ): ByteArray {
        val params = Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
            .withVersion(Argon2Parameters.ARGON2_VERSION_13)
            .withSalt(salt)
            .withMemoryAsKB(memoryKb)
            .withIterations(iterations)
            .withParallelism(ARGON2_PARALLELISM)
            .build()

        val generator = Argon2BytesGenerator()
        generator.init(params)
        val output = ByteArray(KEY_LENGTH_BYTES)
        generator.generateBytes(secret, output)
        return output
    }

    /**
     * Computes a constant-time-comparable verifier hash of a derived KEK
     * so we never store the master password or raw KEK.
     */
    fun computeKeyVerifier(derivedKey: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update("CYBERVAULT_KEY_VERIFIER_V1".toByteArray(Charsets.UTF_8))
        val hash = digest.digest(derivedKey)
        return encodeBase64(hash)
    }

    fun constantTimeEquals(a: String, b: String): Boolean {
        val aBytes = a.toByteArray(Charsets.UTF_8)
        val bBytes = b.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(aBytes, bBytes)
    }

    /**
     * Encrypts plaintext bytes using AES-256-GCM with a freshly generated 12-byte IV.
     * Output format: Base64(iv || ciphertext || tag)
     */
    fun encryptAesGcm(plaintext: ByteArray, key: ByteArray): String {
        val iv = generateRandomBytes(GCM_IV_LENGTH_BYTES)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        val secretKey = SecretKeySpec(key, AES_ALGORITHM)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        val ciphertext = cipher.doFinal(plaintext)

        val combined = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
        return encodeBase64(combined)
    }

    fun encryptString(plaintext: String, key: ByteArray): String =
        encryptAesGcm(plaintext.toByteArray(Charsets.UTF_8), key)

    /**
     * Decrypts AES-256-GCM Base64(iv || ciphertext || tag) payload.
     * Throws AEADBadTagException if tampered or wrong key.
     */
    fun decryptAesGcm(encodedPayload: String, key: ByteArray): ByteArray {
        val combined = decodeBase64(encodedPayload)
        require(combined.size > GCM_IV_LENGTH_BYTES) { "Malformed encrypted payload" }
        val iv = combined.copyOfRange(0, GCM_IV_LENGTH_BYTES)
        val ciphertext = combined.copyOfRange(GCM_IV_LENGTH_BYTES, combined.size)

        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        val secretKey = SecretKeySpec(key, AES_ALGORITHM)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        return cipher.doFinal(ciphertext)
    }

    fun decryptString(encodedPayload: String, key: ByteArray): String =
        String(decryptAesGcm(encodedPayload, key), Charsets.UTF_8)

    /**
     * Wraps the vault DEK using Android Keystore hardware-backed AES-256-GCM key
     * so biometric authentication can unlock the vault without storing plaintext passwords.
     */
    fun wrapDekWithAndroidKeystore(dek: ByteArray): String {
        val secretKey = getOrCreateKeystoreSecretKey()
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv
        val encrypted = cipher.doFinal(dek)
        val combined = ByteArray(1 + iv.size + encrypted.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(encrypted, 0, combined, 1 + iv.size, encrypted.size)
        return encodeBase64(combined)
    }

    fun unwrapDekWithAndroidKeystore(wrappedPayload: String): ByteArray {
        val combined = decodeBase64(wrappedPayload)
        require(combined.size > 2) { "Invalid Keystore wrapped DEK" }
        val ivLength = combined[0].toInt() and 0xFF
        val iv = combined.copyOfRange(1, 1 + ivLength)
        val encrypted = combined.copyOfRange(1 + ivLength, combined.size)

        val secretKey = getOrCreateKeystoreSecretKey()
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        return cipher.doFinal(encrypted)
    }

    private fun getOrCreateKeystoreSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun sha1HexUpper(input: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02X".format(it) }
    }

    fun sha256Hex(input: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun wipe(bytes: ByteArray?) {
        if (bytes != null) Arrays.fill(bytes, 0.toByte())
    }

    fun wipe(chars: CharArray?) {
        if (chars != null) Arrays.fill(chars, '\u0000')
    }

    fun encodeBase64(bytes: ByteArray): String =
        Base64.toBase64String(bytes)

    fun decodeBase64(encoded: String): ByteArray =
        Base64.decode(encoded)
}
