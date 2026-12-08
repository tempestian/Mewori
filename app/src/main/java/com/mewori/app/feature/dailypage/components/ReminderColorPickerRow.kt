package com.mewori.app.feature.dailypage.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mewori.app.R
import com.mewori.app.feature.settings.components.ColorSpectrumDialog
import com.mewori.app.ui.theme.MeworiThemeTokens

private val REMINDER_COLOR_PRESETS = listOf(
    0xFFD67A95L, // Sakura
    0xFFE87E84L, // Coral
    0xFFF59E0BL, // Amber
    0xFF10B981L, // Mint Green
    0xFF00B8FFL, // Neon Blue
    0xFF6366F1L, // Indigo
    0xFF8B5CF6L, // Lavender
    0xFFEC4899L, // Rose
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReminderColorPickerRow(
    selectedColorArgb: Long?,
    onColorSelected: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MeworiThemeTokens.colors
    var showSpectrum by remember { mutableStateOf(false) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(id = R.string.reminder_color_label),
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkSecondary,
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Default / no custom color
            val isDefault = selectedColorArgb == null
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(colors.paperElevated)
                    .border(
                        width = if (isDefault) 2.5.dp else 1.dp,
                        color = if (isDefault) colors.sakuraDeep else colors.paperLine,
                        shape = CircleShape,
                    )
                    .clickable { onColorSelected(null) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Block,
                    contentDescription = stringResource(id = R.string.reminder_color_default),
                    tint = colors.inkMuted,
                    modifier = Modifier.size(15.dp),
                )
            }

            REMINDER_COLOR_PRESETS.forEach { preset ->
                val isSelected = selectedColorArgb == preset
                val swatchColor = Color(preset)
                val iconTint = if (swatchColor.luminance() > 0.5f) Color.Black else Color.White
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(swatchColor)
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) colors.inkPrimary else colors.paperLine,
                            shape = CircleShape,
                        )
                        .semantics { selected = isSelected }
                        .clickable { onColorSelected(preset) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            // Custom HSV spectrum picker
            val isCustom = selectedColorArgb != null && selectedColorArgb !in REMINDER_COLOR_PRESETS
            val customBg = if (isCustom) Color(selectedColorArgb) else colors.sakuraSoft
            val customTint = if (isCustom) {
                if (customBg.luminance() > 0.5f) Color.Black else Color.White
            } else {
                colors.sakuraDeep
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(customBg)
                    .border(
                        width = if (isCustom) 2.5.dp else 1.dp,
                        color = if (isCustom) colors.inkPrimary else colors.sakuraDeep.copy(alpha = 0.5f),
                        shape = CircleShape,
                    )
                    .semantics { selected = isCustom }
                    .clickable { showSpectrum = true },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Palette,
                    contentDescription = stringResource(id = R.string.reminder_color_custom),
                    tint = customTint,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }

    if (showSpectrum) {
        val defaultArgb = colors.sakuraDeep.toArgb().toLong() and 0xFFFFFFFFL
        ColorSpectrumDialog(
            title = stringResource(id = R.string.reminder_color_dialog_title),
            initialColorArgb = selectedColorArgb ?: defaultArgb,
            onColorSelected = { picked ->
                onColorSelected(picked)
                showSpectrum = false
            },
            onDismiss = { showSpectrum = false },
        )
    }
}
