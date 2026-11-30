package com.volleymatchstate

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.StringRes
import java.util.Locale

private const val PREFERENCES = "settings"
private const val KEY = "language"

/** Languages offered in the app. To add one, add an entry and a values-xx/strings.xml. */
enum class AppLanguage(val tag: String, @StringRes val labelRes: Int) {
    TURKISH("tr", R.string.language_turkish),
    ENGLISH("en", R.string.language_english);

    companion object {
        /** The stored choice, otherwise the device language with English as fallback. */
        fun current(context: Context): AppLanguage {
            val stored = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .getString(KEY, null)
            val tag = stored ?: context.resources.configuration.locales[0].language
            return entries.find { it.tag == tag } ?: ENGLISH
        }

        fun store(context: Context, language: AppLanguage) {
            context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .edit().putString(KEY, language.tag).apply()
        }

        /** A context whose resources use the chosen language. */
        fun wrap(context: Context): Context {
            val configuration = Configuration(context.resources.configuration)
            configuration.setLocale(Locale.forLanguageTag(current(context).tag))
            return context.createConfigurationContext(configuration)
        }
    }
}
