package com.example.security

import java.net.URI

enum class PhishingRiskLevel(val label: String) {
    SAFE("Verified Safe"),
    SUSPICIOUS("Suspicious"),
    HIGH_RISK("High Phishing Risk")
}

data class PhishingAnalysis(
    val normalizedHost: String,
    val riskLevel: PhishingRiskLevel,
    val riskScore: Int, // 0..100 (higher = riskier)
    val warnings: List<String>
)

/**
 * Deterministic phishing & spoofed-domain analyzer inspecting HTTPS usage,
 * IDN/Punycode homographs, typosquatting distance, IP literals, and subdomain tricks.
 */
object PhishingDetector {

    private val PROTECTED_BRANDS = listOf(
        "google.com", "github.com", "paypal.com", "apple.com", "microsoft.com",
        "amazon.com", "netflix.com", "facebook.com", "instagram.com", "linkedin.com",
        "chase.com", "bankofamerica.com", "wellsfargo.com", "stripe.com", "coinbase.com",
        "binance.com", "cloudflare.com", "aws.amazon.com", "dropbox.com", "slack.com",
        "discord.com", "proton.me", "bitwarden.com", "1password.com", "okta.com"
    )

    private val RISKY_TLDS = setOf("tk", "ml", "ga", "cf", "gq", "zip", "mov", "top", "xyz", "click", "work")

    fun analyze(rawUrl: String): PhishingAnalysis {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return PhishingAnalysis("", PhishingRiskLevel.SAFE, 0, listOf("Enter a domain or URL to inspect."))
        }

        val withScheme = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else {
            "https://$trimmed"
        }

        val warnings = mutableListOf<String>()
        var risk = 0

        if (trimmed.startsWith("http://", true)) {
            risk += 25
            warnings.add("Uses unencrypted HTTP instead of HTTPS — credentials can be intercepted.")
        }

        if (trimmed.contains("@")) {
            risk += 45
            warnings.add("Contains '@' authority-obfuscation pattern commonly used in phishing redirects.")
        }

        val host = runCatching { URI(withScheme).host?.lowercase() }.getOrNull().orEmpty()
        if (host.isBlank()) {
            return PhishingAnalysis(
                normalizedHost = trimmed,
                riskLevel = PhishingRiskLevel.SUSPICIOUS,
                riskScore = 40,
                warnings = listOf("Malformed URL or invalid domain syntax.")
            )
        }

        // Punycode / IDN Homograph check
        if (host.contains("xn--") || host.any { it.code > 127 }) {
            risk += 50
            warnings.add("Punycode or non-ASCII characters detected — potential IDN homograph spoof.")
        }

        // Raw IP address login check
        val ipRegex = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")
        if (ipRegex.matches(host)) {
            risk += 40
            warnings.add("Direct IPv4 host used instead of a verified TLS domain name.")
        }

        val labels = host.split(".")
        val tld = labels.lastOrNull().orEmpty()
        val registrable = if (labels.size >= 2) "${labels[labels.size - 2]}.$tld" else host

        if (labels.size >= 4) {
            risk += 20
            warnings.add("Deep subdomain nesting (${labels.size} levels) often masks malicious domains.")
        }

        if (tld in RISKY_TLDS) {
            risk += 20
            warnings.add("Top-level domain '.$tld' is frequently abused in phishing campaigns.")
        }

        // Brand impersonation & typosquatting check
        for (brand in PROTECTED_BRANDS) {
            val brandBase = brand.substringBefore(".")
            if (registrable == brand || host.endsWith(".$brand")) break

            // Brand keyword embedded in a different registrable domain (e.g., paypal-login.evil.com)
            if (host.contains(brandBase) && registrable != brand) {
                risk += 55
                warnings.add("Impersonates '$brand' while hosted on unrelated domain '$registrable'.")
                break
            }

            // Levenshtein distance 1..2 typosquatting (e.g., g00gle.com, paypa1.com, paypa1-login.tk)
            val regBase = registrable.substringBefore(".")
            val candidateTokens = (listOf(regBase) + regBase.split("-")).distinct()
            val matchedDist = candidateTokens
                .filter { it.length >= 4 }
                .map { levenshtein(it, brandBase) }
                .firstOrNull { brandBase.length >= 5 && it in 1..2 }
            if (matchedDist != null) {
                risk += 55
                warnings.add("Close lookalike to '$brand' (typosquatting distance $matchedDist).")
                break
            }
        }

        val finalRisk = risk.coerceIn(0, 100)
        val level = when {
            finalRisk >= 50 -> PhishingRiskLevel.HIGH_RISK
            finalRisk >= 20 -> PhishingRiskLevel.SUSPICIOUS
            else -> PhishingRiskLevel.SAFE
        }

        if (warnings.isEmpty()) {
            warnings.add("HTTPS domain structure passed homograph, typosquatting, and spoof checks.")
        }

        return PhishingAnalysis(
            normalizedHost = host,
            riskLevel = level,
            riskScore = finalRisk,
            warnings = warnings
        )
    }

    private fun levenshtein(a: String, b: String): Int {
        val dp = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) dp[i][0] = i
        for (j in 0..b.length) dp[0][j] = j
        for (i in 1..a.length) {
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[i][j] = minOf(dp[i - 1][j] + 1, dp[i][j - 1] + 1, dp[i - 1][j - 1] + cost)
            }
        }
        return dp[a.length][b.length]
    }
}
