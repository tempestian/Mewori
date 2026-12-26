package com.mewori.app.feature.habit.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mewori.app.R
import com.mewori.app.core.util.LocalUse24HourTime
import com.mewori.app.domain.model.HabitDayEntry
import com.mewori.app.domain.model.HabitFrequencyMode
import com.mewori.app.domain.model.HabitItem
import com.mewori.app.domain.model.HabitLogStatus
import com.mewori.app.domain.model.HabitMiniDay
import com.mewori.app.domain.model.HabitTargetType
import com.mewori.app.domain.model.HabitType
import java.time.LocalDate
import java.time.format.TextStyle
import com.mewori.app.feature.dailypage.components.ensureLegibleAccent
import com.mewori.app.feature.dailypage.components.repeatDisplayLabel
import com.mewori.app.ui.theme.MeworiThemeTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitRowItem(
    entry: HabitDayEntry,
    onToggleYesNo: () -> Unit,
    onAdjustCount: (Double) -> Unit,
    onSetCountValue: (Double) -> Unit,
    onSetStatus: (HabitLogStatus, String?) -> Unit,
    onOpenDetails: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
    startPadding: Dp = 48.dp,
    dateBadgeLabel: String? = null,
    onArchiveClick: (() -> Unit)? = null,
    showRecentStrip: Boolean = false,
    canMoveUp: Boolean = false,
    canMoveDown: Boolean = false,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    readOnly: Boolean = false,
) {
    val colors = MeworiThemeTokens.colors
    val isDarkTheme = MeworiThemeTokens.isDarkTheme
    val habit = entry.habit
    var showMenu by remember { mutableStateOf(false) }
    var showValueDialog by rememberSaveable { mutableStateOf(false) }

    val customAccent = habit.colorArgb?.let {
        ensureLegibleAccent(
            accent = Color(it),
            surface = colors.paperSurface,
            elevated = colors.paperElevated,
            isDarkTheme = isDarkTheme,
        )
    }
    val effectiveAccent = customAccent ?: colors.sakuraDeep
    val effectiveSoft = customAccent?.copy(alpha = if (isDarkTheme) 0.22f else 0.16f) ?: colors.sakuraSoft
    val isDone = entry.isDone
    val isSkipped = entry.isSkipped
    val isOverLimit = entry.isOverLimit
    val repeatText = if (habit.isFlexible) {
        when (habit.frequencyMode) {
            HabitFrequencyMode.FLEXIBLE_WEEKLY -> stringResource(
                id = R.string.habit_freq_weekly_short,
                habit.effectiveFrequencyTargetCount,
            )
            HabitFrequencyMode.FLEXIBLE_MONTHLY -> stringResource(
                id = R.string.habit_freq_monthly_short,
                habit.effectiveFrequencyTargetCount,
            )
            HabitFrequencyMode.FIXED_SCHEDULE -> ""
        }
    } else {
        repeatDisplayLabel(habit.effectiveRepeatRule, habit.selectedWeekdays)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetails)
            .padding(start = startPadding, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (customAccent != null) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(customAccent),
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        if (habit.habitType == HabitType.YES_NO) {
            HabitStatusCheckBox(
                isDone = isDone,
                isSkipped = isSkipped,
                accentColor = effectiveAccent,
                accentSoftColor = effectiveSoft,
                onToggle = { if (!readOnly) onToggleYesNo() },
            )
            Spacer(modifier = Modifier.width(4.dp))
        } else {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        when {
                            isOverLimit -> colors.alarmCoral
                            isDone -> effectiveAccent
                            else -> effectiveSoft
                        },
                    )
                    .toggleable(
                        value = isDone,
                        enabled = !readOnly,
                        role = Role.Checkbox,
                        onValueChange = {
                            if (isDone) {
                                onSetStatus(HabitLogStatus.NOT_DONE, null)
                            } else {
                                onSetStatus(HabitLogStatus.DONE, null)
                            }
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isDone) Icons.Outlined.CheckCircle else Icons.Outlined.Repeat,
                    contentDescription = stringResource(
                        id = if (isDone) R.string.habit_action_clear_status else R.string.habit_status_done,
                    ),
                    tint = if (isDone || isOverLimit) colors.paperElevated else effectiveAccent,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = habit.title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                ),
                color = when {
                    isDone || isSkipped -> colors.inkMuted
                    else -> colors.inkPrimary
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (habit.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = habit.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary.copy(alpha = if (isDone || isSkipped) 0.6f else 1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (habit.habitType == HabitType.COUNTABLE && !isSkipped) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.paperElevated,
                        border = BorderStroke(1.dp, colors.paperLine),
                        modifier = Modifier
                            .size(34.dp)
                            .alpha(if (readOnly) 0.45f else 1f)
                            .clickable(enabled = !readOnly && entry.currentValue > 0.0) {
                                onAdjustCount(-habit.effectiveStepValue)
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = stringResource(id = R.string.habit_decrement),
                                tint = if (!readOnly && entry.currentValue > 0.0) colors.inkPrimary else colors.inkMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = when {
                            isOverLimit -> colors.alarmCoral.copy(alpha = 0.16f)
                            isDone -> effectiveSoft
                            else -> colors.paperElevated
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                isOverLimit -> colors.alarmCoral
                                isDone -> effectiveAccent
                                else -> colors.paperLine
                            },
                        ),
                        modifier = Modifier.clickable(enabled = !readOnly) { showValueDialog = true },
                    ) {
                        val valueLabel = buildString {
                            append(HabitItem.formatValue(entry.currentValue))
                            append(if (habit.targetType == HabitTargetType.AT_MOST) " / ≤" else " / ")
                            append(HabitItem.formatValue(habit.effectiveTargetValue))
                            if (habit.unit.isNotBlank()) {
                                append(" ")
                                append(habit.unit)
                            }
                        }
                        Text(
                            text = valueLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = when {
                                isOverLimit -> colors.alarmCoral
                                isDone -> effectiveAccent
                                else -> colors.inkPrimary
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = effectiveSoft,
                        border = BorderStroke(1.dp, effectiveAccent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .size(34.dp)
                            .alpha(if (readOnly) 0.45f else 1f)
                            .clickable(enabled = !readOnly) { onAdjustCount(habit.effectiveStepValue) },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(id = R.string.habit_increment),
                                tint = effectiveAccent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { entry.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (isOverLimit) colors.alarmCoral else effectiveAccent,
                    trackColor = colors.paperLine,
                )
            }

            if (showRecentStrip && entry.recentSevenDays.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                RecentSevenDayStrip(
                    days = entry.recentSevenDays,
                    accentColor = effectiveAccent,
                )
            }

            if (entry.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EditNote,
                        contentDescription = null,
                        tint = colors.inkMuted,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = entry.note,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.habit_badge_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = effectiveAccent,
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(effectiveSoft)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                )

                if (dateBadgeLabel != null) {
                    Text(
                        text = dateBadgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = effectiveAccent,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(effectiveSoft)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }

                entry.periodTargetCount?.let { targetCount ->
                    val metPeriod = entry.periodDoneCount >= targetCount
                    val periodLabel = stringResource(
                        id = if (habit.frequencyMode == HabitFrequencyMode.FLEXIBLE_WEEKLY) {
                            R.string.habit_period_progress_week
                        } else {
                            R.string.habit_period_progress_month
                        },
                        entry.periodDoneCount,
                        targetCount,
                    )
                    Text(
                        text = periodLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (metPeriod) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (metPeriod) effectiveAccent else colors.inkSecondary,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(if (metPeriod) effectiveSoft else colors.paperElevated)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }

                if (entry.currentStreak > 0) {
                    Text(
                        text = stringResource(id = R.string.habit_streak_badge, entry.currentStreak),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.inkPrimary,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(colors.paperElevated)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }

                if (isSkipped) {
                    Text(
                        text = stringResource(id = R.string.habit_status_skipped),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(colors.paperElevated)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                } else if (entry.status == HabitLogStatus.CUSTOM && !entry.customStateLabel.isNullOrBlank()) {
                    Text(
                        text = entry.customStateLabel!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = effectiveAccent,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(effectiveSoft)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }

                habit.formattedAlarmTime(LocalUse24HourTime.current)?.let { alarmTime ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(effectiveSoft)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Alarm,
                            contentDescription = null,
                            tint = effectiveAccent,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = alarmTime,
                            style = MaterialTheme.typography.labelSmall,
                            color = effectiveAccent,
                        )
                    }
                }

                if (repeatText.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(colors.paperElevated)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Repeat,
                            contentDescription = null,
                            tint = colors.inkSecondary,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = repeatText,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary,
                        )
                    }
                }
            }
        }

        if (!readOnly) {
            Box {
                IconButton(onClick = { showMenu = true }) {
                Icon(
                    imageVector = Icons.Outlined.MoreVert,
                    contentDescription = stringResource(id = R.string.cd_habit_actions),
                    tint = colors.inkMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
                containerColor = colors.paperSurface,
            ) {
                DropdownMenuItem(
                    text = { Text(text = stringResource(id = R.string.habit_action_view_progress)) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Outlined.BarChart, contentDescription = null)
                    },
                    onClick = {
                        showMenu = false
                        onOpenDetails()
                    },
                )
                if (habit.habitType == HabitType.COUNTABLE) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(
                                    id = if (isDone) {
                                        R.string.habit_action_clear_status
                                    } else {
                                        R.string.habit_status_done
                                    },
                                ),
                            )
                        },
                        leadingIcon = {
                            Icon(imageVector = Icons.Outlined.CheckCircle, contentDescription = null)
                        },
                        onClick = {
                            showMenu = false
                            onSetStatus(
                                if (isDone) HabitLogStatus.NOT_DONE else HabitLogStatus.DONE,
                                null,
                            )
                        },
                    )
                }
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(
                                id = if (isSkipped) {
                                    R.string.habit_action_clear_status
                                } else {
                                    R.string.habit_action_mark_skipped
                                },
                            ),
                        )
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.Outlined.SkipNext, contentDescription = null)
                    },
                    onClick = {
                        showMenu = false
                        onSetStatus(
                            if (isSkipped) HabitLogStatus.NOT_DONE else HabitLogStatus.SKIPPED,
                            null,
                        )
                    },
                )
                habit.customStates.forEach { state ->
                    DropdownMenuItem(
                        text = { Text(text = state.label) },
                        onClick = {
                            showMenu = false
                            onSetStatus(HabitLogStatus.CUSTOM, state.label)
                        },
                    )
                }
                if (canMoveUp && onMoveUp != null) {
                    DropdownMenuItem(
                        text = { Text(text = stringResource(id = R.string.task_action_move_up)) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Rounded.KeyboardArrowUp, contentDescription = null)
                        },
                        onClick = {
                            showMenu = false
                            onMoveUp()
                        },
                    )
                }
                if (canMoveDown && onMoveDown != null) {
                    DropdownMenuItem(
                        text = { Text(text = stringResource(id = R.string.task_action_move_down)) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Rounded.KeyboardArrowDown, contentDescription = null)
                        },
                        onClick = {
                            showMenu = false
                            onMoveDown()
                        },
                    )
                }
                DropdownMenuItem(
                    text = { Text(text = stringResource(id = R.string.habit_action_edit)) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Outlined.Edit, contentDescription = null)
                    },
                    onClick = {
                        showMenu = false
                        onEditClick()
                    },
                )
                if (onArchiveClick != null) {
                    DropdownMenuItem(
                        text = { Text(text = stringResource(id = R.string.habit_action_archive)) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Outlined.Archive, contentDescription = null)
                        },
                        onClick = {
                            showMenu = false
                            onArchiveClick()
                        },
                    )
                }
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(id = R.string.action_delete),
                            color = colors.alarmCoral,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = colors.alarmCoral,
                        )
                    },
                    onClick = {
                        showMenu = false
                        onDeleteClick()
                    },
                )
            }
        }
        }
    }

    if (!readOnly && showValueDialog) {
        HabitValueInputDialog(
            habitTitle = habit.title,
            currentValue = entry.currentValue,
            targetValue = habit.effectiveTargetValue,
            targetType = habit.targetType,
            unit = habit.unit,
            onDismiss = { showValueDialog = false },
            onConfirm = { newValue ->
                onSetCountValue(newValue)
                showValueDialog = false
            },
        )
    }
}

