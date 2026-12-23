package io.github.mucotr1923.parasiteos.domain

/**
 * Pure-Kotlin personality domain. No Android dependencies: the whole mood
 * decision is unit-tested on the JVM.
 *
 * Priority is fixed by design and locked by tests:
 * Silent > Low Battery > Night > Charging > Morning > Neutral.
 */

enum class Mood {
    SILENT,
    LOW_BATTERY,
    NIGHT,
    CHARGING,
    MORNING,
    NEUTRAL
}

enum class Intensity {
    GENTLE,
    SHAMELESS
}

enum class PersonaLanguage {
    TR,
    EN,
    SYSTEM
}

enum class BatteryStage {
    NONE,
    WARN,
    COMPLAIN,
    FAREWELL;

    fun isEscalationOver(other: BatteryStage): Boolean = ordinal > other.ordinal
}

data class BatteryThresholds(
    val warnPercent: Int = 20,
    val complainPercent: Int = 15,
    val farewellPercent: Int = 10
) {
    /**
     * Clamps every value into 1..100 and enforces
     * farewell < complain < warn by construction, so a bad stored
     * preference can never invert the drama ladder.
     */
    fun normalized(): BatteryThresholds {
        val warn = warnPercent.coerceIn(3, 100)
        val complain = complainPercent.coerceIn(2, warn - 1)
        val farewell = farewellPercent.coerceIn(1, complain - 1)
        return BatteryThresholds(warn, complain, farewell)
    }
}

data class PersonaContext(
    val hourOfDay: Int,
    val batteryPercent: Int?,
    val isCharging: Boolean,
    val dndActive: Boolean,
    val paused: Boolean
)

/**
 * Battery drama ladder. A stage starts strictly below its threshold:
 * under 20 warns, under 15 complains, under 10 says farewell.
 * Charging always ends the complaint: a plugged-in phone gets stage
 * NONE no matter how low the number is.
 */
object BatteryDrama {
    fun stage(
        batteryPercent: Int?,
        isCharging: Boolean,
        thresholds: BatteryThresholds = BatteryThresholds()
    ): BatteryStage {
        if (isCharging) return BatteryStage.NONE
        val percent = batteryPercent ?: return BatteryStage.NONE
        val t = thresholds.normalized()
        return when {
            percent < t.farewellPercent -> BatteryStage.FAREWELL
            percent < t.complainPercent -> BatteryStage.COMPLAIN
            percent < t.warnPercent -> BatteryStage.WARN
            else -> BatteryStage.NONE
        }
    }
}

/**
 * The one and only mood decider. System services only feed it a
 * [PersonaContext]; they never decide a mood themselves.
 */
object PersonalityEngine {

    fun isNightHour(hourOfDay: Int): Boolean =
        hourOfDay >= 23 || hourOfDay < 4

    fun isMorningHour(hourOfDay: Int): Boolean =
        hourOfDay in 6..9

    fun resolve(
        context: PersonaContext,
        thresholds: BatteryThresholds = BatteryThresholds()
    ): Mood {
        if (context.paused || context.dndActive) return Mood.SILENT

        val stage = BatteryDrama.stage(
            context.batteryPercent,
            context.isCharging,
            thresholds
        )
        if (stage != BatteryStage.NONE) return Mood.LOW_BATTERY
        if (isNightHour(context.hourOfDay)) return Mood.NIGHT
        if (context.isCharging) return Mood.CHARGING
        if (isMorningHour(context.hourOfDay)) return Mood.MORNING
        return Mood.NEUTRAL
    }
}
