package com.mewori.app.feature.dailypage.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.mewori.app.R
import com.mewori.app.data.local.datastore.DiaryPaperStyle
import com.mewori.app.domain.model.PageTemplate
import com.mewori.app.ui.theme.MeworiThemeTokens
import kotlin.math.cos
import kotlin.math.sin

private enum class PaperPreviewPattern {
    LINED,
    DOTTED,
    GRID,
    SAKURA_TOP,
    SAKURA_BOTTOM,
    BLANK,
}

@Composable
fun PageTemplatePickerGrid(
    selectedTemplate: PageTemplate,
    onSelectTemplate: (PageTemplate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = PageTemplate.entries.chunked(3)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        rows.forEach { rowTemplates ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowTemplates.forEach { template ->
                    val style = resolvePaperTemplateStyle(
                        template = template,
                        colors = MeworiThemeTokens.colors,
                        isDarkTheme = MeworiThemeTokens.isDarkTheme,
                        isAmoled = MeworiThemeTokens.isAmoled,
                    )
                    StationeryPaperPreviewCard(
                        label = stringResource(id = template.labelRes),
                        style = style,
                        pattern = template.toPreviewPattern(),
                        selected = selectedTemplate == template,
                        onClick = { onSelectTemplate(template) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(3 - rowTemplates.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun DiaryPaperStylePickerGrid(
    selectedStyle: DiaryPaperStyle,
    onSelectStyle: (DiaryPaperStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = DiaryPaperStyle.entries.chunked(3)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        rows.forEach { rowStyles ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowStyles.forEach { paperStyle ->
                    val style = resolveDiaryPaperStyle(
                        style = paperStyle,
                        colors = MeworiThemeTokens.colors,
                        isDarkTheme = MeworiThemeTokens.isDarkTheme,
                        isAmoled = MeworiThemeTokens.isAmoled,
                    )
                    StationeryPaperPreviewCard(
                        label = stringResource(id = paperStyle.labelRes()),
                        style = style,
                        pattern = paperStyle.toPreviewPattern(),
                        selected = selectedStyle == paperStyle,
                        onClick = { onSelectStyle(paperStyle) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(3 - rowStyles.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryPaperStyleSheet(
    selectedStyle: DiaryPaperStyle,
    onSelectStyle: (DiaryPaperStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MeworiThemeTokens.colors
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
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(id = R.string.settings_diary_paper_style_title),
                style = MaterialTheme.typography.titleLarge,
                color = colors.inkPrimary,
                modifier = Modifier.semantics { heading() },
            )
            DiaryPaperStylePickerGrid(
                selectedStyle = selectedStyle,
                onSelectStyle = { style ->
                    onSelectStyle(style)
                    onDismiss()
                },
            )
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

private fun PageTemplate.toPreviewPattern(): PaperPreviewPattern = when (this) {
    PageTemplate.CREAM_LINED,
    PageTemplate.LAVENDER_LINED,
    -> PaperPreviewPattern.LINED
    PageTemplate.CREAM_DOTTED -> PaperPreviewPattern.DOTTED
    PageTemplate.PASTEL_GRID -> PaperPreviewPattern.GRID
    PageTemplate.SAKURA_BLOSSOM -> PaperPreviewPattern.SAKURA_TOP
    PageTemplate.BLANK -> PaperPreviewPattern.BLANK
}

private fun DiaryPaperStyle.toPreviewPattern(): PaperPreviewPattern = when (this) {
    DiaryPaperStyle.LINED,
    DiaryPaperStyle.LAVENDER,
    -> PaperPreviewPattern.LINED
    DiaryPaperStyle.DOTTED -> PaperPreviewPattern.DOTTED
    DiaryPaperStyle.GRID -> PaperPreviewPattern.GRID
    DiaryPaperStyle.SAKURA -> PaperPreviewPattern.SAKURA_BOTTOM
    DiaryPaperStyle.PLAIN -> PaperPreviewPattern.BLANK
}

@Composable
private fun StationeryPaperPreviewCard(
    label: String,
    style: PaperTemplateStyle,
    pattern: PaperPreviewPattern,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MeworiThemeTokens.colors
    val isDarkTheme = MeworiThemeTokens.isDarkTheme
    val cardShape = RoundedCornerShape(14.dp)

    Surface(
        shape = cardShape,
        color = if (selected) colors.sakuraSoft.copy(alpha = if (isDarkTheme) 0.55f else 0.7f) else colors.paperElevated,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) colors.sakuraDeep else colors.paperLine,
        ),
        modifier = modifier
            .clip(cardShape)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(style.paperBackground),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 0.9.dp.toPx()
                    when (pattern) {
                        PaperPreviewPattern.LINED -> {
                            val step = size.height / 5f
                            for (i in 1..4) {
                                val y = step * i
                                drawLine(
                                    color = style.ruleColor,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = strokePx,
                                )
                            }
                            style.marginColor?.let { marginColor ->
                                val marginX = if (layoutDirection == LayoutDirection.Rtl) {
                                    size.width - 13.dp.toPx()
                                } else {
                                    13.dp.toPx()
                                }
                                drawLine(
                                    color = marginColor,
                                    start = Offset(marginX, 0f),
                                    end = Offset(marginX, size.height),
                                    strokeWidth = 1.15.dp.toPx(),
                                )
                            }
                        }

                        PaperPreviewPattern.DOTTED -> {
                            val step = 10.dp.toPx()
                            val dotRadius = 1.05.dp.toPx()
                            val xs = NotebookPaperGeometry.computeCenteredDotXs(
                                widthPx = size.width,
                                stepPx = step,
                                minEdgeInsetPx = 6.dp.toPx(),
                            )
                            var y = step
                            while (y < size.height - 3.dp.toPx()) {
                                xs.forEach { x ->
                                    drawCircle(
                                        color = style.ruleColor,
                                        radius = dotRadius,
                                        center = Offset(x, y),
                                    )
                                }
                                y += step
                            }
                        }

                        PaperPreviewPattern.GRID -> {
                            val step = 10.dp.toPx()
                            val gridStroke = 0.8.dp.toPx()
                            val xs = NotebookPaperGeometry.computeSquareGridXs(
                                widthPx = size.width,
                                stepPx = step,
                                anchorInsetPx = 8.dp.toPx(),
                                isRtl = layoutDirection == LayoutDirection.Rtl,
                            )
                            xs.forEach { x ->
                                drawLine(
                                    color = style.ruleColor,
                                    start = Offset(x, 0f),
                                    end = Offset(x, size.height),
                                    strokeWidth = gridStroke,
                                )
                            }
                            var y = step
                            while (y < size.height - 2.dp.toPx()) {
                                drawLine(
                                    color = style.ruleColor,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = gridStroke,
                                )
                                y += step
                            }
                        }

                        PaperPreviewPattern.SAKURA_TOP,
                        PaperPreviewPattern.SAKURA_BOTTOM,
                        -> {
                            val step = size.height / 5f
                            for (i in 1..4) {
                                val y = step * i
                                drawLine(
                                    color = style.ruleColor,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = strokePx,
                                )
                            }
                            val isBottom = pattern == PaperPreviewPattern.SAKURA_BOTTOM
                            val center = Offset(
                                x = if (layoutDirection == LayoutDirection.Rtl) 13.dp.toPx() else size.width - 13.dp.toPx(),
                                y = if (isBottom) size.height - 13.dp.toPx() else 13.dp.toPx(),
                            )
                            val r = if (isBottom) 6.2.dp.toPx() else 6.5.dp.toPx()
                            for (i in 0 until 5) {
                                val angleDeg = i * 72f - 90f
                                val angleRad = Math.toRadians(angleDeg.toDouble())
                                val pCenter = Offset(
                                    x = center.x + (cos(angleRad) * r * 0.55).toFloat(),
                                    y = center.y + (sin(angleRad) * r * 0.55).toFloat(),
                                )
                                rotate(degrees = angleDeg + 90f, pivot = pCenter) {
                                    drawOval(
                                        color = style.accentBlossomColor.copy(
                                            alpha = (style.accentBlossomColor.alpha * 1.45f).coerceAtMost(0.65f),
                                        ),
                                        topLeft = Offset(pCenter.x - r * 0.35f, pCenter.y - r * 0.52f),
                                        size = Size(r * 0.70f, r * 1.04f),
                                    )
                                }
                            }
                            drawCircle(
                                color = style.accentBlossomCenterColor,
                                radius = r * 0.24f,
                                center = center,
                            )
                        }

                        PaperPreviewPattern.BLANK -> {
                            // Subtle corner crease line to signal clean stationery sheet
                            val corner = 11.dp.toPx()
                            val xEdge = if (layoutDirection == LayoutDirection.Rtl) corner else size.width - corner
                            val xTip = if (layoutDirection == LayoutDirection.Rtl) 0f else size.width
                            drawLine(
                                color = colors.notebookBorder.copy(alpha = 0.75f),
                                start = Offset(xEdge, 0f),
                                end = Offset(xTip, corner),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }
                    }
                }

                // Crisp hairline frame around the miniature paper swatch
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(
                            width = 0.8.dp,
                            color = colors.notebookBorder.copy(alpha = if (isDarkTheme) 0.85f else 0.75f),
                            shape = RoundedCornerShape(9.dp),
                        ),
                )

                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(colors.sakuraDeep),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }

            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = if (selected) colors.inkPrimary else colors.inkSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}
