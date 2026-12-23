package io.github.mucotr1923.parasiteos.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/** One honest doorway per manual system grant. Every intent degrades to
 * the app-details page instead of crashing on odd OEM builds. */
object SettingsIntents {

    private fun start(context: Context, intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun startFirst(context: Context, intents: List<Intent>): Boolean {
        for (intent in intents) {
            if (start(context, intent)) return true
        }
        return start(context, appDetails(context))
    }

    fun accessibility(context: Context) {
        startFirst(
            context,
            listOf(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        )
    }

    fun notificationListener(context: Context) {
        startFirst(
            context,
            listOf(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        )
    }

    fun overlay(context: Context) {
        val uri = Uri.parse("package:${context.packageName}")
        startFirst(
            context,
            listOf(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, uri))
        )
    }

    fun usageAccess(context: Context) {
        startFirst(
            context,
            listOf(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        )
    }

    fun notificationPolicy(context: Context) {
        startFirst(
            context,
            listOf(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        )
    }

    /** Battery-optimization exemption request, with settings fallbacks. */
    fun batteryOptimization(context: Context) {
        val uri = Uri.parse("package:${context.packageName}")
        startFirst(
            context,
            listOf(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, uri),
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            )
        )
    }

    fun appDetails(context: Context): Intent {
        val uri = Uri.parse("package:${context.packageName}")
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri)
    }

    fun openAppDetails(context: Context) {
        start(context, appDetails(context))
    }
}
