package com.mewori.app.feature.calendar.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mewori.app.R
import com.mewori.app.core.util.LocalCalendarSystem
import com.mewori.app.core.util.MeworiDateFormatter
import com.mewori.app.data.local.datastore.CalendarSystem
import com.mewori.app.domain.model.CalendarDay
import com.mewori.app.ui.theme.MeworiThemeTokens

@Composable
fun CalendarDayCell(
    day: CalendarDay,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    showMoodColors: Boolean = true,
    cycleColor: Color? = null,
    fertileColor: Color? = null,
    calendarSystem: CalendarSystem = LocalCalendarSystem.current,
) {
    val colors = MeworiThemeTokens.colors
    val isDarkTheme = MeworiThemeTokens.isDarkTheme
    val onSelectedColor = MaterialTheme.colorScheme.onPrimary
    val shape = MaterialTheme.shapes.small
    val moodTint = day.mood?.let { Color(it.colorArgb).copy(alpha = if (isDarkTheme) 0.22f else 0.28f) }
    val activeCycleColor = cycleColor ?: colors.alarmCoral
    val activeFertileColor = fertileColor ?: colors.templateLavenderMargin

    val targetBackgroundColor = when {
        isSelected -> colors.sakuraDeep
        showMoodColors && moodTint != null -> moodTint
        day.isPeriodDay -> activeCycleColor.copy(alpha = 0.22f)
        day.isPredictedPeriodDay -> activeCycleColor.copy(alpha = 0.11f)
        day.isFertileDay -> activeFertileColor.copy(alpha = 0.14f)
        else -> Color.Transparent
    }

    val targetTextColor = when {
        isSelected -> onSelectedColor
        day.isToday -> colors.sakuraDeep
        day.isPeriodDay -> activeCycleColor
        day.isCurrentMonth -> colors.inkPrimary
        else -> colors.inkMuted.copy(alpha = 0.65f)
    }

    val backgroundColor by animateColorAsState(
        targetValue = targetBackgroundColor,
        animationSpec = tween(durationMillis = 160),
        label = "calendar_day_bg",
    )
    val textColor by animateColorAsState(
        targetValue = targetTextColor,
        animationSpec = tween(durationMillis = 160),
        label = "calendar_day_text",
    )

    val borderModifier = when {
        isSelected -> Modifier
        day.isToday -> Modifier.border(
            width = 1.25.dp,
            color = colors.sakuraDeep.copy(alpha = 0.7f),
            shape = shape,
        )
        day.isPredictedPeriodDay && !day.isPeriodDay -> Modifier.border(
            width = 1.dp,
            color = activeCycleColor.copy(alpha = if (isDarkTheme) 0.45f else 0.6f),
            shape = shape,
        )
        else -> Modifier
    }

    val hasAnyIndicator = day.hasContent ||
        day.hasSpecialDay ||
        day.isPeriodDay ||
        day.isPredictedPeriodDay ||
        day.isFertileDay

    val currentLocale = androidx.compose.ui.text.intl.Locale.current.platformLocale
    val fullDateText = remember(day.date, calendarSystem, currentLocale) {
        MeworiDateFormatter.formatFullDateWithWeekday(day.date, calendarSystem, currentLocale)
    }
    val todayLabel = if (day.isToday) stringResource(id = R.string.special_day_today) else null
    val moodLabel = day.mood?.let { stringResource(id = it.labelRes) }
    val specialDayLabel = if (day.hasSpecialDay) stringResource(id = R.string.plan_type_special_day) else null
    val cycleLabel = when {
        day.isPeriodDay -> stringResource(id = R.string.cycle_legend_logged)
        day.isPredictedPeriodDay -> stringResource(id = R.string.cycle_legend_predicted)
        day.isFertileDay -> stringResource(id = R.string.cycle_legend_fertile)
        else -> null
    }
    val hasContentLabel = if (day.hasContent) stringResource(id = R.string.calendar_agenda_note_label) else null
    val dayContentDescription = remember(
        fullDateText,
        todayLabel,
        moodLabel,
        specialDayLabel,
        cycleLabel,
        hasContentLabel,
    ) {
        listOfNotNull(
            fullDateText,
            todayLabel,
            moodLabel,
            specialDayLabel,
            cycleLabel,
            hasContentLabel,
        ).joinToString(", ")
    }
    val openDailyPageLabel = if (isSelected) {
        stringResource(id = R.string.calendar_agenda_open_daily_page)
    } else {
        null
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .clip(shape)
            .background(backgroundColor)
            .then(borderModifier)
            .semantics(mergeDescendants = true) {
                selected = isSelected
                contentDescription = dayContentDescription
            }
            .clickable(
                onClickLabel = openDailyPageLabel,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        val density = LocalDensity.current
        val fontScale = density.fontScale.coerceAtLeast(1f)
        val clampedScale = fontScale.coerceAtMost(1.35f)
        val dayNumber = MeworiDateFormatter.dayOfMonth(day.date, calendarSystem)
        Text(
            text = dayNumber.toString(),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = (14f * clampedScale / fontScale).sp,
                fontWeight = if (day.isToday || isSelected || day.isPeriodDay) FontWeight.Bold else FontWeight.Medium,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center,
            color = textColor,
            modifier = Modifier.clearAndSetSemantics {},
        )

        if (hasAnyIndicator) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp)
                    .clearAndSetSemantics {},
            ) {
                if (day.hasContent) {
                    Box(
                        modifier = Modifier
                            .size(4.5.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isSelected -> onSelectedColor
                                    day.isCurrentMonth -> colors.sakuraDeep
                                    else -> colors.sakuraPink.copy(alpha = 0.65f)
                                },
                            ),
                    )
                }
                if (day.hasSpecialDay) {
                    Box(
                        modifier = Modifier
                            .size(4.5.dp)
                            .rotate(45f)
                            .clip(RoundedCornerShape(1.dp))
                            .background(if (isSelected) onSelectedColor.copy(alpha = 0.9f) else colors.sparkleGold),
                    )
                }
                if (day.isPeriodDay) {
                    Box(
                        modifier = Modifier
                            .size(4.5.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) onSelectedColor.copy(alpha = 0.9f) else activeCycleColor,
                            ),
                    )
                } else if (day.isPredictedPeriodDay) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .border(
                                width = 1.25.dp,
                                color = if (isSelected) onSelectedColor.copy(alpha = 0.9f) else activeCycleColor,
                                shape = CircleShape,
                            ),
                    )
                } else if (day.isFertileDay) {
                    Box(
                        modifier = Modifier
                            .size(4.5.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) onSelectedColor.copy(alpha = 0.85f) else activeFertileColor),
                    )
                }
            }
        }
    }
}
