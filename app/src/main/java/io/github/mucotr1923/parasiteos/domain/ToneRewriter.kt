package io.github.mucotr1923.parasiteos.domain

/**
 * Notification tone decisions. Pure Kotlin so the safety filtering is
 * fully unit-tested without Android.
 *
 * Safety model, in order:
 * 1. Our own notifications are never touched.
 * 2. Sensitive packages, sensitive categories and one-time-code style
 *    notifications are never rewritten and never summarized: no companion
 *    notification either. Banking, security, health and system alerts
 *    pass through untouched, always.
 * 3. Notifications carrying action buttons (reply, archive, call back...)
 *    are never rewritten, even in rewrite mode: companion only. Rewriting
 *    them would break the actions the user relies on.
 * 4. Rewrite mode only rewrites categories the user explicitly enabled.
 *    Everything else stays in companion mode.
 * 5. A notification without a category can never be rewritten.
 *
 * The listener reads title/text transiently to run these checks (mostly to
 * detect one-time codes). Nothing about the text is stored or logged.
 */

enum class NotifToneMode {
    OFF,
    COMPANION,
    REWRITE
}

enum class ToneDecision {
    SKIP,
    COMPANION,
    REWRITE
}

data class IncomingNotification(
    val packageName: String,
    val category: String?,
    val hasActions: Boolean,
    val title: String?,
    val text: String?
)

object ToneRewriter {

    /**
     * Notification categories that are always excluded from tone work.
     * These are the platform category strings (Notification.CATEGORY_*).
     */
    val EXCLUDED_CATEGORIES: Set<String> = setOf(
        "alarm",
        "call",
        "error",
        "system",
        "navigation",
        "location_sharing"
    )

    /** Categories the user may opt into rewriting (defaults in settings). */
    val DEFAULT_REWRITE_CATEGORIES: Set<String> = setOf(
        "msg",
        "social",
        "promo",
        "email"
    )

    private val SENSITIVE_PACKAGE_MARKERS: List<String> = listOf(
        "bank",
        "2fa",
        "otp",
        "authenticator",
        "crypto",
        "broker",
        "exchange",
        "wallet",
        "insurance",
        "hospital",
        "clinic",
        "health",
        "gov."
    )

    private val ALWAYS_SENSITIVE_PACKAGES: Set<String> = setOf(
        "android",
        "com.android.systemui"
    )

    private val OTP_KEYWORD_REGEX = Regex(
        "(?i)(verification|verify|code|otp|pin|doğrulama|dogrulama|kod|onay kodu|güvenlik kodu)"
    )
    private val STANDALONE_CODE_REGEX = Regex("\\b\\d{4,8}\\b")

    /** True when the package name looks like a bank / security / health app. */
    fun isSensitivePackage(packageName: String): Boolean {
        val pkg = packageName.lowercase()
        if (pkg in ALWAYS_SENSITIVE_PACKAGES) return true
        return SENSITIVE_PACKAGE_MARKERS.any { marker -> pkg.contains(marker) }
    }

    /**
     * One-time-code detector. Conservative on purpose: a title mentioning a
     * code/verification together with a 4-8 digit number in title or text
     * is treated as sensitive and left completely alone.
     */
    fun isOtpLike(title: String?, text: String?): Boolean {
        val combinedTitle = title.orEmpty()
        val combinedText = text.orEmpty()
        if (!OTP_KEYWORD_REGEX.containsMatchIn(combinedTitle)) return false
        return STANDALONE_CODE_REGEX.containsMatchIn(combinedTitle) ||
            STANDALONE_CODE_REGEX.containsMatchIn(combinedText)
    }

    fun isSensitive(input: IncomingNotification): Boolean {
        if (isSensitivePackage(input.packageName)) return true
        val category = input.category
        if (category != null) {
            if (category in EXCLUDED_CATEGORIES) return true
        }
        if (isOtpLike(input.title, input.text)) return true
        return false
    }

    fun decide(
        input: IncomingNotification,
        mode: NotifToneMode,
        rewriteCategories: Set<String>,
        ownPackage: String
    ): ToneDecision {
        if (input.packageName == ownPackage) return ToneDecision.SKIP
        if (mode == NotifToneMode.OFF) return ToneDecision.SKIP
        if (isSensitive(input)) return ToneDecision.SKIP
        if (input.hasActions) return ToneDecision.COMPANION

        return when (mode) {
            NotifToneMode.OFF -> ToneDecision.SKIP
            NotifToneMode.COMPANION -> ToneDecision.COMPANION
            NotifToneMode.REWRITE -> {
                val category = input.category
                if (category == null) {
                    ToneDecision.COMPANION
                } else if (category in rewriteCategories) {
                    ToneDecision.REWRITE
                } else {
                    ToneDecision.COMPANION
                }
            }
        }
    }
}
