package io.github.mucotr1923.parasiteos.system

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import dagger.hilt.android.AndroidEntryPoint
import io.github.mucotr1923.parasiteos.data.prefs.PersonaPreferencesRepository
import io.github.mucotr1923.parasiteos.domain.IncomingNotification
import io.github.mucotr1923.parasiteos.domain.MessageCatalog
import io.github.mucotr1923.parasiteos.domain.Mood
import io.github.mucotr1923.parasiteos.domain.ToneDecision
import io.github.mucotr1923.parasiteos.domain.ToneRewriter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Notification tone layer.
 *
 * For every posted notification it makes one [ToneRewriter] decision and
 * then either leaves the notification completely alone, posts a persona
 * companion beside it, or (only in explicit rewrite mode, only for opted-in
 * categories without actions) replaces it with the toned line.
 *
 * Title/text are read transiently to run the safety checks (mainly the
 * one-time-code detector). They are never written to disk, never logged
 * and never leave the device.
 */
@AndroidEntryPoint
class ParasiteNotificationListener : NotificationListenerService() {

    @Inject
    lateinit var prefsRepository: PersonaPreferencesRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.packageName == packageName) return

        val notification: Notification = sbn.notification ?: return
        val extras = notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val bigText = extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val text = bigText
            ?: extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val hasActions = !notification.actions.isNullOrEmpty()
        val input = IncomingNotification(
            packageName = sbn.packageName,
            category = notification.category,
            hasActions = hasActions,
            title = title,
            text = text
        )
        val notificationKey = sbn.key
        val contentIntent = notification.contentIntent

        scope.launch {
            val prefs = runCatching { prefsRepository.prefs.first() }.getOrNull()
                ?: return@launch
            if (prefs.masterPaused) return@launch

            val mood = PersonaContextFactory.currentMood(this@ParasiteNotificationListener, prefs)
            if (mood == Mood.SILENT) return@launch

            val decision = ToneRewriter.decide(
                input = input,
                mode = prefs.notifMode,
                rewriteCategories = prefs.rewriteCategories,
                ownPackage = packageName
            )
            if (decision == ToneDecision.SKIP) return@launch

            val language = PersonaContextFactory.effectiveLanguage(
                this@ParasiteNotificationListener, prefs
            )
            val appName = prefs.appNicknames[sbn.packageName]
                ?: PersonaContextFactory.appLabel(
                    this@ParasiteNotificationListener, sbn.packageName
                )
            val seed = (System.currentTimeMillis() / 60000L).toInt() + sbn.id
            val line = MessageCatalog.notificationLine(
                language = language,
                mood = mood,
                intensity = prefs.intensity,
                appName = appName,
                seed = seed
            )

            val stableId = sbn.key.hashCode() and 0x7fffffff
            PersonaNotifications.postCompanion(
                context = this@ParasiteNotificationListener,
                language = language,
                notificationId = stableId,
                title = appName,
                text = line,
                contentIntent = contentIntent
            )

            if (decision == ToneDecision.REWRITE) {
                try {
                    cancelNotification(notificationKey)
                } catch (e: Exception) {
                    // The original stays visible; the rewrite still posted.
                    // Losing the original silently would be worse.
                }
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
