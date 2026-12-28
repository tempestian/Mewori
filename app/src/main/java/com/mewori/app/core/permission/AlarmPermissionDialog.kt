package com.mewori.app.core.permission

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mewori.app.R
import com.mewori.app.ui.theme.MeworiThemeTokens

@Composable
fun AlarmPermissionDialog(
    status: AlarmPermissionStatus,
    onRequestNotifications: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenFullScreenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MeworiThemeTokens.colors

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.paperSurface,
        shape = MaterialTheme.shapes.large,
        title = {
            Text(
                text = stringResource(id = R.string.permission_alarm_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                color = colors.inkPrimary,
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(id = R.string.permission_alarm_dialog_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary,
                )

                if (!status.hasNotificationPermission) {
                    PermissionActionRow(
                        title = stringResource(id = R.string.permission_notifications_title),
                        reason = stringResource(id = R.string.permission_notifications_reason),
                        buttonLabel = stringResource(id = R.string.permission_action_allow),
                        onClick = onRequestNotifications,
                    )
                }

                if (!status.canScheduleExactAlarms) {
                    PermissionActionRow(
                        title = stringResource(id = R.string.permission_exact_alarm_title),
                        reason = stringResource(id = R.string.permission_exact_alarm_reason),
                        buttonLabel = stringResource(id = R.string.permission_action_settings),
                        onClick = onOpenExactAlarmSettings,
                    )
                }

                if (!status.canUseFullScreenIntent) {
                    PermissionActionRow(
                        title = stringResource(id = R.string.permission_fullscreen_title),
                        reason = stringResource(id = R.string.permission_fullscreen_reason),
                        buttonLabel = stringResource(id = R.string.permission_action_settings),
                        onClick = onOpenFullScreenSettings,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(id = R.string.action_close),
                    color = colors.sakuraDeep,
                )
            }
        },
    )
}

@Composable
private fun PermissionActionRow(
    title: String,
    reason: String,
    buttonLabel: String,
    onClick: () -> Unit,
) {
    val colors = MeworiThemeTokens.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.inkPrimary,
            )
            Text(
                text = reason,
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
            )
        }
        Button(
            onClick = onClick,
            shape = MaterialTheme.shapes.small,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.sakuraDeep,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Text(
                text = buttonLabel,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
