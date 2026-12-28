package com.mewori.app.feature.dailypage.components

import android.graphics.Bitmap
import com.mewori.app.core.util.LocalBitmapCache
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mewori.app.R
import com.mewori.app.domain.model.MediaAttachment
import com.mewori.app.domain.model.MediaType
import com.mewori.app.ui.components.ConfirmDeleteDialog
import com.mewori.app.ui.theme.MeworiThemeTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MediaAttachmentsSection(
    attachments: List<MediaAttachment>,
    onPickPhoto: () -> Unit,
    onPickVideo: () -> Unit,
    onCapturePhoto: () -> Unit,
    onCaptureVideo: () -> Unit,
    onOpenAttachment: (MediaAttachment) -> Unit,
    onUpdateCaption: (Long, String) -> Unit,
    onDeleteAttachment: (MediaAttachment) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(start = 52.dp, end = 16.dp, top = 12.dp),
    onPeekStart: ((MediaAttachment) -> Unit)? = null,
    onPeekEnd: (() -> Unit)? = null,
    readOnly: Boolean = false,
) {
    val colors = MeworiThemeTokens.colors
    var showCameraMenu by remember { mutableStateOf(false) }
    var captionEditingItem by remember { mutableStateOf<MediaAttachment?>(null) }

    if (readOnly && attachments.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (!readOnly) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onPickPhoto,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, colors.paperLine),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoLibrary,
                        contentDescription = null,
                        tint = colors.sakuraDeep,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(id = R.string.media_add_photo),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }

                OutlinedButton(
                    onClick = onPickVideo,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, colors.paperLine),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Videocam,
                        contentDescription = null,
                        tint = colors.sakuraDeep,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(id = R.string.media_add_video),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }

                Box {
                    IconButton(onClick = { showCameraMenu = true }) {
                        Surface(
                            shape = CircleShape,
                            color = colors.sakuraSoft,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.PhotoCamera,
                                    contentDescription = stringResource(id = R.string.cd_camera_media),
                                    tint = colors.inkPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                    DropdownMenu(
                        expanded = showCameraMenu,
                        onDismissRequest = { showCameraMenu = false },
                        containerColor = colors.paperSurface,
                    ) {
                        DropdownMenuItem(
                            text = { Text(text = stringResource(id = R.string.media_take_photo)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.PhotoCamera,
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                showCameraMenu = false
                                onCapturePhoto()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(text = stringResource(id = R.string.media_record_video)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Videocam,
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                showCameraMenu = false
                                onCaptureVideo()
                            },
                        )
                    }
                }
            }
        }

        if (attachments.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 6.dp, bottom = 4.dp, end = 8.dp),
            ) {
                items(
                    items = attachments,
                    key = { it.id },
                ) { item ->
                    MediaThumbnailCard(
                        attachment = item,
                        onClick = { onOpenAttachment(item) },
                        onEditCaption = { if (!readOnly) captionEditingItem = item },
                        onDelete = { if (!readOnly) onDeleteAttachment(item) },
                        onPeekStart = onPeekStart?.let { cb -> { cb(item) } },
                        onPeekEnd = onPeekEnd,
                        readOnly = readOnly,
                    )
                }
            }
        }
    }

    if (!readOnly) {
        captionEditingItem?.let { item ->
            MediaCaptionDialog(
                initialCaption = item.caption,
                onSave = { newCaption ->
                    onUpdateCaption(item.id, newCaption)
                    captionEditingItem = null
                },
                onDismiss = { captionEditingItem = null },
            )
        }
    }
}

