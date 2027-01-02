package com.mewori.app.domain.model

import androidx.annotation.StringRes
import com.mewori.app.R

enum class PageTemplate(
    val id: String,
    @StringRes val labelRes: Int,
) {
    CREAM_LINED("cream_lined", R.string.template_cream_lined),
    CREAM_DOTTED("cream_dotted", R.string.template_cream_dotted),
    PASTEL_GRID("pastel_grid", R.string.template_pastel_grid),
    BLANK("blank", R.string.template_blank),
    SAKURA_BLOSSOM("sakura_blossom", R.string.template_sakura_blossom),
    LAVENDER_LINED("lavender_lined", R.string.template_lavender_lined);

    companion object {
        fun fromId(id: String?): PageTemplate {
            return entries.firstOrNull { it.id == id } ?: CREAM_LINED
        }
    }
}
