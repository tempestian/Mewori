package com.mewori.app.feature.dailypage.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.annotation.StringRes
import com.mewori.app.R
import com.mewori.app.core.util.LocalBitmapCache
import com.mewori.app.data.local.datastore.DiaryPaperStyle
import com.mewori.app.domain.model.PageTemplate
import com.mewori.app.ui.theme.MeworiExtendedColors
import com.mewori.app.ui.theme.MeworiThemeTokens
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

data class PaperTemplateMetrics(
    val lineSpacing: Dp,
    val hasVerticalMargin: Boolean,
    val marginOffset: Dp,
    val contentStartPadding: Dp,
    val textStartPadding: Dp,
)

data class PaperTemplateStyle(
    val paperBackground: Color,
    val ruleColor: Color,
    val marginColor: Color?,
    val secondaryMarginColor: Color?,
    val accentBlossomColor: Color,
    val accentBlossomCenterColor: Color,
)

object NotebookPaperGeometry {
    private const val MIN_FONT_SCALE = 1.0f
    private const val MAX_FONT_SCALE = 1.6f

    fun scaledStepDp(baseDp: Dp, fontScale: Float): Dp {
        val clamped = fontScale.coerceIn(MIN_FONT_SCALE, MAX_FONT_SCALE)
        return baseDp * clamped
    }

    /**
     * Distributes dot columns symmetrically across [widthPx] while keeping at least [minEdgeInsetPx]
     * from both horizontal edges.
     */
    fun computeCenteredDotXs(
        widthPx: Float,
        stepPx: Float,
        minEdgeInsetPx: Float = stepPx * 0.5f,
    ): List<Float> {
        if (widthPx <= 0f || stepPx <= 0f) return emptyList()
        val inset = minEdgeInsetPx.coerceAtLeast(0f)
        val usableWidth = widthPx - inset * 2f
        if (usableWidth < 0f) return listOf(widthPx * 0.5f)
        val intervals = floor(usableWidth / stepPx).toInt().coerceAtLeast(0)
        val span = intervals * stepPx
        val startX = (widthPx - span) * 0.5f
        return List(intervals + 1) { index -> startX + index * stepPx }
    }

    /**
     * Computes vertical grid lines anchored at [anchorInsetPx] (mirrored in RTL) so that text
     * starting slightly after [anchorInsetPx] sits cleanly inside the first column instead of
     * overlapping a vertical line.
     */
    fun computeSquareGridXs(
        widthPx: Float,
        stepPx: Float,
        anchorInsetPx: Float,
        isRtl: Boolean,
    ): List<Float> {
        if (widthPx <= 0f || stepPx <= 0f) return emptyList()
        val inset = anchorInsetPx.coerceIn(0f, widthPx)
        val positions = mutableListOf<Float>()
        if (isRtl) {
            var x = widthPx - inset
            while (x > 1f) {
                positions += x
                x -= stepPx
            }
            positions.reverse()
        } else {
            var x = inset
            while (x < widthPx - 1f) {
                positions += x
                x += stepPx
            }
        }
        return positions
    }
}

fun PageTemplate.paperMetrics(): PaperTemplateMetrics = when (this) {
    PageTemplate.CREAM_LINED,
    PageTemplate.LAVENDER_LINED,
    -> PaperTemplateMetrics(
        lineSpacing = 36.dp,
        hasVerticalMargin = true,
        marginOffset = 38.dp,
        contentStartPadding = 48.dp,
        textStartPadding = 50.dp,
    )
    PageTemplate.SAKURA_BLOSSOM -> PaperTemplateMetrics(
        lineSpacing = 36.dp,
        hasVerticalMargin = false,
        marginOffset = 0.dp,
        contentStartPadding = 16.dp,
        textStartPadding = 20.dp,
    )
    PageTemplate.CREAM_DOTTED,
    PageTemplate.PASTEL_GRID,
    -> PaperTemplateMetrics(
        lineSpacing = 28.dp,
        hasVerticalMargin = false,
        marginOffset = 0.dp,
        contentStartPadding = 16.dp,
        textStartPadding = 20.dp,
    )
    PageTemplate.BLANK -> PaperTemplateMetrics(
        lineSpacing = 28.dp,
        hasVerticalMargin = false,
        marginOffset = 0.dp,
        contentStartPadding = 16.dp,
        textStartPadding = 20.dp,
    )
}

