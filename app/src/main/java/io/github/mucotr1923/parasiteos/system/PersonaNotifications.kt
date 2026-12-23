package io.github.mucotr1923.parasiteos.system

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationCompat
import io.github.mucotr1923.parasiteos.R
import io.github.mucotr1923.parasiteos.domain.MessageCatalog
import io.github.mucotr1923.parasiteos.domain.PersonaLanguage

/**
 * Every notification ParasiteOS posts. Channels are (re)created with the
 * current language so names follow the in-app language setting.
 */
object PersonaNotifications {

    const val CHANNEL_COMPANION = "persona_companion"
    const val CHANNEL_BATTERY = "persona_battery"
    const val CHANNEL_LOCK = "persona_lock"
    const val CHANNEL_WEEKLY = "persona_weekly"
    const val CHANNEL_WATCHER = "persona_watcher"

    const val ID_WATCHER = 1000
    const val ID_BATTERY = 1001
    const val ID_LOCK = 1002
    const val ID_WEEKLY = 1003
    const val ID_VOLUME = 1004

    fun ensureChannels(context: Context, language: PersonaLanguage) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager

        fun channel(id: String, importance: Int, lockscreen: Int) {
            val existing = manager.getNotificationChannel(id)
            val name = MessageCatalog.channelName(language, channelKey(id))
            if (existing == null) {
                manager.createNotificationChannel(
                    NotificationChannel(id, name, importance).apply {
                        lockscreenVisibility = lockscreen
                    }
                )
            } else if (existing.name?.toString() != name) {
                existing.name = name
                manager.createNotificationChannel(existing)
            }
        }

        channel(
            CHANNEL_COMPANION,
            NotificationManager.IMPORTANCE_DEFAULT,
            Notification.VISIBILITY_PRIVATE
        )
        channel(
            CHANNEL_BATTERY,
            NotificationManager.IMPORTANCE_HIGH,
            Notification.VISIBILITY_PUBLIC
        )
        channel(
            CHANNEL_LOCK,
            NotificationManager.IMPORTANCE_LOW,
            Notification.VISIBILITY_PUBLIC
        )
        channel(
            CHANNEL_WEEKLY,
            NotificationManager.IMPORTANCE_DEFAULT,
            Notification.VISIBILITY_PRIVATE
        )
        channel(
            CHANNEL_WATCHER,
            NotificationManager.IMPORTANCE_MIN,
            Notification.VISIBILITY_SECRET
        )
    }

    private fun channelKey(channelId: String): String = when (channelId) {
        CHANNEL_COMPANION -> "companion"
        CHANNEL_BATTERY -> "battery"
        CHANNEL_LOCK -> "lock"
        CHANNEL_WEEKLY -> "weekly"
        CHANNEL_WATCHER -> "watcher"
        else -> "other"
    }

    private fun baseBuilder(context: Context, channelId: String): NotificationCompat.Builder =
        NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_parasite)
            .setAutoCancel(true)

    fun postCompanion(
        context: Context,
        language: PersonaLanguage,
        notificationId: Int,
        title: String,
        text: String,
        contentIntent: PendingIntent?
    ) {
        ensureChannels(context, language)
        val notification = baseBuilder(context, CHANNEL_COMPANION)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(contentIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager
        manager.notify(notificationId, notification)
    }

    fun postBattery(context: Context, language: PersonaLanguage, text: String) {
        ensureChannels(context, language)
        val title = MessageCatalog.channelName(language, "battery")
        val notification = baseBuilder(context, CHANNEL_BATTERY)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager
        manager.notify(ID_BATTERY, notification)
    }

    /** The lockable persona line: visible on the secure lock screen. */
    fun postLockLine(context: Context, language: PersonaLanguage, line: String) {
        ensureChannels(context, language)
        val notification = baseBuilder(context, CHANNEL_LOCK)
            .setContentTitle("ParasiteOS")
            .setContentText(line)
            .setStyle(NotificationCompat.BigTextStyle().bigText(line))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(Notification.CATEGORY_STATUS)
            .setOngoing(true)
            .setAutoCancel(false)
            .build()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager
        manager.notify(ID_LOCK, notification)
    }

    fun postVolume(context: Context, language: PersonaLanguage, line: String) {
        ensureChannels(context, language)
        val notification = baseBuilder(context, CHANNEL_COMPANION)
            .setContentTitle("ParasiteOS")
            .setContentText(line)
            .setStyle(NotificationCompat.BigTextStyle().bigText(line))
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager
        manager.notify(ID_VOLUME, notification)
    }

    fun postWeekly(context: Context, language: PersonaLanguage, title: String, text: String) {
        ensureChannels(context, language)
        val notification = baseBuilder(context, CHANNEL_WEEKLY)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager
        manager.notify(ID_WEEKLY, notification)
    }

    /** Minimal ongoing notification required by the watcher foreground service. */
    fun watcherNotification(context: Context, language: PersonaLanguage): Notification {
        ensureChannels(context, language)
        val title = MessageCatalog.channelName(language, "watcher")
        return baseBuilder(context, CHANNEL_WATCHER)
            .setContentTitle(title)
            .setContentText("ParasiteOS")
            .setOngoing(true)
            .setAutoCancel(false)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .build()
    }

    fun cancel(context: Context, notificationId: Int) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager
        manager.cancel(notificationId)
    }

    /** Removes every persona notification except the foreground-service one. */
    fun cancelAllPersona(context: Context, companionIds: Collection<Int> = emptyList()) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager
        manager.cancel(ID_BATTERY)
        manager.cancel(ID_LOCK)
        manager.cancel(ID_WEEKLY)
        manager.cancel(ID_VOLUME)
        for (id in companionIds) {
            manager.cancel(id)
        }
    }
}
