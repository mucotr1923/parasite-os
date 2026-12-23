package io.github.mucotr1923.parasiteos.domain

/**
 * Local TR/EN template catalogs. Nothing comes from a cloud: every line the
 * parasite speaks is one of these templates with caller-supplied values.
 *
 * Hard rule: a number is only ever interpolated when the caller actually
 * measured it. A null value removes every template that needs that number,
 * so the parasite can never invent "47 scrolls at 3 AM".
 *
 * [seed] picks a template deterministically (callers pass e.g. minutes of
 * the day) so the same line does not repeat back to back without randomness.
 */
object MessageCatalog {

    private fun pick(templates: List<String>, seed: Int): String {
        val index = ((seed % templates.size) + templates.size) % templates.size
        return templates[index]
    }

    private fun fill(template: String, values: Map<String, String>): String {
        var out = template
        for ((key, value) in values) {
            out = out.replace("{$key}", value)
        }
        return out
    }

    /** Effective language for persona text: SYSTEM follows the device locale. */
    fun resolveLanguage(
        language: PersonaLanguage,
        deviceIsTurkish: Boolean
    ): PersonaLanguage =
        if (language == PersonaLanguage.SYSTEM) {
            if (deviceIsTurkish) PersonaLanguage.TR else PersonaLanguage.EN
        } else {
            language
        }

    // ------------------------------------------------------------------
    // Notification tone
    // ------------------------------------------------------------------

    fun notificationLine(
        language: PersonaLanguage,
        mood: Mood,
        intensity: Intensity,
        appName: String,
        seed: Int
    ): String {
        val templates = notificationTemplates(language, mood, intensity)
        return fill(pick(templates, seed), mapOf("app" to appName))
    }

    private fun notificationTemplates(
        language: PersonaLanguage,
        mood: Mood,
        intensity: Intensity
    ): List<String> {
        val shameless = intensity == Intensity.SHAMELESS
        return when (language) {
            PersonaLanguage.EN -> when {
                mood == Mood.LOW_BATTERY -> listOf(
                    "{app} again. My battery is dying and you are reading this?",
                    "Not {app}. I have no energy for this."
                )
                mood == Mood.NIGHT && shameless -> listOf(
                    "Not {app} again?",
                    "{app} strikes at night. Predictable.",
                    "Oh good, {app}. Just what the night needed."
                )
                shameless -> listOf(
                    "Not {app} again?",
                    "{app} shows up like it owns the phone. It does not.",
                    "Ignoring {app} is also a hobby."
                )
                else -> listOf(
                    "{app}: something new for you.",
                    "{app} has something to say.",
                    "A quiet heads-up from {app}."
                )
            }
            else -> when {
                mood == Mood.LOW_BATTERY -> listOf(
                    "{app} yine. Bataryam ölüyor, sen bunu mu okuyorsun?",
                    "{app} bekleyemez mi? Bataryam bekleyemiyor."
                )
                mood == Mood.NIGHT && shameless -> listOf(
                    "Yine mi {app}?",
                    "{app} gece gece sahnede. Bilindik hikâye.",
                    "Oh, {app}. Gecenin tadı tuzu kalmadı."
                )
                shameless -> listOf(
                    "Yine mi {app}?",
                    "{app} telefonun sahibi gibi davranıyor. Değil.",
                    "{app} mesajını görmezden gelmek de bir hobi."
                )
                else -> listOf(
                    "{app}: senin için yeni bir şey var.",
                    "{app} bir şeyler anlatıyor.",
                    "{app}'den sakin bir haber."
                )
            }
        }
    }

    // ------------------------------------------------------------------
    // Battery drama
    // ------------------------------------------------------------------

    fun batteryLine(
        language: PersonaLanguage,
        stage: BatteryStage,
        intensity: Intensity,
        batteryPercent: Int,
        seed: Int
    ): String {
        val templates = batteryTemplates(language, stage, intensity)
        return fill(pick(templates, seed), mapOf("battery" to batteryPercent.toString()))
    }

