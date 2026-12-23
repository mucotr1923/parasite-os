package io.github.mucotr1923.parasiteos.system

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import io.github.mucotr1923.parasiteos.data.UsageShadowRepository
import io.github.mucotr1923.parasiteos.data.prefs.PersonaPrefs
import io.github.mucotr1923.parasiteos.domain.MessageCatalog
import io.github.mucotr1923.parasiteos.domain.Mood
import io.github.mucotr1923.parasiteos.domain.PersonaContext
import io.github.mucotr1923.parasiteos.domain.PersonaLanguage
import io.github.mucotr1923.parasiteos.domain.PersonalityEngine
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Live grant checks for every special access ParasiteOS can use. */
object PermissionChecks {

    fun isAccessibilityEnabled(context: Context, service: Class<*>): Boolean {
        val expected = ComponentName(context, service).flattenToString()
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
    }

    fun isNotificationListenerEnabled(context: Context, service: Class<*>): Boolean {
        val expected = ComponentName(context, service).flattenToString()
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
    }

    fun canDrawOverlays(context: Context): Boolean =
        Settings.canDrawOverlays(context)

    fun hasUsageAccess(context: Context): Boolean {
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE)
                as android.app.AppOpsManager
            val mode = appOps.checkOpNoThrow(
                android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
            mode == android.app.AppOpsManager.MODE_ALLOWED
        } catch (e: Exception) {
            false
        }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE)
            as PowerManager
        return powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun areNotificationsEnabled(context: Context): Boolean {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager
        return manager.areNotificationsEnabled()
    }

    /**
     * Do-Not-Disturb state. Reading the interruption filter needs the
     * notification-policy access grant; without it we report false
     * (unknown) instead of guessing.
     */
    fun isDndActive(context: Context): Boolean {
        return try {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE)
                as NotificationManager
            if (!manager.isNotificationPolicyAccessGranted) {
                false
            } else {
                val filter = manager.currentInterruptionFilter
                filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
                    filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
            }
        } catch (e: SecurityException) {
            false
        } catch (e: Exception) {
            false
        }
    }
}

/** Reads device state and turns it into a pure [PersonaContext]. */
object PersonaContextFactory {

    data class BatterySnapshot(val percent: Int?, val isCharging: Boolean)

    fun readBattery(context: Context): BatterySnapshot {
        val sticky = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        ) ?: return BatterySnapshot(null, false)
        val level = sticky.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = sticky.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val status = sticky.getIntExtra(
            BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN
        )
        val percent = if (level >= 0 && scale > 0) {
            (level * 100) / scale
        } else {
            null
        }
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        return BatterySnapshot(percent, charging)
    }

    fun currentContext(context: Context, prefs: PersonaPrefs): PersonaContext {
        val battery = readBattery(context)
        return PersonaContext(
            hourOfDay = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
            batteryPercent = battery.percent,
            isCharging = battery.isCharging,
            dndActive = PermissionChecks.isDndActive(context),
            paused = prefs.masterPaused
        )
    }

    fun currentMood(context: Context, prefs: PersonaPrefs): Mood =
        PersonalityEngine.resolve(currentContext(context, prefs), prefs.thresholds)

    fun effectiveLanguage(context: Context, prefs: PersonaPrefs): PersonaLanguage {
        val deviceTurkish = Locale.getDefault().language == "tr"
        return MessageCatalog.resolveLanguage(prefs.language, deviceTurkish)
    }

    fun appLabel(context: Context, packageName: String): String {
        return try {
            val info = context.packageManager.getApplicationInfo(packageName, 0)
            context.packageManager.getApplicationLabel(info).toString()
                .ifBlank { packageName }
        } catch (e: PackageManager.NameNotFoundException) {
            packageName
        } catch (e: Exception) {
            packageName
        }
    }

    fun formatTimeOfDay(epochMs: Long): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(epochMs)


}

/** Builds the measured lock-screen line from real local aggregates only. */
object LockLineBuilder {

    suspend fun build(
        context: Context,
        prefs: PersonaPrefs,
        repository: UsageShadowRepository
    ): String {
        val language = PersonaContextFactory.effectiveLanguage(context, prefs)
        val mood = PersonaContextFactory.currentMood(context, prefs)
        val battery = PersonaContextFactory.readBattery(context)
        val calendar = Calendar.getInstance()
        val seed = calendar.get(Calendar.DAY_OF_YEAR) * 1440 +
            calendar.get(Calendar.HOUR_OF_DAY) * 60 +
            calendar.get(Calendar.MINUTE)

        val unlocks = repository.todayUnlocks()
        val nightMinutes = repository.todayNightMinutes()
        val lastActive = repository.lastActiveAt()
        val lastActiveLabel = lastActive?.let {
            PersonaContextFactory.formatTimeOfDay(it)
        }

        return MessageCatalog.lockLine(
            language = language,
            mood = mood,
            intensity = prefs.intensity,
            batteryPercent = battery.percent,
            isCharging = battery.isCharging,
            unlocksToday = unlocks.takeIf { it > 0 },
            lastActiveLabel = lastActiveLabel,
            nightMinutesToday = nightMinutes.takeIf { it > 0 },
            seed = seed
        )
    }
}
