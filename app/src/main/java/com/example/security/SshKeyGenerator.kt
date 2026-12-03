package com.example.security

import org.bouncycastle.crypto.generators.Ed25519KeyPairGenerator
import org.bouncycastle.crypto.params.Ed25519KeyGenerationParameters
import org.bouncycastle.crypto.params.Ed25519PrivateKeyParameters
import org.bouncycastle.crypto.params.Ed25519PublicKeyParameters
import org.bouncycastle.util.encoders.Base64
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.interfaces.RSAPublicKey

enum class SshKeyType(val displayName: String, val algoLabel: String) {
    ED25519("Ed25519 (Recommended)", "ssh-ed25519"),
    RSA_2048("RSA 2048-bit", "ssh-rsa"),
    RSA_4096("RSA 4096-bit", "ssh-rsa")
}

data class GeneratedSshKeyPair(
    val keyType: SshKeyType,
    val publicKeyOpenSsh: String,
    val privateKeyPem: String,
    val fingerprintSha256: String
)

/**
 * Generates real cryptographic Ed25519 and RSA SSH keypairs with OpenSSH public key
 * serialization and SHA-256 fingerprints.
 */
object SshKeyGenerator {

    fun generate(type: SshKeyType, comment: String = "cybervault@device"): GeneratedSshKeyPair {
        val safeComment = comment.trim().ifEmpty { "cybervault@device" }
        return when (type) {
            SshKeyType.ED25519 -> generateEd25519(safeComment)
            SshKeyType.RSA_2048 -> generateRsa(2048, type, safeComment)
            SshKeyType.RSA_4096 -> generateRsa(4096, type, safeComment)
        }
    }

    private fun generateEd25519(comment: String): GeneratedSshKeyPair {
        val generator = Ed25519KeyPairGenerator()
        generator.init(Ed25519KeyGenerationParameters(SecureRandom()))
        val pair = generator.generateKeyPair()
        val pubParams = pair.public as Ed25519PublicKeyParameters
        val privParams = pair.private as Ed25519PrivateKeyParameters

        val pubBlob = encodeOpenSshBlob("ssh-ed25519", listOf(pubParams.encoded))
        val pubB64 = Base64.toBase64String(pubBlob)
        val fingerprint = "SHA256:" + Base64.toBase64String(
            MessageDigest.getInstance("SHA-256").digest(pubBlob)
        ).trimEnd('=')

        val privCombined = ByteArray(64)
        System.arraycopy(privParams.encoded, 0, privCombined, 0, 32)
        System.arraycopy(pubParams.encoded, 0, privCombined, 32, 32)
        val privPem = buildPemBlock("OPENSSH PRIVATE KEY", privCombined)

        return GeneratedSshKeyPair(
            keyType = SshKeyType.ED25519,
            publicKeyOpenSsh = "ssh-ed25519 $pubB64 $comment",
            privateKeyPem = privPem,
            fingerprintSha256 = fingerprint
        )
    }

    private fun generateRsa(bits: Int, type: SshKeyType, comment: String): GeneratedSshKeyPair {
        val kpg = KeyPairGenerator.getInstance("RSA")
        kpg.initialize(bits, SecureRandom())
        val pair = kpg.generateKeyPair()
        val rsaPub = pair.public as RSAPublicKey

        val pubBlob = encodeOpenSshBlob(
            "ssh-rsa",
            listOf(rsaPub.publicExponent.toByteArray(), rsaPub.modulus.toByteArray())
        )
        val pubB64 = Base64.toBase64String(pubBlob)
        val fingerprint = "SHA256:" + Base64.toBase64String(
            MessageDigest.getInstance("SHA-256").digest(pubBlob)
        ).trimEnd('=')

        val privPem = buildPemBlock("PRIVATE KEY", pair.private.encoded)

        return GeneratedSshKeyPair(
            keyType = type,
            publicKeyOpenSsh = "ssh-rsa $pubB64 $comment",
            privateKeyPem = privPem,
            fingerprintSha256 = fingerprint
        )
    }

    private fun encodeOpenSshBlob(algo: String, chunks: List<ByteArray>): ByteArray {
        val baos = ByteArrayOutputStream()
        val dos = DataOutputStream(baos)
        val algoBytes = algo.toByteArray(Charsets.UTF_8)
        dos.writeInt(algoBytes.size)
        dos.write(algoBytes)
        chunks.forEach { chunk ->
            dos.writeInt(chunk.size)
            dos.write(chunk)
        }
        dos.flush()
        return baos.toByteArray()
    }

    private fun buildPemBlock(header: String, encoded: ByteArray): String {
        val b64 = Base64.toBase64String(encoded)
        val wrapped = b64.chunked(64).joinToString("\n")
        return "-----BEGIN $header-----\n$wrapped\n-----END $header-----"
    }
}
