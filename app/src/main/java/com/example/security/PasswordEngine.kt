package com.example.security

import com.example.domain.model.VaultEntry
import java.security.SecureRandom
import kotlin.math.log2
import kotlin.math.pow

enum class PasswordStrengthLevel(val label: String) {
    CRITICAL("Critical"),
    WEAK("Weak"),
    FAIR("Fair"),
    STRONG("Strong"),
    FORTIFIED("Fortified")
}

data class PasswordStrengthReport(
    val score: Int, // 0..100
    val entropyBits: Double,
    val level: PasswordStrengthLevel,
    val crackTimeEstimate: String,
    val findings: List<String>
)

data class VaultHealthReport(
    val securityScore: Int, // 0..100
    val totalPasswordEntries: Int,
    val strongCount: Int,
    val weakEntries: List<VaultEntry>,
    val reusedGroups: Map<String, List<VaultEntry>>,
    val oldEntries: List<VaultEntry>,
    val breachedEntries: List<VaultEntry>,
    val phishingEntries: List<Pair<VaultEntry, PhishingAnalysis>>,
    val missing2faEntries: List<VaultEntry>,
    val httpInsecureEntries: List<VaultEntry>,
    val recommendations: List<String>
)

object PasswordEngine {

    private val random = SecureRandom()

    private const val LOWER = "abcdefghijklmnopqrstuvwxyz"
    private const val UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    private const val DIGITS = "0123456789"
    private const val SYMBOLS = "!@#\$%^&*()-_=+[]{}|;:,.<>?"
    private const val AMBIGUOUS = "0O1lI"

    private val WORDLIST = listOf(
        "cipher", "obsidian", "sentinel", "quantum", "fortress", "aegis", "vector", "nexus",
        "vortex", "phantom", "cobalt", "titanium", "eclipse", "bastion", "enigma", "quartz",
        "meridian", "prism", "zenith", "horizon", "glacier", "onyx", "kinetic", "atlas",
        "matrix", "protocol", "stealth", "beacon", "vertex", "monolith", "caliber", "solstice",
        "krypton", "neutron", "catalyst", "paradox", "spectra", "shield", "kernel", "socket",
        "aurora", "helix", "cosmos", "falcon", "summit", "chronos", "nebula", "cypher",
        "valkyrie", "hyperion", "obsidian", "tectonic", "pulse", "radian", "tensor", "stratos",
        "veritas", "orion", "argon", "plasma", "silicon", "lattice", "entropy", "vault"
    )

    private val COMMON_PASSWORDS = setOf(
        "123456", "password", "12345678", "qwerty", "123456789", "12345", "1234",
        "111111", "1234567", "dragon", "123123", "baseball", "abc123", "football",
        "monkey", "letmein", "shadow", "master", "666666", "qwertyuiop", "123321",
        "mustang", "1234567890", "michael", "654321", "superman", "1qaz2wsx",
        "7777777", "fuckyou", "121212", "000000", "qazwsx", "123qwe", "killer",
        "trustno1", "jordan", "jennifer", "zxcvbnm", "asdfgh", "hunter", "buster",
        "soccer", "harley", "batman", "andrew", "tigger", "sunshine", "iloveyou",
        "admin", "admin123", "root", "toor", "welcome", "p@ssw0rd", "password1",
        "password123", "qwerty123", "changeme", "passw0rd", "guest", "test1234"
    )

    fun generatePassword(
        length: Int = 20,
        includeUpper: Boolean = true,
        includeLower: Boolean = true,
        includeDigits: Boolean = true,
        includeSymbols: Boolean = true,
        excludeAmbiguous: Boolean = false
    ): String {
        val safeLength = length.coerceIn(8, 64)
        val pools = mutableListOf<String>()
        if (includeLower) pools.add(filterAmbiguous(LOWER, excludeAmbiguous))
        if (includeUpper) pools.add(filterAmbiguous(UPPER, excludeAmbiguous))
        if (includeDigits) pools.add(filterAmbiguous(DIGITS, excludeAmbiguous))
        if (includeSymbols) pools.add(SYMBOLS)
        if (pools.isEmpty()) pools.add(LOWER)

        val allChars = pools.joinToString("")
        val chars = CharArray(safeLength)

        // Guarantee at least one character from each enabled pool
        pools.forEachIndexed { idx, pool ->
            if (idx < safeLength) {
                chars[idx] = pool[random.nextInt(pool.length)]
            }
        }
        for (i in pools.size until safeLength) {
            chars[i] = allChars[random.nextInt(allChars.length)]
        }

        // Cryptographic Fisher-Yates shuffle
        for (i in chars.lastIndex downTo 1) {
            val j = random.nextInt(i + 1)
            val tmp = chars[i]
            chars[i] = chars[j]
            chars[j] = tmp
        }
        return String(chars)
    }

