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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.mucotr1923.parasiteos.R
import io.github.mucotr1923.parasiteos.domain.UsageAggregator
import io.github.mucotr1923.parasiteos.system.PersonaContextFactory
import java.util.Locale
import kotlin.math.roundToLong

@Composable
fun ReportScreen(viewModel: ParasiteViewModel) {
    val context = LocalContext.current
    val prefs by viewModel.prefs.collectAsState()
    val report by viewModel.report.collectAsState()
    val loaded by viewModel.reportLoaded.collectAsState()
    val systemTop by viewModel.systemTop.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadReport()
    }

    val topLabels = remember(report, prefs.appNicknames) {
        report?.topPackages?.map { slice ->
            prefs.appNicknames[slice.packageName]
                ?: PersonaContextFactory.appLabel(context, slice.packageName)
        } ?: emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = stringResource(R.string.report_title),
            style = MaterialTheme.typography.headlineLarge,
            color = ParasiteGold
        )
        Text(
            text = stringResource(R.string.report_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = ParasiteMuted
        )

        if (!loaded || report == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 40.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.report_loading),
                    style = MaterialTheme.typography.bodyLarge,
                    color = ParasiteMuted
                )
            }
        } else {
            val weekly = report!!
            if (weekly.isEmpty) {
                ParasiteCard {
                    Text(
                        text = stringResource(R.string.report_empty_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = ParasiteBone
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.report_empty_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ParasiteMuted
                    )
                }
            } else {
                ParasiteCard {
                    Text(
                        text = stringResource(
                            R.string.report_days_format,
                            weekly.daysCovered
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = ParasiteGold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    StatRow(
                        label = stringResource(R.string.report_total_screen),
                        value = stringResource(
                            R.string.home_minutes_format,
                            UsageAggregator.minutes(weekly.totalScreenOnMs).toInt()
                        )
                    )
                    StatRow(
                        label = stringResource(R.string.report_avg_screen),
                        value = stringResource(
                            R.string.home_minutes_format,
                            weekly.averageScreenMinutesPerDay.roundToLong().toInt()
                        )
                    )
                    StatRow(
                        label = stringResource(R.string.report_avg_unlocks),
                        value = String.format(
                            Locale.getDefault(),
                            "%.1f",
                            weekly.averageUnlocksPerDay
                        )
                    )
                    StatRow(
                        label = stringResource(R.string.report_total_night),
                        value = stringResource(
                            R.string.home_minutes_format,
                            UsageAggregator.minutes(weekly.totalNightScreenOnMs).toInt()
                        )
                    )
                    StatRow(
                        label = stringResource(R.string.report_total_unlocks),
                        value = stringResource(
                            R.string.home_count_format,
                            weekly.totalUnlocks
                        )
                    )
                    Text(
                        text = stringResource(R.string.report_source_local),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ParasiteMuted,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                if (weekly.topPackages.isNotEmpty()) {
                    ParasiteCard {
                        Text(
                            text = stringResource(R.string.report_top_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = ParasiteBone
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        weekly.topPackages.forEachIndexed { index, slice ->
                            val label = topLabels.getOrElse(index) { slice.packageName }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${index + 1}. $label",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = ParasiteBone,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = stringResource(
                                        R.string.home_minutes_format,
                                        UsageAggregator.minutes(slice.foregroundMs).toInt()
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ParasiteGold
                                )
                            }
                            Text(
                                text = stringResource(
                                    R.string.report_launches_format,
                                    slice.launches
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = ParasiteMuted
                            )
                        }
                    }
                }
            }
        }

        ParasiteCard {
            Text(
                text = stringResource(R.string.report_system_title),
                style = MaterialTheme.typography.titleLarge,
                color = ParasiteBone
            )
            Text(
                text = stringResource(R.string.report_system_note),
                style = MaterialTheme.typography.bodyMedium,
                color = ParasiteMuted,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
            )
            if (systemTop.isEmpty()) {
                Text(
                    text = stringResource(R.string.report_system_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ParasiteMuted
                )
            } else {
                systemTop.forEachIndexed { index, usage ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${index + 1}. ${usage.label}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = ParasiteBone,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(
                                R.string.home_minutes_format,
                                UsageAggregator.minutes(usage.foregroundMs).toInt()
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = ParasiteGold
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}
