package io.github.mucotr1923.parasiteos.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.mucotr1923.parasiteos.R

@Composable
private fun PermissionCard(
    title: String,
    description: String,
    granted: Boolean,
    buttonLabel: String,
    onClick: () -> Unit
) {
    ParasiteCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = ParasiteBone,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(
                    if (granted) R.string.status_granted else R.string.status_missing
                ),
                style = MaterialTheme.typography.labelLarge,
                color = if (granted) ParasiteGold else ParasiteMuted
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = ParasiteMuted
        )
        Spacer(modifier = Modifier.height(12.dp))
        GoldButton(text = buttonLabel, onClick = onClick)
    }
}

@Composable
fun PermissionCenterScreen(viewModel: ParasiteViewModel) {
    val context = LocalContext.current
    val permissions by viewModel.permissions.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.refreshPermissions()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = stringResource(R.string.perm_title),
            style = MaterialTheme.typography.headlineLarge,
            color = ParasiteGold
        )
        Text(
            text = stringResource(R.string.perm_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = ParasiteMuted
        )

        PermissionCard(
            title = stringResource(R.string.perm_accessibility_title),
            description = stringResource(R.string.perm_accessibility_desc),
            granted = permissions.accessibility,
            buttonLabel = stringResource(R.string.perm_accessibility_button),
            onClick = { SettingsIntents.accessibility(context) }
        )
        PermissionCard(
            title = stringResource(R.string.perm_notification_title),
            description = stringResource(R.string.perm_notification_desc),
            granted = permissions.notificationListener,
            buttonLabel = stringResource(R.string.perm_notification_button),
            onClick = { SettingsIntents.notificationListener(context) }
        )
        PermissionCard(
            title = stringResource(R.string.perm_overlay_title),
            description = stringResource(R.string.perm_overlay_desc),
            granted = permissions.overlay,
            buttonLabel = stringResource(R.string.perm_overlay_button),
            onClick = { SettingsIntents.overlay(context) }
        )
        PermissionCard(
            title = stringResource(R.string.perm_usage_title),
            description = stringResource(R.string.perm_usage_desc),
            granted = permissions.usageAccess,
            buttonLabel = stringResource(R.string.perm_usage_button),
            onClick = { SettingsIntents.usageAccess(context) }
        )
        PermissionCard(
            title = stringResource(R.string.perm_battery_title),
            description = stringResource(R.string.perm_battery_desc),
            granted = permissions.batteryExempt,
            buttonLabel = stringResource(R.string.perm_battery_button),
            onClick = { SettingsIntents.batteryOptimization(context) }
        )
        PermissionCard(
            title = stringResource(R.string.perm_dnd_title),
            description = stringResource(R.string.perm_dnd_desc),
            granted = permissions.dndAccess,
            buttonLabel = stringResource(R.string.perm_dnd_button),
            onClick = { SettingsIntents.notificationPolicy(context) }
        )

        GoldButton(
            text = stringResource(R.string.perm_refresh),
            onClick = { viewModel.refreshPermissions() }
        )
        Spacer(modifier = Modifier.height(10.dp))
    }
}
