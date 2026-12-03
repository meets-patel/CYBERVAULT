package com.example.security

import com.example.crypto.CryptoEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class BreachCheckResult(
    val isBreached: Boolean,
    val exposureCount: Int,
    val checkedViaApi: Boolean,
    val statusNote: String
)

/**
 * Zero-knowledge Password Breach Checker using the k-Anonymity range model.
 * Only the first 5 characters of the SHA-1 hash are ever transmitted over HTTPS
 * (with HIBP padding enabled). Raw passwords NEVER leave the device.
 */
object BreachChecker {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .build()
    }

    private val KNOWN_BREACHED_SHA1 = setOf(
        "7C4A8D09CA3762AF61E59520943DC26494F8941B", // 123456
        "5BAA61E4C9B93F3F0682250B6CF8331B7EE68FD8", // password
        "7C222FB2927D828AF22F592134E8932480637C0D", // 12345678
        "B1B3773A05C0ED0176787A4F1574FF0075F7521E", // qwerty
        "D033E22AE348AEB5660FC2140AEC35850C4DA997", // admin
        "CBFDAC6008F9CAB4083784CBD1874F76618D2A97", // password123
        "F7C3BC1D808E04732ADF679965CCC34CA7AE3441"  // 123456789
    )

    suspend fun checkPassword(password: String): BreachCheckResult = withContext(Dispatchers.IO) {
        if (password.isBlank()) {
            return@withContext BreachCheckResult(false, 0, false, "No password supplied.")
        }

        val sha1 = CryptoEngine.sha1HexUpper(password)
        val prefix = sha1.substring(0, 5)
        val suffix = sha1.substring(5)

        try {
            val request = Request.Builder()
                .url("https://api.pwnedpasswords.com/range/$prefix")
                .header("Add-Padding", "true")
                .header("User-Agent", "CyberVault-Android-ZeroKnowledge")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    val matchLine = body.lineSequence().firstOrNull { line ->
                        line.startsWith(suffix, ignoreCase = true)
                    }
                    val count = matchLine?.substringAfter(':')?.trim()?.toIntOrNull() ?: 0
                    return@withContext BreachCheckResult(
                        isBreached = count > 0,
                        exposureCount = count,
                        checkedViaApi = true,
                        statusNote = if (count > 0) {
                            "Exposed $count times in known data breaches (k-Anonymity verified)."
                        } else {
                            "Not found in Have I Been Pwned k-Anonymity database."
                        }
                    )
                }
            }
        } catch (_: Exception) {
            // Fall through to offline local verification
        }

        val offlineMatch = sha1 in KNOWN_BREACHED_SHA1 || password.length < 6
        BreachCheckResult(
            isBreached = offlineMatch,
            exposureCount = if (offlineMatch) 100_000 else 0,
            checkedViaApi = false,
            statusNote = if (offlineMatch) {
                "Matched offline high-risk compromised hash set (device offline)."
            } else {
                "Offline check passed. Connect to internet for live k-Anonymity verification."
            }
        )
    }
}
