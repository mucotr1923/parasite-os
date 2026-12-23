package io.github.mucotr1923.parasiteos.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Usage Shadow aggregation. Pure Kotlin: it only ever sees aggregate
 * numbers (foreground time per package, screen-on time, unlock counts),
 * never screen content and never notification text.
 */

data class PackageSlice(
    val packageName: String,
    val foregroundMs: Long,
    val launches: Int,
    val nightMs: Long
)

data class DayUsage(
    val epochDay: Long,
    val screenOnMs: Long,
    val nightScreenOnMs: Long,
    val unlocks: Int,
    val wakes: Int,
    val packages: List<PackageSlice> = emptyList()
)

data class WeeklyReport(
    val endEpochDay: Long,
    val daysCovered: Int,
    val totalScreenOnMs: Long,
    val totalNightScreenOnMs: Long,
    val totalUnlocks: Int,
    val averageUnlocksPerDay: Double,
    val averageScreenMinutesPerDay: Double,
    val topPackages: List<PackageSlice>
) {
    val isEmpty: Boolean
        get() = daysCovered == 0
}

object UsageAggregator {

    const val DEFAULT_RETENTION_DAYS: Int = 35

    fun minutes(ms: Long): Long = ms / 60000L

    fun weeklyReport(
        days: List<DayUsage>,
        endEpochDay: Long,
        windowDays: Int = 7
    ): WeeklyReport {
        val startEpochDay = endEpochDay - (windowDays - 1L)
        val inWindow = days.filter { day ->
            day.epochDay >= startEpochDay && day.epochDay <= endEpochDay
        }

        val byPackage = mutableMapOf<String, PackageSlice>()
        for (day in inWindow) {
            for (slice in day.packages) {
                val existing = byPackage[slice.packageName]
                if (existing == null) {
                    byPackage[slice.packageName] = slice
                } else {
                    byPackage[slice.packageName] = PackageSlice(
                        packageName = slice.packageName,
                        foregroundMs = existing.foregroundMs + slice.foregroundMs,
                        launches = existing.launches + slice.launches,
                        nightMs = existing.nightMs + slice.nightMs
                    )
                }
            }
        }

        val topPackages = byPackage.values
            .sortedByDescending { it.foregroundMs }
            .take(3)

        val daysCovered = inWindow.size
        val totalScreen = inWindow.sumOf { it.screenOnMs }
        val totalUnlocks = inWindow.sumOf { it.unlocks }

        return WeeklyReport(
            endEpochDay = endEpochDay,
            daysCovered = daysCovered,
            totalScreenOnMs = totalScreen,
            totalNightScreenOnMs = inWindow.sumOf { it.nightScreenOnMs },
            totalUnlocks = totalUnlocks,
            averageUnlocksPerDay = if (daysCovered == 0) 0.0 else totalUnlocks.toDouble() / daysCovered,
            averageScreenMinutesPerDay = if (daysCovered == 0) 0.0 else minutes(totalScreen).toDouble() / daysCovered,
            topPackages = topPackages
        )
    }

    /** First epoch day still kept under a retention window ending today. */
    fun retentionCutoffEpochDay(todayEpochDay: Long, retentionDays: Int): Long {
        val retention = retentionDays.coerceAtLeast(1)
        return todayEpochDay - (retention - 1L)
    }

    fun isRetained(epochDay: Long, todayEpochDay: Long, retentionDays: Int): Boolean =
        epochDay >= retentionCutoffEpochDay(todayEpochDay, retentionDays)

    /**
     * Milliseconds of [startMs, endMs] that fall inside the night window
     * 23:00-04:00 local time. The window is defined per evening as
     * [date 23:00, date+1 04:00), so intervals crossing midnight are
     * handled by checking the evening of the day before as well.
     */
    fun nightOverlapMs(
        startMs: Long,
        endMs: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): Long {
        if (endMs <= startMs) return 0L
        val startDate = Instant.ofEpochMilli(startMs).atZone(zone).toLocalDate()
        val endDate = Instant.ofEpochMilli(endMs).atZone(zone).toLocalDate()

        var total = 0L
        var date: LocalDate = startDate.minusDays(1)
        while (!date.isAfter(endDate)) {
            val nightStart = date.atTime(23, 0).atZone(zone).toInstant().toEpochMilli()
            val nightEnd = date.plusDays(1).atTime(4, 0).atZone(zone).toInstant().toEpochMilli()
            val overlapStart = maxOf(startMs, nightStart)
            val overlapEnd = minOf(endMs, nightEnd)
            if (overlapEnd > overlapStart) {
                total += overlapEnd - overlapStart
            }
            date = date.plusDays(1)
        }
        return total
    }
}
