package io.github.mucotr1923.parasiteos.ui

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dagger.hilt.android.AndroidEntryPoint
import io.github.mucotr1923.parasiteos.R
import io.github.mucotr1923.parasiteos.data.prefs.PersonaPreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

private enum class Screen {
    HOME,
    PERMISSIONS,
    PERSONA,
    REPORT,
    BATTERY
}

private fun screenLabelRes(screen: Screen): Int = when (screen) {
    Screen.HOME -> R.string.nav_home
    Screen.PERMISSIONS -> R.string.nav_permissions
    Screen.PERSONA -> R.string.nav_persona
    Screen.REPORT -> R.string.nav_report
    Screen.BATTERY -> R.string.nav_battery
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: ParasiteViewModel by viewModels<ParasiteViewModel>()

    override fun attachBaseContext(newBase: Context) {
        val prefs = runCatching {
            val repo = PersonaPreferencesRepository(newBase)
            runBlocking {
                withTimeoutOrNull(700L) {
                    repo.prefs.first()
                }
            }
        }.getOrNull()
        super.attachBaseContext(
            if (prefs != null) {
                LocaleHelper.applyLanguage(newBase, prefs)
            } else {
                newBase
            }
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ParasiteTheme {
                ParasiteApp(
                    viewModel = viewModel,
                    onLanguageChanged = { recreate() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.handleResume()
    }
}

@Composable
private fun ParasiteApp(
    viewModel: ParasiteViewModel,
    onLanguageChanged: () -> Unit
) {
    var screen by remember { mutableStateOf(Screen.HOME) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ParasiteBlack)
    ) {
        Box(modifier = Modifier.weight(1f)) {
            when (screen) {
                Screen.HOME -> HomeScreen(
                    viewModel = viewModel,
                    onOpenPermissions = { screen = Screen.PERMISSIONS }
                )
                Screen.PERMISSIONS -> PermissionCenterScreen(viewModel = viewModel)
                Screen.PERSONA -> PersonaSettingsScreen(
                    viewModel = viewModel,
                    onLanguageChanged = onLanguageChanged
                )
                Screen.REPORT -> ReportScreen(viewModel = viewModel)
                Screen.BATTERY -> BatteryGuideScreen()
            }
        }

        Surface(color = ParasiteSurface) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(ParasiteOutline)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    for (tab in Screen.values()) {
                        val selected = tab == screen
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { screen = tab }
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(screenLabelRes(tab)),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) ParasiteGold else ParasiteMuted,
                                fontWeight = if (selected) {
                                    FontWeight.Bold
                                } else {
                                    FontWeight.Medium
                                }
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(18.dp)
                                    .height(2.dp)
                                    .background(
                                        if (selected) ParasiteGold else Color.Transparent
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}