fun resolvePaperTemplateStyle(
    template: PageTemplate,
    colors: MeworiExtendedColors,
    isDarkTheme: Boolean,
    isAmoled: Boolean,
): PaperTemplateStyle {
    val background = when (template) {
        PageTemplate.CREAM_LINED,
        PageTemplate.CREAM_DOTTED,
        PageTemplate.PASTEL_GRID,
        PageTemplate.BLANK,
        -> colors.notebookPaper
        PageTemplate.SAKURA_BLOSSOM -> colors.templateSakuraPaper
        PageTemplate.LAVENDER_LINED -> colors.templateLavenderPaper
    }

    val ruleColor = when (template) {
        PageTemplate.CREAM_LINED -> colors.notebookRule
        PageTemplate.CREAM_DOTTED -> lerp(
            colors.notebookRule,
            colors.inkMuted,
            when {
                isAmoled -> 0.28f
                isDarkTheme -> 0.24f
                else -> 0.20f
            },
        )
        PageTemplate.PASTEL_GRID -> lerp(
            colors.notebookRule,
            colors.sakuraPink,
            when {
                isAmoled -> 0.30f
                isDarkTheme -> 0.26f
                else -> 0.36f
            },
        ).copy(
            alpha = when {
                isAmoled -> 0.72f
                isDarkTheme -> 0.66f
                else -> 0.74f
            },
        )
        PageTemplate.BLANK -> Color.Transparent
        PageTemplate.SAKURA_BLOSSOM -> lerp(
            colors.notebookRule,
            colors.sakuraPink,
            when {
                isAmoled -> 0.34f
                isDarkTheme -> 0.30f
                else -> 0.42f
            },
        ).copy(
            alpha = when {
                isAmoled -> 0.76f
                isDarkTheme -> 0.72f
                else -> 0.80f
            },
        )
        PageTemplate.LAVENDER_LINED -> lerp(
            colors.notebookRule,
            colors.templateLavenderMargin,
            when {
                isAmoled -> 0.44f
                isDarkTheme -> 0.40f
                else -> 0.48f
            },
        )
    }

    val marginColor = when (template) {
        PageTemplate.CREAM_LINED -> colors.notebookMargin
        PageTemplate.LAVENDER_LINED -> colors.templateLavenderMargin
        else -> null
    }
    val secondaryMarginColor = marginColor?.copy(
        alpha = if (isDarkTheme) 0.42f else 0.46f,
    )

    val blossomAlpha = when {
        isAmoled -> 0.24f
        isDarkTheme -> 0.26f
        else -> 0.32f
    }
    val blossomCenterAlpha = when {
        isAmoled -> 0.42f
        isDarkTheme -> 0.46f
        else -> 0.54f
    }

    return PaperTemplateStyle(
        paperBackground = background,
        ruleColor = ruleColor,
        marginColor = marginColor,
        secondaryMarginColor = secondaryMarginColor,
        accentBlossomColor = colors.sakuraPink.copy(alpha = blossomAlpha),
        accentBlossomCenterColor = colors.sparkleGold.copy(alpha = blossomCenterAlpha),
    )
}

@StringRes
fun DiaryPaperStyle.labelRes(): Int = when (this) {
    DiaryPaperStyle.LINED -> R.string.diary_paper_lined
    DiaryPaperStyle.DOTTED -> R.string.diary_paper_dotted
    DiaryPaperStyle.GRID -> R.string.diary_paper_grid
    DiaryPaperStyle.PLAIN -> R.string.diary_paper_plain
    DiaryPaperStyle.SAKURA -> R.string.template_sakura_blossom
    DiaryPaperStyle.LAVENDER -> R.string.template_lavender_lined
}

