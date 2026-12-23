package io.github.mucotr1923.parasiteos.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.mucotr1923.parasiteos.R

@Composable
fun BatteryGuideScreen() {
    val context = LocalContext.current
    val steps = listOf(
        1 to (R.string.battery_step1_title to R.string.battery_step1_body),
        2 to (R.string.battery_step2_title to R.string.battery_step2_body),
        3 to (R.string.battery_step3_title to R.string.battery_step3_body)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = stringResource(R.string.battery_guide_title),
            style = MaterialTheme.typography.headlineLarge,
            color = ParasiteGold
        )
        Text(
            text = stringResource(R.string.battery_guide_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = ParasiteMuted
        )

        for ((number, step) in steps) {
            val (titleRes, bodyRes) = step
            ParasiteCard {
                Row {
                    Text(
                        text = number.toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = ParasiteGold
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(titleRes),
                            style = MaterialTheme.typography.titleLarge,
                            color = ParasiteBone
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = stringResource(bodyRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = ParasiteMuted
                        )
                    }
                }
            }
        }

        GoldButton(
            text = stringResource(R.string.battery_open_settings),
            onClick = { SettingsIntents.batteryOptimization(context) }
        )
        GoldButton(
            text = stringResource(R.string.battery_open_app_settings),
            onClick = { SettingsIntents.openAppDetails(context) }
        )

        ParasiteCard {
            Text(
                text = stringResource(R.string.battery_guide_note),
                style = MaterialTheme.typography.bodyMedium,
                color = ParasiteGold
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}
