package io.github.mucotr1923.parasiteos.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.mucotr1923.parasiteos.data.UsageShadowRepository
import io.github.mucotr1923.parasiteos.data.db.ParasiteDatabase
import io.github.mucotr1923.parasiteos.data.prefs.PersonaPreferencesRepository
import io.github.mucotr1923.parasiteos.domain.MessageCatalog
import io.github.mucotr1923.parasiteos.domain.UsageAggregator
import io.github.mucotr1923.parasiteos.system.PersonaContextFactory
import io.github.mucotr1923.parasiteos.system.PersonaNotifications
import kotlinx.coroutines.flow.first
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * Background hygiene for Usage Shadow: daily retention purge and the
 * Sunday-evening weekly report notification. Workers construct their
 * repositories from the application context (the database is a process
 * singleton), so no Hilt worker factory is required.
 */
object ShadowWorkScheduler {

    private const val PURGE_WORK = "parasiteos_purge"
    private const val WEEKLY_WORK = "parasiteos_weekly_report"

    fun schedule(context: Context) {
        val workManager = WorkManager.getInstance(context.applicationContext)

        val purgeRequest = PeriodicWorkRequestBuilder<PurgeWorker>(1, TimeUnit.DAYS)
            .build()
        workManager.enqueueUniquePeriodicWork(
            PURGE_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            purgeRequest
        )

        val weeklyRequest = PeriodicWorkRequestBuilder<WeeklyReportWorker>(
            7, TimeUnit.DAYS
        )
            .setInitialDelay(millisUntilSundayEvening(), TimeUnit.MILLISECONDS)
            .build()
        workManager.enqueueUniquePeriodicWork(
            WEEKLY_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            weeklyRequest
        )
    }

    private fun millisUntilSundayEvening(): Long {
        val zone = ZoneId.systemDefault()
        val now = LocalDateTime.now(zone)
        var date: LocalDate = now.toLocalDate()
        while (date.dayOfWeek != DayOfWeek.SUNDAY) {
            date = date.plusDays(1)
        }
        var target = date.atTime(20, 0)
        if (!target.isAfter(now)) {
            target = target.plusDays(7)
        }
        return target.atZone(zone).toInstant().toEpochMilli() -
            now.atZone(zone).toInstant().toEpochMilli()
    }
}

class PurgeWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val prefs = PersonaPreferencesRepository(applicationContext)
                .prefs.first()
            val repository = UsageShadowRepository(
                ParasiteDatabase.getInstance(applicationContext)
            )
            repository.purgeExpired(prefs.retentionDays)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}

class WeeklyReportWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val prefsRepository = PersonaPreferencesRepository(applicationContext)
            val prefs = prefsRepository.prefs.first()
            val repository = UsageShadowRepository(
                ParasiteDatabase.getInstance(applicationContext)
            )
            repository.purgeExpired(prefs.retentionDays)

            if (!prefs.masterPaused) {
                val today = LocalDate.now(ZoneId.systemDefault()).toEpochDay()
                val days = repository.recentDays(7)
                val report = UsageAggregator.weeklyReport(days, today, 7)

                if (!report.isEmpty) {
                    val language = PersonaContextFactory.effectiveLanguage(
                        applicationContext, prefs
                    )
                    val topSlice = report.topPackages.firstOrNull()
                    val topName = topSlice?.let { slice ->
                        prefs.appNicknames[slice.packageName]
                            ?: PersonaContextFactory.appLabel(
                                applicationContext, slice.packageName
                            )
                    }
                    val line = MessageCatalog.weeklyLine(
                        language = language,
                        topAppName = topName,
                        nightMinutes = UsageAggregator.minutes(
                            report.totalNightScreenOnMs
                        ).toInt(),
                        seed = (System.currentTimeMillis() / 60000L).toInt()
                    )
                    PersonaNotifications.postWeekly(
                        context = applicationContext,
                        language = language,
                        title = MessageCatalog.channelName(language, "weekly"),
                        text = line
                    )
                }
            }
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
