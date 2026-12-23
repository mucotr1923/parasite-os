package io.github.mucotr1923.parasiteos.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MessageCatalogTest {

    private val languages = listOf(PersonaLanguage.TR, PersonaLanguage.EN)
    private val intensities = listOf(Intensity.GENTLE, Intensity.SHAMELESS)
    private val moods = listOf(
        Mood.NIGHT,
        Mood.CHARGING,
        Mood.MORNING,
        Mood.NEUTRAL,
        Mood.LOW_BATTERY
    )

    private fun assertFilled(line: String, label: String) {
        assertTrue("$label must not be blank", line.isNotBlank())
        assertFalse("$label has an unfilled placeholder: $line", line.contains("{"))
        assertFalse("$label has an unfilled placeholder: $line", line.contains("}"))
    }

    @Test
    fun notificationLinesAreCompleteInBothLanguages() {
        for (language in languages) {
            for (mood in moods) {
                for (intensity in intensities) {
                    for (seed in 0..5) {
                        val line = MessageCatalog.notificationLine(
                            language, mood, intensity, "ÖrnekApp", seed
                        )
                        assertFilled(line, "notification $language/$mood/$intensity/$seed")
                        assertTrue(
                            "notification line must name the app: $line",
                            line.contains("ÖrnekApp")
                        )
                    }
                }
            }
        }
    }

    @Test
    fun batteryLinesAreCompleteForEveryStage() {
        for (language in languages) {
            for (intensity in intensities) {
                for (stage in BatteryStage.values()) {
                    for (seed in 0..3) {
                        val line = MessageCatalog.batteryLine(
                            language, stage, intensity, 13, seed
                        )
                        assertFilled(line, "battery $language/$stage")
                        assertTrue("battery line must show the percent: $line", line.contains("13"))
                    }
                }
            }
        }
    }

    @Test
    fun lockLineNeverInventsNumbers() {
        for (language in languages) {
            for (mood in moods) {
                for (intensity in intensities) {
                    for (seed in 0..7) {
                        val line = MessageCatalog.lockLine(
                            language = language,
                            mood = mood,
                            intensity = intensity,
                            batteryPercent = null,
                            isCharging = false,
                            unlocksToday = null,
                            lastActiveLabel = null,
                            nightMinutesToday = null,
                            seed = seed
                        )
                        assertFilled(line, "lock empty $language/$mood/$seed")
                        val digits = line.filter { it.isDigit() }
                        assertTrue(
                            "lock line without measurements must contain no digits: $line",
                            digits.isEmpty()
                        )
                    }
                }
            }
        }
    }

    @Test
    fun lockLineUsesOnlyMeasuredNumbersWhenPresent() {
        val line = MessageCatalog.lockLine(
            language = PersonaLanguage.TR,
            mood = Mood.NEUTRAL,
            intensity = Intensity.GENTLE,
            batteryPercent = 42,
            isCharging = false,
            unlocksToday = 47,
            lastActiveLabel = "03:12",
            nightMinutesToday = 95,
            seed = 1
        )
        assertFilled(line, "lock measured")
        assertTrue(
            "measured lock line must reuse a real number: $line",
            line.contains("42") || line.contains("47") ||
                line.contains("03:12") || line.contains("95")
        )
    }

    @Test
    fun volumeAndGreetingLinesAreComplete() {
        for (language in languages) {
            for (intensity in intensities) {
                assertFilled(
                    MessageCatalog.volumeLine(language, true, intensity, 0),
                    "volume up"
                )
                assertFilled(
                    MessageCatalog.volumeLine(language, false, intensity, 1),
                    "volume down"
                )
                for (mood in moods) {
                    assertFilled(
                        MessageCatalog.greetingLine(language, mood, intensity, 18, 0),
                        "greeting $language/$mood"
                    )
                }
            }
        }
    }

    @Test
    fun weeklyLineWithoutDataStillSpeaks() {
        for (language in servicesLanguages()) {
            val line = MessageCatalog.weeklyLine(language, null, null, 0)
            assertFilled(line, "weekly empty")
            val digits = line.filter { it.isDigit() }
            assertTrue("weekly line without data must invent nothing: $line", digits.isEmpty())
        }
    }

    private fun servicesLanguages() =
        listOf(PersonaLanguage.TR, PersonaLanguage.EN)
}