    private fun batteryTemplates(
        language: PersonaLanguage,
        stage: BatteryStage,
        intensity: Intensity
    ): List<String> {
        val shameless = intensity == Intensity.SHAMELESS
        return when (language) {
            PersonaLanguage.EN -> when (stage) {
                BatteryStage.FAREWELL -> if (shameless) listOf(
                    "This is it. {battery}% left. Remember me kindly.",
                    "{battery}%. I am writing my will."
                ) else listOf(
                    "{battery}% left. Please plug me in soon.",
                    "Almost gone. {battery}% remains."
                )
                BatteryStage.COMPLAIN -> if (shameless) listOf(
                    "You are killing me. {battery}% left.",
                    "{battery}%? This is neglect, not usage."
                ) else listOf(
                    "Battery is low: {battery}% left.",
                    "Only {battery}% remains. A charger would help."
                )
                BatteryStage.WARN -> listOf(
                    "Down to {battery}%. Just saying.",
                    "{battery}% left. Plan ahead."
                )
                BatteryStage.NONE -> listOf(
                    "Battery is holding at {battery}%.",
                    "{battery}%. We are fine, for now."
                )
            }
            else -> when (stage) {
                BatteryStage.FAREWELL -> if (shameless) listOf(
                    "Bu kadar. %{battery} kaldı. Beni güzel hatırla.",
                    "%{battery}. Vasiyetimi yazıyorum."
                ) else listOf(
                    "%{battery} kaldı. Lütfen yakında şarja tak.",
                    "Bitmek üzereyim. %{battery} kaldı."
                )
                BatteryStage.COMPLAIN -> if (shameless) listOf(
                    "Beni öldürüyorsun. %{battery} kaldı.",
                    "%{battery}? Bu kullanım değil, ihmal."
                ) else listOf(
                    "Batarya düşük: %{battery} kaldı.",
                    "Sadece %{battery} kaldı. Bir şarj iyi olurdu."
                )
                BatteryStage.WARN -> listOf(
                    "%{battery}'e düştük. Sadece söylüyorum.",
                    "%{battery} kaldı. Önceden haber veriyorum."
                )
                BatteryStage.NONE -> listOf(
                    "Batarya %{battery}'de. İdare ediyoruz.",
                    "%{battery}. Şimdilik iyiyiz."
                )
            }
        }
    }

    // ------------------------------------------------------------------
    // Lock screen persona line
    // ------------------------------------------------------------------

    fun lockLine(
        language: PersonaLanguage,
        mood: Mood,
        intensity: Intensity,
        batteryPercent: Int?,
        isCharging: Boolean,
        unlocksToday: Int?,
        lastActiveLabel: String?,
        nightMinutesToday: Int?,
        seed: Int
    ): String {
        val candidates = mutableListOf<String>()
        val shameless = intensity == Intensity.SHAMELESS
        val turkish = language != PersonaLanguage.EN

        if (turkish) {
            when (mood) {
                Mood.LOW_BATTERY -> {
                    if (batteryPercent != null) {
                        candidates += "Beni öldürüyorsun. Batarya: %{battery}"
                        candidates += "Batarya %{battery}. Şarj isterim."
                    }
                }
                Mood.NIGHT -> {
                    candidates += if (shameless) "Gece yine uzun, ekran yine açık." else "Gece geç oldu."
                    if (shameless) candidates += "Uyku yok. Ben varım."
                }
                Mood.MORNING -> candidates += "Günaydın. Telefonun da burada."
                Mood.CHARGING -> candidates += "Şarjdayım. Sitem yok."
                else -> candidates += "Buradayım. İzliyorum."
            }
            if (unlocksToday != null) {
                candidates += "Bugün beni {count} kez uyandırdın."
            }
            if (lastActiveLabel != null) {
                candidates += "En son baktığın saat: {time}."
            }
            if (nightMinutesToday != null) {
                candidates += "Bugün gece ekran başında {minutes} dakika geçti."
            }
            if (isCharging) candidates += "Şarjdayım, sakinim."
        } else {
            when (mood) {
                Mood.LOW_BATTERY -> {
                    if (batteryPercent != null) {
                        candidates += "You are killing me. Battery: {battery}%"
                        candidates += "Battery at {battery}%. I would like a charger."
                    }
                }
                Mood.NIGHT -> {
                    candidates += if (shameless) "Long night, lit screen. Again." else "It is late."
                    if (shameless) candidates += "No sleep. I am here."
                }
                Mood.MORNING -> candidates += "Morning. Your phone is here too."
                Mood.CHARGING -> candidates += "Charging. No complaints."
                else -> candidates += "I am here. Watching."
            }
            if (unlocksToday != null) {
                candidates += "You woke me {count} times today."
            }
            if (lastActiveLabel != null) {
                candidates += "Last time you looked: {time}."
            }
            if (nightMinutesToday != null) {
                candidates += "Night screen time today: {minutes} minutes."
            }
            if (isCharging) candidates += "Charging, calm."
        }

        if (candidates.isEmpty()) {
            candidates += if (turkish) "Buradayım." else "I am here."
        }

        val values = mutableMapOf<String, String>()
        batteryPercent?.let { values["battery"] = it.toString() }
        unlocksToday?.let { values["count"] = it.toString() }
        lastActiveLabel?.let { values["time"] = it }
        nightMinutesToday?.let { values["minutes"] = it.toString() }
        return fill(pick(candidates, seed), values)
    }

    // ------------------------------------------------------------------
    // Volume reaction
    // ------------------------------------------------------------------