fun resolveDiaryPaperStyle(
    style: DiaryPaperStyle,
    colors: MeworiExtendedColors,
    isDarkTheme: Boolean,
    isAmoled: Boolean,
): PaperTemplateStyle {
    return when (style) {
        DiaryPaperStyle.LINED -> resolvePaperTemplateStyle(PageTemplate.CREAM_LINED, colors, isDarkTheme, isAmoled)
            .copy(marginColor = null, secondaryMarginColor = null)
        DiaryPaperStyle.DOTTED -> resolvePaperTemplateStyle(PageTemplate.CREAM_DOTTED, colors, isDarkTheme, isAmoled)
        DiaryPaperStyle.GRID -> resolvePaperTemplateStyle(PageTemplate.BLANK, colors, isDarkTheme, isAmoled)
            .copy(
                ruleColor = colors.notebookRule.copy(
                    alpha = when {
                        isAmoled -> 0.84f
                        isDarkTheme -> 0.80f
                        else -> 0.74f
                    },
                ),
            )
        DiaryPaperStyle.PLAIN -> resolvePaperTemplateStyle(PageTemplate.BLANK, colors, isDarkTheme, isAmoled)
        DiaryPaperStyle.SAKURA -> resolvePaperTemplateStyle(PageTemplate.SAKURA_BLOSSOM, colors, isDarkTheme, isAmoled)
        DiaryPaperStyle.LAVENDER -> resolvePaperTemplateStyle(PageTemplate.LAVENDER_LINED, colors, isDarkTheme, isAmoled)
            .copy(marginColor = null, secondaryMarginColor = null)
    }
}

fun resolveDiaryPaperRuleColor(
    style: DiaryPaperStyle,
    colors: MeworiExtendedColors,
    isDarkTheme: Boolean,
    isAmoled: Boolean,
): Color = resolveDiaryPaperStyle(style, colors, isDarkTheme, isAmoled).ruleColor

internal fun DrawScope.drawStationeryMarginLine(
    marginOffsetPx: Float,
    primaryColor: Color,
    secondaryColor: Color?,
    layoutDirection: LayoutDirection,
) {
    val isRtl = layoutDirection == LayoutDirection.Rtl
    val primaryX = if (isRtl) size.width - marginOffsetPx else marginOffsetPx
    val mainStroke = 1.25.dp.toPx()
    drawLine(
        color = primaryColor,
        start = Offset(primaryX, 0f),
        end = Offset(primaryX, size.height),
        strokeWidth = mainStroke,
    )
    if (secondaryColor != null) {
        val secondaryGap = 2.6.dp.toPx()
        val secondaryX = if (isRtl) primaryX + secondaryGap else primaryX - secondaryGap
        if (secondaryX in 0f..size.width) {
            drawLine(
                color = secondaryColor,
                start = Offset(secondaryX, 0f),
                end = Offset(secondaryX, size.height),
                strokeWidth = 0.75.dp.toPx(),
            )
        }
    }
}

internal fun DrawScope.drawPaperPatternForLineYs(
    template: PageTemplate,
    style: PaperTemplateStyle,
    lineYs: List<Float>,
    stepPx: Float,
    layoutDirection: LayoutDirection,
) {
    if (template == PageTemplate.BLANK || lineYs.isEmpty()) return
    val strokePx = 1.dp.toPx()

    when (template) {
        PageTemplate.CREAM_LINED,
        PageTemplate.SAKURA_BLOSSOM,
        PageTemplate.LAVENDER_LINED,
        -> {
            lineYs.forEach { y ->
                drawLine(
                    color = style.ruleColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = strokePx,
                )
            }
        }

        PageTemplate.CREAM_DOTTED -> {
            val dotRadius = 1.25.dp.toPx()
            val xs = NotebookPaperGeometry.computeCenteredDotXs(
                widthPx = size.width,
                stepPx = stepPx,
                minEdgeInsetPx = 14.dp.toPx(),
            )
            lineYs.forEach { y ->
                xs.forEach { x ->
                    drawCircle(
                        color = style.ruleColor,
                        radius = dotRadius,
                        center = Offset(x, y),
                    )
                }
            }
        }

        PageTemplate.PASTEL_GRID -> {
            val gridStrokePx = 0.85.dp.toPx()
            val xs = NotebookPaperGeometry.computeSquareGridXs(
                widthPx = size.width,
                stepPx = stepPx,
                anchorInsetPx = 14.dp.toPx(),
                isRtl = layoutDirection == LayoutDirection.Rtl,
            )
            xs.forEach { x ->
                drawLine(
                    color = style.ruleColor,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = gridStrokePx,
                )
            }
            lineYs.forEach { y ->
                drawLine(
                    color = style.ruleColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = gridStrokePx,
                )
            }
        }

        PageTemplate.BLANK -> Unit
    }
}

