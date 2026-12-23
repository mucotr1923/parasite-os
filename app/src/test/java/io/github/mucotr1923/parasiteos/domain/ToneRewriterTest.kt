package io.github.mucotr1923.parasiteos.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ToneRewriterTest {

    private val ownPackage = "io.github.mucotr1923.parasiteos"

    private fun input(
        pkg: String = "com.instagram.android",
        category: String? = "msg",
        actions: Boolean = false,
        title: String? = "Instagram",
        text: String? = "3 new notifications"
    ) = IncomingNotification(
        packageName = pkg,
        category = category,
        hasActions = actions,
        title = title,
        text = text
    )

    private fun decide(
        notification: IncomingNotification,
        mode: NotifToneMode = NotifToneMode.COMPANION,
        categories: Set<String> = ToneRewriter.DEFAULT_REWRITE_CATEGORIES
    ): ToneDecision = ToneRewriter.decide(notification, mode, categories, ownPackage)

    @Test
    fun ownNotificationsAreNeverTouched() {
        assertEquals(
            ToneDecision.SKIP,
            decide(input(pkg = ownPackage), NotifToneMode.REWRITE)
        )
    }

    @Test
    fun offModeSkipsEverything() {
        assertEquals(ToneDecision.SKIP, decide(input(), NotifToneMode.OFF))
    }

    @Test
    fun companionModeCompanionsOrdinaryNotification() {
        assertEquals(ToneDecision.COMPANION, decide(input()))
    }

    @Test
    fun bankPackageIsSkippedInEveryMode() {
        val bank = input(pkg = "com.akbank.mobile")
        assertEquals(ToneDecision.SKIP, decide(bank, NotifToneMode.COMPANION))
        assertEquals(ToneDecision.SKIP, decide(bank, NotifToneMode.REWRITE))
    }

    @Test
    fun systemPackageIsSkipped() {
        assertEquals(
            ToneDecision.SKIP,
            decide(input(pkg = "com.android.systemui"), NotifToneMode.REWRITE)
        )
    }

    @Test
    fun sensitiveCategoriesAreSkipped() {
        for (category in ToneRewriter.EXCLUDED_CATEGORIES) {
            assertEquals(
                "category $category must be excluded",
                ToneDecision.SKIP,
                decide(input(category = category), NotifToneMode.REWRITE)
            )
        }
    }

    @Test
    fun otpLikeNotificationIsSkipped() {
        val otp = input(
            pkg = "com.google.android.gms",
            title = "Verification code",
            text = "Your code is 481516. Do not share."
        )
        assertEquals(ToneDecision.SKIP, decide(otp, NotifToneMode.REWRITE))
        assertTrue(ToneRewriter.isOtpLike(otp.title, otp.text))
    }

    @Test
    fun ordinaryDigitsAreNotOtp() {
        assertFalse(ToneRewriter.isOtpLike("Instagram", "3 new notifications"))
        assertFalse(ToneRewriter.isOtpLike("News", "Episode 12 starts at 8"))
        assertFalse(ToneRewriter.isOtpLike(null, null))
    }

    @Test
    fun actionBearingNotificationsStayCompanionInRewriteMode() {
        val withActions = input(actions = true)
        assertEquals(
            ToneDecision.COMPANION,
            decide(withActions, NotifToneMode.REWRITE)
        )
    }

    @Test
    fun rewriteOnlyForEnabledCategories() {
        assertEquals(
            ToneDecision.REWRITE,
            decide(input(category = "msg"), NotifToneMode.REWRITE)
        )
        assertEquals(
            ToneDecision.COMPANION,
            decide(input(category = "event"), NotifToneMode.REWRITE)
        )
    }

    @Test
    fun noCategoryNeverRewrites() {
        assertEquals(
            ToneDecision.COMPANION,
            decide(input(category = null), NotifToneMode.REWRITE)
        )
    }

    @Test
    fun sensitivePackageDetection() {
        assertTrue(ToneRewriter.isSensitivePackage("com.turkiye.bankasi"))
        assertTrue(ToneRewriter.isSensitivePackage("com.example.otp.authenticator"))
        assertFalse(ToneRewriter.isSensitivePackage("com.instagram.android"))
        assertFalse(ToneRewriter.isSensitivePackage("org.telegram.messenger"))
    }
}
