package com.mewori.app.feature.habit.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Numbers
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mewori.app.R
import com.mewori.app.core.util.LocalCalendarSystem
import com.mewori.app.core.util.LocalUse24HourTime
import com.mewori.app.core.util.MeworiDateFormatter
import com.mewori.app.domain.model.HabitCustomState
import com.mewori.app.domain.model.HabitFrequencyMode
import com.mewori.app.domain.model.HabitItem
import com.mewori.app.domain.model.HabitTargetType
import com.mewori.app.domain.model.HabitType
import com.mewori.app.domain.model.SpecialDay
import com.mewori.app.domain.model.SpecialDayRepeat
import com.mewori.app.feature.dailypage.components.ReminderColorPickerRow
import com.mewori.app.feature.dailypage.components.SpecialDayRepeatSelector
import com.mewori.app.ui.components.ConfirmDeleteDialog
import com.mewori.app.ui.components.ConfirmDiscardDraftDialog
import com.mewori.app.ui.components.MeworiDatePickerDialog
import com.mewori.app.ui.theme.MeworiThemeTokens
import java.time.LocalDate

data class HabitEditorState(
    val isVisible: Boolean = false,
    val editingHabitId: Long? = null,
    val title: String = "",
    val notes: String = "",
    val habitType: HabitType = HabitType.YES_NO,
    val targetType: HabitTargetType = HabitTargetType.AT_LEAST,
    val targetText: String = "10",
    val unit: String = "",
    val stepText: String = "1",
    val startEpochDay: Long = LocalDate.now().toEpochDay(),
    val repeatRule: SpecialDayRepeat = SpecialDayRepeat.DAILY,
    val repeatDaysMask: Int = 0,
    val frequencyMode: HabitFrequencyMode = HabitFrequencyMode.FIXED_SCHEDULE,
    val frequencyTargetCount: Int = 3,
    val colorArgb: Long? = null,
    val customStates: List<HabitCustomState> = emptyList(),
    val alarmEnabled: Boolean = false,
    val alarmHour: Int = 9,
    val alarmMinute: Int = 0,
    val titleError: Boolean = false,
    val targetError: Boolean = false,
) {
    internal fun snapshotKey(): String = listOf(
        title,
        notes,
        habitType.name,
        targetType.name,
        targetText,
        unit,
        stepText,
        startEpochDay.toString(),
        repeatRule.name,
        repeatDaysMask.toString(),
        frequencyMode.name,
        frequencyTargetCount.toString(),
        colorArgb?.toString().orEmpty(),
        customStates.joinToString("|") { "${it.label}:${it.countsAsDone}" },
        alarmEnabled.toString(),
        alarmHour.toString(),
        alarmMinute.toString(),
    ).joinToString("\u001F")

    companion object {
        fun fromHabit(habit: HabitItem): HabitEditorState = HabitEditorState(
            isVisible = true,
            editingHabitId = habit.id,
            title = habit.title,
            notes = habit.notes,
            habitType = habit.habitType,
            targetType = habit.targetType,
            targetText = HabitItem.formatValue(habit.effectiveTargetValue),
            unit = habit.unit,
            stepText = HabitItem.formatValue(habit.effectiveStepValue),
            startEpochDay = habit.startEpochDay,
            repeatRule = habit.effectiveRepeatRule,
            repeatDaysMask = SpecialDay.effectiveRepeatDaysMask(
                repeatRule = habit.effectiveRepeatRule,
                repeatDaysMask = habit.repeatDaysMask,
                epochDay = habit.startEpochDay,
            ),
            frequencyMode = habit.frequencyMode,
            frequencyTargetCount = habit.effectiveFrequencyTargetCount,
            colorArgb = habit.colorArgb,
            customStates = habit.customStates,
            alarmEnabled = habit.alarmEnabled,
            alarmHour = habit.alarmHour ?: 9,
            alarmMinute = habit.alarmMinute ?: 0,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HabitEditorBottomSheet(
    state: HabitEditorState,
    onStateChange: (HabitEditorState) -> Unit,
    onSaveClick: () -> Unit,
    onDeleteClick: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    if (!state.isVisible) return

    val colors = MeworiThemeTokens.colors
    val haptic = LocalHapticFeedback.current
    val initialSnapshotKey = rememberSaveable(state.editingHabitId, state.isVisible) {
        state.snapshotKey()
    }
    val hasUnsavedChanges = state.snapshotKey() != initialSnapshotKey
    val latestHasUnsavedChanges by rememberUpdatedState(hasUnsavedChanges)
    var showDiscardConfirm by rememberSaveable(state.editingHabitId, state.isVisible) { mutableStateOf(false) }
    var showStartDatePicker by rememberSaveable { mutableStateOf(false) }
    val confirmSheetValueChange = remember(state.editingHabitId, state.isVisible) {
        { targetValue: SheetValue ->
            if (targetValue == SheetValue.Hidden && latestHasUnsavedChanges) {
                showDiscardConfirm = true
                false
            } else {
                true
            }
        }
    }
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = confirmSheetValueChange,
    )
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    var showDeleteConfirm by rememberSaveable(state.editingHabitId, state.isVisible) { mutableStateOf(false) }
    var newCustomStateText by rememberSaveable(state.editingHabitId, state.isVisible) { mutableStateOf("") }
    var newCustomStateCountsAsDone by rememberSaveable(state.editingHabitId, state.isVisible) { mutableStateOf(false) }
    val requestDismiss = {
        if (hasUnsavedChanges) {
            showDiscardConfirm = true
        } else {
            onDismiss()
        }
    }
    val locale = androidx.compose.ui.text.intl.Locale.current.platformLocale
    val calendarSystem = LocalCalendarSystem.current

    ModalBottomSheet(
        onDismissRequest = requestDismiss,
        sheetState = sheetState,
        containerColor = colors.paperSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(
                        id = if (state.editingHabitId == null) {
                            R.string.habit_editor_new_title
                        } else {
                            R.string.habit_editor_edit_title
                        },
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.inkPrimary,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = state.habitType == HabitType.YES_NO,
                        onClick = { onStateChange(state.copy(habitType = HabitType.YES_NO, targetError = false)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.CheckBox,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = { Text(text = stringResource(id = R.string.habit_type_yes_no)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.sakuraSoft,
                            selectedLabelColor = colors.inkPrimary,
                            selectedLeadingIconColor = colors.inkPrimary,
                        ),
                    )
                    FilterChip(
                        selected = state.habitType == HabitType.COUNTABLE,
                        onClick = { onStateChange(state.copy(habitType = HabitType.COUNTABLE)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Numbers,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = { Text(text = stringResource(id = R.string.habit_type_countable)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.sakuraSoft,
                            selectedLabelColor = colors.inkPrimary,
                            selectedLeadingIconColor = colors.inkPrimary,
                        ),
                    )
                }

                OutlinedTextField(
                    value = state.title,
                    onValueChange = { onStateChange(state.copy(title = it, titleError = false)) },
                    label = { Text(text = stringResource(id = R.string.habit_editor_title_label)) },
                    placeholder = { Text(text = stringResource(id = R.string.habit_editor_title_hint)) },
                    isError = state.titleError,
                    supportingText = if (state.titleError) {
                        { Text(text = stringResource(id = R.string.task_editor_title_error)) }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.sakuraDeep,
                        unfocusedBorderColor = colors.paperLine,
                        focusedContainerColor = colors.paperElevated,
                        unfocusedContainerColor = colors.paperElevated,
                    ),
                )

                AnimatedVisibility(
                    visible = state.habitType == HabitType.COUNTABLE,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FilterChip(
                                selected = state.targetType == HabitTargetType.AT_LEAST,
                                onClick = { onStateChange(state.copy(targetType = HabitTargetType.AT_LEAST)) },
                                label = { Text(text = stringResource(id = R.string.habit_target_at_least)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.sakuraSoft,
                                    selectedLabelColor = colors.inkPrimary,
                                ),
                            )
                            FilterChip(
                                selected = state.targetType == HabitTargetType.AT_MOST,
                                onClick = { onStateChange(state.copy(targetType = HabitTargetType.AT_MOST)) },
                                label = { Text(text = stringResource(id = R.string.habit_target_at_most)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.sakuraSoft,
                                    selectedLabelColor = colors.inkPrimary,
                                ),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = state.targetText,
                                onValueChange = { raw ->
                                    val cleaned = raw.replace(',', '.')
                                    if (cleaned.isEmpty() || (cleaned.length <= 10 && cleaned.matches(Regex("^\\d{0,7}(\\.\\d{0,2})?$")))) {
                                        onStateChange(state.copy(targetText = cleaned, targetError = false))
                                    }
                                },
                                label = { Text(text = stringResource(id = R.string.habit_target_label)) },
                                isError = state.targetError,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colors.sakuraDeep,
                                    unfocusedBorderColor = colors.paperLine,
                                    focusedContainerColor = colors.paperElevated,
                                    unfocusedContainerColor = colors.paperElevated,
                                ),
                            )
                            OutlinedTextField(
                                value = state.unit,
                                onValueChange = { onStateChange(state.copy(unit = it)) },
                                label = { Text(text = stringResource(id = R.string.habit_unit_label)) },
                                placeholder = { Text(text = stringResource(id = R.string.habit_unit_hint)) },
                                singleLine = true,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.weight(1.2f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colors.sakuraDeep,
                                    unfocusedBorderColor = colors.paperLine,
                                    focusedContainerColor = colors.paperElevated,
                                    unfocusedContainerColor = colors.paperElevated,
                                ),
                            )
                        }
                        OutlinedTextField(
                            value = state.stepText,
                            onValueChange = { raw ->
                                val cleaned = raw.replace(',', '.')
                                if (cleaned.isEmpty() || (cleaned.length <= 10 && cleaned.matches(Regex("^\\d{0,7}(\\.\\d{0,2})?$")))) {
                                    onStateChange(state.copy(stepText = cleaned))
                                }
                            },
                            label = { Text(text = stringResource(id = R.string.habit_step_label)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth(0.55f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.sakuraDeep,
                                unfocusedBorderColor = colors.paperLine,
                                focusedContainerColor = colors.paperElevated,
                                unfocusedContainerColor = colors.paperElevated,
                            ),
                        )
                    }
                }

                OutlinedTextField(
                    value = state.notes,
                    onValueChange = { onStateChange(state.copy(notes = it)) },
                    label = { Text(text = stringResource(id = R.string.task_editor_notes_label)) },
                    placeholder = { Text(text = stringResource(id = R.string.task_editor_notes_hint)) },
                    minLines = 2,
                    maxLines = 3,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.sakuraDeep,
                        unfocusedBorderColor = colors.paperLine,
                        focusedContainerColor = colors.paperElevated,
                        unfocusedContainerColor = colors.paperElevated,
                    ),
                )

                ReminderColorPickerRow(
                    selectedColorArgb = state.colorArgb,
                    onColorSelected = { onStateChange(state.copy(colorArgb = it)) },
                    modifier = Modifier.fillMaxWidth(),
                )

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = colors.paperElevated,
                    border = BorderStroke(1.dp, colors.paperLine),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { showStartDatePicker = true },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                tint = colors.sakuraDeep,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(id = R.string.habit_start_date_label),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = MeworiDateFormatter.formatFullDate(
                                LocalDate.ofEpochDay(state.startEpochDay),
                                calendarSystem,
                                locale,
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.sakuraDeep,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(id = R.string.habit_frequency_mode_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        FilterChip(
                            selected = state.frequencyMode == HabitFrequencyMode.FIXED_SCHEDULE,
                            onClick = {
                                onStateChange(state.copy(frequencyMode = HabitFrequencyMode.FIXED_SCHEDULE))
                            },
                            label = { Text(text = stringResource(id = R.string.habit_freq_fixed)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.sakuraSoft,
                                selectedLabelColor = colors.inkPrimary,
                            ),
                        )
                        FilterChip(
                            selected = state.frequencyMode == HabitFrequencyMode.FLEXIBLE_WEEKLY,
                            onClick = {
                                onStateChange(
                                    state.copy(
                                        frequencyMode = HabitFrequencyMode.FLEXIBLE_WEEKLY,
                                        frequencyTargetCount = state.frequencyTargetCount.coerceIn(1, 7),
                                    ),
                                )
                            },
                            label = { Text(text = stringResource(id = R.string.habit_freq_times_per_week)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.sakuraSoft,
                                selectedLabelColor = colors.inkPrimary,
                            ),
                        )
                        FilterChip(
                            selected = state.frequencyMode == HabitFrequencyMode.FLEXIBLE_MONTHLY,
                            onClick = {
                                onStateChange(
                                    state.copy(
                                        frequencyMode = HabitFrequencyMode.FLEXIBLE_MONTHLY,
                                        frequencyTargetCount = state.frequencyTargetCount.coerceIn(1, 31),
                                    ),
                                )
                            },
                            label = { Text(text = stringResource(id = R.string.habit_freq_times_per_month)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.sakuraSoft,
                                selectedLabelColor = colors.inkPrimary,
                            ),
                        )
                    }

                    AnimatedVisibility(
                        visible = state.frequencyMode == HabitFrequencyMode.FIXED_SCHEDULE,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        val effectiveMask = SpecialDay.effectiveRepeatDaysMask(
                            repeatRule = state.repeatRule,
                            repeatDaysMask = state.repeatDaysMask,
                            epochDay = state.startEpochDay,
                        )
                        SpecialDayRepeatSelector(
                            repeatRule = state.repeatRule,
                            repeatDaysMask = effectiveMask,
                            onRepeatChange = { rule ->
                                val nextMask = if (rule == SpecialDayRepeat.WEEKLY) {
                                    SpecialDay.effectiveRepeatDaysMask(
                                        repeatRule = rule,
                                        repeatDaysMask = state.repeatDaysMask,
                                        epochDay = state.startEpochDay,
                                    )
                                } else {
                                    0
                                }
                                onStateChange(state.copy(repeatRule = rule, repeatDaysMask = nextMask))
                            },
                            onToggleRepeatDay = { bit ->
                                val nextMask = effectiveMask xor bit
                                if (nextMask != 0) {
                                    onStateChange(state.copy(repeatDaysMask = nextMask))
                                }
                            },
                            allowNone = false,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    AnimatedVisibility(
                        visible = state.frequencyMode != HabitFrequencyMode.FIXED_SCHEDULE,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        val maxCount = if (state.frequencyMode == HabitFrequencyMode.FLEXIBLE_WEEKLY) 7 else 31
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = colors.paperElevated,
                            border = BorderStroke(1.dp, colors.paperLine),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(
                                        id = if (state.frequencyMode == HabitFrequencyMode.FLEXIBLE_WEEKLY) {
                                            R.string.habit_freq_weekly_goal_label
                                        } else {
                                            R.string.habit_freq_monthly_goal_label
                                        },
                                        state.frequencyTargetCount.coerceIn(1, maxCount),
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.inkPrimary,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp),
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            val next = (state.frequencyTargetCount - 1).coerceAtLeast(1)
                                            onStateChange(state.copy(frequencyTargetCount = next))
                                        },
                                        enabled = state.frequencyTargetCount > 1,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Remove,
                                            contentDescription = stringResource(id = R.string.habit_decrement),
                                        )
                                    }
                                    Text(
                                        text = "${state.frequencyTargetCount.coerceIn(1, maxCount)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.sakuraDeep,
                                    )
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            val next = (state.frequencyTargetCount + 1).coerceAtMost(maxCount)
                                            onStateChange(state.copy(frequencyTargetCount = next))
                                        },
                                        enabled = state.frequencyTargetCount < maxCount,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = stringResource(id = R.string.habit_increment),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Optional custom states
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = colors.paperElevated,
                    border = BorderStroke(1.dp, colors.paperLine),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.habit_custom_states_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.inkPrimary,
                        )
                        Text(
                            text = stringResource(id = R.string.habit_custom_states_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                        val presetPartial = stringResource(id = R.string.habit_preset_partial)
                        val presetRest = stringResource(id = R.string.habit_preset_rest_day)
                        val presetTravel = stringResource(id = R.string.habit_preset_travel)
                        val availablePresets = listOf(
                            HabitCustomState(presetPartial, countsAsDone = true),
                            HabitCustomState(presetRest, countsAsDone = false),
                            HabitCustomState(presetTravel, countsAsDone = false),
                        ).filter { preset ->
                            state.customStates.none { it.label.equals(preset.label, ignoreCase = true) }
                        }
                        if (availablePresets.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                availablePresets.forEach { preset ->
                                    AssistChip(
                                        onClick = {
                                            onStateChange(
                                                state.copy(customStates = state.customStates + preset),
                                            )
                                        },
                                        label = { Text(text = "+ ${preset.label}") },
                                    )
                                }
                            }
                        }
                        if (state.customStates.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                state.customStates.forEach { cs ->
                                    InputChip(
                                        selected = cs.countsAsDone,
                                        onClick = {
                                            val updated = state.customStates.map {
                                                if (it.label == cs.label) it.copy(countsAsDone = !it.countsAsDone) else it
                                            }
                                            onStateChange(state.copy(customStates = updated))
                                        },
                                        label = {
                                            Text(
                                                text = if (cs.countsAsDone) "${cs.label} ✓" else cs.label,
                                            )
                                        },
                                        trailingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .size(32.dp)
                                                    .clip(MaterialTheme.shapes.small)
                                                    .clickable(role = Role.Button) {
                                                        onStateChange(
                                                            state.copy(
                                                                customStates = state.customStates.filterNot {
                                                                    it.label == cs.label
                                                                },
                                                            ),
                                                        )
                                                    },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Close,
                                                    contentDescription = stringResource(id = R.string.action_delete),
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        },
                                        colors = InputChipDefaults.inputChipColors(
                                            selectedContainerColor = colors.sakuraSoft,
                                            selectedLabelColor = colors.inkPrimary,
                                            selectedTrailingIconColor = colors.inkPrimary,
                                        ),
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            OutlinedTextField(
                                value = newCustomStateText,
                                onValueChange = { newCustomStateText = it.take(24) },
                                placeholder = { Text(text = stringResource(id = R.string.habit_custom_state_hint)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = MaterialTheme.shapes.small,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colors.sakuraDeep,
                                    unfocusedBorderColor = colors.paperLine,
                                    focusedContainerColor = colors.paperSurface,
                                    unfocusedContainerColor = colors.paperSurface,
                                ),
                            )
                            IconButton(
                                onClick = {
                                    val trimmed = newCustomStateText.trim()
                                    if (trimmed.isNotEmpty() && state.customStates.none {
                                            it.label.equals(trimmed, ignoreCase = true)
                                        }
                                    ) {
                                        onStateChange(
                                            state.copy(
                                                customStates = state.customStates + HabitCustomState(
                                                    label = trimmed,
                                                    countsAsDone = newCustomStateCountsAsDone,
                                                ),
                                            ),
                                        )
                                        newCustomStateText = ""
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = stringResource(id = R.string.habit_custom_state_add),
                                    tint = colors.sakuraDeep,
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .toggleable(
                                    value = newCustomStateCountsAsDone,
                                    role = Role.Switch,
                                    onValueChange = { newCustomStateCountsAsDone = it },
                                )
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(id = R.string.habit_custom_state_counts_as_done),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                            )
                            Switch(
                                checked = newCustomStateCountsAsDone,
                                onCheckedChange = null,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = colors.sakuraDeep,
                                ),
                            )
                        }
                    }
                }

                // Optional daily reminder alarm
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = colors.paperElevated,
                    border = BorderStroke(1.dp, colors.paperLine),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .toggleable(
                                    value = state.alarmEnabled,
                                    role = Role.Switch,
                                    onValueChange = { onStateChange(state.copy(alarmEnabled = it)) },
                                )
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Alarm,
                                    contentDescription = null,
                                    tint = colors.sakuraDeep,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(id = R.string.task_editor_alarm_toggle),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.inkPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Switch(
                                checked = state.alarmEnabled,
                                onCheckedChange = null,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = colors.sakuraDeep,
                                ),
                            )
                        }
                        AnimatedVisibility(
                            visible = state.alarmEnabled,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            Column {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = colors.sakuraSoft,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable { showTimePicker = true },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = stringResource(id = R.string.task_editor_alarm_time_label),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.inkPrimary,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 8.dp),
                                        )
                                        Text(
                                            text = MeworiDateFormatter.formatTime(
                                                hour = state.alarmHour,
                                                minute = state.alarmMinute,
                                                use24Hour = LocalUse24HourTime.current,
                                            ),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.inkPrimary,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.paperLine)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onDeleteClick != null && state.editingHabitId != null) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            showDeleteConfirm = true
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(id = R.string.action_delete),
                            tint = colors.alarmCoral,
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(onClick = requestDismiss) {
                    Text(
                        text = stringResource(id = R.string.action_cancel),
                        color = colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Button(
                    onClick = onSaveClick,
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.sakuraDeep,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text(
                        text = stringResource(id = R.string.action_save),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = state.alarmHour,
            initialMinute = state.alarmMinute,
            is24Hour = LocalUse24HourTime.current,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            shape = MaterialTheme.shapes.large,
            containerColor = colors.paperSurface,
            confirmButton = {
                TextButton(
                    onClick = {
                        onStateChange(
                            state.copy(
                                alarmHour = timePickerState.hour,
                                alarmMinute = timePickerState.minute,
                            ),
                        )
                        showTimePicker = false
                    },
                ) {
                    Text(
                        text = stringResource(id = R.string.action_save),
                        color = colors.sakuraDeep,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(
                        text = stringResource(id = R.string.action_cancel),
                        color = colors.inkSecondary,
                    )
                }
            },
            text = { TimePicker(state = timePickerState) },
        )
    }

    if (showDeleteConfirm && onDeleteClick != null) {
        ConfirmDeleteDialog(
            title = stringResource(id = R.string.confirm_delete_habit_title),
            message = stringResource(id = R.string.confirm_delete_habit_message),
            onConfirm = {
                showDeleteConfirm = false
                onDeleteClick()
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }

    if (showDiscardConfirm) {
        ConfirmDiscardDraftDialog(
            onDiscard = {
                showDiscardConfirm = false
                onDismiss()
            },
            onKeepEditing = { showDiscardConfirm = false },
        )
    }

    if (showStartDatePicker) {
        MeworiDatePickerDialog(
            initialEpochDay = state.startEpochDay,
            onConfirm = { picked ->
                onStateChange(state.copy(startEpochDay = picked))
                showStartDatePicker = false
            },
            onDismiss = { showStartDatePicker = false },
        )
    }
}
