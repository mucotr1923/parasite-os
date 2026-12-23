package io.github.mucotr1923.parasiteos.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalityEngineTest {

    private fun context(
        hour: Int = 12,
        battery: Int? = 80,
        charging: Boolean = false,
        dnd: Boolean = false,
        paused: Boolean = false
    ) = PersonaContext(
        hourOfDay = hour,
        batteryPercent = battery,
        isCharging = charging,
        dndActive = dnd,
        paused = paused
    )

    @Test
    fun pausedAlwaysSilent_evenWithLowBatteryAtNight() {
        val mood = PersonalityEngine.resolve(
            context(hour = 2, battery = 5, paused = true)
        )
        assertEquals(Mood.SILENT, mood)
    }

    @Test
    fun dndAlwaysSilent() {
        val mood = PersonalityEngine.resolve(context(hour = 8, dnd = true))
        assertEquals(Mood.SILENT, mood)
    }

    @Test
    fun lowBatteryBeatsNight() {
        val mood = PersonalityEngine.resolve(context(hour = 1, battery = 12))
        assertEquals(Mood.LOW_BATTERY, mood)
    }

    @Test
    fun nightBeatsCharging() {
        val mood = PersonalityEngine.resolve(
            context(hour = 23, battery = 40, charging = true)
        )
        assertEquals(Mood.NIGHT, mood)
    }

    @Test
    fun chargingBeatsMorning() {
        val mood = PersonalityEngine.resolve(
            context(hour = 7, battery = 40, charging = true)
        )
        assertEquals(Mood.CHARGING, mood)
    }

    @Test
    fun morningWindowIsSixToNine() {
        assertEquals(Mood.MORNING, PersonalityEngine.resolve(context(hour = 6)))
        assertEquals(Mood.MORNING, PersonalityEngine.resolve(context(hour = 9)))
        assertEquals(Mood.NEUTRAL, PersonalityEngine.resolve(context(hour = 10)))
        assertEquals(Mood.NEUTRAL, PersonalityEngine.resolve(context(hour = 5)))
    }

    @Test
    fun nightWindowIs23To4() {
        assertEquals(Mood.NIGHT, PersonalityEngine.resolve(context(hour = 23)))
        assertEquals(Mood.NIGHT, PersonalityEngine.resolve(context(hour = 0)))
        assertEquals(Mood.NIGHT, PersonalityEngine.resolve(context(hour = 3)))
        assertEquals(Mood.NEUTRAL, PersonalityEngine.resolve(context(hour = 4)))
        assertEquals(Mood.NEUTRAL, PersonalityEngine.resolve(context(hour = 22)))
    }

    @Test
    fun chargingEndsLowBatteryComplaint() {
        val mood = PersonalityEngine.resolve(
            context(hour = 12, battery = 3, charging = true)
        )
        assertEquals(Mood.CHARGING, mood)
    }

    @Test
    fun unknownBatteryNeverLowBatteryMood() {
        val mood = PersonalityEngine.resolve(context(hour = 12, battery = null))
        assertEquals(Mood.NEUTRAL, mood)
    }

    @Test
    fun batteryStagesFollowStrictThresholds() {
        assertEquals(BatteryStage.NONE, BatteryDrama.stage(20, false))
        assertEquals(BatteryStage.WARN, BatteryDrama.stage(19, false))
        assertEquals(BatteryStage.WARN, BatteryDrama.stage(15, false))
        assertEquals(BatteryStage.COMPLAIN, BatteryDrama.stage(14, false))
        assertEquals(BatteryStage.COMPLAIN, BatteryDrama.stage(10, false))
        assertEquals(BatteryStage.FAREWELL, BatteryDrama.stage(9, false))
        assertEquals(BatteryStage.FAREWELL, BatteryDrama.stage(0, false))
    }

    @Test
    fun chargingAlwaysStageNone() {
        assertEquals(BatteryStage.NONE, BatteryDrama.stage(1, true))
        assertEquals(BatteryStage.NONE, BatteryDrama.stage(9, true))
    }

    @Test
    fun nullBatteryStageNone() {
        assertEquals(BatteryStage.NONE, BatteryDrama.stage(null, false))
    }

    @Test
    fun customThresholdsAreHonored() {
        val thresholds = BatteryThresholds(
            warnPercent = 30,
            complainPercent = 20,
            farewellPercent = 5
        )
        assertEquals(
            BatteryStage.WARN,
            BatteryDrama.stage(25, false, thresholds)
        )
        assertEquals(
            BatteryStage.COMPLAIN,
            BatteryDrama.stage(19, false, thresholds)
        )
        assertEquals(
            BatteryStage.FAREWELL,
            BatteryDrama.stage(4, false, thresholds)
        )
    }

    @Test
    fun invertedThresholdsAreNormalizedIntoALadder() {
        val normalized = BatteryThresholds(
            warnPercent = 10,
            complainPercent = 50,
            farewellPercent = 90
        ).normalized()
        assertTrue(normalized.farewellPercent < normalized.complainPercent)
        assertTrue(normalized.complainPercent < normalized.warnPercent)
    }

    @Test
    fun stageEscalationOrdering() {
        assertTrue(BatteryStage.COMPLAIN.isEscalationOver(BatteryStage.WARN))
        assertTrue(BatteryStage.FAREWELL.isEscalationOver(BatteryStage.COMPLAIN))
        assertEquals(false, BatteryStage.WARN.isEscalationOver(BatteryStage.COMPLAIN))
    }
}
