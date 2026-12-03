package com.example.domain.model

import java.util.UUID

enum class CredentialCategory(
    val displayName: String,
    val shortLabel: String,
    val defaultSubtitle: String
) {
    WEBSITE("Website Login", "Website", "Web credentials & URL"),
    EMAIL("Email Account", "Email", "IMAP / SMTP & inbox"),
    SOCIAL("Social Media", "Social", "Social handle & login"),
    BANKING("Banking & Finance", "Banking", "Financial institution"),
    WIFI("Wi-Fi Network", "Wi-Fi", "SSID & WPA3 passphrase"),
    SSH("SSH Key & Host", "SSH", "Ed25519 / RSA keypair"),
    VPN("VPN Profile", "VPN", "WireGuard / OpenVPN"),
    API_KEY("API Key & Token", "API Key", "Secret token & endpoint"),
    DATABASE("Database", "Database", "Host, port & credentials"),
    SERVER("Server / Node", "Server", "Root / admin server access"),
    SECURE_NOTE("Secure Note", "Note", "Encrypted freeform note"),
    CARD("Payment Card", "Card", "Card number, expiry & CVV"),
    IDENTITY("Identity", "Identity", "Personal ID & contact info");

    companion object {
        fun fromName(name: String): CredentialCategory =
            entries.firstOrNull { it.name == name } ?: WEBSITE
    }
}

enum class VaultThemeMode(val displayName: String, val subtitle: String) {
    FROST_GLASS("Electric Blue", "Soft white + electric blue"),
    ICE_CYAN("Sky Ice", "Pure white + sky cyan"),
    PEARL_INDIGO("Deep Azure", "Crisp white + azure blue");

    companion object {
        fun fromName(name: String): VaultThemeMode =
            entries.firstOrNull { it.name == name } ?: FROST_GLASS
    }
}

enum class SecuritySeverity {
    INFO, WARNING, CRITICAL, SUCCESS
}

data class VaultFolder(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String,
    val iconKey: String = "shield",
    val createdAt: Long = System.currentTimeMillis()
)

data class VaultEntry(
    val id: String = UUID.randomUUID().toString(),
    val vaultId: String = "personal",
    val title: String,
    val category: CredentialCategory = CredentialCategory.WEBSITE,
    val customCategory: String = "",
    val username: String = "",
    val email: String = "",
    val password: String = "",
    val url: String = "",
    val notes: String = "",
    val tags: List<String> = emptyList(),
    val totpSecret: String = "",
    val favorite: Boolean = false,
    val customFields: Map<String, String> = emptyMap(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null,
    val breachCount: Int = -1 // -1 = unchecked, 0 = clean, >0 = exposed count
) {
    val isTrashed: Boolean get() = deletedAt != null

    val displayCategoryLabel: String
        get() = customCategory.ifBlank { category.displayName }

    val hasPasswordSecret: Boolean
        get() = password.isNotBlank() && category != CredentialCategory.SECURE_NOTE &&
            category != CredentialCategory.IDENTITY

    val primarySubtitle: String
        get() = when {
            username.isNotBlank() -> username
            email.isNotBlank() -> email
            url.isNotBlank() -> url.removePrefix("https://").removePrefix("http://")
            customFields["ssid"]?.isNotBlank() == true -> "SSID: ${customFields["ssid"]}"
            customFields["cardNumber"]?.isNotBlank() == true -> {
                val digits = customFields["cardNumber"]!!.filter { it.isDigit() }
                if (digits.length >= 4) "•••• ${digits.takeLast(4)}" else "Payment Card"
            }
            customFields["host"]?.isNotBlank() == true -> customFields["host"]!!
            customCategory.isNotBlank() -> customCategory
            else -> category.defaultSubtitle
        }
}

data class SecurityEvent(
    val id: String = UUID.randomUUID().toString(),
    val action: String,
    val detail: String,
    val severity: SecuritySeverity = SecuritySeverity.INFO,
    val timestamp: Long = System.currentTimeMillis()
)

data class VaultSettings(
    val isVaultInitialized: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val fingerprintEnabled: Boolean = false,
    val faceAuthEnabled: Boolean = false,
    val pinEnabled: Boolean = false,
    val requireBiometricReveal: Boolean = true,
    val autoLockSeconds: Int = 300, // 5 minutes
    val clipboardClearSeconds: Int = 30,
    val themeMode: VaultThemeMode = VaultThemeMode.FROST_GLASS,
    val blockScreenshots: Boolean = false,
    val securityAlertsEnabled: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val language: String = "English",
    val lastAuditTimestamp: Long = 0L,
    val failedPinAttempts: Int = 0,
    val pinLockoutUntilMs: Long = 0L,
    val failedMasterAttempts: Int = 0,
    val masterLockoutUntilMs: Long = 0L,
    val lastFailedLoginMs: Long = 0L,
    val customCategories: List<String> = emptyList()
)
