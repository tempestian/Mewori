package com.mewori.app.core.util

import android.content.Context
import android.graphics.Typeface
import androidx.compose.ui.text.font.FontFamily
import com.mewori.app.R
import java.util.concurrent.ConcurrentHashMap

data class NotebookFontOption(
    val id: String?,
    val label: String,
    val isAssetFont: Boolean,
)

object AssetFontLoader {

    private const val FONTS_DIR = "fonts"
    private const val BUILTIN_SERIF = "__builtin_serif__"
    private const val BUILTIN_CURSIVE = "__builtin_cursive__"

    private val fontCache = ConcurrentHashMap<String, FontFamily>()

    fun availableFonts(context: Context): List<NotebookFontOption> {
        val base = mutableListOf(
            NotebookFontOption(
                id = null,
                label = context.getString(R.string.font_default_sans),
                isAssetFont = false,
            ),
            NotebookFontOption(
                id = BUILTIN_SERIF,
                label = context.getString(R.string.font_builtin_serif),
                isAssetFont = false,
            ),
            NotebookFontOption(
                id = BUILTIN_CURSIVE,
                label = context.getString(R.string.font_builtin_cursive),
                isAssetFont = false,
            ),
        )

        val assetFiles = runCatching {
            context.assets.list(FONTS_DIR).orEmpty()
                .filter { it.endsWith(".ttf", ignoreCase = true) || it.endsWith(".otf", ignoreCase = true) }
                .sorted()
        }.getOrDefault(emptyList())

        assetFiles.forEach { fileName ->
            val readableName = fileName
                .substringBeforeLast('.')
                .replace('_', ' ')
                .replace('-', ' ')
            base += NotebookFontOption(
                id = fileName,
                label = readableName,
                isAssetFont = true,
            )
        }
        return base
    }

    fun resolveFontFamily(context: Context, fontId: String?): FontFamily {
        if (fontId.isNullOrBlank()) return FontFamily.SansSerif
        if (fontId == BUILTIN_SERIF) return FontFamily.Serif
        if (fontId == BUILTIN_CURSIVE) return FontFamily.Cursive
        if (fontId.contains('/') || fontId.contains('\\') || fontId.contains("..")) {
            return FontFamily.SansSerif
        }

        fontCache[fontId]?.let { return it }

        val loaded = runCatching {
            val typeface = Typeface.createFromAsset(context.assets, "$FONTS_DIR/$fontId")
            FontFamily(typeface)
        }.getOrNull() ?: return FontFamily.SansSerif

        return fontCache.computeIfAbsent(fontId) { loaded }
    }
}
