package io.github.mucotr1923.parasiteos.ui

import android.app.NotificationManager
import android.app.usage.UsageStatsManager
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.mucotr1923.parasiteos.data.UsageShadowRepository
import io.github.mucotr1923.parasiteos.data.db.DailySummaryEntity
import io.github.mucotr1923.parasiteos.data.prefs.PersonaPreferencesRepository
import io.github.mucotr1923.parasiteos.data.prefs.PersonaPrefs
import io.github.mucotr1923.parasiteos.domain.BatteryThresholds
import io.github.mucotr1923.parasiteos.domain.Intensity
import io.github.mucotr1923.parasiteos.domain.NotifToneMode
import io.github.mucotr1923.parasiteos.domain.PersonaLanguage
import io.github.mucotr1923.parasiteos.domain.UsageAggregator
import io.github.mucotr1923.parasiteos.domain.WeeklyReport
import io.github.mucotr1923.parasiteos.system.OverlayBubbleController
import io.github.mucotr1923.parasiteos.system.ParasiteAccessibilityService
import io.github.mucotr1923.parasiteos.system.ParasiteNotificationListener
import io.github.mucotr1923.parasiteos.system.PersonaContextFactory
import io.github.mucotr1923.parasiteos.system.PersonaNotifications
import io.github.mucotr1923.parasiteos.system.PermissionChecks
import io.github.mucotr1923.parasiteos.system.WatcherService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject

data class PermissionStatus(
    val accessibility: Boolean = false,
    val notificationListener: Boolean = false,
    val overlay: Boolean = false,
    val usageAccess: Boolean = false,
    val batteryExempt: Boolean = false,
    val dndAccess: Boolean = false
)

data class SystemAppUsage(
    val packageName: String,
    val label: String,
    val foregroundMs: Long
)

