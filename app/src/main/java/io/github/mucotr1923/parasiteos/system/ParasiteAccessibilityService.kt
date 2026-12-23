package io.github.mucotr1923.parasiteos.system

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import dagger.hilt.android.AndroidEntryPoint
import io.github.mucotr1923.parasiteos.data.UsageShadowRepository
import io.github.mucotr1923.parasiteos.data.prefs.PersonaPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Aggregate-only accessibility observer.
 *
 * It listens to window-state changes and records exactly two things per
 * switch: how long each package stayed in the foreground and that it
 * launched. The service config keeps canRetrieveWindowContent=false, so
 * this service cannot read screen content even by accident. There is no
 * keystroke logging and no text harvesting of any kind.
 */
@AndroidEntryPoint
class ParasiteAccessibilityService : AccessibilityService() {

    @Inject
    lateinit var usageRepository: UsageShadowRepository

    @Inject
    lateinit var prefsRepository: PersonaPreferencesRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var currentPackage: String? = null
    private var currentSinceMs: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        scope.launch {
            prefsRepository.prefs.first()
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val packageName = event.packageName?.toString() ?: return
        if (packageName == this.packageName) {
            flushCurrent()
            return
        }

        val now = System.currentTimeMillis()
        val previousPackage = currentPackage
        val previousSince = currentSinceMs

        if (previousPackage != null && previousPackage != packageName) {
            if (now > previousSince) {
                scope.launch {
                    val prefs = runCatching { prefsRepository.prefs.first() }.getOrNull()
                    if (prefs != null) {
                        if (!prefs.masterPaused) {
                            usageRepository.recordForegroundSegment(
                                packageName = previousPackage,
                                startMs = previousSince,
                                endMs = now,
                                countLaunch = false
                            )
                        }
                    }
                }
            }
        }

        if (packageName != previousPackage) {
            currentPackage = packageName
            currentSinceMs = now
            scope.launch {
                val prefs = runCatching { prefsRepository.prefs.first() }.getOrNull()
                if (prefs != null) {
                    if (!prefs.masterPaused) {
                        usageRepository.recordLaunch(packageName, now)
                    }
                }
            }
        }
    }

    override fun onInterrupt() {
        // Nothing to interrupt: this service only observes aggregates.
    }

    override fun onDestroy() {
        flushCurrent()
        scope.cancel()
        super.onDestroy()
    }

    private fun flushCurrent() {
        val previousPackage = currentPackage ?: return
        val previousSince = currentSinceMs
        val now = System.currentTimeMillis()
        currentPackage = null
        currentSinceMs = 0L
        if (now <= previousSince) return
        scope.launch {
            val prefs = runCatching { prefsRepository.prefs.first() }.getOrNull()
            if (prefs != null) {
                if (!prefs.masterPaused) {
                    usageRepository.recordForegroundSegment(
                        packageName = previousPackage,
                        startMs = previousSince,
                        endMs = now,
                        countLaunch = false
                    )
                }
            }
        }
    }
}
