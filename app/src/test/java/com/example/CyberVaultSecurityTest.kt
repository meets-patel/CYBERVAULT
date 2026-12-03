package com.example

import com.example.crypto.CryptoEngine
import com.example.domain.model.CredentialCategory
import com.example.domain.model.VaultEntry
import com.example.security.PasswordEngine
import com.example.security.PhishingDetector
import com.example.security.PhishingRiskLevel
import com.example.security.SshKeyGenerator
import com.example.security.SshKeyType
import com.example.security.TotpEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CyberVaultSecurityTest {

    @Test
    fun argon2idAndAesGcmRoundTripWorksAndDetectsTampering() {
        val salt = CryptoEngine.generateSalt()
        val key1 = CryptoEngine.deriveKeyArgon2id("Fortified#Pass99!".toCharArray(), salt)
        val key2 = CryptoEngine.deriveKeyArgon2id("Fortified#Pass99!".toCharArray(), salt)
        val wrongKey = CryptoEngine.deriveKeyArgon2id("Different#Pass99!".toCharArray(), salt)

        assertEquals(32, key1.size)
        assertTrue(key1.contentEquals(key2))
        assertFalse(key1.contentEquals(wrongKey))

        val secret = "super-sensitive-vault-payload"
        val encrypted = CryptoEngine.encryptString(secret, key1)
        assertNotEquals(secret, encrypted)
        assertEquals(secret, CryptoEngine.decryptString(encrypted, key2))

        val wrongKeyResult = runCatching { CryptoEngine.decryptString(encrypted, wrongKey) }
        assertTrue(wrongKeyResult.isFailure)
    }

    @Test
    fun totpEngineGeneratesValidSixDigitCodeFromBase32Secret() {
        val state = TotpEngine.generateCode("JBSWY3DPEHPK3PXP", currentTimeMillis = 1_700_000_000_000L)
        assertNotNull(state)
        assertEquals(6, state?.code?.length)
        assertTrue(state!!.remainingSeconds in 1..30)
    }

    @Test
    fun passwordHealthAndPhishingDetectorCatchRisks() {
        val entries = listOf(
            VaultEntry(title = "Bank", category = CredentialCategory.BANKING, password = "password123", url = "http://paypa1-login.tk"),
            VaultEntry(title = "Email", category = CredentialCategory.EMAIL, password = "password123", url = "https://mail.google.com"),
            VaultEntry(title = "Server", category = CredentialCategory.SERVER, password = PasswordEngine.generatePassword(24))
        )
        val health = PasswordEngine.analyzeVaultHealth(entries)
        assertTrue(health.weakEntries.size >= 2)
        assertEquals(1, health.reusedGroups.size)
        assertTrue(health.phishingEntries.isNotEmpty())
        assertTrue(health.securityScore < 80)

        val phishing = PhishingDetector.analyze("http://paypa1-login.tk")
        assertEquals(PhishingRiskLevel.HIGH_RISK, phishing.riskLevel)

        val safe = PhishingDetector.analyze("https://github.com/login")
        assertEquals(PhishingRiskLevel.SAFE, safe.riskLevel)
    }

    @Test
    fun sshKeyGeneratorProducesValidEd25519Keypair() {
        val keyPair = SshKeyGenerator.generate(SshKeyType.ED25519, "ops@cybervault")
        assertTrue(keyPair.publicKeyOpenSsh.startsWith("ssh-ed25519 "))
        assertTrue(keyPair.fingerprintSha256.startsWith("SHA256:"))
        assertTrue(keyPair.privateKeyPem.contains("BEGIN OPENSSH PRIVATE KEY"))
    }
}