@HiltViewModel
class ParasiteViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val prefsRepo: PersonaPreferencesRepository,
    private val usageRepo: UsageShadowRepository
) : ViewModel() {

    val prefs: StateFlow<PersonaPrefs> = prefsRepo.prefs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PersonaPrefs()
    )

    val today: StateFlow<DailySummaryEntity?> = usageRepo.observeToday().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    private val _permissions = MutableStateFlow(readPermissions(appContext))
    val permissions: StateFlow<PermissionStatus> = _permissions.asStateFlow()

    private val _watcherRunning = MutableStateFlow(WatcherService.running)
    val watcherRunning: StateFlow<Boolean> = _watcherRunning.asStateFlow()

    private val _report = MutableStateFlow<WeeklyReport?>(null)
    val report: StateFlow<WeeklyReport?> = _report.asStateFlow()

    private val _reportLoaded = MutableStateFlow(false)
    val reportLoaded: StateFlow<Boolean> = _reportLoaded.asStateFlow()

    private val _systemTop = MutableStateFlow<List<SystemAppUsage>>(emptyList())
    val systemTop: StateFlow<List<SystemAppUsage>> = _systemTop.asStateFlow()

    fun refreshPermissions() {
        _permissions.value = readPermissions(appContext)
        _watcherRunning.value = WatcherService.running
    }

    /** Called when the UI comes to the foreground: live grant states plus a
     * watcher that may have been killed by the battery manager. */
    fun handleResume() {
        refreshPermissions()
        viewModelScope.launch {
            val current = runCatching { prefsRepo.prefs.first() }.getOrNull() ?: return@launch
            if (!current.masterPaused) {
                PersonaNotifications.ensureChannels(
                    appContext,
                    PersonaContextFactory.effectiveLanguage(appContext, current)
                )
                if (!WatcherService.running) {
                    runCatching { WatcherService.start(appContext) }
                }
            }
            _watcherRunning.value = WatcherService.running
        }
    }

    fun setPaused(paused: Boolean) {
        viewModelScope.launch {
            prefsRepo.setMasterPaused(paused)
            if (paused) {
                WatcherService.stop(appContext)
                PersonaNotifications.cancelAllPersona(appContext)
                OverlayBubbleController.hide()
            } else {
                val current = runCatching { prefsRepo.prefs.first() }.getOrNull()
                if (current != null) {
                    PersonaNotifications.ensureChannels(
                        appContext,
                        PersonaContextFactory.effectiveLanguage(appContext, current)
                    )
                }
                runCatching { WatcherService.start(appContext) }
            }
            refreshPermissions()
        }
    }

    fun setIntensity(intensity: Intensity) {
        viewModelScope.launch { prefsRepo.setIntensity(intensity) }
    }

    fun setLanguage(language: PersonaLanguage, onDone: () -> Unit) {
        viewModelScope.launch {
            prefsRepo.setLanguage(language)
            withContext(Dispatchers.Main) { onDone() }
        }
    }

    fun setNotifMode(mode: NotifToneMode) {
        viewModelScope.launch { prefsRepo.setNotifMode(mode) }
    }

    fun setRewriteCategory(category: String, enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setRewriteCategory(category, enabled) }
    }

    fun setBatteryThresholds(thresholds: BatteryThresholds) {
        viewModelScope.launch { prefsRepo.setBatteryThresholds(thresholds) }
    }

    fun setVolumeReactionEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setVolumeReactionEnabled(enabled) }
    }

    fun setLockPersonaEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setLockPersonaEnabled(enabled) }
    }

    fun setOverlayBubbleEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setOverlayBubbleEnabled(enabled) }
    }

    fun setRetentionDays(days: Int) {
        viewModelScope.launch { prefsRepo.setRetentionDays(days) }
    }

    fun setNickname(packageName: String, nickname: String) {
        viewModelScope.launch { prefsRepo.setNickname(packageName, nickname) }
    }

    fun removeNickname(packageName: String) {
        viewModelScope.launch { prefsRepo.removeNickname(packageName) }
    }

    fun clearAllData() {
        viewModelScope.launch {
            usageRepo.clearAllData()
            prefsRepo.clearAllPreferences()
            WatcherService.stop(appContext)
            PersonaNotifications.cancelAllPersona(appContext)
            OverlayBubbleController.hide()
            _report.value = null
            _reportLoaded.value = false
            _systemTop.value = emptyList()
            refreshPermissions()
        }
    }

    fun loadReport() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val current = prefsRepo.prefs.first()
                usageRepo.purgeExpired(current.retentionDays)
                val days = usageRepo.recentDays(7)
                val weekly = UsageAggregator.weeklyReport(
                    days = days,
                    endEpochDay = LocalDate.now().toEpochDay(),
                    windowDays = 7
                )
                _report.value = weekly
                _systemTop.value = if (PermissionChecks.hasUsageAccess(appContext)) {
                    querySystemUsage(appContext)
                } else {
                    emptyList()
                }
            } catch (e: Exception) {
                if (_report.value == null) {
                    _report.value = UsageAggregator.weeklyReport(
                        days = emptyList(),
                        endEpochDay = LocalDate.now().toEpochDay(),
                        windowDays = 7
                    )
                }
            } finally {
                _reportLoaded.value = true
            }
        }
    }
}

private fun readPermissions(context: Context): PermissionStatus {
    val batteryExempt = runCatching {
        PermissionChecks.isIgnoringBatteryOptimizations(context)
    }.getOrDefault(false)
    val dndAccess = runCatching {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager
        manager.isNotificationPolicyAccessGranted
    }.getOrDefault(false)
    return PermissionStatus(
        accessibility = PermissionChecks.isAccessibilityEnabled(
            context,
            ParasiteAccessibilityService::class.java
        ),
        notificationListener = PermissionChecks.isNotificationListenerEnabled(
            context,
            ParasiteNotificationListener::class.java
        ),
        overlay = PermissionChecks.canDrawOverlays(context),
        usageAccess = PermissionChecks.hasUsageAccess(context),
        batteryExempt = batteryExempt,
        dndAccess = dndAccess
    )
}

private fun querySystemUsage(context: Context): List<SystemAppUsage> {
    return try {
        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE)
            as? UsageStatsManager ?: return emptyList()
        val end = System.currentTimeMillis()
        val start = end - 7L * 24L * 60L * 60L * 1000L
        val stats = manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
            ?: return emptyList()
        val totals = mutableMapOf<String, Long>()
        for (stat in stats) {
            val foreground = stat.totalTimeInForeground
            if (foreground > 0L) {
                totals[stat.packageName] = (totals[stat.packageName] ?: 0L) + foreground
            }
        }
        totals.entries
            .map { entry ->
                SystemAppUsage(
                    packageName = entry.key,
                    label = PersonaContextFactory.appLabel(context, entry.key),
                    foregroundMs = entry.value
                )
            }
            .sortedByDescending { it.foregroundMs }
            .take(5)
    } catch (e: Exception) {
        emptyList()
    }
}