    fun generatePassphrase(
        wordCount: Int = 5,
        separator: String = "-",
        capitalize: Boolean = true,
        includeNumber: Boolean = true
    ): String {
        val count = wordCount.coerceIn(3, 10)
        val words = (0 until count).map {
            val w = WORDLIST[random.nextInt(WORDLIST.size)]
            if (capitalize) w.replaceFirstChar { c -> c.uppercase() } else w
        }.toMutableList()

        if (includeNumber) {
            val idx = random.nextInt(words.size)
            words[idx] = "${words[idx]}${10 + random.nextInt(90)}"
        }
        return words.joinToString(separator)
    }

    private fun filterAmbiguous(source: String, exclude: Boolean): String =
        if (!exclude) source else source.filter { it !in AMBIGUOUS }

    fun evaluateStrength(password: String): PasswordStrengthReport {
        if (password.isEmpty()) {
            return PasswordStrengthReport(
                score = 0,
                entropyBits = 0.0,
                level = PasswordStrengthLevel.CRITICAL,
                crackTimeEstimate = "Instant",
                findings = listOf("Enter a password to evaluate cryptographic strength.")
            )
        }

        val findings = mutableListOf<String>()
        var poolSize = 0
        val hasLower = password.any { it.isLowerCase() }
        val hasUpper = password.any { it.isUpperCase() }
        val hasDigit = password.any { it.isDigit() }
        val hasSymbol = password.any { !it.isLetterOrDigit() }

        if (hasLower) poolSize += 26
        if (hasUpper) poolSize += 26
        if (hasDigit) poolSize += 10
        if (hasSymbol) poolSize += 32
        if (poolSize == 0) poolSize = 10

        var entropy = password.length * log2(poolSize.toDouble())
        val lower = password.lowercase()

        if (lower in COMMON_PASSWORDS) {
            entropy = minOf(entropy, 12.0)
            findings.add("Appears in common compromised password dictionaries.")
        }
        if (password.length < 12) {
            findings.add("Shorter than 12 characters — increase length for brute-force resistance.")
        }
        if (!hasUpper || !hasLower) {
            findings.add("Mix uppercase and lowercase letters.")
        }
        if (!hasDigit) {
            findings.add("Add numeric digits.")
        }
        if (!hasSymbol) {
            findings.add("Include special symbols or use a 5+ word passphrase.")
        }
        if (hasSequentialPattern(lower)) {
            entropy *= 0.72
            findings.add("Contains predictable keyboard or sequential patterns.")
        }
        val uniqueRatio = password.toSet().size.toDouble() / password.length.toDouble()
        if (uniqueRatio < 0.5 && password.length >= 6) {
            entropy *= 0.75
            findings.add("High character repetition reduces effective entropy.")
        }

        val score = ((entropy / 95.0) * 100.0).toInt().coerceIn(0, 100)
        val level = when {
            score < 25 -> PasswordStrengthLevel.CRITICAL
            score < 50 -> PasswordStrengthLevel.WEAK
            score < 70 -> PasswordStrengthLevel.FAIR
            score < 88 -> PasswordStrengthLevel.STRONG
            else -> PasswordStrengthLevel.FORTIFIED
        }

        if (findings.isEmpty()) {
            findings.add("High entropy with strong character diversity — resistant to GPU cracking.")
        }

        return PasswordStrengthReport(
            score = score,
            entropyBits = entropy,
            level = level,
            crackTimeEstimate = estimateCrackTime(entropy),
            findings = findings
        )
    }

    private fun hasSequentialPattern(lower: String): Boolean {
        val sequences = listOf("0123456789", "abcdefghijklmnopqrstuvwxyz", "qwertyuiop", "asdfghjkl", "zxcvbnm")
        return sequences.any { seq ->
            (0..seq.length - 4).any { i ->
                val sub = seq.substring(i, i + 4)
                lower.contains(sub) || lower.contains(sub.reversed())
            }
        }
    }

    private fun estimateCrackTime(entropyBits: Double): String {
        // Offline GPU cluster ~10^10 guesses/sec (10 billion/sec)
        val seconds = 2.0.pow(entropyBits.coerceAtMost(128.0)) / 1e10
        return when {
            seconds < 1 -> "Instant"
            seconds < 60 -> "${seconds.toInt()} seconds"
            seconds < 3600 -> "${(seconds / 60).toInt()} minutes"
            seconds < 86400 -> "${(seconds / 3600).toInt()} hours"
            seconds < 31536000 -> "${(seconds / 86400).toInt()} days"
            seconds < 31536000 * 1000.0 -> "${(seconds / 31536000).toInt()} years"
            seconds < 31536000 * 1_000_000.0 -> "${(seconds / (31536000 * 1000.0)).toInt()}K years"
            else -> "Centuries+"
        }
    }