@Composable
private fun MediaThumbnailCard(
    attachment: MediaAttachment,
    onClick: () -> Unit,
    onEditCaption: () -> Unit,
    onDelete: () -> Unit,
    onPeekStart: (() -> Unit)? = null,
    onPeekEnd: (() -> Unit)? = null,
    readOnly: Boolean = false,
) {
    val colors = MeworiThemeTokens.colors
    val haptic = LocalHapticFeedback.current
    val previewPath = if (attachment.type == MediaType.VIDEO) {
        attachment.thumbnailPath
    } else {
        attachment.filePath
    }

    val bitmap by produceState<Bitmap?>(initialValue = null, previewPath) {
        value = if (previewPath.isNullOrBlank()) {
            null
        } else {
            LocalBitmapCache.loadSampled(previewPath, 320)
        }
    }

    val tiltDegrees = remember(attachment.id) {
        if (attachment.id % 2L == 0L) -1.6f else 1.5f
    }
    val tapeColor = remember(attachment.id, colors) {
        when ((attachment.id % 3L).toInt()) {
            0 -> colors.sakuraPink.copy(alpha = 0.72f)
            1 -> colors.softLavender.copy(alpha = 0.85f)
            else -> colors.softMint.copy(alpha = 0.85f)
        }
    }

    Box(
        modifier = Modifier
            .padding(top = 4.dp)
            .graphicsLayer { rotationZ = tiltDegrees },
        contentAlignment = Alignment.TopCenter,
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = colors.paperElevated,
            border = BorderStroke(1.2.dp, colors.sakuraPink.copy(alpha = 0.55f)),
            shadowElevation = 3.dp,
            modifier = Modifier.width(120.dp),
        ) {
            Column(
                modifier = Modifier.padding(start = 7.dp, end = 7.dp, top = 9.dp, bottom = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val mediaTapModifier = if (onPeekStart != null && onPeekEnd != null) {
                    Modifier.detectTapOrHoldPeek(
                        key = attachment.id,
                        onTap = onClick,
                        onPeekStart = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onPeekStart()
                        },
                        onPeekEnd = onPeekEnd,
                    )
                } else {
                    Modifier.clickable(onClick = onClick)
                }
                val mediaDescription = attachment.caption.ifBlank {
                    stringResource(
                        id = if (attachment.type == MediaType.VIDEO) {
                            R.string.search_media_video_label
                        } else {
                            R.string.search_media_photo_label
                        },
                    )
                }

                Box(
                    modifier = Modifier
                        .size(106.dp)
                        .clip(MaterialTheme.shapes.small),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(mediaTapModifier),
                    ) {
                        val loaded = bitmap
                        if (loaded != null) {
                            Image(
                                bitmap = loaded.asImageBitmap(),
                                contentDescription = mediaDescription,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(colors.sakuraSoft.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (attachment.type == MediaType.VIDEO) {
                                        Icons.Outlined.Videocam
                                    } else {
                                        Icons.Outlined.PhotoLibrary
                                    },
                                    contentDescription = null,
                                    tint = colors.sakuraDeep,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                        }

                        if (attachment.type == MediaType.VIDEO) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayCircleFilled,
                                    contentDescription = stringResource(id = R.string.cd_play_video),
                                    tint = Color.White,
                                    modifier = Modifier.size(36.dp),
                                )
                            }
                        }
                    }

                    if (!readOnly) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(48.dp)
                                .semantics { role = Role.Button }
                                .clickable(onClick = onDelete),
                            contentAlignment = Alignment.TopEnd,
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(4.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.6f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(id = R.string.cd_delete_media),
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                if (!readOnly || attachment.caption.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 36.dp)
                            .clip(MaterialTheme.shapes.extraSmall)
                            .then(
                                if (!readOnly) {
                                    Modifier
                                        .minimumInteractiveComponentSize()
                                        .semantics { role = Role.Button }
                                        .clickable(onClick = onEditCaption)
                                } else {
                                    Modifier
                                },
                            )
                            .padding(horizontal = 3.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        if (attachment.caption.isNotBlank()) {
                            Text(
                                text = attachment.caption,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = colors.sakuraDeep.copy(alpha = 0.75f),
                            modifier = Modifier.size(11.dp),
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = stringResource(id = R.string.media_caption_add_short),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                }
            }
        }

        Box(
            modifier = Modifier
                .offset(y = (-5).dp)
                .width(38.dp)
                .height(11.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(tapeColor),
        )
    }
}

@Composable
private fun MediaCaptionDialog(
    initialCaption: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MeworiThemeTokens.colors
    var text by remember(initialCaption) { mutableStateOf(initialCaption) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.paperSurface,
        shape = MaterialTheme.shapes.large,
        title = {
            Text(
                text = stringResource(id = R.string.media_caption_dialog_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.inkPrimary,
            )
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 80) text = it },
                placeholder = { Text(text = stringResource(id = R.string.media_caption_hint)) },
                supportingText = { Text(text = "${text.length}/80") },
                singleLine = false,
                maxLines = 3,
                shape = MaterialTheme.shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.sakuraDeep,
                    unfocusedBorderColor = colors.paperLine,
                    focusedContainerColor = colors.paperElevated,
                    unfocusedContainerColor = colors.paperElevated,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(text) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.sakuraDeep,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Text(text = stringResource(id = R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.action_cancel), color = colors.inkSecondary)
            }
        },
    )
}