    fun volumeLine(
        language: PersonaLanguage,
        increased: Boolean,
        intensity: Intensity,
        seed: Int
    ): String {
        val shameless = intensity == Intensity.SHAMELESS
        val templates = when (language) {
            PersonaLanguage.EN -> when {
                increased && shameless -> listOf("Louder. Bold move.", "Volume up. Noted.")
                increased -> listOf("Volume up.", "A little louder now.")
                shameless -> listOf("Scared?", "Quieter. Hiding?")
                else -> listOf("Volume down.", "Softer now.")
            }
            else -> when {
                increased && shameless -> listOf("Ses açıldı. Cesur hareket.", "Sesi açtın. Not aldım.")
                increased -> listOf("Ses açıldı.", "Biraz daha sesli.")
                shameless -> listOf("Korktun mu?", "Sessizleşiyorsun. Neden?")
                else -> listOf("Ses kısıldı.", "Daha sakin bir ses.")
            }
        }
        return pick(templates, seed)
    }

    // ------------------------------------------------------------------
    // Home greeting by mood
    // ------------------------------------------------------------------

    fun greetingLine(
        language: PersonaLanguage,
        mood: Mood,
        intensity: Intensity,
        batteryPercent: Int?,
        seed: Int
    ): String {
        val shameless = intensity == Intensity.SHAMELESS
        val templates = when (language) {
            PersonaLanguage.EN -> when (mood) {
                Mood.MORNING -> listOf("Quiet morning. I am here.", "Morning. Gentle start.")
                Mood.NIGHT -> if (shameless) listOf(
                    "Night again. You and this screen.",
                    "Still awake. So am I, unfortunately."
                ) else listOf("Late night.", "It is late. I am still here.")
                Mood.CHARGING -> listOf("Charging. No complaints today.")
                Mood.LOW_BATTERY -> listOf(
                    "Battery drama mode. I will say more when plugged in."
                )
                Mood.SILENT -> listOf("")
                Mood.NEUTRAL -> listOf("I am here. Watching politely.")
            }
            else -> when (mood) {
                Mood.MORNING -> listOf("Sakin bir sabah. Buradayım.", "Sabah. Yumuşak bir başlangıç.")
                Mood.NIGHT -> if (shameless) listOf(
                    "Gece yine. Sen ve bu ekran.",
                    "Hâlâ uyanıksın. Ben de öyle, ne yazık ki."
                ) else listOf("Gece geç oldu.", "Geç saat. Yine de buradayım.")
                Mood.CHARGING -> listOf("Şarjdayım. Bugün sitem yok.")
                Mood.LOW_BATTERY -> listOf(
                    "Batarya dramı modundayım. Şarja takınca susarım."
                )
                Mood.SILENT -> listOf("")
                Mood.NEUTRAL -> listOf("Buradayım. Nazikçe izliyorum.")
            }
        }
        val out = pick(templates, seed)
        return if (batteryPercent != null) {
            out.replace("{battery}", batteryPercent.toString())
        } else {
            out
        }
    }

    // ------------------------------------------------------------------
    // Weekly shadow line
    // ------------------------------------------------------------------

    fun weeklyLine(
        language: PersonaLanguage,
        topAppName: String?,
        nightMinutes: Int?,
        seed: Int
    ): String {
        val candidates = mutableListOf<String>()
        if (language == PersonaLanguage.EN) {
            if (topAppName != null) candidates += "This week belonged to {app}."
            if (nightMinutes != null) candidates += "Night screen time totaled {minutes} minutes this week."
            if (candidates.isEmpty()) candidates += "A quiet week, observed closely."
        } else {
            if (topAppName != null) candidates += "Bu hafta {app} öne çıktı."
            if (nightMinutes != null) candidates += "Bu hafta gece ekran süresi toplam {minutes} dakika."
            if (candidates.isEmpty()) candidates += "Sakin bir hafta. Yakından izledim."
        }
        val values = mutableMapOf<String, String>()
        topAppName?.let { values["app"] = it }
        nightMinutes?.let { values["minutes"] = it.toString() }
        return fill(pick(candidates, seed), values)
    }

    // ------------------------------------------------------------------
    // Notification channel names
    // ------------------------------------------------------------------

    fun channelName(language: PersonaLanguage, channel: String): String =
        when (language) {
            PersonaLanguage.EN -> when (channel) {
                "companion" -> "Persona notes"
                "battery" -> "Battery drama"
                "lock" -> "Lock screen line"
                "watcher" -> "ParasiteOS is running"
                "weekly" -> "Usage Shadow report"
                else -> "ParasiteOS"
            }
            else -> when (channel) {
                "companion" -> "Kişilik notları"
                "battery" -> "Batarya dramı"
                "lock" -> "Kilit ekranı satırı"
                "watcher" -> "ParasiteOS çalışıyor"
                "weekly" -> "Usage Shadow raporu"
                else -> "ParasiteOS"
            }
        }
}
