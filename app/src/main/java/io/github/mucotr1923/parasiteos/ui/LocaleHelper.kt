package io.github.mucotr1923.parasiteos.ui

import android.content.Context
import android.content.res.Configuration
import io.github.mucotr1923.parasiteos.data.prefs.PersonaPrefs
import io.github.mucotr1923.parasiteos.domain.PersonaLanguage
import java.util.Locale

/**
 * Applies the persisted in-app language to an activity base context.
 *
 * TR is the default resource folder (values/), EN lives in values-en/.
 * SYSTEM leaves the device configuration untouched. The activity reads
 * the preference synchronously in attachBaseContext with a short timeout
 * and falls back to the device language if the store is slow.
 */
object LocaleHelper {

    fun applyLanguage(base: Context, prefs: PersonaPrefs): Context {
        val languageCode = when (prefs.language) {
            PersonaLanguage.TR -> "tr"
            PersonaLanguage.EN -> "en"
            PersonaLanguage.SYSTEM -> return base
        }
        val locale = Locale(languageCode)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLocales(android.os.LocaleList(locale))
        return base.createConfigurationContext(config)
    }
}
