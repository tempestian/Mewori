package com.mewori.app.feature.widget

import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.mewori.app.R
import com.mewori.app.core.util.ThemePrefsCache
import com.mewori.app.data.local.datastore.AppColorTheme
import com.mewori.app.data.local.datastore.PaperToneMode
import com.mewori.app.data.local.datastore.ThemeMode

data class WidgetResolvedColors(
    val bg: Int,
    val border: Int,
    val cardInner: Int,
    val cardBorder: Int,
    val pillBg: Int,
    val accent: Int,
    val inkPrimary: Int,
    val inkSecondary: Int,
    val inkMuted: Int,
    val error: Int,
    val errorBg: Int,
)

object WidgetThemeHelper {

    fun resolve(context: Context): WidgetResolvedColors {
        val cached = ThemePrefsCache.read(context)
        val systemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val isAmoled = cached.themeMode == ThemeMode.AMOLED
        val isDark = when (cached.themeMode) {
            ThemeMode.SYSTEM -> systemDark
            ThemeMode.LIGHT -> false
            ThemeMode.DARK,
            ThemeMode.AMOLED,
            -> true
        }

        val accent = resolveAccentColor(context, cached.colorTheme, isDark)
        val classicPaper = cached.paperToneMode == PaperToneMode.CLASSIC_NOTEBOOK
        return when {
            isDark && isAmoled -> WidgetResolvedColors(
                bg = Color.BLACK,
                border = blend(0xFF2E2A2E.toInt(), accent, 0.32f),
                cardInner = if (classicPaper) 0xFF0B0B0D.toInt() else blend(0xFF0E0C0E.toInt(), accent, 0.06f),
                cardBorder = blend(0xFF262226.toInt(), accent, 0.22f),
                pillBg = blend(0xFF141114.toInt(), accent, 0.26f),
                accent = accent,
                inkPrimary = 0xFFF7F0F2.toInt(),
                inkSecondary = 0xFFCBBCC2.toInt(),
                inkMuted = 0xFF96878D.toInt(),
                error = 0xFFFF8A80.toInt(),
                errorBg = blend(0xFF141114.toInt(), 0xFFFF8A80.toInt(), 0.24f),
            )
            isDark -> WidgetResolvedColors(
                bg = blend(0xFF1A1618.toInt(), accent, 0.08f),
                border = blend(0xFF3A3034.toInt(), accent, 0.34f),
                cardInner = if (classicPaper) blend(0xFF211D1C.toInt(), accent, 0.03f) else blend(0xFF241E21.toInt(), accent, 0.09f),
                cardBorder = blend(0xFF3E3338.toInt(), accent, 0.22f),
                pillBg = blend(0xFF292126.toInt(), accent, 0.28f),
                accent = accent,
                inkPrimary = 0xFFF5ECEF.toInt(),
                inkSecondary = 0xFFCBBAC0.toInt(),
                inkMuted = 0xFF9C8A90.toInt(),
                error = 0xFFFF8A80.toInt(),
                errorBg = blend(0xFF292126.toInt(), 0xFFFF8A80.toInt(), 0.24f),
            )
            else -> WidgetResolvedColors(
                bg = blend(0xFFFFFBF6.toInt(), accent, 0.065f),
                border = blend(0xFFEBDCD5.toInt(), accent, 0.45f),
                cardInner = if (classicPaper) blend(0xFFFFF7EB.toInt(), accent, 0.02f) else blend(0xFFFFFFFF.toInt(), accent, 0.035f),
                cardBorder = blend(0xFFECE0D6.toInt(), accent, 0.20f),
                pillBg = blend(0xFFFFFFFF.toInt(), accent, 0.18f),
                accent = accent,
                inkPrimary = 0xFF342928.toInt(),
                inkSecondary = 0xFF6B5754.toInt(),
                inkMuted = 0xFF9C8784.toInt(),
                error = 0xFFC94A4A.toInt(),
                errorBg = blend(0xFFFFFFFF.toInt(), 0xFFC94A4A.toInt(), 0.16f),
            )
        }
    }

    fun applyCardChrome(views: RemoteViews, colors: WidgetResolvedColors) {
        views.setInt(R.id.widget_bg_fill, "setColorFilter", colors.bg)
        views.setInt(R.id.widget_bg_stroke, "setColorFilter", colors.border)
    }

    fun applyPill(views: RemoteViews, bgId: Int, textId: Int, colors: WidgetResolvedColors) {
        views.setInt(bgId, "setColorFilter", colors.pillBg)
        views.setTextColor(textId, colors.accent)
    }

    fun applyInnerCard(views: RemoteViews, colors: WidgetResolvedColors) {
        views.setInt(R.id.widget_inner_fill, "setColorFilter", colors.cardInner)
        views.setInt(R.id.widget_inner_stroke, "setColorFilter", colors.cardBorder)
    }

    fun applyProgressColors(views: RemoteViews, progressBarId: Int, colors: WidgetResolvedColors) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setColorStateList(
                progressBarId,
                "setProgressTintList",
                ColorStateList.valueOf(colors.accent),
            )
            views.setColorStateList(
                progressBarId,
                "setProgressBackgroundTintList",
                ColorStateList.valueOf(colors.pillBg),
            )
        }
    }

    private fun resolveAccentColor(
        context: Context,
        colorTheme: AppColorTheme,
        isDark: Boolean,
    ): Int {
        if (colorTheme == AppColorTheme.WALLPAPER && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val resId = if (isDark) {
                android.R.color.system_accent1_200
            } else {
                android.R.color.system_accent1_600
            }
            return runCatching { ContextCompat.getColor(context, resId) }
                .getOrDefault(if (isDark) 0xFFF2A4BA.toInt() else 0xFFD67A95.toInt())
        }
        return when (colorTheme) {
            AppColorTheme.SAKURA,
            AppColorTheme.WALLPAPER,
            -> if (isDark) 0xFFF2A4BA.toInt() else 0xFFD67A95.toInt()
            AppColorTheme.CRIMSON -> if (isDark) 0xFFF28B99.toInt() else 0xFFC44354.toInt()
            AppColorTheme.CORAL -> if (isDark) 0xFFF59F8E.toInt() else 0xFFD46854.toInt()
            AppColorTheme.AMBER -> if (isDark) 0xFFF0C06B.toInt() else 0xFFBA7F24.toInt()
            AppColorTheme.SAGE -> if (isDark) 0xFF8CD0B4.toInt() else 0xFF4B876F.toInt()
            AppColorTheme.OCEAN -> if (isDark) 0xFF8CC2EC.toInt() else 0xFF457BA6.toInt()
            AppColorTheme.LAVENDER -> if (isDark) 0xFFC4B0F5.toInt() else 0xFF7A61B3.toInt()
        }
    }

    private fun blend(base: Int, target: Int, ratio: Float): Int {
        val clamped = ratio.coerceIn(0f, 1f)
        val inv = 1f - clamped
        val r = (Color.red(base) * inv + Color.red(target) * clamped).toInt().coerceIn(0, 255)
        val g = (Color.green(base) * inv + Color.green(target) * clamped).toInt().coerceIn(0, 255)
        val b = (Color.blue(base) * inv + Color.blue(target) * clamped).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }
}
