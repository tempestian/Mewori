package com.mewori.app.core.util

import android.content.Context
import com.mewori.app.data.local.datastore.AppColorTheme
import com.mewori.app.data.local.datastore.PaperToneMode
import com.mewori.app.data.local.datastore.ThemeMode

data class CachedThemePrefs(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val colorTheme: AppColorTheme = AppColorTheme.SAKURA,
    val paperToneMode: PaperToneMode = PaperToneMode.CLASSIC_NOTEBOOK,
)

object ThemePrefsCache {

    private const val PREFS_NAME = "mewori_theme_cache"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_COLOR_THEME = "color_theme"
    private const val KEY_PAPER_TONE_MODE = "paper_tone_mode"

    fun read(context: Context): CachedThemePrefs {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val mode = sp.getString(KEY_THEME_MODE, null)?.let { raw ->
            runCatching { ThemeMode.valueOf(raw) }.getOrNull()
        } ?: ThemeMode.SYSTEM
        val palette = AppColorTheme.fromName(sp.getString(KEY_COLOR_THEME, null))
            ?: AppColorTheme.SAKURA
        val paperTone = PaperToneMode.fromName(sp.getString(KEY_PAPER_TONE_MODE, null))
        return CachedThemePrefs(
            themeMode = mode,
            colorTheme = palette,
            paperToneMode = paperTone,
        )
    }

    fun saveThemeMode(context: Context, mode: ThemeMode) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, mode.name)
            .apply()
    }

    fun saveColorTheme(context: Context, colorTheme: AppColorTheme) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_COLOR_THEME, colorTheme.name)
            .apply()
    }

    fun savePaperToneMode(context: Context, paperToneMode: PaperToneMode) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PAPER_TONE_MODE, paperToneMode.name)
            .apply()
    }

    fun save(
        context: Context,
        mode: ThemeMode,
        colorTheme: AppColorTheme,
        paperToneMode: PaperToneMode = PaperToneMode.CLASSIC_NOTEBOOK,
    ) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, mode.name)
            .putString(KEY_COLOR_THEME, colorTheme.name)
            .putString(KEY_PAPER_TONE_MODE, paperToneMode.name)
            .apply()
    }

    fun clear(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }

    fun clearSync(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }
}