@Composable
fun MediaViewerDialog(
    attachment: MediaAttachment,
    onUpdateCaption: (String) -> Unit,
    onDismiss: () -> Unit,
    onOpenDay: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    readOnly: Boolean = false,
    dateLabel: String? = null,
    sourceLabel: String? = null,
) {
    val colors = MeworiThemeTokens.colors
    var showCaptionEditor by remember(attachment.id) { mutableStateOf(false) }
    var showDeleteConfirm by remember(attachment.id) { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f)),
        ) {
            when (attachment.type) {
                MediaType.PHOTO -> {
                    val bitmap by produceState<Bitmap?>(initialValue = null, attachment.filePath) {
                        value = LocalBitmapCache.loadSampled(attachment.filePath, 1600)
                    }
                    var scale by remember(attachment.id) { mutableFloatStateOf(1f) }
                    var offsetX by remember(attachment.id) { mutableFloatStateOf(0f) }
                    var offsetY by remember(attachment.id) { mutableFloatStateOf(0f) }

                    val photoDescription = attachment.caption.ifBlank {
                        stringResource(id = R.string.search_media_photo_label)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(attachment.id) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (scale > 1.05f) {
                                            scale = 1f
                                            offsetX = 0f
                                            offsetY = 0f
                                        } else {
                                            scale = 2.5f
                                        }
                                    },
                                )
                            }
                            .pointerInput(attachment.id) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val nextScale = (scale * zoom).coerceIn(1f, 4f)
                                    scale = nextScale
                                    if (nextScale > 1f) {
                                        val maxOffsetX = (size.width * (nextScale - 1f)) / 2f
                                        val maxOffsetY = (size.height * (nextScale - 1f)) / 2f
                                        offsetX = (offsetX + pan.x).coerceIn(-maxOffsetX, maxOffsetX)
                                        offsetY = (offsetY + pan.y).coerceIn(-maxOffsetY, maxOffsetY)
                                    } else {
                                        offsetX = 0f
                                        offsetY = 0f
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        val loaded = bitmap
                        if (loaded != null) {
                            Image(
                                bitmap = loaded.asImageBitmap(),
                                contentDescription = photoDescription,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        translationX = offsetX
                                        translationY = offsetY
                                    },
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.45f),
                                modifier = Modifier.size(56.dp),
                            )
                        }
                    }
                }

                MediaType.VIDEO -> {
                    val lifecycleOwner = LocalLifecycleOwner.current
                    val videoViewRef = remember(attachment.id) { arrayOfNulls<VideoView>(1) }
                    var playbackFailed by remember(attachment.id) { mutableStateOf(false) }
                    val videoFileExists by produceState<Boolean?>(
                        initialValue = null,
                        attachment.id,
                        attachment.filePath,
                    ) {
                        value = withContext(Dispatchers.IO) { File(attachment.filePath).exists() }
                    }

                    DisposableEffect(lifecycleOwner, attachment.id) {
                        val observer = LifecycleEventObserver { _, event ->
                            if (event == Lifecycle.Event.ON_PAUSE) {
                                runCatching { videoViewRef[0]?.pause() }
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose {
                            lifecycleOwner.lifecycle.removeObserver(observer)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                top = 72.dp,
                                bottom = if (attachment.caption.isNotBlank()) 96.dp else 16.dp,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (playbackFailed || videoFileExists == false) {
                            Icon(
                                imageVector = Icons.Outlined.Videocam,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.45f),
                                modifier = Modifier.size(56.dp),
                            )
                        } else if (videoFileExists == true) {
                            AndroidView(
                                factory = { ctx ->
                                    VideoView(ctx).apply {
                                        videoViewRef[0] = this
                                        val controller = MediaController(ctx)
                                        controller.setAnchorView(this)
                                        setMediaController(controller)
                                        setOnErrorListener { _, _, _ ->
                                            playbackFailed = true
                                            true
                                        }
                                        setOnPreparedListener { mp ->
                                            mp.isLooping = false
                                            start()
                                        }
                                        setVideoURI(Uri.fromFile(File(attachment.filePath)))
                                    }
                                },
                                onRelease = { videoView ->
                                    if (videoViewRef[0] === videoView) {
                                        videoViewRef[0] = null
                                    }
                                    runCatching { videoView.stopPlayback() }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val metaChipText = listOfNotNull(
                    dateLabel?.takeIf { it.isNotBlank() },
                    sourceLabel?.takeIf { it.isNotBlank() },
                ).joinToString(" • ")
                if (metaChipText.isNotEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier.weight(1f, fill = false),
                    ) {
                        Text(
                            text = metaChipText,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                if (onOpenDay != null) {
                    Surface(
                        onClick = {
                            onDismiss()
                            onOpenDay()
                        },
                        shape = MaterialTheme.shapes.medium,
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .semantics { role = Role.Button },
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = stringResource(id = R.string.gallery_open_day),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
                if (!readOnly && onDelete != null) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(id = R.string.cd_delete_media),
                            tint = Color.White,
                        )
                    }
                }
                if (!readOnly) {
                    IconButton(
                        onClick = { showCaptionEditor = true },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(id = R.string.media_caption_dialog_title),
                            tint = Color.White,
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(id = R.string.action_close),
                        tint = Color.White,
                    )
                }
            }

            if (attachment.caption.isNotBlank()) {
                Surface(
                    onClick = { showCaptionEditor = true },
                    enabled = !readOnly,
                    shape = MaterialTheme.shapes.medium,
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                ) {
                    Text(
                        text = attachment.caption,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }

    if (!readOnly && showCaptionEditor) {
        MediaCaptionDialog(
            initialCaption = attachment.caption,
            onSave = { newCaption ->
                onUpdateCaption(newCaption)
                showCaptionEditor = false
            },
            onDismiss = { showCaptionEditor = false },
        )
    }

    if (!readOnly && showDeleteConfirm && onDelete != null) {
        ConfirmDeleteDialog(
            message = stringResource(id = R.string.confirm_delete_media_message),
            onConfirm = {
                showDeleteConfirm = false
                onDelete()
                onDismiss()
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}