internal fun DrawScope.drawSakuraBlossoms(
    petalColor: Color,
    centerColor: Color,
    layoutDirection: LayoutDirection,
) {
    val isRtl = layoutDirection == LayoutDirection.Rtl
    fun mirrorX(xFromEnd: Float): Float = if (isRtl) xFromEnd else size.width - xFromEnd
    fun mirrorFromStart(xFromStart: Float): Float = if (isRtl) size.width - xFromStart else xFromStart

    val blossoms = listOf(
        Offset(mirrorX(42.dp.toPx()), 46.dp.toPx()) to 16.dp.toPx(),
        Offset(mirrorX(82.dp.toPx()), 76.dp.toPx()) to 10.dp.toPx(),
        Offset(mirrorFromStart(28.dp.toPx()), (size.height - 96.dp.toPx()).coerceAtLeast(120.dp.toPx())) to 13.5.dp.toPx(),
    )

    blossoms.forEach { (center, radius) ->
        val petalW = radius * 0.72f
        val petalH = radius * 1.06f
        for (i in 0 until 5) {
            val angleDeg = i * 72f - 90f
            val angleRad = Math.toRadians(angleDeg.toDouble())
            val petalCenter = Offset(
                x = center.x + (cos(angleRad) * radius * 0.56).toFloat(),
                y = center.y + (sin(angleRad) * radius * 0.56).toFloat(),
            )
            rotate(degrees = angleDeg + 90f, pivot = petalCenter) {
                drawOval(
                    color = petalColor,
                    topLeft = Offset(petalCenter.x - petalW * 0.5f, petalCenter.y - petalH * 0.5f),
                    size = Size(petalW, petalH),
                )
            }
        }
        drawCircle(
            color = centerColor,
            radius = radius * 0.22f,
            center = center,
        )
    }

    // Two gentle drifting fallen petals for stationery softness
    val driftingPetals = listOf(
        Triple(Offset(mirrorX(112.dp.toPx()), 44.dp.toPx()), 6.5.dp.toPx(), -26f),
        Triple(Offset(mirrorFromStart(62.dp.toPx()), (size.height - 62.dp.toPx()).coerceAtLeast(160.dp.toPx())), 5.5.dp.toPx(), 34f),
    )
    driftingPetals.forEach { (center, petalRadius, rotationDeg) ->
        rotate(degrees = rotationDeg, pivot = center) {
            drawOval(
                color = petalColor.copy(alpha = petalColor.alpha * 0.85f),
                topLeft = Offset(center.x - petalRadius * 0.55f, center.y - petalRadius * 0.9f),
                size = Size(petalRadius * 1.1f, petalRadius * 1.8f),
            )
        }
    }
}

