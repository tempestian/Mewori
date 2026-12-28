package com.mewori.app.feature.dailypage.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.mewori.app.domain.model.DailyMood
import com.mewori.app.ui.theme.MeworiThemeTokens

@Composable
fun MoodSelectorBar(
    selectedMoodId: String?,
    onSelectMood: (DailyMood?) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = MeworiThemeTokens.colors
    val isDarkTheme = MeworiThemeTokens.isDarkTheme
    val haptic = LocalHapticFeedback.current
    val selected = DailyMood.fromId(selectedMoodId)

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .selectableGroup(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(
            items = DailyMood.entries,
            key = { it.id },
        ) { mood ->
            val isSelected = selected == mood
            val moodColor = Color(mood.colorArgb)
            val selectedFillAlpha = if (isDarkTheme) 0.22f else 0.35f
            val selectedBorderColor = if (isDarkTheme) moodColor.copy(alpha = 0.45f) else moodColor
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(MaterialTheme.shapes.small)
                    .selectable(
                        selected = isSelected,
                        enabled = enabled,
                        role = Role.RadioButton,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectMood(if (isSelected) null else mood)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (isSelected) moodColor.copy(alpha = selectedFillAlpha) else colors.paperElevated,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) selectedBorderColor else colors.paperLine,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = mood.emoji,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.clearAndSetSemantics {},
                        )
                        Text(
                            text = stringResource(id = mood.labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) colors.inkPrimary else colors.inkSecondary,
                        )
                    }
                }
            }
        }
    }
}
