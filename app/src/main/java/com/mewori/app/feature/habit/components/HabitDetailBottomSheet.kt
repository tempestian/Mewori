package com.mewori.app.feature.habit.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mewori.app.R
import com.mewori.app.core.util.LocalCalendarSystem
import com.mewori.app.core.util.MeworiDateFormatter
import com.mewori.app.domain.model.HabitFrequencyMode
import com.mewori.app.domain.model.HabitHistoryCell
import com.mewori.app.domain.model.HabitItem
import com.mewori.app.domain.model.HabitLogStatus
import com.mewori.app.domain.model.HabitMonthlyPoint
import com.mewori.app.domain.model.HabitStats
import com.mewori.app.domain.model.HabitTargetType
import com.mewori.app.domain.model.HabitType
import com.mewori.app.domain.model.HabitWeekdayPoint
import com.mewori.app.feature.dailypage.components.ensureLegibleAccent
import com.mewori.app.feature.dailypage.components.repeatDisplayLabel
import com.mewori.app.ui.theme.MeworiThemeTokens
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HabitDetailBottomSheet(
    habit: HabitItem,
    stats: HabitStats,
    initialFocusEpochDay: Long,
    onSetStatusForDay: (Long, HabitLogStatus, String?) -> Unit,
    onAdjustCountForDay: (Long, Double) -> Unit,
    onSetCountForDay: (Long, Double) -> Unit,
    onSaveNoteForDay: (Long, String) -> Unit,
    onEditClick: () -> Unit,
    onDismiss: () -> Unit,
    weekStartsOnMonday: Boolean = true,
    onToggleArchive: ((Boolean) -> Unit)? = null,
    readOnly: Boolean = false,
) {
    val colors = MeworiThemeTokens.colors
    val isDarkTheme = MeworiThemeTokens.isDarkTheme
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val customAccent = habit.colorArgb?.let {
        ensureLegibleAccent(
            accent = Color(it),
            surface = colors.paperSurface,
            elevated = colors.paperElevated,
            isDarkTheme = isDarkTheme,
        )
    }
    val effectiveAccent = customAccent ?: colors.sakuraDeep
    val effectiveSoft = customAccent?.copy(alpha = if (isDarkTheme) 0.24f else 0.18f) ?: colors.sakuraSoft

    var selectedDayEpoch by rememberSaveable(habit.id, initialFocusEpochDay) {
        mutableLongStateOf(initialFocusEpochDay)
    }
    var showValueDialog by rememberSaveable { mutableStateOf(false) }

    val selectedCell = stats.historyCells.firstOrNull { it.epochDay == selectedDayEpoch }
    val selectedLog = stats.logsByEpochDay[selectedDayEpoch]
    val selectedStatus = selectedLog?.status ?: selectedCell?.status ?: HabitLogStatus.NOT_DONE
    val selectedValue = selectedLog?.value ?: selectedCell?.value ?: 0.0
    val selectedCustomLabel = selectedLog?.customStateLabel ?: selectedCell?.customStateLabel
    val persistedNote = selectedLog?.note ?: selectedCell?.note.orEmpty()
    val isSelectedOverLimit = if (selectedLog != null) {
        habit.isLogOverLimit(selectedLog)
    } else {
        selectedCell?.isOverLimit == true
    }
    var noteDraft by rememberSaveable(selectedDayEpoch, persistedNote) { mutableStateOf(persistedNote) }
    val flushDirtyNote = {
        if (!readOnly && noteDraft.trim() != persistedNote.trim()) {
            onSaveNoteForDay(selectedDayEpoch, noteDraft)
        }
    }

    val locale = androidx.compose.ui.text.intl.Locale.current.platformLocale
    val calendarSystem = LocalCalendarSystem.current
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

    val orderedWeekdays = remember(weekStartsOnMonday) {
        if (weekStartsOnMonday) {
            listOf(
                DayOfWeek.MONDAY,
                DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY,
                DayOfWeek.SATURDAY,
                DayOfWeek.SUNDAY,
            )
        } else {
            listOf(
                DayOfWeek.SUNDAY,
                DayOfWeek.MONDAY,
                DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY,
                DayOfWeek.SATURDAY,
            )
        }
    }

    val alignedWeeks: List<List<HabitHistoryCell?>> = remember(stats.historyCells, weekStartsOnMonday) {
        alignHistoryCellsToWeeks(stats.historyCells, weekStartsOnMonday)
    }

    ModalBottomSheet(
        onDismissRequest = {
            flushDirtyNote()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = colors.paperSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = habit.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.inkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitle = buildList {
                        if (repeatText.isNotEmpty()) add(repeatText)
                        if (habit.habitType == HabitType.COUNTABLE) {
                            val prefix = if (habit.targetType == HabitTargetType.AT_MOST) "≤ " else "≥ "
                            val targetStr = HabitItem.formatValue(habit.effectiveTargetValue)
                            add(
                                if (habit.unit.isNotBlank()) "$prefix$targetStr ${habit.unit}" else "$prefix$targetStr",
                            )
                        }
                        if (habit.isArchived) {
                            add(stringResource(id = R.string.habit_archived_badge))
                        }
                    }.joinToString(" • ")
                    if (subtitle.isNotEmpty()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                    }
                }
                if (!readOnly) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onToggleArchive != null) {
                            IconButton(onClick = { onToggleArchive(!habit.isArchived) }) {
                                Icon(
                                    imageVector = if (habit.isArchived) {
                                        Icons.Outlined.Unarchive
                                    } else {
                                        Icons.Outlined.Archive
                                    },
                                    contentDescription = stringResource(
                                        id = if (habit.isArchived) {
                                            R.string.habit_action_restore
                                        } else {
                                            R.string.habit_action_archive
                                        },
                                    ),
                                    tint = colors.inkSecondary,
                                )
                            }
                        }
                        IconButton(onClick = {
                            flushDirtyNote()
                            onEditClick()
                        }) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = stringResource(id = R.string.habit_action_edit),
                                tint = effectiveAccent,
                            )
                        }
                    }
                }
            }

            // Key metric cards (2x2 grid for DE/RU/AR label legibility)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HabitMetricCard(
                        label = stringResource(id = R.string.habit_stat_current_streak),
                        value = "${stats.currentStreak}",
                        accent = effectiveAccent,
                        modifier = Modifier.weight(1f),
                    )
                    HabitMetricCard(
                        label = stringResource(id = R.string.habit_stat_best_streak),
                        value = "${stats.bestStreak}",
                        accent = effectiveAccent,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HabitMetricCard(
                        label = stringResource(id = R.string.habit_stat_rate_30d),
                        value = "${(stats.completionRate30d * 100f).roundToInt()}%",
                        accent = effectiveAccent,
                        modifier = Modifier.weight(1f),
                    )
                    HabitMetricCard(
                        label = stringResource(id = R.string.habit_stat_total_done),
                        value = "${stats.totalDoneCount}",
                        accent = effectiveAccent,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (habit.habitType == HabitType.COUNTABLE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val unitSuffix = if (habit.unit.isNotBlank()) " ${habit.unit}" else ""
                    HabitMetricCard(
                        label = stringResource(id = R.string.habit_stat_total_30d),
                        value = "${HabitItem.formatValue(stats.totalValue30d)}$unitSuffix",
                        accent = effectiveAccent,
                        modifier = Modifier.weight(1f),
                    )
                    HabitMetricCard(
                        label = stringResource(id = R.string.habit_stat_avg_30d),
                        value = "${HabitItem.formatValue(stats.averageValue30d)}$unitSuffix",
                        accent = effectiveAccent,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Calendar-aligned 8-week interactive history grid
            Surface(
                shape = MaterialTheme.shapes.large,
                color = colors.paperElevated,
                border = BorderStroke(1.dp, colors.paperLine),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(id = R.string.habit_history_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.inkPrimary,
                            modifier = Modifier.semantics { heading() },
                        )
                        if (!readOnly) {
                            Text(
                                text = stringResource(id = R.string.habit_history_tap_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        orderedWeekdays.forEach { day ->
                            Text(
                                text = MeworiDateFormatter.formatWeekdayCompact(day, locale),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    val statusDoneLabel = stringResource(id = R.string.habit_status_done)
                    val statusNotDoneLabel = stringResource(id = R.string.habit_status_not_done)
                    val statusSkippedLabel = stringResource(id = R.string.habit_status_skipped)
                    val statusOverLimitLabel = stringResource(id = R.string.habit_status_over_limit)
                    val noteLabel = stringResource(id = R.string.habit_day_note_label)

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        alignedWeeks.forEach { weekRow ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                weekRow.forEach { cell ->
                                    if (cell == null) {
                                        Spacer(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f),
                                        )
                                    } else {
                                        val isSelected = cell.epochDay == selectedDayEpoch
                                        val cellDate = LocalDate.ofEpochDay(cell.epochDay)
                                        val dayNum = MeworiDateFormatter.dayOfMonth(cellDate, calendarSystem).toString()
                                        val overLimitColor = colors.alarmCoral
                                        val cellBg = when {
                                            cell.isOverLimit -> overLimitColor
                                            cell.isDone -> effectiveAccent
                                            cell.status == HabitLogStatus.SKIPPED -> colors.paperLine
                                            cell.status == HabitLogStatus.CUSTOM -> effectiveSoft
                                            habit.habitType == HabitType.COUNTABLE && cell.value > 0.0 ->
                                                effectiveAccent.copy(alpha = 0.45f)
                                            cell.isScheduled -> colors.paperSurface
                                            else -> colors.paperCream.copy(alpha = 0.45f)
                                        }
                                        val cellTextColor = when {
                                            cell.isOverLimit -> MaterialTheme.colorScheme.onError
                                            cell.isDone -> MaterialTheme.colorScheme.onPrimary
                                            else -> colors.inkSecondary
                                        }
                                        val cellStatusText = when {
                                            cell.isOverLimit -> statusOverLimitLabel
                                            cell.isDone -> statusDoneLabel
                                            cell.status == HabitLogStatus.SKIPPED -> statusSkippedLabel
                                            cell.status == HabitLogStatus.CUSTOM && !cell.customStateLabel.isNullOrBlank() ->
                                                cell.customStateLabel
                                            else -> statusNotDoneLabel
                                        }
                                        val cellFullDate = remember(cell.epochDay, calendarSystem, locale) {
                                            MeworiDateFormatter.formatFullDateWithWeekday(cellDate, calendarSystem, locale)
                                        }
                                        val cellCd = remember(cellFullDate, cellStatusText, cell.note, noteLabel) {
                                            buildString {
                                                append(cellFullDate)
                                                append(", ")
                                                append(cellStatusText)
                                                if (cell.note.isNotBlank()) {
                                                    append(", ")
                                                    append(noteLabel)
                                                }
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(cellBg)
                                                .border(
                                                    width = if (isSelected) 2.dp else 1.dp,
                                                    color = if (isSelected) {
                                                        colors.inkPrimary
                                                    } else {
                                                        colors.paperLine.copy(alpha = 0.6f)
                                                    },
                                                    shape = RoundedCornerShape(6.dp),
                                                )
                                                .semantics(mergeDescendants = true) {
                                                    selected = isSelected
                                                    contentDescription = cellCd
                                                }
                                                .clickable(role = Role.Button) {
                                                    if (cell.epochDay != selectedDayEpoch) {
                                                        flushDirtyNote()
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        selectedDayEpoch = cell.epochDay
                                                    }
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = if (cell.status == HabitLogStatus.SKIPPED) "–" else dayNum,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = cellTextColor,
                                                modifier = Modifier.clearAndSetSemantics {},
                                            )
                                            if (cell.note.isNotBlank()) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(2.dp)
                                                        .size(4.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            when {
                                                                cell.isOverLimit -> MaterialTheme.colorScheme.onError
                                                                cell.isDone -> MaterialTheme.colorScheme.onPrimary
                                                                else -> effectiveAccent
                                                            },
                                                        ),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(top = 2.dp),
                    ) {
                        HeatmapLegendDot(
                            color = effectiveAccent,
                            label = statusDoneLabel,
                        )
                        if (habit.habitType == HabitType.COUNTABLE) {
                            if (habit.targetType == HabitTargetType.AT_MOST) {
                                HeatmapLegendDot(
                                    color = colors.alarmCoral,
                                    label = statusOverLimitLabel,
                                )
                            } else {
                                HeatmapLegendDot(
                                    color = effectiveAccent.copy(alpha = 0.45f),
                                    label = stringResource(id = R.string.habit_preset_partial),
                                )
                            }
                        }
                        HeatmapLegendDot(
                            color = colors.paperLine,
                            label = statusSkippedLabel,
                        )
                        HeatmapLegendDot(
                            color = colors.paperSurface,
                            borderColor = colors.paperLine,
                            label = statusNotDoneLabel,
                        )
                    }
                }
            }

            // Selected day quick editor + daily note
            HorizontalDivider(color = colors.paperLine)
            val selectedDateLabel = MeworiDateFormatter.formatFullDateWithWeekday(
                LocalDate.ofEpochDay(selectedDayEpoch),
                calendarSystem,
                locale,
            )
            Text(
                text = selectedDateLabel,
                style = MaterialTheme.typography.titleSmall,
                color = colors.inkPrimary,
                modifier = Modifier.semantics { heading() },
            )

            if (habit.habitType == HabitType.COUNTABLE) {
                val isOver = isSelectedOverLimit
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val canDecrement = !readOnly && selectedValue > 0.0
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(MaterialTheme.shapes.small)
                            .alpha(if (readOnly) 0.45f else 1f)
                            .clickable(
                                enabled = canDecrement,
                                role = Role.Button,
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAdjustCountForDay(selectedDayEpoch, -habit.effectiveStepValue)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = colors.paperElevated,
                            border = BorderStroke(1.dp, colors.paperLine),
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = stringResource(id = R.string.habit_decrement),
                                    tint = if (canDecrement) colors.inkPrimary else colors.inkMuted,
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clip(MaterialTheme.shapes.small)
                            .clickable(
                                enabled = !readOnly,
                                role = Role.Button,
                            ) { showValueDialog = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (isOver) colors.alarmCoral.copy(alpha = 0.18f) else effectiveSoft,
                            border = BorderStroke(1.dp, if (isOver) colors.alarmCoral else effectiveAccent),
                        ) {
                            val valueText = buildString {
                                append(HabitItem.formatValue(selectedValue))
                                append(if (habit.targetType == HabitTargetType.AT_MOST) " / ≤" else " / ")
                                append(HabitItem.formatValue(habit.effectiveTargetValue))
                                if (habit.unit.isNotBlank()) {
                                    append(" ")
                                    append(habit.unit)
                                }
                            }
                            Text(
                                text = valueText,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(MaterialTheme.shapes.small)
                            .alpha(if (readOnly) 0.45f else 1f)
                            .clickable(
                                enabled = !readOnly,
                                role = Role.Button,
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAdjustCountForDay(selectedDayEpoch, habit.effectiveStepValue)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = effectiveSoft,
                            border = BorderStroke(1.dp, effectiveAccent.copy(alpha = 0.5f)),
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(id = R.string.habit_increment),
                                    tint = effectiveAccent,
                                )
                            }
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val isEffectivelyDoneChipSelected = if (habit.habitType == HabitType.COUNTABLE) {
                    selectedStatus == HabitLogStatus.DONE && habit.isLogEffectivelyDone(selectedLog)
                } else {
                    selectedStatus == HabitLogStatus.DONE
                }
                val isEffectivelyNotDoneChipSelected = if (habit.habitType == HabitType.COUNTABLE) {
                    selectedStatus == HabitLogStatus.NOT_DONE ||
                        (selectedStatus == HabitLogStatus.DONE && !habit.isLogEffectivelyDone(selectedLog))
                } else {
                    selectedStatus == HabitLogStatus.NOT_DONE
                }
                val neutralSelectedBg = colors.paperLine.copy(alpha = if (isDarkTheme) 0.55f else 0.7f)
                val neutralSelectedBorder = colors.inkSecondary.copy(alpha = 0.65f)
                FilterChip(
                    selected = isEffectivelyDoneChipSelected,
                    enabled = !readOnly,
                    onClick = {
                        if (!readOnly) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSetStatusForDay(selectedDayEpoch, HabitLogStatus.DONE, null)
                        }
                    },
                    label = { Text(text = stringResource(id = R.string.habit_status_done)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = effectiveSoft,
                        selectedLabelColor = colors.inkPrimary,
                        disabledSelectedContainerColor = effectiveSoft.copy(alpha = 0.6f),
                        disabledLabelColor = colors.inkMuted,
                    ),
                )
                FilterChip(
                    selected = isEffectivelyNotDoneChipSelected,
                    enabled = !readOnly,
                    onClick = {
                        if (!readOnly) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSetStatusForDay(selectedDayEpoch, HabitLogStatus.NOT_DONE, null)
                        }
                    },
                    label = { Text(text = stringResource(id = R.string.habit_status_not_done)) },
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = !readOnly,
                        selected = isEffectivelyNotDoneChipSelected,
                        borderColor = colors.paperLine,
                        selectedBorderColor = neutralSelectedBorder,
                        selectedBorderWidth = 1.dp,
                    ),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = neutralSelectedBg,
                        selectedLabelColor = colors.inkPrimary,
                        disabledSelectedContainerColor = neutralSelectedBg.copy(alpha = 0.6f),
                        disabledLabelColor = colors.inkMuted,
                    ),
                )
                FilterChip(
                    selected = selectedStatus == HabitLogStatus.SKIPPED,
                    enabled = !readOnly,
                    onClick = {
                        if (!readOnly) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSetStatusForDay(selectedDayEpoch, HabitLogStatus.SKIPPED, null)
                        }
                    },
                    label = { Text(text = stringResource(id = R.string.habit_status_skipped)) },
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = !readOnly,
                        selected = selectedStatus == HabitLogStatus.SKIPPED,
                        borderColor = colors.paperLine,
                        selectedBorderColor = neutralSelectedBorder,
                        selectedBorderWidth = 1.dp,
                    ),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = neutralSelectedBg,
                        selectedLabelColor = colors.inkPrimary,
                        disabledSelectedContainerColor = neutralSelectedBg.copy(alpha = 0.6f),
                        disabledLabelColor = colors.inkMuted,
                    ),
                )
                habit.customStates.forEach { cs ->
                    FilterChip(
                        selected = selectedStatus == HabitLogStatus.CUSTOM &&
                            selectedCustomLabel.equals(cs.label, ignoreCase = true),
                        enabled = !readOnly,
                        onClick = {
                            if (!readOnly) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSetStatusForDay(selectedDayEpoch, HabitLogStatus.CUSTOM, cs.label)
                            }
                        },
                        label = { Text(text = cs.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = effectiveSoft,
                            selectedLabelColor = colors.inkPrimary,
                            disabledSelectedContainerColor = effectiveSoft.copy(alpha = 0.6f),
                            disabledLabelColor = colors.inkMuted,
                        ),
                    )
                }
            }

            // Per-day log note
            if (!readOnly) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = { noteDraft = it.take(160) },
                        label = { Text(text = stringResource(id = R.string.habit_day_note_label)) },
                        placeholder = { Text(text = stringResource(id = R.string.habit_day_note_hint)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (noteDraft.trim() != persistedNote.trim()) {
                                    onSaveNoteForDay(selectedDayEpoch, noteDraft)
                                }
                            },
                        ),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = effectiveAccent,
                            unfocusedBorderColor = colors.paperLine,
                            focusedContainerColor = colors.paperElevated,
                            unfocusedContainerColor = colors.paperElevated,
                        ),
                    )
                    IconButton(
                        onClick = { onSaveNoteForDay(selectedDayEpoch, noteDraft) },
                        enabled = noteDraft.trim() != persistedNote.trim(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = stringResource(id = R.string.action_save),
                            tint = if (noteDraft.trim() != persistedNote.trim()) effectiveAccent else colors.inkMuted,
                        )
                    }
                }
            } else if (persistedNote.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = colors.paperElevated,
                    border = BorderStroke(1.dp, colors.paperLine),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = persistedNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }

            // Last 6 months bar chart
            if (stats.monthlyPoints.isNotEmpty()) {
                MonthlyTrendChartCard(
                    points = stats.monthlyPoints,
                    habit = habit,
                    accentColor = effectiveAccent,
                    locale = locale,
                )
            }

            // Weekday consistency bar chart
            if (stats.weekdayPoints.isNotEmpty()) {
                WeekdayConsistencyCard(
                    points = stats.weekdayPoints,
                    orderedWeekdays = orderedWeekdays,
                    accentColor = effectiveAccent,
                    locale = locale,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (!readOnly && showValueDialog) {
        HabitValueInputDialog(
            habitTitle = habit.title,
            currentValue = selectedValue,
            targetValue = habit.effectiveTargetValue,
            targetType = habit.targetType,
            unit = habit.unit,
            onDismiss = { showValueDialog = false },
            onConfirm = { value ->
                onSetCountForDay(selectedDayEpoch, value)
                showValueDialog = false
            },
        )
    }
}

@Composable
private fun MonthlyTrendChartCard(
    points: List<HabitMonthlyPoint>,
    habit: HabitItem,
    accentColor: Color,
    locale: java.util.Locale,
) {
    val colors = MeworiThemeTokens.colors
    val useValues = habit.habitType == HabitType.COUNTABLE && points.any { it.totalValue > 0.0 }
    val maxVal = if (useValues) points.maxOfOrNull { it.totalValue }?.coerceAtLeast(1.0) ?: 1.0 else 1.0

    Surface(
        shape = MaterialTheme.shapes.large,
        color = colors.paperElevated,
        border = BorderStroke(1.dp, colors.paperLine),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(id = R.string.habit_chart_monthly_title),
                style = MaterialTheme.typography.titleSmall,
                color = colors.inkPrimary,
                modifier = Modifier.semantics { heading() },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                points.forEach { point ->
                    val fraction = if (useValues) {
                        (point.totalValue / maxVal).toFloat().coerceIn(0f, 1f)
                    } else {
                        point.completionRate.coerceIn(0f, 1f)
                    }
                    val topLabel = if (useValues) {
                        HabitItem.formatValue(point.totalValue)
                    } else {
                        "${(point.completionRate * 100f).roundToInt()}%"
                    }
                    val monthLabel = Month.of(point.month).getDisplayName(TextStyle.SHORT_STANDALONE, locale)
                    val fullMonthName = Month.of(point.month).getDisplayName(TextStyle.FULL_STANDALONE, locale)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .semantics(mergeDescendants = true) {
                                contentDescription = "$fullMonthName: $topLabel"
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = topLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp),
                        ) {
                            val barWidth = size.width * 0.56f
                            val left = (size.width - barWidth) / 2f
                            val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            drawRoundRect(
                                color = colors.paperLine.copy(alpha = 0.45f),
                                topLeft = Offset(left, 0f),
                                size = Size(barWidth, size.height),
                                cornerRadius = radius,
                            )
                            val barHeight = (size.height * fraction).coerceAtLeast(if (fraction > 0f) 4.dp.toPx() else 0f)
                            if (barHeight > 0f) {
                                drawRoundRect(
                                    color = accentColor,
                                    topLeft = Offset(left, size.height - barHeight),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = radius,
                                )
                            }
                        }
                        Text(
                            text = monthLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekdayConsistencyCard(
    points: List<HabitWeekdayPoint>,
    orderedWeekdays: List<DayOfWeek>,
    accentColor: Color,
    locale: java.util.Locale,
) {
    val colors = MeworiThemeTokens.colors
    val byDay = remember(points) { points.associateBy { it.dayOfWeek } }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = colors.paperElevated,
        border = BorderStroke(1.dp, colors.paperLine),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(id = R.string.habit_chart_weekday_title),
                style = MaterialTheme.typography.titleSmall,
                color = colors.inkPrimary,
                modifier = Modifier.semantics { heading() },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                orderedWeekdays.forEach { dow ->
                    val point = byDay[dow]
                    val fraction = (point?.completionRate ?: 0f).coerceIn(0f, 1f)
                    val pctText = "${(fraction * 100f).roundToInt()}%"
                    val dayLabel = MeworiDateFormatter.formatWeekdayCompact(dow, locale)
                    val fullDayName = dow.getDisplayName(TextStyle.FULL_STANDALONE, locale)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .semantics(mergeDescendants = true) {
                                contentDescription = "$fullDayName: $pctText"
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = pctText,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                        ) {
                            val barWidth = size.width * 0.54f
                            val left = (size.width - barWidth) / 2f
                            val radius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                            drawRoundRect(
                                color = colors.paperLine.copy(alpha = 0.45f),
                                topLeft = Offset(left, 0f),
                                size = Size(barWidth, size.height),
                                cornerRadius = radius,
                            )
                            val barHeight = (size.height * fraction).coerceAtLeast(if (fraction > 0f) 4.dp.toPx() else 0f)
                            if (barHeight > 0f) {
                                drawRoundRect(
                                    color = accentColor,
                                    topLeft = Offset(left, size.height - barHeight),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = radius,
                                )
                            }
                        }
                        Text(
                            text = dayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                        )
                    }
                }
            }
        }
    }
}

internal fun alignHistoryCellsToWeeks(
    cells: List<HabitHistoryCell>,
    weekStartsOnMonday: Boolean,
): List<List<HabitHistoryCell?>> {
    if (cells.isEmpty()) return emptyList()
    val firstDayOfWeek = LocalDate.ofEpochDay(cells.first().epochDay).dayOfWeek
    val leadingBlanks = if (weekStartsOnMonday) {
        firstDayOfWeek.value - 1
    } else {
        firstDayOfWeek.value % 7
    }
    val padded = buildList<HabitHistoryCell?>(leadingBlanks + cells.size + 6) {
        repeat(leadingBlanks) { add(null) }
        addAll(cells)
        val remainder = size % 7
        if (remainder != 0) {
            repeat(7 - remainder) { add(null) }
        }
    }
    return padded.chunked(7)
}

@Composable
private fun HeatmapLegendDot(
    color: Color,
    label: String,
    borderColor: Color? = null,
) {
    val colors = MeworiThemeTokens.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
                .then(
                    if (borderColor != null) {
                        Modifier.border(1.dp, borderColor, RoundedCornerShape(3.dp))
                    } else {
                        Modifier
                    },
                ),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.inkSecondary,
        )
    }
}

@Composable
private fun HabitMetricCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val colors = MeworiThemeTokens.colors
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = colors.paperElevated,
        border = BorderStroke(1.dp, colors.paperLine),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
