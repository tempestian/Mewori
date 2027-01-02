package com.mewori.desktop

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.loadXmlImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.mewori.app.domain.model.PlacedSticker
import com.mewori.app.domain.model.StickerAsset
import com.mewori.app.domain.model.StickerCatalog
import com.mewori.app.domain.model.StickerPackId
import com.mewori.app.domain.model.StickerSurfaceType
import com.mewori.app.drawableNames
import org.xml.sax.InputSource
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.cos
import kotlin.math.sin

private val stickerSize = 88.dp
private val scaleRange = 0.45f..2.5f

/** The Android vector drawables, copied into the jar by the build. */
private object StickerImages {
    private val cache = ConcurrentHashMap<Int, ImageVector>()

    fun get(drawableRes: Int): ImageVector = cache.getOrPut(drawableRes) {
        val path = "/stickers/drawable/${drawableNames[drawableRes]}.xml"
        val stream = requireNotNull(StickerImages::class.java.getResourceAsStream(path)) { "Missing $path" }
        stream.use { loadXmlImageVector(InputSource(it), Density(1f)) }
    }
}

/** Where new stickers go. The values match Android, so backups show the same stickers on both. */
enum class StickerPage(val surface: StickerSurfaceType, val pageIndex: Int, val x: Float, val y: Float) {
    DAY(StickerSurfaceType.DAILY_PAGE, 0, 0.5f, 0.45f),
    DIARY(StickerSurfaceType.DIARY, -1, 0.78f, 0.34f),
}

/** Shows [content] with the day's stickers on top, and the buttons to add and change them. */
@Composable
fun StickerBoard(state: AppState, day: Long, page: StickerPage, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val graph = state.graph
    val saved by live(emptyList(), day, page) { graph.stickers.observeStickers(day, page.surface) }
    // Changes show at once, without waiting for the database.
    val edits = remember(day, page) { mutableStateMapOf<Long, PlacedSticker>() }
    var selectedId by remember(day, page) { mutableStateOf<Long?>(null) }
    var picking by remember { mutableStateOf(false) }
    val stickers = saved.filter { it.epochDay == day && it.pageIndex == page.pageIndex }.map { edits[it.id] ?: it }
    val selected = stickers.firstOrNull { it.id == selectedId }

    fun change(sticker: PlacedSticker) {
        edits[sticker.id] = sticker
        graph.write { graph.stickers.saveSticker(sticker) }
    }

    Column(modifier) {
        FlowRow(itemVerticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { picking = true }) { Text(state.strings["sticker_picker_title"]) }
            if (selected != null) {
                fun rotated(by: Float) = selected.copy(rotationDegrees = normalizeAngle(selected.rotationDegrees + by))
                fun scaled(by: Float) = selected.copy(scale = (selected.scale + by).coerceIn(scaleRange))
                Tool("↺", state.strings["cd_sticker_rotate_left"]) { change(rotated(-15f)) }
                Tool("↻", state.strings["cd_sticker_rotate_right"]) { change(rotated(15f)) }
                Tool("⇄", state.strings["cd_sticker_flip"]) { change(selected.copy(flipX = !selected.flipX)) }
                Tool("−", state.strings["cd_sticker_scale_down"]) { change(scaled(-0.15f)) }
                Tool("+", state.strings["cd_sticker_scale_up"]) { change(scaled(0.15f)) }
                Tool("1:1", state.strings["cd_sticker_reset"]) { change(selected.copy(scale = 1f, rotationDegrees = 0f, flipX = false)) }
                Tool("✕", state.strings["cd_delete_sticker"]) {
                    selectedId = null
                    graph.write { graph.stickers.deleteSticker(selected.id) }
                }
            }
        }
        Box(
            Modifier.fillMaxWidth().weight(1f).clipToBounds().pointerInput(day, page) {
                // Runs before the stickers see the press, so pressing anywhere else clears the selection.
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    selectedId = null
                }
            },
        ) {
            content()
            BoxWithConstraints(Modifier.matchParentSize(), contentAlignment = AbsoluteAlignment.TopLeft) {
                val width = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val height = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                stickers.forEach { sticker ->
                    key(sticker.id) {
                        StickerView(state, sticker, sticker.id == selectedId, width, height, { selectedId = sticker.id }, { edits[it.id] = it }, ::change)
                    }
                }
            }
        }
    }

    if (picking) {
        StickerPicker(state, onDismiss = { picking = false }) { asset ->
            picking = false
            graph.write {
                graph.stickers.saveSticker(
                    PlacedSticker(
                        epochDay = day,
                        pageIndex = page.pageIndex,
                        surfaceType = page.surface,
                        stickerId = asset.id,
                        normalizedX = page.x,
                        normalizedY = page.y,
                    ),
                )
                graph.preferences.recordRecentSticker(asset.id)
            }
        }
    }
}

