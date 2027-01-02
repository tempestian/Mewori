// Desktop stand-ins for the few Android types that the shared app files mention.
@file:Suppress("PackageDirectoryMismatch", "UNUSED_PARAMETER")

package com.mewori.app.core.util

import android.content.Context

object LocalPhotoStorage {
    private fun owned(context: Context, path: String?): java.io.File? {
        if (path.isNullOrBlank()) return null
        val file = java.io.File(path).canonicalFile
        return file.takeIf { it.path.startsWith(context.filesDir.canonicalPath + java.io.File.separator) }
    }

    fun isOwnedAlarmSoundPath(context: Context, path: String?): Boolean = owned(context, path) != null

    fun deleteLocalFiles(context: Context, vararg paths: String?) {
        paths.forEach { owned(context, it)?.delete() }
    }

    fun deleteLocalImage(context: Context, path: String?) = deleteLocalFiles(context, path)
}

object AppLocaleManager {
    fun wrapForWidgets(context: Context): Context = context
}

object BackupManager {
    const val isRestartPending: Boolean = false
}

/** Android caches a few preferences for widgets and startup; desktop has neither. */
object ThemePrefsCache {
    fun saveIfChanged(vararg values: Any?) = Unit
    fun readSnoozeMinutes(context: Context): Any? = null
    fun saveSnoozeMinutes(vararg values: Any?) = Unit
    fun readCalendarSystem(context: Context): Any? = null
    fun saveCalendarSystem(vararg values: Any?) = Unit
    fun readUse24HourTime(context: Context): Any? = null
    fun saveUse24HourTime(vararg values: Any?) = Unit
    fun readWeekStartsOnMonday(context: Context): Any? = null
    fun saveWeekStartsOnMonday(vararg values: Any?) = Unit
    fun saveThemeMode(vararg values: Any?) = Unit
    fun saveColorTheme(vararg values: Any?) = Unit
    fun savePaperToneMode(vararg values: Any?) = Unit
    fun saveShowCornerCat(vararg values: Any?) = Unit
    fun saveCornerCatStickerId(vararg values: Any?) = Unit
    fun saveAppIconShowCat(vararg values: Any?) = Unit
    fun saveAppLockEnabled(vararg values: Any?) = Unit
}
