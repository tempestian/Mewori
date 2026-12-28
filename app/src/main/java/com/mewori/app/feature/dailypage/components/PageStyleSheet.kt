package com.mewori.app.feature.dailypage.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mewori.app.R
import com.mewori.app.core.util.AssetFontLoader
import com.mewori.app.core.util.NotebookFontOption
import com.mewori.app.domain.model.PageTemplate
import com.mewori.app.ui.theme.MeworiThemeTokens

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PageStyleSheet(
    selectedTemplate: PageTemplate,
    hasBackgroundImage: Boolean,
    selectedFontId: String?,
    availableFonts: List<NotebookFontOption>,
    onSelectTemplate: (PageTemplate) -> Unit,
    onPickPhoto: () -> Unit,
    onTakeCameraPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onSelectFont: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MeworiThemeTokens.colors
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.paperSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(id = R.string.page_style_title),
                style = MaterialTheme.typography.titleLarge,
                color = colors.inkPrimary,
                modifier = Modifier.semantics { heading() },
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(id = R.string.page_style_template_section),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.inkSecondary,
                    modifier = Modifier.semantics { heading() },
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PageTemplate.entries.forEach { template ->
                        val swatchColor = when (template) {
                            PageTemplate.CREAM_LINED,
                            PageTemplate.CREAM_DOTTED,
                            -> colors.notebookPaper
                            PageTemplate.SAKURA_BLOSSOM -> colors.templateSakuraPaper
                            PageTemplate.LAVENDER_LINED -> colors.templateLavenderPaper
                            PageTemplate.PASTEL_GRID -> colors.sakuraPink.copy(alpha = 0.35f)
                        }
                        val swatchBorder = when (template) {
                            PageTemplate.CREAM_LINED -> colors.notebookMargin
                            PageTemplate.CREAM_DOTTED -> colors.notebookRule
                            PageTemplate.SAKURA_BLOSSOM -> colors.sakuraPink
                            PageTemplate.LAVENDER_LINED -> colors.templateLavenderMargin
                            PageTemplate.PASTEL_GRID -> colors.sakuraDeep
                        }
                        FilterChip(
                            selected = selectedTemplate == template,
                            onClick = { onSelectTemplate(template) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(1.5.dp, swatchBorder, CircleShape),
                                )
                            },
                            label = { Text(text = stringResource(id = template.labelRes)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.sakuraSoft,
                                selectedLabelColor = colors.inkPrimary,
                            ),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(id = R.string.page_style_photo_section),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.inkSecondary,
                    modifier = Modifier.semantics { heading() },
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedButton(
                        onClick = onPickPhoto,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, colors.sakuraPink),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoLibrary,
                            contentDescription = null,
                            tint = colors.sakuraDeep,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(id = R.string.page_style_pick_photo),
                            color = colors.inkPrimary,
                        )
                    }

                    OutlinedButton(
                        onClick = onTakeCameraPhoto,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, colors.sakuraPink),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CameraAlt,
                            contentDescription = null,
                            tint = colors.sakuraDeep,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(id = R.string.page_style_take_photo),
                            color = colors.inkPrimary,
                        )
                    }

                    if (hasBackgroundImage) {
                        TextButton(onClick = onRemovePhoto) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = colors.alarmCoral,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(id = R.string.page_style_remove_photo),
                                color = colors.alarmCoral,
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(id = R.string.page_style_font_section),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.inkSecondary,
                    modifier = Modifier.semantics { heading() },
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    availableFonts.forEach { font ->
                        val fontFamily = remember(font.id) {
                            AssetFontLoader.resolveFontFamily(context, font.id)
                        }
                        FilterChip(
                            selected = selectedFontId == font.id,
                            onClick = { onSelectFont(font.id) },
                            label = {
                                Text(
                                    text = font.label,
                                    fontFamily = fontFamily,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.sakuraSoft,
                                selectedLabelColor = colors.inkPrimary,
                            ),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
