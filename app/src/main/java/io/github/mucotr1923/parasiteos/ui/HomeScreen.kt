package io.github.mucotr1923.parasiteos.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.mucotr1923.parasiteos.R
import io.github.mucotr1923.parasiteos.domain.MessageCatalog
import io.github.mucotr1923.parasiteos.domain.Mood
import io.github.mucotr1923.parasiteos.domain.UsageAggregator
import io.github.mucotr1923.parasiteos.system.PersonaContextFactory
import kotlinx.coroutines.delay
import java.util.Calendar

private fun moodLabelRes(mood: Mood): Int = when (mood) {
    Mood.SILENT -> R.string.mood_silent
    Mood.LOW_BATTERY -> R.string.mood_low_battery
    Mood.NIGHT -> R.string.mood_night
    Mood.CHARGING -> R.string.mood_charging
    Mood.MORNING -> R.string.mood_morning
    Mood.NEUTRAL -> R.string.mood_neutral
}

@Composable
fun HomeScreen(
    viewModel: ParasiteViewModel,
    onOpenPermissions: () -> Unit
) {
    val context = LocalContext.current
    val prefs by viewModel.prefs.collectAsState()
    val today by viewModel.today.collectAsState()
    val permissions by viewModel.permissions.collectAsState()
    val watcherRunning by viewModel.watcherRunning.collectAsState()

    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60000)
            tick += 1
        }
    }

    val seed = remember(tick) {
        val calendar = Calendar.getInstance()
        calendar.get(Calendar.DAY_OF_YEAR) * 1440 +
            calendar.get(Calendar.HOUR_OF_DAY) * 60 +
            calendar.get(Calendar.MINUTE)
    }
    val mood = remember(prefs, tick) {
        PersonaContextFactory.currentMood(context, prefs)
    }
    val battery = remember(prefs, tick) {
        PersonaContextFactory.readBattery(context)
    }
    val language = remember(prefs) {
        PersonaContextFactory.effectiveLanguage(context, prefs)
    }
    val greeting = remember(language, mood, prefs.intensity, battery.percent, seed) {
        MessageCatalog.greetingLine(
            language = language,
            mood = mood,
            intensity = prefs.intensity,
            batteryPercent = battery.percent,
            seed = seed
        )
    }

    val summary = today
    val hasData = summary != null && (
        summary.screenOnMs > 0L ||
            summary.unlocks > 0 ||
            summary.wakes > 0 ||
            summary.nightScreenOnMs > 0L
        )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = stringResource(R.string.home_title),
            style = MaterialTheme.typography.headlineLarge,
            color = ParasiteGold
        )

        ParasiteCard {
            Text(
                text = stringResource(R.string.home_mood_now),
                style = MaterialTheme.typography.labelLarge,
                color = ParasiteMuted
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(moodLabelRes(mood)),
                style = MaterialTheme.typography.headlineMedium,
                color = ParasiteBone
            )
            when {
                prefs.masterPaused -> {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.home_paused_line),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ParasiteMuted
                    )
                }
                greeting.isNotBlank() -> {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.bodyLarge,
                        color = ParasiteBone
                    )
                }
            }
            val percent = battery.percent
            if (percent != null) {
                var batteryText = stringResource(R.string.home_battery_format, percent)
                if (battery.isCharging) {
                    batteryText += " " + stringResource(R.string.home_charging_suffix)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = batteryText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ParasiteGold
                )
            }
            Text(
                text = stringResource(
                    if (watcherRunning) R.string.home_watcher_running
                    else R.string.home_watcher_stopped
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = ParasiteMuted,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        ParasiteCard {
            Text(
                text = stringResource(R.string.home_today_title),
                style = MaterialTheme.typography.titleLarge,
                color = ParasiteBone
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (!hasData || summary == null) {
                Text(
                    text = stringResource(R.string.home_no_data),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ParasiteMuted
                )
            } else {
                StatRow(
                    label = stringResource(R.string.home_stat_screen),
                    value = stringResource(
                        R.string.home_minutes_format,
                        UsageAggregator.minutes(summary.screenOnMs).toInt()
                    )
                )
                StatRow(
                    label = stringResource(R.string.home_stat_unlocks),
                    value = stringResource(R.string.home_count_format, summary.unlocks)
                )
                StatRow(
                    label = stringResource(R.string.home_stat_wakes),
                    value = stringResource(R.string.home_count_format, summary.wakes)
                )
                StatRow(
                    label = stringResource(R.string.home_stat_night),
                    value = stringResource(
                        R.string.home_minutes_format,
                        UsageAggregator.minutes(summary.nightScreenOnMs).toInt()
                    )
                )
                if (summary.lastActiveAt > 0L) {
                    Text(
                        text = stringResource(
                            R.string.home_last_active,
                            PersonaContextFactory.formatTimeOfDay(summary.lastActiveAt)
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ParasiteMuted,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }

        ParasiteCard {
            Text(
                text = stringResource(R.string.home_permissions_title),
                style = MaterialTheme.typography.titleLarge,
                color = ParasiteBone
            )
            Spacer(modifier = Modifier.height(8.dp))
            StatusRow(
                label = stringResource(R.string.perm_accessibility_title),
                granted = permissions.accessibility
            )
            StatusRow(
                label = stringResource(R.string.perm_notification_title),
                granted = permissions.notificationListener
            )
            StatusRow(
                label = stringResource(R.string.perm_overlay_title),
                granted = permissions.overlay
            )
            StatusRow(
                label = stringResource(R.string.perm_usage_title),
                granted = permissions.usageAccess
            )
            Spacer(modifier = Modifier.height(10.dp))
            GoldButton(
                text = stringResource(R.string.home_open_permissions),
                onClick = onOpenPermissions
            )
        }

        ParasiteCard {
            if (prefs.masterPaused) {
                Text(
                    text = stringResource(R.string.home_resume_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = ParasiteGold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.home_resume_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ParasiteMuted
                )
                Spacer(modifier = Modifier.height(12.dp))
                GoldButton(
                    text = stringResource(R.string.home_resume_title),
                    onClick = { viewModel.setPaused(false) }
                )
            } else {
                Text(
                    text = stringResource(R.string.home_pause_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = ParasiteGold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.home_pause_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ParasiteMuted
                )
                Spacer(modifier = Modifier.height(12.dp))
                GoldButton(
                    text = stringResource(R.string.home_pause_title),
                    onClick = { viewModel.setPaused(true) }
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}
