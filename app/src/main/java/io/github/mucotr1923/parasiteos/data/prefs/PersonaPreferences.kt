package io.github.mucotr1923.parasiteos.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.mucotr1923.parasiteos.domain.BatteryStage
import io.github.mucotr1923.parasiteos.domain.BatteryThresholds
import io.github.mucotr1923.parasiteos.domain.Intensity
import io.github.mucotr1923.parasiteos.domain.NotifToneMode
import io.github.mucotr1923.parasiteos.domain.PersonaLanguage
import io.github.mucotr1923.parasiteos.domain.ToneRewriter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.personaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "persona_prefs"
)

/**
 * Every user choice that must survive a restart, in one immutable model.
 * Nothing here is ever sent anywhere: DataStore stays on the device.
 */
data class PersonaPrefs(
    val masterPaused: Boolean = false,
    val intensity: Intensity = Intensity.GENTLE,
    val language: PersonaLanguage = PersonaLanguage.TR,
    val notifMode: NotifToneMode = NotifToneMode.COMPANION,
    val rewriteCategories: Set<String> = ToneRewriter.DEFAULT_REWRITE_CATEGORIES,
    val thresholds: BatteryThresholds = BatteryThresholds(),
    val volumeReactionEnabled: Boolean = true,
    val lockPersonaEnabled: Boolean = true,
    val overlayBubbleEnabled: Boolean = true,
    val retentionDays: Int = 35,
    val appNicknames: Map<String, String> = emptyMap(),
    val batteryStageSpoken: BatteryStage = BatteryStage.NONE,
    val batterySpokenAt: Long = 0L,
    val lastScreenOnAt: Long = 0L
)

private object Keys {
    val MASTER_PAUSED = booleanPreferencesKey("master_paused")
    val INTENSITY = stringPreferencesKey("intensity")
    val LANGUAGE = stringPreferencesKey("language")
    val NOTIF_MODE = stringPreferencesKey("notif_mode")
    val REWRITE_CATEGORIES = stringSetPreferencesKey("rewrite_categories")
    val BATTERY_WARN = intPreferencesKey("battery_warn")
    val BATTERY_COMPLAIN = intPreferencesKey("battery_complain")
    val BATTERY_FAREWELL = intPreferencesKey("battery_farewell")
    val VOLUME_REACTION = booleanPreferencesKey("volume_reaction")
    val LOCK_PERSONA = booleanPreferencesKey("lock_persona")
    val OVERLAY_BUBBLE = booleanPreferencesKey("overlay_bubble")
    val RETENTION_DAYS = intPreferencesKey("retention_days")
    val NICKNAMES = stringSetPreferencesKey("app_nicknames")
    val BATTERY_STAGE_SPOKEN = stringPreferencesKey("battery_stage_spoken")
    val BATTERY_SPOKEN_AT = longPreferencesKey("battery_spoken_at")
    val LAST_SCREEN_ON_AT = longPreferencesKey("last_screen_on_at")
}