@Composable
internal fun HabitStatusCheckBox(
    isDone: Boolean,
    isSkipped: Boolean,
    accentColor: Color,
    accentSoftColor: Color,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MeworiThemeTokens.colors
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(MaterialTheme.shapes.small)
            .toggleable(
                value = isDone,
                role = Role.Checkbox,
                onValueChange = { onToggle() },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .size(24.dp)
                .padding(2.dp),
        ) {
            val boxTop = size.height * 0.14f
            val boxSize = size.minDimension * 0.82f
            val strokeWidth = 2.dp.toPx()

            if (isDone) {
                drawRoundRect(
                    color = accentSoftColor,
                    topLeft = Offset(0f, boxTop),
                    size = Size(boxSize, boxSize),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                )
            } else if (isSkipped) {
                drawRoundRect(
                    color = colors.paperElevated,
                    topLeft = Offset(0f, boxTop),
                    size = Size(boxSize, boxSize),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                )
            }

            drawRoundRect(
                color = when {
                    isDone -> accentColor
                    isSkipped -> colors.inkMuted
                    else -> colors.inkPrimary
                },
                topLeft = Offset(0f, boxTop),
                size = Size(boxSize, boxSize),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                style = Stroke(width = strokeWidth),
            )

            if (isDone) {
                val checkPath = Path().apply {
                    moveTo(boxSize * 0.22f, boxTop + boxSize * 0.50f)
                    lineTo(boxSize * 0.46f, boxTop + boxSize * 0.76f)
                    lineTo(size.width * 0.96f, size.height * 0.06f)
                }
                drawPath(
                    path = checkPath,
                    color = colors.inkPrimary,
                    style = Stroke(
                        width = 2.4.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            } else if (isSkipped) {
                drawLine(
                    color = colors.inkMuted,
                    start = Offset(boxSize * 0.22f, boxTop + boxSize * 0.5f),
                    end = Offset(boxSize * 0.78f, boxTop + boxSize * 0.5f),
                    strokeWidth = 2.2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

@Composable
fun HabitValueInputDialog(
    habitTitle: String,
    currentValue: Double,
    targetValue: Double,
    unit: String,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit,
    targetType: HabitTargetType = HabitTargetType.AT_LEAST,
) {
    val colors = MeworiThemeTokens.colors
    var text by rememberSaveable(currentValue) {
        mutableStateOf(if (currentValue > 0.0) HabitItem.formatValue(currentValue) else "")
    }
    val parsedOrNull = if (text.isEmpty()) 0.0 else text.toDoubleOrNull()?.takeIf {
        it.isFinite() && it >= 0.0 && it <= HabitItem.MAX_COUNTABLE_VALUE
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.paperSurface,
        title = {
            Text(
                text = habitTitle,
                color = colors.inkPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val targetLabel = buildString {
                    append(stringResource(id = R.string.habit_target_label))
                    append(": ")
                    if (targetType == HabitTargetType.AT_MOST) {
                        append("≤ ")
                    }
                    append(HabitItem.formatValue(targetValue))
                    if (unit.isNotBlank()) {
                        append(" ")
                        append(unit)
                    }
                }
                Text(
                    text = targetLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { raw ->
                        val cleaned = raw.replace(',', '.')
                        if (cleaned.isEmpty() || (cleaned.length <= 10 && cleaned.matches(Regex("^\\d{0,7}(\\.\\d{0,2})?$")))) {
                            text = cleaned
                        }
                    },
                    label = { Text(text = unit.ifBlank { stringResource(id = R.string.habit_value_label) }) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.sakuraDeep,
                        unfocusedBorderColor = colors.paperLine,
                        focusedContainerColor = colors.paperElevated,
                        unfocusedContainerColor = colors.paperElevated,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = parsedOrNull != null,
                onClick = {
                    val valueToSave = parsedOrNull ?: return@TextButton
                    onConfirm(valueToSave.coerceIn(0.0, HabitItem.MAX_COUNTABLE_VALUE))
                },
            ) {
                Text(
                    text = stringResource(id = R.string.action_save),
                    color = colors.sakuraDeep,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(id = R.string.action_cancel),
                    color = colors.inkSecondary,
                )
            }
        },
    )
}

@Composable
private fun RecentSevenDayStrip(
    days: List<HabitMiniDay>,
    accentColor: Color,
) {
    val colors = MeworiThemeTokens.colors
    val locale = androidx.compose.ui.text.intl.Locale.current.platformLocale
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        days.forEach { day ->
            val letter = remember(day.epochDay, locale) {
                LocalDate.ofEpochDay(day.epochDay)
                    .dayOfWeek
                    .getDisplayName(TextStyle.NARROW, locale)
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = letter,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkMuted,
                )
                val dotBg = when {
                    day.isOverLimit -> colors.alarmCoral
                    day.isDone -> accentColor
                    day.isPartial -> accentColor.copy(alpha = 0.45f)
                    day.status == HabitLogStatus.SKIPPED -> colors.paperLine
                    else -> Color.Transparent
                }
                val dotBorder = when {
                    day.isOverLimit -> colors.alarmCoral
                    day.isDone -> accentColor
                    day.isPartial -> accentColor
                    day.status == HabitLogStatus.SKIPPED -> colors.inkMuted
                    day.isScheduled -> colors.paperLine
                    else -> colors.paperLine.copy(alpha = 0.4f)
                }
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(dotBg)
                        .border(1.2.dp, dotBorder, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (day.status == HabitLogStatus.SKIPPED) {
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .height(1.5.dp)
                                .background(colors.inkSecondary),
                        )
                    }
                }
            }
        }
    }
}
