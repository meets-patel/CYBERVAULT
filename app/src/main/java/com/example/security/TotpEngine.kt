package com.example.security

import android.net.Uri
import java.nio.ByteBuffer
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.pow

data class TotpConfig(
    val issuer: String = "",
    val accountName: String = "",
    val secret: String,
    val digits: Int = 6,
    val periodSeconds: Int = 30,
    val algorithm: String = "SHA1"
)

data class TotpCodeState(
    val code: String,
    val formattedCode: String,
    val remainingSeconds: Int,
    val periodSeconds: Int,
    val progress: Float
)

/**
 * RFC 6238 TOTP authenticator engine supporting Base32 secrets and otpauth:// URIs.
 */
object TotpEngine {

    private const val BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"

    fun parseOtpAuthUri(uriString: String): TotpConfig? {
        val trimmed = uriString.trim()
        if (!trimmed.startsWith("otpauth://totp/", ignoreCase = true)) {
            val cleanedSecret = sanitizeBase32(trimmed)
            return if (cleanedSecret.length >= 8) TotpConfig(secret = cleanedSecret) else null
        }
        return runCatching {
            val uri = Uri.parse(trimmed)
            val secret = sanitizeBase32(uri.getQueryParameter("secret") ?: return null)
            if (secret.length < 8) return null

            val rawLabel = uri.path?.removePrefix("/") ?: ""
            val parts = rawLabel.split(":", limit = 2)
            val issuerFromLabel = if (parts.size == 2) parts[0].trim() else ""
            val accountName = if (parts.size == 2) parts[1].trim() else rawLabel.trim()
            val issuer = uri.getQueryParameter("issuer")?.trim().takeUnless { it.isNullOrBlank() }
                ?: issuerFromLabel
            val digits = uri.getQueryParameter("digits")?.toIntOrNull()?.coerceIn(6, 8) ?: 6
            val period = uri.getQueryParameter("period")?.toIntOrNull()?.coerceIn(15, 120) ?: 30
            val algorithm = uri.getQueryParameter("algorithm")?.uppercase() ?: "SHA1"

            TotpConfig(
                issuer = issuer,
                accountName = accountName,
                secret = secret,
                digits = digits,
                periodSeconds = period,
                algorithm = algorithm
            )
        }.getOrNull()
    }

    fun generateCode(
        rawSecretOrUri: String,
        currentTimeMillis: Long = System.currentTimeMillis()
    ): TotpCodeState? {
        val config = parseOtpAuthUri(rawSecretOrUri) ?: return null
        val keyBytes = decodeBase32(config.secret)
        if (keyBytes.isEmpty()) return null

        val period = config.periodSeconds
        val epochSeconds = currentTimeMillis / 1000L
        val counter = epochSeconds / period
        val remaining = (period - (epochSeconds % period)).toInt()
        val progress = remaining.toFloat() / period.toFloat()

        val hmacAlgo = when (config.algorithm) {
            "SHA256" -> "HmacSHA256"
            "SHA512" -> "HmacSHA512"
            else -> "HmacSHA1"
        }

        return runCatching {
            val data = ByteBuffer.allocate(8).putLong(counter).array()
            val mac = Mac.getInstance(hmacAlgo)
            mac.init(SecretKeySpec(keyBytes, hmacAlgo))
            val hash = mac.doFinal(data)

            val offset = hash[hash.size - 1].toInt() and 0x0F
            val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
                ((hash[offset + 1].toInt() and 0xFF) shl 16) or
                ((hash[offset + 2].toInt() and 0xFF) shl 8) or
                (hash[offset + 3].toInt() and 0xFF)

            val modulus = 10.0.pow(config.digits).toInt()
            val otp = (binary % modulus).toString().padStart(config.digits, '0')
            val formatted = if (otp.length == 6) "${otp.substring(0, 3)} ${otp.substring(3)}" else otp

            TotpCodeState(
                code = otp,
                formattedCode = formatted,
                remainingSeconds = remaining,
                periodSeconds = period,
                progress = progress
            )
        }.getOrNull()
    }

    fun sanitizeBase32(input: String): String =
        input.uppercase().filter { it in BASE32_ALPHABET }

    private fun decodeBase32(base32: String): ByteArray {
        val cleaned = sanitizeBase32(base32)
        if (cleaned.isEmpty()) return ByteArray(0)
        val out = ByteArray((cleaned.length * 5) / 8)
        var buffer = 0
        var bitsLeft = 0
        var index = 0
        for (c in cleaned) {
            val value = BASE32_ALPHABET.indexOf(c)
            if (value < 0) continue
            buffer = (buffer shl 5) or value
            bitsLeft += 5
            if (bitsLeft >= 8) {
                bitsLeft -= 8
                if (index < out.size) {
                    out[index++] = ((buffer shr bitsLeft) and 0xFF).toByte()
                }
            }
        }
        return out.copyOf(index)
    }
}
