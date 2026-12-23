package io.github.mucotr1923.parasiteos.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.mucotr1923.parasiteos.R
import io.github.mucotr1923.parasiteos.domain.BatteryThresholds
import io.github.mucotr1923.parasiteos.domain.Intensity
import io.github.mucotr1923.parasiteos.domain.NotifToneMode
import io.github.mucotr1923.parasiteos.domain.PersonaLanguage
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun PersonaSettingsScreen(
    viewModel: ParasiteViewModel,
    onLanguageChanged: () -> Unit
) {
    val prefs by viewModel.prefs.collectAsState()

    var warnValue by remember(prefs.thresholds.warnPercent) {
        mutableStateOf(prefs.thresholds.warnPercent.toFloat())
    }
    var complainValue by remember(prefs.thresholds.complainPercent) {
        mutableStateOf(prefs.thresholds.complainPercent.toFloat())
    }
    var farewellValue by remember(prefs.thresholds.farewellPercent) {
        mutableStateOf(prefs.thresholds.farewellPercent.toFloat())
    }
    fun saveThresholds() {
        viewModel.setBatteryThresholds(
            BatteryThresholds(
                warnPercent = warnValue.roundToInt(),
                complainPercent = complainValue.roundToInt(),
                farewellPercent = farewellValue.roundToInt()
            )
        )
    }

    var nicknamePackage by remember { mutableStateOf("") }
    var nicknameValue by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }
    var deleteDone by remember { mutableStateOf(false) }
    LaunchedEffect(deleteDone) {
        if (deleteDone) {
            delay(4000)
            deleteDone = false
        }
    }

    val rewriteCategories = listOf(
        "msg" to R.string.cat_msg,
        "social" to R.string.cat_social,
        "promo" to R.string.cat_promo,
        "email" to R.string.cat_email,
        "event" to R.string.cat_event,
        "reminder" to R.string.cat_reminder,
        "service" to R.string.cat_service,
        "transport" to R.string.cat_transport,
        "status" to R.string.cat_status,
        "progress" to R.string.cat_progress,
        "recommendation" to R.string.cat_recommendation
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.persona_title),
            style = MaterialTheme.typography.headlineLarge,
            color = ParasiteGold
        )

        SectionTitle(stringResource(R.string.persona_section_notifications))
        ParasiteCard {
            Text(
                text = stringResource(R.string.intensity_title),
                style = MaterialTheme.typography.titleMedium,
                color = ParasiteBone
            )
            Text(
                text = stringResource(R.string.intensity_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = ParasiteMuted,
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                PersonaChip(
                    text = stringResource(R.string.intensity_gentle),
                    selected = prefs.intensity == Intensity.GENTLE,
                    onClick = { viewModel.setIntensity(Intensity.GENTLE) }
                )
                Spacer(modifier = Modifier.width(8.dp))
                PersonaChip(
                    text = stringResource(R.string.intensity_shameless),
                    selected = prefs.intensity == Intensity.SHAMELESS,
                    onClick = { viewModel.setIntensity(Intensity.SHAMELESS) }
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = stringResource(R.string.notif_mode_title),
                style = MaterialTheme.typography.titleMedium,
                color = ParasiteBone
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    PersonaChip(
                        text = stringResource(R.string.mode_off),
                        selected = prefs.notifMode == NotifToneMode.OFF,
                        onClick = { viewModel.setNotifMode(NotifToneMode.OFF) }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    PersonaChip(
                        text = stringResource(R.string.mode_companion),
                        selected = prefs.notifMode == NotifToneMode.COMPANION,
                        onClick = { viewModel.setNotifMode(NotifToneMode.COMPANION) }
                    )
                }
                PersonaChip(
                    text = stringResource(R.string.mode_rewrite),
                    selected = prefs.notifMode == NotifToneMode.REWRITE,
                    onClick = { viewModel.setNotifMode(NotifToneMode.REWRITE) }
                )
            }
            val modeDescRes = when (prefs.notifMode) {
                NotifToneMode.OFF -> R.string.mode_off_desc
                NotifToneMode.COMPANION -> R.string.mode_companion_desc
                NotifToneMode.REWRITE -> R.string.mode_rewrite_desc
            }
            Text(
                text = stringResource(modeDescRes),
                style = MaterialTheme.typography.bodyMedium,
                color = ParasiteMuted,
                modifier = Modifier.padding(top = 10.dp)
            )
            Text(
                text = stringResource(R.string.sensitive_note),
                style = MaterialTheme.typography.bodyMedium,
                color = ParasiteGold,
                modifier = Modifier.padding(top = 10.dp)
            )
        }

        ParasiteCard {
            Text(
                text = stringResource(R.string.rewrite_categories_title),
                style = MaterialTheme.typography.titleMedium,
                color = ParasiteBone
            )
            Spacer(modifier = Modifier.height(6.dp))
            val rewriteEnabled = prefs.notifMode == NotifToneMode.REWRITE
            for ((category, labelRes) in rewriteCategories) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = category in prefs.rewriteCategories,
                        enabled = rewriteEnabled,
                        onCheckedChange = { checked ->
                            viewModel.setRewriteCategory(category, checked)
                        },
                        colors = CheckboxDefaults.colors(
                            checkedColor = ParasiteGold,
                            uncheckedColor = ParasiteOutline,
                            checkmarkColor = ParasiteBlack,
                            disabledCheckedColor = ParasiteSurfaceVariant,
                            disabledUncheckedColor = ParasiteSurfaceVariant
                        )
                    )
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (rewriteEnabled) ParasiteBone else ParasiteMuted
                    )
                }
            }
        }

        SectionTitle(stringResource(R.string.persona_section_battery))
        ParasiteCard {
            Text(
                text = stringResource(R.string.battery_warn_label),
                style = MaterialTheme.typography.titleMedium,
                color = ParasiteBone
            )
            Text(
                text = stringResource(R.string.battery_below_format, warnValue.roundToInt()),
                style = MaterialTheme.typography.bodyMedium,
                color = ParasiteGold
            )
            Slider(
                value = warnValue,
                onValueChange = { warnValue = it },
                onValueChangeFinished = { saveThresholds() },
                valueRange = 3f..60f,
                colors = SliderDefaults.colors(
                    thumbColor = ParasiteGold,
                    activeTrackColor = ParasiteGold,
                    inactiveTrackColor = ParasiteSurfaceVariant
                )
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.battery_complain_label),
                style = MaterialTheme.typography.titleMedium,
                color = ParasiteBone
            )
            Text(
                text = stringResource(R.string.battery_below_format, complainValue.roundToInt()),
                style = MaterialTheme.typography.bodyMedium,
                color = ParasiteGold
            )
            Slider(
                value = complainValue,
                onValueChange = { complainValue = it },
                onValueChangeFinished = { saveThresholds() },
                valueRange = 2f..59f,
                colors = SliderDefaults.colors(
                    thumbColor = ParasiteGold,
                    activeTrackColor = ParasiteGold,
                    inactiveTrackColor = ParasiteSurfaceVariant
                )
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.battery_farewell_label),
                style = MaterialTheme.typography.titleMedium,
                color = ParasiteBone
            )
            Text(
                text = stringResource(R.string.battery_below_format, farewellValue.roundToInt()),
                style = MaterialTheme.typography.bodyMedium,
                color = ParasiteGold
            )
            Slider(
                value = farewellValue,
                onValueChange = { farewellValue = it },
                onValueChangeFinished = { saveThresholds() },
                valueRange = 1f..58f,
                colors = SliderDefaults.colors(
                    thumbColor = ParasiteGold,
                    activeTrackColor = ParasiteGold,
                    inactiveTrackColor = ParasiteSurfaceVariant
                )
            )

            Text(
                text = stringResource(R.string.battery_charging_note),
                style = MaterialTheme.typography.bodyMedium,
                color = ParasiteMuted,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        SectionTitle(stringResource(R.string.persona_section_reactions))
        ParasiteCard {
            SettingSwitchRow(
                title = stringResource(R.string.volume_title),
                description = stringResource(R.string.volume_desc),
                checked = prefs.volumeReactionEnabled,
                onCheckedChange = { viewModel.setVolumeReactionEnabled(it) }
            )
            SettingSwitchRow(
                title = stringResource(R.string.lock_title),
                description = stringResource(R.string.lock_desc),
                checked = prefs.lockPersonaEnabled,
                onCheckedChange = { viewModel.setLockPersonaEnabled(it) }
            )
            SettingSwitchRow(
                title = stringResource(R.string.overlay_title),
                description = stringResource(R.string.overlay_desc),
                checked = prefs.overlayBubbleEnabled,
                onCheckedChange = { viewModel.setOverlayBubbleEnabled(it) }
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.language_title),
                style = MaterialTheme.typography.titleMedium,
                color = ParasiteBone
            )
            Text(
                text = stringResource(R.string.language_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = ParasiteMuted,
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    PersonaChip(
                        text = stringResource(R.string.language_turkish),
                        selected = prefs.language == PersonaLanguage.TR,
                        onClick = {
                            if (prefs.language != PersonaLanguage.TR) {
                                viewModel.setLanguage(PersonaLanguage.TR, onLanguageChanged)
                            }
                        }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    PersonaChip(
                        text = stringResource(R.string.language_english),
                        selected = prefs.language == PersonaLanguage.EN,
                        onClick = {
                            if (prefs.language != PersonaLanguage.EN) {
                                viewModel.setLanguage(PersonaLanguage.EN, onLanguageChanged)
                            }
                        }
                    )
                }
                PersonaChip(
                    text = stringResource(R.string.language_system),
                    selected = prefs.language == PersonaLanguage.SYSTEM,
                    onClick = {
                        if (prefs.language != PersonaLanguage.SYSTEM) {
                            viewModel.setLanguage(PersonaLanguage.SYSTEM, onLanguageChanged)
                        }
                    }
                )
            }
        }

        SectionTitle(stringResource(R.string.persona_section_data))
        ParasiteCard {
            Text(
                text = stringResource(R.string.retention_title),
                style = MaterialTheme.typography.titleMedium,
                color = ParasiteBone
            )
            Text(
                text = stringResource(R.string.retention_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = ParasiteMuted,
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                PersonaChip(
                    text = stringResource(R.string.retention_7),
                    selected = prefs.retentionDays == 7,
                    onClick = { viewModel.setRetentionDays(7) }
                )
                Spacer(modifier = Modifier.width(8.dp))
                PersonaChip(
                    text = stringResource(R.string.retention_35),
                    selected = prefs.retentionDays == 35,
                    onClick = { viewModel.setRetentionDays(35) }
                )
                Spacer(modifier = Modifier.width(8.dp))
                PersonaChip(
                    text = stringResource(R.string.retention_90),
                    selected = prefs.retentionDays == 90,
                    onClick = { viewModel.setRetentionDays(90) }
                )
            }
        }

        ParasiteCard {
            Text(
                text = stringResource(R.string.nicknames_title),
                style = MaterialTheme.typography.titleMedium,
                color = ParasiteBone
            )
            Text(
                text = stringResource(R.string.nicknames_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = ParasiteMuted,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
            )
            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ParasiteGold,
                unfocusedBorderColor = ParasiteOutline,
                focusedLabelColor = ParasiteGold,
                unfocusedLabelColor = ParasiteMuted,
                cursorColor = ParasiteGold,
                focusedTextColor = ParasiteBone,
                unfocusedTextColor = ParasiteBone
            )
            OutlinedTextField(
                value = nicknamePackage,
                onValueChange = { nicknamePackage = it },
                label = { Text(stringResource(R.string.nickname_package_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = nicknameValue,
                onValueChange = { nicknameValue = it },
                label = { Text(stringResource(R.string.nickname_value_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors
            )
            Spacer(modifier = Modifier.height(10.dp))
            GoldButton(
                text = stringResource(R.string.nickname_add),
                enabled = nicknamePackage.isNotBlank() && nicknameValue.isNotBlank(),
                onClick = {
                    viewModel.setNickname(nicknamePackage.trim(), nicknameValue)
                    nicknamePackage = ""
                    nicknameValue = ""
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (prefs.appNicknames.isEmpty()) {
                Text(
                    text = stringResource(R.string.nickname_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ParasiteMuted
                )
            } else {
                for ((packageName, nickname) in prefs.appNicknames.entries.sortedBy { it.key }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = packageName,
                                style = MaterialTheme.typography.labelSmall,
                                color = ParasiteMuted
                            )
                            Text(
                                text = nickname,
                                style = MaterialTheme.typography.bodyLarge,
                                color = ParasiteBone
                            )
                        }
                        TextButton(onClick = { viewModel.removeNickname(packageName) }) {
                            Text(
                                text = stringResource(R.string.nickname_remove),
                                color = ParasiteGold
                            )
                        }
                    }
                }
            }
        }

        ParasiteCard {
            Text(
                text = stringResource(R.string.danger_delete_all),
                style = MaterialTheme.typography.titleLarge,
                color = ParasiteError
            )
            Text(
                text = stringResource(R.string.danger_delete_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = ParasiteMuted,
                modifier = Modifier.padding(top = 6.dp, bottom = 12.dp)
            )
            Button(
                onClick = { confirmDelete = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ParasiteError,
                    contentColor = ParasiteBlack
                )
            ) {
                Text(stringResource(R.string.danger_delete_all))
            }
            if (deleteDone) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.delete_done),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ParasiteGold
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_confirm_title)) },
            text = { Text(stringResource(R.string.delete_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        viewModel.clearAllData()
                        nicknamePackage = ""
                        nicknameValue = ""
                        deleteDone = true
                    }
                ) {
                    Text(
                        text = stringResource(R.string.delete_confirm_yes),
                        color = ParasiteError
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(R.string.delete_cancel))
                }
            }
        )
    }
}
