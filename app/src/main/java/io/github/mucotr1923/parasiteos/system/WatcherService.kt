package io.github.mucotr1923.parasiteos.system

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import androidx.core.content.ContextCompat
import dagger.hilt.android.AndroidEntryPoint
import io.github.mucotr1923.parasiteos.data.UsageShadowRepository
import io.github.mucotr1923.parasiteos.data.prefs.PersonaPreferencesRepository
import io.github.mucotr1923.parasiteos.domain.BatteryDrama
import io.github.mucotr1923.parasiteos.domain.BatteryStage
import io.github.mucotr1923.parasiteos.domain.MessageCatalog
import io.github.mucotr1923.parasiteos.domain.Mood
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Foreground watcher: battery drama, volume reactions and the screen /
 * lock aggregates behind Usage Shadow and the lock-screen line.
 *
 * It never touches the system volume panel and never replaces the secure
 * lock screen. Volume changes are observed and answered with a short
 * bubble or a persona notification; the lock line rides on a lockable
 * notification plus the showWhenLocked row activity.
 */
@AndroidEntryPoint
class WatcherService : Service() {

    @Inject
    lateinit var usageRepository: UsageShadowRepository

    @Inject
    lateinit var prefsRepository: PersonaPreferencesRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var lastMusicVolume: Int = -1
    private var lastVolumeReactionAt: Long = 0L
    private var receiversRegistered: Boolean = false

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_BATTERY_CHANGED -> handleBatteryChanged()
                Intent.ACTION_POWER_CONNECTED -> handlePowerConnected()
                Intent.ACTION_POWER_DISCONNECTED -> handleBatteryChanged()
                Intent.ACTION_SCREEN_ON -> handleScreenOn()
                Intent.ACTION_SCREEN_OFF -> handleScreenOff()
                Intent.ACTION_USER_PRESENT -> handleUserPresent()
            }
        }
    }

    private val volumeObserver = object : ContentObserver(mainHandler) {
        override fun onChange(selfChange: Boolean) {
            handleVolumeChanged()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        running = true

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        registerReceiver(systemReceiver, filter)
        receiversRegistered = true

        try {
            val musicUri = Settings.System.getUriFor("volume_music")
            if (musicUri != null) {
                contentResolver.registerContentObserver(musicUri, false, volumeObserver)
            }
        } catch (e: Exception) {
            // Some OEM builds restrict this URI; battery and screen
            // watching still work without volume reactions.
        }

        lastMusicVolume = currentMusicVolume()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        scope.launch {
            val prefs = runCatching { prefsRepository.prefs.first() }.getOrNull()
            val language = prefs?.let {
                PersonaContextFactory.effectiveLanguage(this@WatcherService, it)
            } ?: io.github.mucotr1923.parasiteos.domain.PersonaLanguage.TR
            val notification = PersonaNotifications.watcherNotification(
                this@WatcherService, language
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    PersonaNotifications.ID_WATCHER,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(PersonaNotifications.ID_WATCHER, notification)
            }
            handleBatteryChanged(forceRefreshLock = true)
        }
        return START_STICKY
    }

    override fun onDestroy() {
        if (receiversRegistered) {
            try {
                unregisterReceiver(systemReceiver)
            } catch (e: Exception) {
                // Already unregistered.
            }
            receiversRegistered = false
        }
        try {
            contentResolver.unregisterContentObserver(volumeObserver)
        } catch (e: Exception) {
            // Already unregistered.
        }
        OverlayBubbleController.hide()
        running = false
        scope.cancel()
        super.onDestroy()
    }

    // ------------------------------------------------------------------
    // Battery drama
    // ------------------------------------------------------------------

    private fun handleBatteryChanged(forceRefreshLock: Boolean = false) {
        scope.launch {
            val prefs = runCatching { prefsRepository.prefs.first() }.getOrNull()
                ?: return@launch
            if (prefs.masterPaused) return@launch

            val snapshot = PersonaContextFactory.readBattery(this@WatcherService)
            val stage = BatteryDrama.stage(
                snapshot.percent, snapshot.isCharging, prefs.thresholds
            )
            val language = PersonaContextFactory.effectiveLanguage(
                this@WatcherService, prefs
            )

            if (stage == BatteryStage.NONE) {
                if (prefs.batteryStageSpoken != BatteryStage.NONE) {
                    prefsRepository.setBatterySpoken(BatteryStage.NONE, 0L)
                }
                PersonaNotifications.cancel(
                    this@WatcherService, PersonaNotifications.ID_BATTERY
                )
                if (forceRefreshLock) {
                    refreshLockLine(prefs)
                }
                return@launch
            }

            val percent = snapshot.percent ?: return@launch
            val now = System.currentTimeMillis()
            val cooldownMs = 30L * 60L * 1000L
            val sameStageRecently =
                prefs.batteryStageSpoken == stage &&
                    now - prefs.batterySpokenAt < cooldownMs
            val escalated = stage.isEscalationOver(prefs.batteryStageSpoken)

            if (sameStageRecently) {
                if (!escalated) return@launch
            }

            val line = MessageCatalog.batteryLine(
                language = language,
                stage = stage,
                intensity = prefs.intensity,
                batteryPercent = percent,
                seed = (now / 60000L).toInt()
            )
            PersonaNotifications.postBattery(this@WatcherService, language, line)
            prefsRepository.setBatterySpoken(stage, now)
            refreshLockLine(prefs)
        }
    }

    private fun handlePowerConnected() {
        scope.launch {
            val prefs = runCatching { prefsRepository.prefs.first() }.getOrNull()
                ?: return@launch
            prefsRepository.setBatterySpoken(BatteryStage.NONE, 0L)
            PersonaNotifications.cancel(
                this@WatcherService, PersonaNotifications.ID_BATTERY
            )
            if (!prefs.masterPaused) {
                refreshLockLine(prefs)
            }
        }
    }

    // ------------------------------------------------------------------
    // Screen / unlock aggregates and lock line
    // ------------------------------------------------------------------

    private fun handleScreenOn() {
        val now = System.currentTimeMillis()
        scope.launch {
            val prefs = runCatching { prefsRepository.prefs.first() }.getOrNull()
                ?: return@launch
            prefsRepository.setLastScreenOnAt(now)
            if (prefs.masterPaused) return@launch
            usageRepository.recordWake(now)
            refreshLockLine(prefs)
            maybeShowLockActivity(prefs)
        }
    }

    private fun handleScreenOff() {
        val now = System.currentTimeMillis()
        scope.launch {
            val prefs = runCatching { prefsRepository.prefs.first() }.getOrNull()
                ?: return@launch
            val lastOn = prefs.lastScreenOnAt
            if (lastOn > 0L) {
                if (!prefs.masterPaused) {
                    usageRepository.recordScreenInterval(lastOn, now)
                }
                prefsRepository.setLastScreenOnAt(0L)
            }
        }
    }

    private fun handleUserPresent() {
        val now = System.currentTimeMillis()
        scope.launch {
            val prefs = runCatching { prefsRepository.prefs.first() }.getOrNull()
                ?: return@launch
            if (prefs.masterPaused) return@launch
            usageRepository.recordUnlock(now)
            refreshLockLine(prefs)
        }
    }

    private suspend fun refreshLockLine(
        prefs: io.github.mucotr1923.parasiteos.data.prefs.PersonaPrefs
    ) {
        if (!prefs.lockPersonaEnabled) return
        val language = PersonaContextFactory.effectiveLanguage(this, prefs)
        val line = LockLineBuilder.build(this, prefs, usageRepository)
        PersonaNotifications.postLockLine(this, language, line)
    }

    private suspend fun maybeShowLockActivity(
        prefs: io.github.mucotr1923.parasiteos.data.prefs.PersonaPrefs
    ) {
        if (!prefs.lockPersonaEnabled) return
        val mood = PersonaContextFactory.currentMood(this, prefs)
        val shouldShow = mood == Mood.NIGHT || mood == Mood.LOW_BATTERY ||
            mood == Mood.MORNING
        if (!shouldShow) return

        val line = LockLineBuilder.build(this, prefs, usageRepository)
        val intent = Intent(this, LockPersonaActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            addFlags(Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS)
            putExtra(LockPersonaActivity.EXTRA_LINE, line)
        }
        try {
            startActivity(intent)
        } catch (e: Exception) {
            // Background activity starts are restricted on many builds;
            // the lockable notification already carries the same line.
        }
    }

    // ------------------------------------------------------------------
    // Volume reaction
    // ------------------------------------------------------------------

    private fun currentMusicVolume(): Int {
        return try {
            val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        } catch (e: Exception) {
            -1
        }
    }

    private fun handleVolumeChanged() {
        val current = currentMusicVolume()
        if (current < 0) return
        val previous = lastMusicVolume
        lastMusicVolume = current
        if (previous < 0) return
        if (current == previous) return

        val now = System.currentTimeMillis()
        if (now - lastVolumeReactionAt < 5000L) return
        lastVolumeReactionAt = now

        val increased = current > previous
        scope.launch {
            val prefs = runCatching { prefsRepository.prefs.first() }.getOrNull()
                ?: return@launch
            if (prefs.masterPaused) return@launch
            if (!prefs.volumeReactionEnabled) return@launch
            val mood = PersonaContextFactory.currentMood(this@WatcherService, prefs)
            if (mood == Mood.SILENT) return@launch

            val language = PersonaContextFactory.effectiveLanguage(
                this@WatcherService, prefs
            )
            val line = MessageCatalog.volumeLine(
                language = language,
                increased = increased,
                intensity = prefs.intensity,
                seed = (now / 1000L).toInt()
            )

            var shownAsBubble = false
            if (prefs.overlayBubbleEnabled) {
                shownAsBubble = OverlayBubbleController.show(this@WatcherService, line)
            }
            if (!shownAsBubble) {
                PersonaNotifications.postVolume(this@WatcherService, language, line)
            }
        }
    }

    companion object {
        @Volatile
        var running: Boolean = false
            private set

        fun start(context: Context) {
            val intent = Intent(context, WatcherService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, WatcherService::class.java))
            OverlayBubbleController.hide()
        }
    }
}
