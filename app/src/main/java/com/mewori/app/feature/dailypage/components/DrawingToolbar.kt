package com.mewori.app.feature.dailypage.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.BorderColor
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mewori.app.R
import com.mewori.app.domain.model.MeworiPenPalette
import com.mewori.app.domain.model.PenToolType
import com.mewori.app.ui.theme.MeworiThemeTokens
import java.util.Locale

@Composable
fun DrawingToolbar(
    activeTool: PenToolType,
    activeColorArgb: Long,
    activeWidthDp: Float,
    eraseWholeStroke: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    onSelectTool: (PenToolType) -> Unit,
    onSelectColor: (Long) -> Unit,
    onWidthChange: (Float) -> Unit,
    onToggleEraseWholeStroke: (Boolean) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    modifier: Modifier = Modifier,
    onDone: (() -> Unit)? = null,
) {
    val colors = MeworiThemeTokens.colors
    val haptic = LocalHapticFeedback.current

    Surface(
        shape = MaterialTheme.shapes.large,
        color = colors.paperSurface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, colors.paperLine),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PenToolButton(
                        icon = Icons.Outlined.Create,
                        label = stringResource(id = PenToolType.PEN.labelRes),
                        selected = activeTool == PenToolType.PEN,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTool(PenToolType.PEN)
                        },
                    )
                    PenToolButton(
                        icon = Icons.Outlined.Edit,
                        label = stringResource(id = PenToolType.PENCIL.labelRes),
                        selected = activeTool == PenToolType.PENCIL,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTool(PenToolType.PENCIL)
                        },
                    )
                    PenToolButton(
                        icon = Icons.Outlined.BorderColor,
                        label = stringResource(id = PenToolType.HIGHLIGHTER.labelRes),
                        selected = activeTool == PenToolType.HIGHLIGHTER,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTool(PenToolType.HIGHLIGHTER)
                        },
                    )
                    PenToolButton(
                        icon = Icons.Outlined.AutoFixHigh,
                        label = stringResource(id = PenToolType.ERASER.labelRes),
                        selected = activeTool == PenToolType.ERASER,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTool(PenToolType.ERASER)
                        },
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onUndo()
                        },
                        enabled = canUndo,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = stringResource(id = R.string.cd_undo),
                            tint = if (canUndo) colors.inkPrimary else colors.inkMuted.copy(alpha = 0.4f),
                        )
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRedo()
                        },
                        enabled = canRedo,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Redo,
                            contentDescription = stringResource(id = R.string.cd_redo),
                            tint = if (canRedo) colors.inkPrimary else colors.inkMuted.copy(alpha = 0.4f),
                        )
                    }
                    if (onDone != null) {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDone()
                            },
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(colors.sakuraDeep),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = stringResource(id = R.string.action_ok),
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (activeTool == PenToolType.ERASER) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(MaterialTheme.shapes.small)
                        .toggleable(
                            value = eraseWholeStroke,
                            role = Role.Switch,
                            onValueChange = { next ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleEraseWholeStroke(next)
                            },
                        )
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(id = R.string.drawing_erase_whole_stroke),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                    )
                    Switch(
                        checked = eraseWholeStroke,
                        onCheckedChange = null,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = colors.sakuraDeep,
                        ),
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MeworiPenPalette.penColors.forEach { argb ->
                        val isSelected = activeColorArgb == argb
                        val hexLabel = remember(argb) {
                            String.format(Locale.ROOT, "#%06X", argb and 0xFFFFFFL)
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .semantics { contentDescription = hexLabel }
                                .selectable(
                                    selected = isSelected,
                                    role = Role.RadioButton,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectColor(argb)
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isSelected) 30.dp else 26.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) colors.inkPrimary else colors.paperLine,
                                        shape = CircleShape,
                                    ),
                            )
                        }
                    }
                }
            }

            val valueRange = when (activeTool) {
                PenToolType.HIGHLIGHTER -> 10f..28f
                PenToolType.ERASER -> 12f..34f
                else -> 1.5f..10f
            }
            val thicknessLabel = stringResource(id = R.string.drawing_thickness_label)
            val clampedWidth = activeWidthDp.coerceIn(valueRange.start, valueRange.endInclusive)
            val previewDotSize = when (activeTool) {
                PenToolType.ERASER -> clampedWidth.coerceIn(8f, 28f).dp
                PenToolType.HIGHLIGHTER -> clampedWidth.coerceIn(8f, 26f).dp
                else -> (clampedWidth * 2f).coerceIn(4f, 20f).dp
            }
            val previewDotColor = if (activeTool == PenToolType.ERASER) {
                colors.inkMuted.copy(alpha = 0.45f)
            } else {
                Color(activeColorArgb).copy(alpha = activeTool.defaultAlpha)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = thicknessLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary,
                )
                Box(
                    modifier = Modifier.size(30.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(previewDotSize)
                            .clip(CircleShape)
                            .background(previewDotColor)
                            .border(
                                width = 1.dp,
                                color = colors.paperLine,
                                shape = CircleShape,
                            ),
                    )
                }
                Slider(
                    value = clampedWidth,
                    onValueChange = onWidthChange,
                    valueRange = valueRange,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { contentDescription = thicknessLabel },
                    colors = SliderDefaults.colors(
                        thumbColor = colors.sakuraDeep,
                        activeTrackColor = colors.sakuraPink,
                    ),
                )
            }
        }
    }
}

@Composable
private fun PenToolButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MeworiThemeTokens.colors
    val containerColor by animateColorAsState(
        targetValue = if (selected) colors.sakuraSoft else Color.Transparent,
        label = "pen_tool_bg",
    )
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.small)
            .background(containerColor)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) colors.inkPrimary else colors.inkSecondary,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) colors.inkPrimary else colors.inkSecondary,
            maxLines = 1,
            softWrap = false,
        )
    }
}