@Composable
private fun Tool(symbol: String, label: String, onClick: () -> Unit) {
    TextButton(onClick, Modifier.semantics { contentDescription = label }) { Text(symbol) }
}

@Composable
private fun StickerView(
    state: AppState,
    sticker: PlacedSticker,
    selected: Boolean,
    width: Float,
    height: Float,
    onSelect: () -> Unit,
    onPreview: (PlacedSticker) -> Unit,
    onChange: (PlacedSticker) -> Unit,
) {
    val asset = StickerCatalog.findById(sticker.stickerId) ?: return
    val latest by rememberUpdatedState(sticker)
    val half = with(LocalDensity.current) { stickerSize.toPx() / 2 }
    val label = state.strings.get(asset.labelRes)
    Image(
        imageVector = StickerImages.get(asset.drawableRes),
        contentDescription = label,
        modifier = Modifier
            .size(stickerSize)
            .graphicsLayer {
                translationX = sticker.normalizedX * width - half
                translationY = sticker.normalizedY * height - half
                scaleX = sticker.scale
                scaleY = sticker.scale
                rotationZ = sticker.rotationDegrees
            }
            .then(if (selected) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small) else Modifier)
            .pointerInput(sticker.id, width, height) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    onSelect()
                    var current = latest
                    var travelled = Offset.Zero
                    var moved = false
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        // The position is in the sticker's own rotated and scaled space.
                        val angle = Math.toRadians(current.rotationDegrees.toDouble())
                        val local = change.positionChange() * current.scale
                        val pan = Offset(
                            (local.x * cos(angle) - local.y * sin(angle)).toFloat(),
                            (local.x * sin(angle) + local.y * cos(angle)).toFloat(),
                        )
                        change.consume()
                        travelled += pan
                        if (!moved && travelled.getDistance() > viewConfiguration.touchSlop) {
                            moved = true
                            current = current.movedBy(travelled, width, height)
                            onPreview(current)
                        } else if (moved && pan != Offset.Zero) {
                            current = current.movedBy(pan, width, height)
                            onPreview(current)
                        }
                        if (!change.pressed) break
                    }
                    if (moved) onChange(current)
                }
            }
            .padding(6.dp)
            .graphicsLayer { scaleX = if (sticker.flipX) -1f else 1f },
    )
}

private fun PlacedSticker.movedBy(pan: Offset, width: Float, height: Float) = copy(
    normalizedX = (normalizedX + pan.x / width).coerceIn(0.05f, 0.95f),
    normalizedY = (normalizedY + pan.y / height).coerceIn(0.05f, 0.95f),
)

private fun normalizeAngle(angle: Float): Float {
    val result = angle % 360f
    return if (result > 180f) result - 360f else if (result < -180f) result + 360f else result
}

@Composable
private fun StickerPicker(state: AppState, onDismiss: () -> Unit, onPick: (StickerAsset) -> Unit) {
    var pack by remember { mutableStateOf<StickerPackId?>(null) }
    val recent = remember { state.prefs.recentStickerIds.mapNotNull(StickerCatalog::findById).distinctBy { it.id } }
    val focus = remember { FocusRequester() }
    Dialog(onDismissRequest = onDismiss) {
        // The dialog only gets the Escape key while something in it has focus.
        LaunchedEffect(Unit) { focus.requestFocus() }
        val keys = Modifier.onPreviewKeyEvent {
            (it.key == Key.Escape && it.type == KeyEventType.KeyDown).also { escape -> if (escape) onDismiss() }
        }.focusRequester(focus).focusable()
        Surface(keys.widthIn(max = 640.dp).height(560.dp), shape = MaterialTheme.shapes.large) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Title(state.strings["sticker_picker_title"])
                if (recent.isNotEmpty()) {
                    Text(state.strings["sticker_recent_title"])
                    FlowRow(maxLines = 1) { recent.forEach { StickerChoice(state, it, 48, null, onPick) } }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(pack == null, { pack = null }, { Text(state.strings["sticker_pack_all"]) })
                    StickerCatalog.availablePacks.forEach { id ->
                        FilterChip(pack == id, { pack = id }, { Text(state.strings.get(id.labelRes)) })
                    }
                }
                LazyVerticalGrid(GridCells.Adaptive(96.dp), Modifier.fillMaxSize()) {
                    items(StickerCatalog.stickersForPack(pack), key = { it.id }) { asset ->
                        StickerChoice(state, asset, 64, state.strings.get(asset.labelRes), onPick)
                    }
                }
            }
        }
    }
}

@Composable
private fun StickerChoice(state: AppState, asset: StickerAsset, size: Int, label: String?, onPick: (StickerAsset) -> Unit) {
    Column(Modifier.clickable { onPick(asset) }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Image(StickerImages.get(asset.drawableRes), if (label == null) state.strings.get(asset.labelRes) else null, Modifier.size(size.dp))
        if (label != null) Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, maxLines = 2)
    }
}
