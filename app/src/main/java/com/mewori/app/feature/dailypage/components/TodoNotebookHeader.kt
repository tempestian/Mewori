package com.mewori.app.feature.dailypage.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mewori.app.R
import com.mewori.app.ui.theme.MeworiThemeTokens

@Composable
fun TodoNotebookHeader(
    completedCount: Int,
    totalCount: Int,
    modifier: Modifier = Modifier,
    startPadding: Dp = 48.dp,
    onAddHabitClick: (() -> Unit)? = null,
) {
    val colors = MeworiThemeTokens.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = startPadding, end = 16.dp, top = 14.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SparkleAccent(color = colors.sakuraDeep, modifier = Modifier.size(16.dp))

            Box(
                modifier = Modifier
                    .drawBehind {
                        val brushColor = colors.highlighterPink
                        drawRoundRect(
                            color = brushColor,
                            topLeft = Offset(-6.dp.toPx(), 2.dp.toPx()),
                            size = Size(size.width + 12.dp.toPx(), size.height - 2.dp.toPx()),
                            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                        )
                        drawCircle(
                            color = brushColor.copy(alpha = 0.45f),
                            radius = size.height * 0.48f,
                            center = Offset(size.width * 0.16f, size.height * 0.42f),
                        )
                        drawCircle(
                            color = brushColor.copy(alpha = 0.45f),
                            radius = size.height * 0.50f,
                            center = Offset(size.width * 0.82f, size.height * 0.52f),
                        )
                    }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.todo_header_title),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (onAddHabitClick != null) {
                Surface(
                    onClick = onAddHabitClick,
                    shape = MaterialTheme.shapes.small,
                    color = colors.sakuraSoft,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .semantics { role = Role.Button },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = colors.inkPrimary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(id = R.string.habit_badge_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.inkPrimary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
            if (totalCount > 0) {
                Text(
                    text = "$completedCount / $totalCount",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.inkPrimary,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .background(colors.sakuraSoft)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun SparkleAccent(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension / 2f
        val inner = r * 0.28f
        val path = Path().apply {
            moveTo(cx, cy - r)
            quadraticTo(cx, cy, cx + r, cy)
            quadraticTo(cx, cy, cx, cy + r)
            quadraticTo(cx, cy, cx - r, cy)
            quadraticTo(cx, cy, cx, cy - r)
            close()
        }
        drawPath(path = path, color = color.copy(alpha = 0.75f))
        drawCircle(color = color, radius = inner * 0.5f, center = Offset(cx, cy))
    }
}
