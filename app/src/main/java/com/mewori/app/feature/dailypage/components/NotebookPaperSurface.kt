package com.mewori.app.feature.dailypage.components

import com.mewori.app.core.util.LocalBitmapCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.mewori.app.domain.model.PageTemplate
import com.mewori.app.ui.theme.MeworiThemeTokens
import kotlin.math.cos
import kotlin.math.sin

data class PaperTemplateMetrics(
    val lineSpacing: Dp,
    val hasVerticalMargin: Boolean,
    val marginOffset: Dp,
    val contentStartPadding: Dp,
    val textStartPadding: Dp,
)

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
        textStartPadding = 28.dp,
    )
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
    val metrics = template.paperMetrics()

    val baseBackground = when (template) {
        PageTemplate.CREAM_LINED,
        PageTemplate.CREAM_DOTTED,
        PageTemplate.PASTEL_GRID,
        -> colors.notebookPaper
        PageTemplate.SAKURA_BLOSSOM -> colors.templateSakuraPaper
        PageTemplate.LAVENDER_LINED -> colors.templateLavenderPaper
    }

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
            .background(baseBackground),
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
                    .background(baseBackground.copy(alpha = if (isDarkTheme) 0.66f else 0.56f)),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val lineSpacingPx = metrics.lineSpacing.toPx()
                    val marginX = metrics.marginOffset.toPx()
                    val strokePx = 1.dp.toPx()

                    when (template) {
                        PageTemplate.CREAM_LINED -> {
                            val resolvedMarginX = if (layoutDirection == LayoutDirection.Rtl) {
                                size.width - marginX
                            } else {
                                marginX
                            }
                            if (drawPaperPattern) {
                                var y = lineSpacingPx
                                while (y < size.height) {
                                    drawLine(
                                        color = colors.notebookRule,
                                        start = Offset(0f, y),
                                        end = Offset(size.width, y),
                                        strokeWidth = strokePx,
                                    )
                                    y += lineSpacingPx
                                }
                            }
                            drawLine(
                                color = colors.notebookMargin,
                                start = Offset(resolvedMarginX, 0f),
                                end = Offset(resolvedMarginX, size.height),
                                strokeWidth = 1.4.dp.toPx(),
                            )
                        }

                        PageTemplate.CREAM_DOTTED -> {
                            if (drawPaperPattern) {
                                val dotStep = lineSpacingPx
                                val dotRadius = 1.5.dp.toPx()
                                var y = dotStep
                                while (y < size.height) {
                                    var x = dotStep
                                    while (x < size.width) {
                                        drawCircle(
                                            color = colors.notebookRule,
                                            radius = dotRadius,
                                            center = Offset(x, y),
                                        )
                                        x += dotStep
                                    }
                                    y += dotStep
                                }
                            }
                        }

                        PageTemplate.PASTEL_GRID -> {
                            if (drawPaperPattern) {
                                val gridStep = lineSpacingPx
                                val gridColor = colors.sakuraPink.copy(alpha = 0.24f)
                                var x = gridStep
                                while (x < size.width) {
                                    drawLine(
                                        color = gridColor,
                                        start = Offset(x, 0f),
                                        end = Offset(x, size.height),
                                        strokeWidth = strokePx,
                                    )
                                    x += gridStep
                                }
                                var y = gridStep
                                while (y < size.height) {
                                    drawLine(
                                        color = gridColor,
                                        start = Offset(0f, y),
                                        end = Offset(size.width, y),
                                        strokeWidth = strokePx,
                                    )
                                    y += gridStep
                                }
                            }
                        }

                        PageTemplate.SAKURA_BLOSSOM -> {
                            if (drawPaperPattern) {
                                val petalLineColor = colors.sakuraPink.copy(alpha = 0.28f)
                                var y = lineSpacingPx
                                while (y < size.height) {
                                    drawLine(
                                        color = petalLineColor,
                                        start = Offset(0f, y),
                                        end = Offset(size.width, y),
                                        strokeWidth = strokePx,
                                    )
                                    y += lineSpacingPx
                                }
                            }
                            val blossomCenters = listOf(
                                Offset(size.width - 42.dp.toPx(), 48.dp.toPx()) to 16.dp.toPx(),
                                Offset(size.width - 84.dp.toPx(), 78.dp.toPx()) to 10.dp.toPx(),
                                Offset(26.dp.toPx(), size.height - 96.dp.toPx()) to 14.dp.toPx(),
                            )
                            blossomCenters.forEach { (center, radius) ->
                                for (i in 0 until 5) {
                                    val angle = Math.toRadians(i * 72.0 - 90.0)
                                    val petalCenter = Offset(
                                        x = center.x + (cos(angle) * radius * 0.65).toFloat(),
                                        y = center.y + (sin(angle) * radius * 0.65).toFloat(),
                                    )
                                    drawCircle(
                                        color = colors.sakuraPink.copy(alpha = 0.34f),
                                        radius = radius * 0.48f,
                                        center = petalCenter,
                                    )
                                }
                                drawCircle(
                                    color = colors.sparkleGold.copy(alpha = 0.55f),
                                    radius = radius * 0.24f,
                                    center = center,
                                )
                            }
                        }

                        PageTemplate.LAVENDER_LINED -> {
                            val resolvedMarginX = if (layoutDirection == LayoutDirection.Rtl) {
                                size.width - marginX
                            } else {
                                marginX
                            }
                            if (drawPaperPattern) {
                                val lavenderLine = colors.softLavender
                                var y = lineSpacingPx
                                while (y < size.height) {
                                    drawLine(
                                        color = lavenderLine,
                                        start = Offset(0f, y),
                                        end = Offset(size.width, y),
                                        strokeWidth = strokePx,
                                    )
                                    y += lineSpacingPx
                                }
                            }
                            drawLine(
                                color = colors.templateLavenderMargin,
                                start = Offset(resolvedMarginX, 0f),
                                end = Offset(resolvedMarginX, size.height),
                                strokeWidth = 1.4.dp.toPx(),
                            )
                        }
                    }
                },
            content = content,
        )
    }
}
