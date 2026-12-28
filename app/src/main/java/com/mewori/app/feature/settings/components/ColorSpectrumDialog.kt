package com.mewori.app.feature.settings.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mewori.app.R
import com.mewori.app.ui.theme.MeworiThemeTokens
import java.util.Locale
import kotlin.math.abs

private val QUICK_SPECTRUM_PRESETS = listOf(
    0xFFD63864L,
    0xFF00B8FFL,
    0xFF8B5CF6L,
    0xFF10B981L,
    0xFFF59E0BL,
    0xFFEC4899L,
    0xFFEF4444L,
    0xFF06B6D4L,
)

private fun colorsMatch(argbA: Int, argbB: Int, tolerance: Int = 2): Boolean =
    abs(AndroidColor.red(argbA) - AndroidColor.red(argbB)) <= tolerance &&
        abs(AndroidColor.green(argbA) - AndroidColor.green(argbB)) <= tolerance &&
        abs(AndroidColor.blue(argbA) - AndroidColor.blue(argbB)) <= tolerance

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorSpectrumDialog(
    title: String,
    initialColorArgb: Long,
    onColorSelected: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MeworiThemeTokens.colors
    val haptics = LocalHapticFeedback.current
    val initialHsv = remember(initialColorArgb) {
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(initialColorArgb.toInt(), hsv)
        hsv
    }

    var hue by remember(initialColorArgb) { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember(initialColorArgb) { mutableFloatStateOf(initialHsv[1].coerceIn(0f, 1f)) }
    var value by remember(initialColorArgb) { mutableFloatStateOf(initialHsv[2].coerceIn(0f, 1f)) }

    val selectedColorInt = AndroidColor.HSVToColor(floatArrayOf(hue, saturation, value))
    val selectedColor = Color(selectedColorInt)
    val selectedColorLong = selectedColorInt.toLong() and 0xFFFFFFFFL
    val hexLabel = String.format(Locale.US, "#%06X", 0xFFFFFF and selectedColorInt)
    val customColorDesc = stringResource(id = R.string.reminder_color_custom)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.paperSurface,
        shape = MaterialTheme.shapes.large,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = hexLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                        ),
                        color = colors.inkSecondary,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(selectedColor)
                            .border(1.5.dp, colors.paperLine, CircleShape),
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val pureHueColor = Color(AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 1f)))
                val reticleInsetDp = 12.dp

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(194.dp)
                        .semantics {
                            contentDescription = customColorDesc
                            stateDescription = hexLabel
                        }
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val insetPx = reticleInsetDp.toPx()
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()

                                fun updateSv(position: Offset) {
                                    val usableWidth = (size.width - insetPx * 2f).coerceAtLeast(1f)
                                    val usableHeight = (size.height - insetPx * 2f).coerceAtLeast(1f)
                                    saturation = ((position.x - insetPx) / usableWidth).coerceIn(0f, 1f)
                                    value = 1f - ((position.y - insetPx) / usableHeight).coerceIn(0f, 1f)
                                }

                                updateSv(down.position)
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                        ?: event.changes.firstOrNull()
                                        ?: break
                                    if (!change.pressed) break
                                    change.consume()
                                    updateSv(change.position)
                                }
                            }
                        },
                ) {
                    val insetPx = reticleInsetDp.toPx()
                    val panelWidth = (size.width - insetPx * 2f).coerceAtLeast(1f)
                    val panelHeight = (size.height - insetPx * 2f).coerceAtLeast(1f)
                    val panelTopLeft = Offset(insetPx, insetPx)
                    val panelSize = Size(panelWidth, panelHeight)
                    val cornerRadius = CornerRadius(14.dp.toPx())
                    val panelPath = Path().apply {
                        addRoundRect(
                            RoundRect(
                                rect = Rect(offset = panelTopLeft, size = panelSize),
                                cornerRadius = cornerRadius,
                            ),
                        )
                    }

                    clipPath(panelPath) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.White, pureHueColor),
                                startX = insetPx,
                                endX = insetPx + panelWidth,
                            ),
                            topLeft = panelTopLeft,
                            size = panelSize,
                        )
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black),
                                startY = insetPx,
                                endY = insetPx + panelHeight,
                            ),
                            topLeft = panelTopLeft,
                            size = panelSize,
                        )
                    }
                    drawRoundRect(
                        color = colors.paperLine,
                        topLeft = panelTopLeft,
                        size = panelSize,
                        cornerRadius = cornerRadius,
                        style = Stroke(width = 1.dp.toPx()),
                    )

                    val cx = insetPx + saturation * panelWidth
                    val cy = insetPx + (1f - value) * panelHeight
                    drawCircle(
                        color = Color.White,
                        radius = 9.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.5.dp.toPx()),
                    )
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.5f),
                        radius = 11.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.25.dp.toPx()),
                    )
                }

                val rainbowColors = remember {
                    listOf(
                        Color(0xFFFF0000),
                        Color(0xFFFFFF00),
                        Color(0xFF00FF00),
                        Color(0xFF00FFFF),
                        Color(0xFF0000FF),
                        Color(0xFFFF00FF),
                        Color(0xFFFF0000),
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .semantics {
                            contentDescription = title
                            stateDescription = "${hue.toInt()}°, $hexLabel"
                        }
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val insetPx = reticleInsetDp.toPx()
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()

                                fun updateHue(position: Offset) {
                                    val usableWidth = (size.width - insetPx * 2f).coerceAtLeast(1f)
                                    hue = (((position.x - insetPx) / usableWidth).coerceIn(0f, 1f)) * 360f
                                }

                                updateHue(down.position)
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                        ?: event.changes.firstOrNull()
                                        ?: break
                                    if (!change.pressed) break
                                    change.consume()
                                    updateHue(change.position)
                                }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        val insetPx = reticleInsetDp.toPx()
                        val trackWidth = (size.width - insetPx * 2f).coerceAtLeast(1f)
                        val trackHeight = 24.dp.toPx()
                        val trackTop = (size.height - trackHeight) / 2f
                        val trackTopLeft = Offset(insetPx, trackTop)
                        val trackSize = Size(trackWidth, trackHeight)
                        val trackCornerRadius = CornerRadius(trackHeight / 2f)

                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = rainbowColors,
                                startX = insetPx,
                                endX = insetPx + trackWidth,
                            ),
                            topLeft = trackTopLeft,
                            size = trackSize,
                            cornerRadius = trackCornerRadius,
                        )
                        drawRoundRect(
                            color = colors.paperLine,
                            topLeft = trackTopLeft,
                            size = trackSize,
                            cornerRadius = trackCornerRadius,
                            style = Stroke(width = 1.dp.toPx()),
                        )

                        val hx = insetPx + (hue / 360f).coerceIn(0f, 1f) * trackWidth
                        val hy = size.height / 2f
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.55f),
                            radius = 11.dp.toPx(),
                            center = Offset(hx, hy),
                            style = Stroke(width = 1.5.dp.toPx()),
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 9.dp.toPx(),
                            center = Offset(hx, hy),
                            style = Stroke(width = 2.5.dp.toPx()),
                        )
                    }
                }

                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    QUICK_SPECTRUM_PRESETS.forEach { presetArgb ->
                        val presetColor = Color(presetArgb)
                        val presetInt = presetColor.toArgb()
                        val isPicked = colorsMatch(presetInt, selectedColorInt)
                        val presetHex = String.format(Locale.US, "#%06X", 0xFFFFFF and presetInt)
                        val checkmarkTint = if (presetColor.luminance() > 0.179f) {
                            Color(0xFF1A1414)
                        } else {
                            Color.White
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .semantics { contentDescription = presetHex }
                                .selectable(
                                    selected = isPicked,
                                    role = Role.RadioButton,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val hsv = FloatArray(3)
                                        AndroidColor.colorToHSV(presetArgb.toInt(), hsv)
                                        hue = hsv[0]
                                        saturation = hsv[1]
                                        value = hsv[2]
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(presetColor)
                                    .border(
                                        border = BorderStroke(
                                            width = if (isPicked) 2.5.dp else 1.dp,
                                            color = if (isPicked) colors.inkPrimary else colors.paperLine,
                                        ),
                                        shape = CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isPicked) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = checkmarkTint,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onColorSelected(selectedColorLong) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.sakuraDeep,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Text(text = stringResource(id = R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.action_cancel), color = colors.inkSecondary)
            }
        },
    )
}