    fun analyzeVaultHealth(entries: List<VaultEntry>): VaultHealthReport {
        val active = entries.filter { !it.isTrashed }
        val passwordEntries = active.filter { it.hasPasswordSecret }

        if (passwordEntries.isEmpty()) {
            return VaultHealthReport(
                securityScore = 100,
                totalPasswordEntries = 0,
                strongCount = 0,
                weakEntries = emptyList(),
                reusedGroups = emptyMap(),
                oldEntries = emptyList(),
                breachedEntries = emptyList(),
                phishingEntries = emptyList(),
                missing2faEntries = emptyList(),
                httpInsecureEntries = emptyList(),
                recommendations = listOf("Add your first encrypted credentials to begin real-time posture analysis.")
            )
        }

        val weak = mutableListOf<VaultEntry>()
        var strongCount = 0
        var totalScoreSum = 0

        passwordEntries.forEach { entry ->
            val report = evaluateStrength(entry.password)
            totalScoreSum += report.score
            if (report.score < 55) weak.add(entry) else if (report.score >= 70) strongCount++
        }

        val reusedGroups = passwordEntries
            .groupBy { it.password }
            .filter { it.value.size > 1 }

        val ninetyDaysMs = 90L * 24L * 60L * 60L * 1000L
        val nowMs = System.currentTimeMillis()
        val oldEntries = passwordEntries.filter { nowMs - it.updatedAt > ninetyDaysMs }

        val breached = passwordEntries.filter { it.breachCount > 0 }

        val phishingEntries = active
            .filter { it.url.isNotBlank() }
            .mapNotNull { entry ->
                val analysis = PhishingDetector.analyze(entry.url)
                if (analysis.riskLevel != PhishingRiskLevel.SAFE) entry to analysis else null
            }

        val httpInsecure = active.filter {
            it.url.trim().lowercase().startsWith("http://")
        }

        val missing2fa = passwordEntries.filter {
            it.totpSecret.isBlank() && it.url.isNotBlank()
        }

        val avgStrength = totalScoreSum / passwordEntries.size
        val reusedPenalty = (reusedGroups.values.sumOf { it.size } * 8).coerceAtMost(30)
        val weakPenalty = (weak.size * 7).coerceAtMost(28)
        val breachPenalty = (breached.size * 18).coerceAtMost(40)
        val phishingPenalty = (phishingEntries.size * 10).coerceAtMost(20)
        val oldPenalty = (oldEntries.size * 3).coerceAtMost(12)

        val finalScore = (avgStrength - reusedPenalty - weakPenalty - breachPenalty - phishingPenalty - oldPenalty)
            .coerceIn(0, 100)

        val recommendations = buildList {
            if (breached.isNotEmpty()) {
                add("Rotate ${breached.size} compromised password(s) found in breach databases immediately.")
            }
            if (reusedGroups.isNotEmpty()) {
                add("Eliminate ${reusedGroups.size} reused password group(s) to prevent credential stuffing.")
            }
            if (weak.isNotEmpty()) {
                add("Strengthen ${weak.size} weak password(s) using the 20-char generator.")
            }
            if (oldEntries.isNotEmpty()) {
                add("Rotate ${oldEntries.size} password(s) older than 90 days.")
            }
            if (phishingEntries.isNotEmpty()) {
                add("Inspect ${phishingEntries.size} suspicious or typosquatted domain URL(s).")
            }
            if (httpInsecure.isNotEmpty()) {
                add("Upgrade ${httpInsecure.size} unencrypted HTTP login URL(s) to HTTPS.")
            }
            if (missing2fa.isNotEmpty()) {
                add("Enable TOTP 2FA on ${missing2fa.size} web account(s) for multi-factor protection.")
            }
            if (isEmpty()) {
                add("All monitored credentials pass CyberVault's zero-trust strength & hygiene checks.")
            }
        }

        return VaultHealthReport(
            securityScore = finalScore,
            totalPasswordEntries = passwordEntries.size,
            strongCount = strongCount,
            weakEntries = weak,
            reusedGroups = reusedGroups,
            oldEntries = oldEntries,
            breachedEntries = breached,
            phishingEntries = phishingEntries,
            missing2faEntries = missing2fa,
            httpInsecureEntries = httpInsecure,
            recommendations = recommendations
        )
    }
}
