package io.github.mucotr1923.parasiteos.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class UsageAggregatorTest {

    private val zone: ZoneId = ZoneId.of("Europe/Istanbul")

    private fun millis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, zone)
            .toInstant().toEpochMilli()

    @Test
    fun weeklyReportAggregatesAndRanksTopPackages() {
        val days = listOf(
            DayUsage(
                epochDay = 100,
                screenOnMs = 60L * 60000,
                nightScreenOnMs = 30L * 60000,
                unlocks = 40,
                wakes = 45,
                packages = listOf(
                    PackageSlice("com.a", 30L * 60000, 5, 10L * 60000),
                    PackageSlice("com.b", 20L * 60000, 3, 0)
                )
            ),
            DayUsage(
                epochDay = 101,
                screenOnMs = 120L * 60000,
                nightScreenOnMs = 0,
                unlocks = 60,
                wakes = 62,
                packages = listOf(
                    PackageSlice("com.a", 50L * 60000, 4, 0),
                    PackageSlice("com.c", 90L * 60000, 9, 0)
                )
            )
        )

        val report = UsageAggregator.weeklyReport(days, endEpochDay = 101)

        assertEquals(2, report.daysCovered)
        assertEquals(180L * 60000, report.totalScreenOnMs)
        assertEquals(30L * 60000, report.totalNightScreenOnMs)
        assertEquals(100, report.totalUnlocks)
        assertEquals(50.0, report.averageUnlocksPerDay, 0.001)
        assertEquals(90.0, report.averageScreenMinutesPerDay, 0.001)
        assertEquals("com.c", report.topPackages[0].packageName)
        assertEquals("com.a", report.topPackages[1].packageName)
        assertEquals(80L * 60000, report.topPackages[1].foregroundMs)
        assertEquals(9, report.topPackages[1].launches)
        assertEquals(3, report.topPackages.size)
    }

    @Test
    fun weeklyReportIgnoresDaysOutsideWindow() {
        val days = listOf(
            DayUsage(epochDay = 90, screenOnMs = 999L * 60000, nightScreenOnMs = 0, unlocks = 999, wakes = 999),
            DayUsage(epochDay = 101, screenOnMs = 60000, nightScreenOnMs = 0, unlocks = 1, wakes = 1)
        )
        val report = UsageAggregator.weeklyReport(days, endEpochDay = 101, windowDays = 7)
        assertEquals(1, report.daysCovered)
        assertEquals(60000L, report.totalScreenOnMs)
    }

    @Test
    fun emptyReportIsHonestZero() {
        val report = UsageAggregator.weeklyReport(emptyList(), endEpochDay = 500)
        assertTrue(report.isEmpty)
        assertEquals(0, report.daysCovered)
        assertEquals(0.0, report.averageUnlocksPerDay, 0.001)
        assertTrue(report.topPackages.isEmpty())
    }

    @Test
    fun retentionCutoffMath() {
        // 35-day retention ending at day 100 keeps days 66..100.
        assertEquals(66L, UsageAggregator.retentionCutoffEpochDay(100, 35))
        assertTrue(UsageAggregator.isRetained(66, 100, 35))
        assertFalse(UsageAggregator.isRetained(65, 100, 35))
        assertEquals(100L, UsageAggregator.retentionCutoffEpochDay(100, 1))
    }

    @Test
    fun nightOverlapCountsEveningPart() {
        val start = millis(2026, 12, 24, 22, 0)
        val end = millis(2026, 12, 24, 23, 30)
        assertEquals(30L * 60000, UsageAggregator.nightOverlapMs(start, end, zone))
    }

    @Test
    fun nightOverlapCountsAfterMidnight() {
        val start = millis(2026, 12, 25, 1, 0)
        val end = millis(2026, 12, 25, 5, 0)
        // 01:00-04:00 is night, 04:00-05:00 is not.
        assertEquals(180L * 60000, UsageAggregator.nightOverlapMs(start, end, zone))
    }

    @Test
    fun nightOverlapCrossesMidnight() {
        val start = millis(2026, 12, 24, 23, 30)
        val end = millis(2026, 12, 25, 0, 30)
        assertEquals(60L * 60000, UsageAggregator.nightOverlapMs(start, end, zone))
    }

    @Test
    fun nightOverlapZeroForDaytimeAndEmptyInterval() {
        val start = millis(2026, 12, 24, 10, 0)
        val end = millis(2026, 12, 24, 12, 0)
        assertEquals(0L, UsageAggregator.nightOverlapMs(start, end, zone))
        assertEquals(0L, UsageAggregator.nightOverlapMs(end, start, zone))
        assertEquals(0L, UsageAggregator.nightOverlapMs(start, start, zone))
    }

    @Test
    fun nightOverlapFullNightIsFiveHours() {
        val start = millis(2026, 12, 24, 23, 0)
        val end = millis(2026, 12, 25, 4, 0)
        assertEquals(300L * 60000, UsageAggregator.nightOverlapMs(start, end, zone))
    }

    @Test
    fun minutesConversionFloors() {
        assertEquals(1L, UsageAggregator.minutes(119999))
        assertEquals(0L, UsageAggregator.minutes(59999))
        assertEquals(LocalDate.of(2026, 12, 24).toEpochDay(), 20811L)
    }
}
