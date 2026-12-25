package io.github.fralaltro_ai.appieno.ui

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import io.github.fralaltro_ai.appieno.domain.model.ThemeMode
import java.util.Locale

/**
 * Forces the light or dark resources for the whole app, map and system bars included.
 *
 * UiModeManager.setApplicationNightMode would also colour the splash screen, but Android keeps it in
 * the same file as the per-app language and writes only one of the two: after a reboot the language
 * was lost (seen on API 36).
 */
fun applyThemeMode(mode: ThemeMode) = AppCompatDelegate.setDefaultNightMode(
    when (mode) {
        ThemeMode.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        ThemeMode.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
        ThemeMode.DARK -> AppCompatDelegate.MODE_NIGHT_YES
    }
)

/** Language chosen for the app ("it", "en", "fr"), or null when it follows the system. */
fun chosenLanguage(): String? = AppCompatDelegate.getApplicationLocales()[0]?.language

fun chooseLanguage(language: String?) =
    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.orEmpty()))

fun currentLanguage(): String = chosenLanguage() ?: Locale.getDefault().language
