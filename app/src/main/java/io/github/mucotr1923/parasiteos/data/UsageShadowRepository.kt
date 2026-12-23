package io.github.mucotr1923.parasiteos.data

import io.github.mucotr1923.parasiteos.data.db.DailySummaryEntity
import io.github.mucotr1923.parasiteos.data.db.PackageUsageEntity
import io.github.mucotr1923.parasiteos.data.db.ParasiteDatabase
import io.github.mucotr1923.parasiteos.domain.DayUsage
import io.github.mucotr1923.parasiteos.domain.PackageSlice
import io.github.mucotr1923.parasiteos.domain.UsageAggregator
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Writes and reads the local aggregates behind Usage Shadow.
 *
 * Every mutator only adjusts counters: screen-on durations, wake/unlock
 * counts and per-package foreground durations. Intervals that cross
 * midnight are split per local date so daily numbers stay true.
 */
class UsageShadowRepository(
    private val database: ParasiteDatabase,
    private val zone: ZoneId = ZoneId.systemDefault()
) {

    private fun dateOf(epochMs: Long): LocalDate =
        Instant.ofEpochMilli(epochMs).atZone(zone).toLocalDate()

    private fun today(): LocalDate = LocalDate.now(zone)

    fun todayIso(): String = today().toString()

    fun observeToday(): Flow<DailySummaryEntity?> =
        database.dailySummaryDao().observeByDate(todayIso())

    private suspend fun summaryFor(date: LocalDate): DailySummaryEntity =
        database.dailySummaryDao().getByDate(date.toString())
            ?: DailySummaryEntity(date = date.toString())

    /**
     * Adds a screen-on interval [startMs, endMs] to the daily summaries,
     * splitting at midnight and crediting the night window separately.
     */
    suspend fun recordScreenInterval(startMs: Long, endMs: Long) {
        if (endMs <= startMs) return
        splitByDate(startMs, endMs) { date, segmentStart, segmentEnd ->
            val current = summaryFor(date)
            val nightMs = UsageAggregator.nightOverlapMs(segmentStart, segmentEnd, zone)
            database.dailySummaryDao().upsert(
                current.copy(
                    screenOnMs = current.screenOnMs + (segmentEnd - segmentStart),
                    nightScreenOnMs = current.nightScreenOnMs + nightMs,
                    lastActiveAt = maxOf(current.lastActiveAt, endMs)
                )
            )
        }
    }

    suspend fun recordWake(atMs: Long = System.currentTimeMillis()) {
        val date = dateOf(atMs)
        val current = summaryFor(date)
        database.dailySummaryDao().upsert(
            current.copy(
                wakes = current.wakes + 1,
                lastActiveAt = maxOf(current.lastActiveAt, atMs)
            )
        )
    }

    suspend fun recordUnlock(atMs: Long = System.currentTimeMillis()) {
        val date = dateOf(atMs)
        val current = summaryFor(date)
        database.dailySummaryDao().upsert(
            current.copy(
                unlocks = current.unlocks + 1,
                lastActiveAt = maxOf(current.lastActiveAt, atMs)
            )
        )
    }

    /**
     * Adds a foreground segment for one package. When [countLaunch] is
     * true the segment start counts as one launch on that date.
     */
    suspend fun recordForegroundSegment(
        packageName: String,
        startMs: Long,
        endMs: Long,
        countLaunch: Boolean
    ) {
        if (endMs <= startMs) return
        var launchPending = countLaunch
        splitByDate(startMs, endMs) { date, segmentStart, segmentEnd ->
            val existing = database.packageUsageDao().getByPackage(
                date.toString(), packageName
            ) ?: PackageUsageEntity(date = date.toString(), packageName = packageName)
            val nightMs = UsageAggregator.nightOverlapMs(segmentStart, segmentEnd, zone)
            database.packageUsageDao().upsert(
                existing.copy(
                    foregroundMs = existing.foregroundMs + (segmentEnd - segmentStart),
                    nightMs = existing.nightMs + nightMs,
                    launches = existing.launches + if (launchPending) 1 else 0
                )
            )
            launchPending = false

            val summary = summaryFor(date)
            database.dailySummaryDao().upsert(
                summary.copy(lastActiveAt = maxOf(summary.lastActiveAt, endMs))
            )
        }
    }

    /** Counts one foreground launch of [packageName] without any duration. */
    suspend fun recordLaunch(packageName: String, atMs: Long = System.currentTimeMillis()) {
        val date = dateOf(atMs)
        val existing = database.packageUsageDao().getByPackage(
            date.toString(), packageName
        ) ?: PackageUsageEntity(date = date.toString(), packageName = packageName)
        database.packageUsageDao().upsert(
            existing.copy(launches = existing.launches + 1)
        )
    }

    suspend fun todayUnlocks(): Int =
        database.dailySummaryDao().getByDate(todayIso())?.unlocks ?: 0

    suspend fun todayNightMinutes(): Int {
        val summary = database.dailySummaryDao().getByDate(todayIso()) ?: return 0
        return UsageAggregator.minutes(summary.nightScreenOnMs).toInt()
    }

    suspend fun lastActiveAt(): Long? =
        database.dailySummaryDao().lastActiveAt()?.takeIf { it > 0 }

    /**
     * Last N days (including today) converted to domain day records for
     * [UsageAggregator]. Days without any row simply do not appear.
     */
    suspend fun recentDays(windowDays: Int = 7): List<DayUsage> {
        val end = today()
        val start = end.minusDays(windowDays - 1L)
        val summaries = database.dailySummaryDao().getBetween(start.toString(), end.toString())
        val packages = database.packageUsageDao().getBetween(start.toString(), end.toString())

        val packagesByDate = packages.groupBy { it.date }
        return summaries.map { summary ->
            val date = LocalDate.parse(summary.date)
            DayUsage(
                epochDay = date.toEpochDay(),
                screenOnMs = summary.screenOnMs,
                nightScreenOnMs = summary.nightScreenOnMs,
                unlocks = summary.unlocks,
                wakes = summary.wakes,
                packages = (packagesByDate[summary.date] ?: emptyList()).map { usage ->
                    PackageSlice(
                        packageName = usage.packageName,
                        foregroundMs = usage.foregroundMs,
                        launches = usage.launches,
                        nightMs = usage.nightMs
                    )
                }
            )
        }
    }

    suspend fun purgeExpired(retentionDays: Int) {
        val cutoff = UsageAggregator.retentionCutoffEpochDay(
            today().toEpochDay(), retentionDays
        )
        val cutoffIso = LocalDate.ofEpochDay(cutoff).toString()
        database.dailySummaryDao().deleteOlderThan(cutoffIso)
        database.packageUsageDao().deleteOlderThan(cutoffIso)
    }

    suspend fun clearAllData() {
        database.dailySummaryDao().clearAll()
        database.packageUsageDao().clearAll()
    }

    private suspend fun splitByDate(
        startMs: Long,
        endMs: Long,
        onSegment: suspend (LocalDate, Long, Long) -> Unit
    ) {
        var segmentStart = startMs
        while (segmentStart < endMs) {
            val date = dateOf(segmentStart)
            val nextMidnight = date.plusDays(1).atStartOfDay(zone)
                .toInstant().toEpochMilli()
            val segmentEnd = minOf(endMs, nextMidnight)
            onSegment(date, segmentStart, segmentEnd)
            segmentStart = segmentEnd
        }
    }
}