@Composable
fun NotebookPaperSurface(
    modifier: Modifier = Modifier,
    template: PageTemplate = PageTemplate.CREAM_LINED,
    backgroundImagePath: String? = null,
    drawPaperPattern: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = MeworiThemeTokens.colors
    val isDarkTheme = MeworiThemeTokens.isDarkTheme
    val isAmoled = MeworiThemeTokens.isAmoled
    val metrics = template.paperMetrics()
    val paperStyle = resolvePaperTemplateStyle(
        template = template,
        colors = colors,
        isDarkTheme = isDarkTheme,
        isAmoled = isAmoled,
    )

    val backgroundBitmap: ImageBitmap? by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = backgroundImagePath,
    ) {
        value = if (backgroundImagePath.isNullOrBlank()) {
            null
        } else {
            LocalBitmapCache.loadSampled(backgroundImagePath, 1400)?.asImageBitmap()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(paperStyle.paperBackground),
    ) {
        backgroundBitmap?.let { bmp ->
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        paperStyle.paperBackground.copy(
                            alpha = when {
                                isAmoled -> 0.72f
                                isDarkTheme -> 0.66f
                                else -> 0.56f
                            },
                        ),
                    ),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val lineSpacingPx = metrics.lineSpacing.toPx()
                    if (drawPaperPattern && template != PageTemplate.BLANK && lineSpacingPx > 0f) {
                        val lineYs = mutableListOf<Float>()
                        var y = lineSpacingPx
                        while (y < size.height) {
                            lineYs += y
                            y += lineSpacingPx
                        }
                        drawPaperPatternForLineYs(
                            template = template,
                            style = paperStyle,
                            lineYs = lineYs,
                            stepPx = lineSpacingPx,
                            layoutDirection = layoutDirection,
                        )
                    }

                    val marginColor = paperStyle.marginColor
                    if (metrics.hasVerticalMargin && marginColor != null) {
                        drawStationeryMarginLine(
                            marginOffsetPx = metrics.marginOffset.toPx(),
                            primaryColor = marginColor,
                            secondaryColor = paperStyle.secondaryMarginColor,
                            layoutDirection = layoutDirection,
                        )
                    }

                    if (template == PageTemplate.SAKURA_BLOSSOM) {
                        drawSakuraBlossoms(
                            petalColor = paperStyle.accentBlossomColor,
                            centerColor = paperStyle.accentBlossomCenterColor,
                            layoutDirection = layoutDirection,
                        )
                    }
                },
            content = content,
        )
    }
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
                    PageTemplatePreviewCard(
                        template = template,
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
                    DiaryPaperPreviewCard(
                        diaryStyle = paperStyle,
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

@Composable
private fun DiaryPaperPreviewCard(
    diaryStyle: DiaryPaperStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MeworiThemeTokens.colors
    val isDarkTheme = MeworiThemeTokens.isDarkTheme
    val isAmoled = MeworiThemeTokens.isAmoled
    val style = resolveDiaryPaperStyle(
        style = diaryStyle,
        colors = colors,
        isDarkTheme = isDarkTheme,
        isAmoled = isAmoled,
    )
    val label = stringResource(id = diaryStyle.labelRes())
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
                    when (diaryStyle) {
                        DiaryPaperStyle.LINED,
                        DiaryPaperStyle.LAVENDER,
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
                        }

                        DiaryPaperStyle.DOTTED -> {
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

                        DiaryPaperStyle.GRID -> {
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

                        DiaryPaperStyle.SAKURA -> {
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
                            val center = Offset(
                                x = if (layoutDirection == LayoutDirection.Rtl) 13.dp.toPx() else size.width - 13.dp.toPx(),
                                y = size.height - 13.dp.toPx(),
                            )
                            val r = 6.2.dp.toPx()
                            for (i in 0 until 5) {
                                val angleDeg = i * 72f - 90f
                                val angleRad = Math.toRadians(angleDeg.toDouble())
                                val pCenter = Offset(
                                    x = center.x + (cos(angleRad) * r * 0.55).toFloat(),
                                    y = center.y + (sin(angleRad) * r * 0.55).toFloat(),
                                )
                                rotate(degrees = angleDeg + 90f, pivot = pCenter) {
                                    drawOval(
                                        color = style.accentBlossomColor.copy(alpha = (style.accentBlossomColor.alpha * 1.45f).coerceAtMost(0.65f)),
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

                        DiaryPaperStyle.PLAIN -> {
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

@Composable
private fun PageTemplatePreviewCard(
    template: PageTemplate,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MeworiThemeTokens.colors
    val isDarkTheme = MeworiThemeTokens.isDarkTheme
    val isAmoled = MeworiThemeTokens.isAmoled
    val style = resolvePaperTemplateStyle(
        template = template,
        colors = colors,
        isDarkTheme = isDarkTheme,
        isAmoled = isAmoled,
    )
    val label = stringResource(id = template.labelRes)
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
                    when (template) {
                        PageTemplate.CREAM_LINED,
                        PageTemplate.LAVENDER_LINED,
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

                        PageTemplate.CREAM_DOTTED -> {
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

                        PageTemplate.PASTEL_GRID -> {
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

                        PageTemplate.SAKURA_BLOSSOM -> {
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
                            val center = Offset(
                                x = if (layoutDirection == LayoutDirection.Rtl) 13.dp.toPx() else size.width - 13.dp.toPx(),
                                y = 13.dp.toPx(),
                            )
                            val r = 6.5.dp.toPx()
                            for (i in 0 until 5) {
                                val angleDeg = i * 72f - 90f
                                val angleRad = Math.toRadians(angleDeg.toDouble())
                                val pCenter = Offset(
                                    x = center.x + (cos(angleRad) * r * 0.55).toFloat(),
                                    y = center.y + (sin(angleRad) * r * 0.55).toFloat(),
                                )
                                rotate(degrees = angleDeg + 90f, pivot = pCenter) {
                                    drawOval(
                                        color = style.accentBlossomColor.copy(alpha = (style.accentBlossomColor.alpha * 1.45f).coerceAtMost(0.65f)),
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

                        PageTemplate.BLANK -> {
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