class PersonaPreferencesRepository(
    private val context: Context
) {
    private val store: DataStore<Preferences> = context.personaDataStore

    val prefs: Flow<PersonaPrefs> = store.data.map { preferences ->
        val nicknames = mutableMapOf<String, String>()
        for (entry in preferences[Keys.NICKNAMES].orEmpty()) {
            val parts = entry.split("\t", limit = 2)
            if (parts.size == 2) {
                nicknames[parts[0]] = parts[1]
            }
        }
        PersonaPrefs(
            masterPaused = preferences[Keys.MASTER_PAUSED] ?: false,
            intensity = runCatching {
                Intensity.valueOf(preferences[Keys.INTENSITY] ?: Intensity.GENTLE.name)
            }.getOrDefault(Intensity.GENTLE),
            language = runCatching {
                PersonaLanguage.valueOf(preferences[Keys.LANGUAGE] ?: PersonaLanguage.TR.name)
            }.getOrDefault(PersonaLanguage.TR),
            notifMode = runCatching {
                NotifToneMode.valueOf(preferences[Keys.NOTIF_MODE] ?: NotifToneMode.COMPANION.name)
            }.getOrDefault(NotifToneMode.COMPANION),
            rewriteCategories = preferences[Keys.REWRITE_CATEGORIES]
                ?: ToneRewriter.DEFAULT_REWRITE_CATEGORIES,
            thresholds = BatteryThresholds(
                warnPercent = preferences[Keys.BATTERY_WARN] ?: 20,
                complainPercent = preferences[Keys.BATTERY_COMPLAIN] ?: 15,
                farewellPercent = preferences[Keys.BATTERY_FAREWELL] ?: 10
            ).normalized(),
            volumeReactionEnabled = preferences[Keys.VOLUME_REACTION] ?: true,
            lockPersonaEnabled = preferences[Keys.LOCK_PERSONA] ?: true,
            overlayBubbleEnabled = preferences[Keys.OVERLAY_BUBBLE] ?: true,
            retentionDays = preferences[Keys.RETENTION_DAYS] ?: 35,
            appNicknames = nicknames,
            batteryStageSpoken = runCatching {
                BatteryStage.valueOf(
                    preferences[Keys.BATTERY_STAGE_SPOKEN] ?: BatteryStage.NONE.name
                )
            }.getOrDefault(BatteryStage.NONE),
            batterySpokenAt = preferences[Keys.BATTERY_SPOKEN_AT] ?: 0L,
            lastScreenOnAt = preferences[Keys.LAST_SCREEN_ON_AT] ?: 0L
        )
    }

    suspend fun setMasterPaused(paused: Boolean) {
        store.edit { it[Keys.MASTER_PAUSED] = paused }
    }

    suspend fun setIntensity(intensity: Intensity) {
        store.edit { it[Keys.INTENSITY] = intensity.name }
    }

    suspend fun setLanguage(language: PersonaLanguage) {
        store.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setNotifMode(mode: NotifToneMode) {
        store.edit { it[Keys.NOTIF_MODE] = mode.name }
    }

    suspend fun setRewriteCategory(category: String, enabled: Boolean) {
        store.edit { preferences ->
            val current = preferences[Keys.REWRITE_CATEGORIES]
                ?: ToneRewriter.DEFAULT_REWRITE_CATEGORIES
            preferences[Keys.REWRITE_CATEGORIES] = if (enabled) {
                current + category
            } else {
                current - category
            }
        }
    }

    suspend fun setBatteryThresholds(thresholds: BatteryThresholds) {
        val normalized = thresholds.normalized()
        store.edit { preferences ->
            preferences[Keys.BATTERY_WARN] = normalized.warnPercent
            preferences[Keys.BATTERY_COMPLAIN] = normalized.complainPercent
            preferences[Keys.BATTERY_FAREWELL] = normalized.farewellPercent
        }
    }

    suspend fun setVolumeReactionEnabled(enabled: Boolean) {
        store.edit { it[Keys.VOLUME_REACTION] = enabled }
    }

    suspend fun setLockPersonaEnabled(enabled: Boolean) {
        store.edit { it[Keys.LOCK_PERSONA] = enabled }
    }

    suspend fun setOverlayBubbleEnabled(enabled: Boolean) {
        store.edit { it[Keys.OVERLAY_BUBBLE] = enabled }
    }

    suspend fun setRetentionDays(days: Int) {
        store.edit { it[Keys.RETENTION_DAYS] = days.coerceAtLeast(1) }
    }

    suspend fun setNickname(packageName: String, nickname: String) {
        store.edit { preferences ->
            val current = preferences[Keys.NICKNAMES].orEmpty().toMutableSet()
            current.removeAll { entry -> entry.startsWith("$packageName\t") }
            val trimmed = nickname.trim()
            if (trimmed.isNotEmpty()) {
                current += "$packageName\t$trimmed"
            }
            preferences[Keys.NICKNAMES] = current
        }
    }

    suspend fun removeNickname(packageName: String) {
        store.edit { preferences ->
            val current = preferences[Keys.NICKNAMES].orEmpty().toMutableSet()
            current.removeAll { entry -> entry.startsWith("$packageName\t") }
            preferences[Keys.NICKNAMES] = current
        }
    }

    suspend fun setBatterySpoken(stage: BatteryStage, atMs: Long) {
        store.edit { preferences ->
            preferences[Keys.BATTERY_STAGE_SPOKEN] = stage.name
            preferences[Keys.BATTERY_SPOKEN_AT] = atMs
        }
    }

    suspend fun setLastScreenOnAt(atMs: Long) {
        store.edit { it[Keys.LAST_SCREEN_ON_AT] = atMs }
    }

    suspend fun clearAllPreferences() {
        store.edit { it.clear() }
    }
}
