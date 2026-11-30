package com.volleymatchstate

import android.content.Context

private const val PREFERENCES = "settings"
private const val KEEP_SCREEN_ON = "keepScreenOn"

/** Settings of the app other than the language, see [AppLanguage]. */
object AppPreferences {
    fun keepScreenOn(context: Context): Boolean =
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .getBoolean(KEEP_SCREEN_ON, true)

    fun setKeepScreenOn(context: Context, value: Boolean) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit().putBoolean(KEEP_SCREEN_ON, value).apply()
    }
}
