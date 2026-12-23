package com.aj.ultron.ai

/**
 * Enforces strict security boundaries for AccessibilityService screen reading and actions.
 * Blocks banking, payment, UPI, wallet, authenticator, and password-manager apps,
 * and rejects entering sensitive values like passwords, PINs, CVVs, or card numbers.
 */
object SensitiveAppGuard {

    private val blockedPackageFragments = listOf(
        // Payments, UPI & Wallets
        "paytm", "phonepe", "gpay", "tez", "paisa", "bhim", "cred", "mobikwik",
        "freecharge", "amazonpay", "paypal", "stripe", "cashapp", "venmo",
        "wallet", "razorpay", "bharatpe", "upi",
        // Banking
        "bank", "sbi", "hdfc", "icici", "axis", "kotak", "pnb", "bob", "canara",
        "yono", "imobile", "payzapp", "netbanking", "chase", "citibank", "hsbc",
        "barclays", "wellsfargo", "revolut", "monzo", "nubank", "finance",
        // Authenticators & 2FA
        "authenticator", "authy", "totp", "otp", "duo.mobile", "microsoft.azureauthenticator",
        "google.android.apps.authenticator2",
        // Password Managers & Vaults
        "1password", "bitwarden", "lastpass", "dashlane", "keepass", "enpass",
        "nordpass", "keychain", "credential", "password", "vault", "lockbox",
        // Crypto Wallets
        "metamask", "trust.wallet", "coinbase", "binance", "exodus", "phantom"
    )

    private val blockedExplicitPackages = setOf(
        "com.google.android.apps.walletnfcrel",
        "com.google.android.apps.nbu.paisa.user",
        "com.phonepe.app",
        "net.one97.paytm",
        "in.org.npci.upiapp",
        "com.dreamplug.androidapp",
        "com.sbi.lotusintouch",
        "com.csam.icici.bank.imobile",
        "com.snapwork.hdfc",
        "com.axis.mobile",
        "com.msf.kbank.mobile",
        "com.google.android.apps.authenticator2",
        "com.azure.authenticator",
        "com.authy.authy",
        "com.x8bit.bitwarden",
        "com.agilebits.onepassword",
        "com.lastpass.lpandroid"
    )

    private val sensitiveFieldKeywords = listOf(
        "password", "passcode", "pin", "cvv", "cvc", "card number",
        "credit card", "debit card", "otp", "mpin", "upi pin",
        "aadhaar", "aadhar", "ssn", "social security", "pan number",
        "private key", "seed phrase", "recovery phrase", "secret"
    )

    private val cardNumberRegex = Regex("\\b(?:\\d[ -]*?){13,19}\\b")
    private val likelyPinCvvRegex = Regex("^\\d{3,6}$")

    fun isBlockedPackage(packageName: String?): Boolean {
        if (packageName.isNullOrBlank()) return false
        val normalized = packageName.lowercase()
        if (normalized in blockedExplicitPackages) return true
        return blockedPackageFragments.any { normalized.contains(it) }
    }

    fun isSensitiveFieldLabel(label: String?): Boolean {
        if (label.isNullOrBlank()) return false
        val normalized = label.lowercase()
        return sensitiveFieldKeywords.any { normalized.contains(it) }
    }

    fun isSensitiveTextValue(value: String?, targetLabel: String? = null): Boolean {
        if (value.isNullOrBlank()) return false
        val cleaned = value.trim()
        if (cardNumberRegex.containsMatchIn(cleaned)) return true
        if (isSensitiveFieldLabel(targetLabel) && cleaned.isNotEmpty()) return true
        if (likelyPinCvvRegex.matches(cleaned) && isSensitiveFieldLabel(targetLabel)) return true
        return false
    }
}
