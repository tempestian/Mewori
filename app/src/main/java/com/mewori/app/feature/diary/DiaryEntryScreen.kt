package com.mewori.app.feature.diary

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mewori.app.R
import com.mewori.app.core.alarm.AlarmSoundPickerHelper
import com.mewori.app.core.media.VoicePlaybackService
import com.mewori.app.core.media.VoicePlaybackSession
import com.mewori.app.core.media.PageTurnSoundPlayer
import com.mewori.app.core.media.VoiceRecordingService
import com.mewori.app.core.media.VoiceRecordingSession
import com.mewori.app.core.util.AssetFontLoader
import com.mewori.app.core.util.DiaryPdfRequest
import com.mewori.app.core.util.LocalCalendarSystem
import com.mewori.app.core.util.LocalPhotoStorage
import com.mewori.app.core.util.MeworiDateFormatter
import com.mewori.app.core.util.MeworiPdfExporter
import com.mewori.app.core.util.NoteDraftSync
import com.mewori.app.core.util.PendingSaveQueue
import com.mewori.app.data.local.datastore.DiaryPaperStyle
import com.mewori.app.domain.model.DailyMood
import com.mewori.app.domain.model.MediaAttachment
import com.mewori.app.domain.model.MediaType
import com.mewori.app.feature.dailypage.components.BlackCatCornerSticker
import com.mewori.app.feature.dailypage.components.DiaryPaperStyleSheet
import com.mewori.app.feature.dailypage.components.LinkPreviewCards
import com.mewori.app.feature.dailypage.components.MediaAttachmentsSection
import com.mewori.app.feature.dailypage.components.MediaPeekOverlay
import com.mewori.app.feature.dailypage.components.MediaViewerDialog
import com.mewori.app.feature.dailypage.components.MoodSelectorBar
import com.mewori.app.feature.dailypage.components.NotebookPaperGeometry
import com.mewori.app.feature.dailypage.components.PeekPreviewItem
import com.mewori.app.feature.dailypage.components.StickerCanvasLayer
import com.mewori.app.feature.dailypage.components.StickerControlBar
import com.mewori.app.feature.dailypage.components.StickerPickerSheet
import com.mewori.app.feature.dailypage.components.VoiceNotesSection
import com.mewori.app.feature.dailypage.components.labelRes
import com.mewori.app.feature.dailypage.components.resolveDiaryPaperStyle
import com.mewori.app.domain.model.VoiceNoteItem
import com.mewori.app.ui.components.CameraCaptureMode
import com.mewori.app.ui.components.ConfirmDeleteDialog
import com.mewori.app.ui.components.rememberCameraCaptureController
import com.mewori.app.ui.theme.MeworiThemeTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun DiaryEntryScreen(
    onBackClick: () -> Unit,
    onOpenPlannerDay: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DiaryEntryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MeworiThemeTokens.colors
    val isDarkTheme = MeworiThemeTokens.isDarkTheme
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val soundPlayer = remember(context) { PageTurnSoundPlayer.get(context) }
    val recording by VoiceRecordingSession.active.collectAsStateWithLifecycle()
    val isRecording = recording != null
    val playback by VoicePlaybackSession.active.collectAsStateWithLifecycle()
    val voicePlayer = playback?.player
    val playingVoiceNoteId = playback?.voiceNoteId
    var viewingMedia by remember { mutableStateOf<MediaAttachment?>(null) }
    var peekingItem by remember { mutableStateOf<PeekPreviewItem?>(null) }
    var showReferencePicker by remember { mutableStateOf(false) }
    var showStickerSheet by remember { mutableStateOf(false) }
    var showDiaryPaperSheet by remember { mutableStateOf(false) }
    var isEditingLocked by rememberSaveable { mutableStateOf(false) }
    var selectedDiaryStickerId by remember(uiState.epochDay) { mutableStateOf<Long?>(null) }
    var pendingDeleteMedia by remember { mutableStateOf<MediaAttachment?>(null) }
    var pendingDeleteVoice by remember { mutableStateOf<VoiceNoteItem?>(null) }
    var pendingDeleteReferenceId by remember { mutableStateOf<Long?>(null) }
    var showDeleteExtraPageDialog by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val activePageStickers = uiState.activePageStickers
    val hasSelectedDiarySticker = !isEditingLocked && selectedDiaryStickerId != null &&
        activePageStickers.any { it.id == selectedDiaryStickerId }
    LaunchedEffect(isEditingLocked) {
        if (isEditingLocked) {
            selectedDiaryStickerId = null
            focusManager.clearFocus()
        }
    }
    LaunchedEffect(selectedDiaryStickerId) {
        if (selectedDiaryStickerId != null) {
            focusManager.clearFocus()
        }
    }
    LaunchedEffect(isImeVisible) {
        if (isImeVisible) {
            selectedDiaryStickerId = null
        }
    }
    LaunchedEffect(uiState.activePageSlot) {
        selectedDiaryStickerId = null
    }
    LaunchedEffect(activePageStickers.isEmpty()) {
        if (activePageStickers.isEmpty()) {
            selectedDiaryStickerId = null
        }
    }

    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_STOP) {
        peekingItem = null
    }

    val currentLocale = androidx.compose.ui.text.intl.Locale.current.platformLocale
    val calendarSystem = LocalCalendarSystem.current
    val dayNumberText = remember(uiState.date, calendarSystem) {
        MeworiDateFormatter.formatDayNumber(uiState.date, calendarSystem)
    }
    val monthYearText = remember(uiState.date, currentLocale, calendarSystem) {
        MeworiDateFormatter.formatMonthYear(uiState.date, calendarSystem, currentLocale)
    }
    val weekdayText = remember(uiState.date, currentLocale) {
        MeworiDateFormatter.formatWeekdayFull(uiState.date, currentLocale)
    }
    val activeFontFamily = remember(uiState.defaultFontAssetName) {
        AssetFontLoader.resolveFontFamily(context, uiState.defaultFontAssetName)
    }

    var pendingPickerEpochDay by rememberSaveable { mutableLongStateOf(uiState.epochDay) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(20),
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.onImportPhotos(
                uris = uris,
                targetEpochDay = pendingPickerEpochDay,
            )
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(20),
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.onImportVideos(
                uris = uris,
                targetEpochDay = pendingPickerEpochDay,
            )
        }
    }

    val cameraController = rememberCameraCaptureController(
        fallbackEpochDay = uiState.epochDay,
    ) { result ->
        viewModel.onImportCapturedMedia(
            mode = result.mode,
            uri = result.uri,
            tempFilePath = result.tempFilePath,
            targetEpochDay = result.epochDay,
        )
    }

    val micDeniedMessage = stringResource(id = R.string.permission_microphone_denied)

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            VoiceRecordingService.start(context, uiState.epochDay, DiaryEntryViewModel.DIARY_MEDIA_PAGE_INDEX)
        } else {
            android.widget.Toast.makeText(
                context,
                micDeniedMessage,
                android.widget.Toast.LENGTH_SHORT,
            ).show()
        }
    }

    val voiceAudioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uris = AlarmSoundPickerHelper.extractPickedUris(result.data)
            if (uris.isNotEmpty()) {
                viewModel.onImportVoiceAudios(
                    uris = uris,
                    targetEpochDay = pendingPickerEpochDay,
                )
            }
        }
    }

    var showExportPdfMenu by remember { mutableStateOf(false) }
    var isExportingPdf by remember { mutableStateOf(false) }
    var pendingPdfRequest by remember { mutableStateOf<DiaryPdfRequest?>(null) }
    val pdfSavedMessage = stringResource(id = R.string.export_pdf_success)
    val pdfErrorMessage = stringResource(id = R.string.export_pdf_error)
    val pdfShareTitle = stringResource(id = R.string.export_pdf_share)

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        val req = pendingPdfRequest
        pendingPdfRequest = null
        if (uri != null && req != null) {
            isExportingPdf = true
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    MeworiPdfExporter.exportDiaryToUri(context, uri, req)
                }
                isExportingPdf = false
                android.widget.Toast.makeText(
                    context,
                    if (result.isSuccess) pdfSavedMessage else pdfErrorMessage,
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    LaunchedEffect(showReferencePicker) {
        viewModel.onReferencePickerVisibilityChange(showReferencePicker)
    }

    val pageKey = uiState.epochDay
    val draftHolder = remember(pageKey) {
        DiaryDraftHolder(
            epochDay = pageKey,
            title = uiState.entry.title,
            content = uiState.entry.content,
            mood = uiState.entry.mood,
            dirty = false,
            onSave = viewModel::onSaveEntry,
        )
    }
    draftHolder.onSave = viewModel::onSaveEntry

    var localTitle by remember(pageKey) { mutableStateOf(uiState.entry.title) }
    var localContentValue by remember(pageKey) {
        mutableStateOf(
            TextFieldValue(
                text = uiState.entry.content,
                selection = TextRange(uiState.entry.content.length),
            ),
        )
    }
    val localContent = localContentValue.text
    var localMood by remember(pageKey) { mutableStateOf(uiState.entry.mood) }
    var hasLocalEdits by remember(pageKey) { mutableStateOf(false) }
    var hasHydratedPage by remember(pageKey) { mutableStateOf(!uiState.isLoading) }
    val pendingMainSaves = remember(pageKey) {
        PendingSaveQueue<DiaryPersistedSnapshot>(normalize = { it.normalizedForPersistence() })
    }
    val diaryBringIntoViewRequester = remember { BringIntoViewRequester() }
    var diaryBringIntoViewJob by remember(pageKey) { mutableStateOf<Job?>(null) }
    var diaryPendingEditScroll by remember(pageKey) { mutableStateOf(false) }

    LaunchedEffect(
        pageKey,
        uiState.entry.title,
        uiState.entry.content,
        uiState.entry.mood,
        uiState.isLoading,
        uiState.mainPersistVersion,
    ) {
        if (uiState.isLoading) return@LaunchedEffect
        val incoming = DiaryPersistedSnapshot(
            title = uiState.entry.title,
            content = uiState.entry.content,
            mood = uiState.entry.mood,
        )
        val shouldApply = pendingMainSaves.shouldApplyIncoming(
            incoming = incoming,
            hasLocalEdits = hasLocalEdits,
            isDraftDirty = draftHolder.dirty,
        )
        if (shouldApply) {
            if (localTitle != uiState.entry.title) {
                localTitle = uiState.entry.title
            }
            localContentValue = NoteDraftSync.applyIncomingText(
                current = localContentValue,
                incomingText = uiState.entry.content,
                isInitialHydration = !hasHydratedPage,
            )
            hasHydratedPage = true
            localMood = uiState.entry.mood
            draftHolder.title = uiState.entry.title
            draftHolder.content = uiState.entry.content
            draftHolder.mood = uiState.entry.mood
            draftHolder.dirty = false
        }
    }

    val latestDraftHolder by rememberUpdatedState(draftHolder)
    val latestPendingMainSaves by rememberUpdatedState(pendingMainSaves)
    val latestPersistedMainSnapshot by rememberUpdatedState(
        DiaryPersistedSnapshot(
            title = uiState.entry.title,
            content = uiState.entry.content,
            mood = uiState.entry.mood,
        ),
    )

    var showDeleteEntryDialog by remember { mutableStateOf(false) }

    LaunchedEffect(pageKey, localTitle, localContent, localMood) {
        if (!hasLocalEdits) return@LaunchedEffect
        delay(350L)
        if (draftHolder.dirty) {
            pendingMainSaves.enqueueIfChanged(
                snapshot = DiaryPersistedSnapshot(
                    title = draftHolder.title,
                    content = draftHolder.content,
                    mood = draftHolder.mood,
                ),
                currentPersisted = latestPersistedMainSnapshot,
            )
            draftHolder.flushIfDirty()
        }
        hasLocalEdits = false
    }

    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_STOP) {
        if (latestDraftHolder.dirty) {
            latestPendingMainSaves.enqueueIfChanged(
                snapshot = DiaryPersistedSnapshot(
                    title = latestDraftHolder.title,
                    content = latestDraftHolder.content,
                    mood = latestDraftHolder.mood,
                ),
                currentPersisted = latestPersistedMainSnapshot,
            )
            latestDraftHolder.flushIfDirty()
            hasLocalEdits = false
        }
    }

    DisposableEffect(pageKey) {
        onDispose {
            draftHolder.flushIfDirty()
        }
    }

    val activeExtraPage = uiState.activeExtraPage()
    val extraPageKey = activeExtraPage?.let { "${it.epochDay}_${it.pageIndex}" }
    LaunchedEffect(pageKey, extraPageKey) {
        focusManager.clearFocus(force = true)
    }
    val extraDraftHolder = remember(extraPageKey) {
        activeExtraPage?.let { extra ->
            DiaryExtraPageDraftHolder(
                epochDay = extra.epochDay,
                pageIndex = extra.pageIndex,
                content = extra.content,
                dirty = false,
                onSave = viewModel::onSaveExtraPageContent,
            )
        }
    }
    extraDraftHolder?.onSave = viewModel::onSaveExtraPageContent
    var extraContentValue by remember(extraPageKey) {
        val initial = activeExtraPage?.content.orEmpty()
        mutableStateOf(TextFieldValue(text = initial, selection = TextRange(initial.length)))
    }
    var extraHasLocalEdits by remember(extraPageKey) { mutableStateOf(false) }
    var extraHasHydrated by remember(extraPageKey) { mutableStateOf(true) }
    val extraPendingSaves = remember(extraPageKey) { PendingSaveQueue<String>() }
    val persistedExtraText = activeExtraPage?.content.orEmpty()

    val latestExtraDraftHolder by rememberUpdatedState(extraDraftHolder)
    val latestExtraPendingSaves by rememberUpdatedState(extraPendingSaves)
    val latestPersistedExtraText by rememberUpdatedState(persistedExtraText)

    LaunchedEffect(extraPageKey, persistedExtraText) {
        if (activeExtraPage == null || extraDraftHolder == null) return@LaunchedEffect
        val shouldApply = extraPendingSaves.shouldApplyIncoming(
            incoming = persistedExtraText,
            hasLocalEdits = extraHasLocalEdits,
            isDraftDirty = extraDraftHolder.dirty,
        )
        if (shouldApply) {
            extraContentValue = NoteDraftSync.applyIncomingText(
                current = extraContentValue,
                incomingText = persistedExtraText,
                isInitialHydration = !extraHasHydrated,
            )
            extraHasHydrated = true
            extraDraftHolder.content = persistedExtraText
            extraDraftHolder.dirty = false
        }
    }

    LaunchedEffect(extraPageKey, extraContentValue.text) {
        if (activeExtraPage == null || extraDraftHolder == null || !extraHasLocalEdits) return@LaunchedEffect
        delay(350L)
        if (extraDraftHolder.dirty) {
            extraPendingSaves.enqueueIfChanged(extraDraftHolder.content, latestPersistedExtraText)
            extraDraftHolder.flushIfDirty()
        }
        extraHasLocalEdits = false
    }

    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_STOP) {
        val holder = latestExtraDraftHolder
        if (holder != null && holder.dirty) {
            latestExtraPendingSaves.enqueueIfChanged(holder.content, latestPersistedExtraText)
            holder.flushIfDirty()
            extraHasLocalEdits = false
        }
    }

    DisposableEffect(extraPageKey) {
        onDispose {
            extraDraftHolder?.flushIfDirty()
        }
    }

    val activePreviewSource = if (activeExtraPage != null) extraContentValue.text else localContent
    var debouncedPreviewText by remember(pageKey, extraPageKey) { mutableStateOf(activePreviewSource) }
    LaunchedEffect(pageKey, extraPageKey, activePreviewSource) {
        if (activePreviewSource == debouncedPreviewText) return@LaunchedEffect
        delay(600L)
        debouncedPreviewText = activePreviewSource
    }

    val wordCount = remember(localContent) {
        localContent.trim().split(DIARY_WHITESPACE_REGEX).count { it.isNotBlank() }
    }
    val extraWordCount = remember(extraContentValue.text) {
        extraContentValue.text.trim().split(DIARY_WHITESPACE_REGEX).count { it.isNotBlank() }
    }

    val scrollState = androidx.compose.runtime.key(uiState.epochDay) { rememberScrollState() }

    Box(modifier = modifier.fillMaxSize()) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.paperCream,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(id = R.string.diary_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.cd_back),
                            tint = colors.inkPrimary,
                        )
                    }
                },
                actions = {
                    Box {
                        IconButton(
                            enabled = !isExportingPdf,
                            onClick = { showExportPdfMenu = true },
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PictureAsPdf,
                                contentDescription = stringResource(id = R.string.cd_export_pdf),
                                tint = colors.inkPrimary,
                            )
                        }
                        DropdownMenu(
                            expanded = showExportPdfMenu,
                            onDismissRequest = { showExportPdfMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(id = R.string.export_pdf_save)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Download,
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    showExportPdfMenu = false
                                    draftHolder.flushIfDirty()
                                    extraDraftHolder?.flushIfDirty()
                                    val resolvedExtraPages = uiState.extraPages.map { page ->
                                        if (activeExtraPage != null &&
                                            page.epochDay == activeExtraPage.epochDay &&
                                            page.pageIndex == activeExtraPage.pageIndex
                                        ) {
                                            page.copy(content = extraContentValue.text)
                                        } else {
                                            page
                                        }
                                    }
                                    val req = DiaryPdfRequest(
                                        date = uiState.date,
                                        title = draftHolder.title,
                                        content = draftHolder.content,
                                        mood = draftHolder.mood,
                                        extraPages = resolvedExtraPages,
                                        stickers = uiState.stickers,
                                        mediaAttachments = uiState.mediaAttachments,
                                        outgoingReferences = uiState.outgoingReferences,
                                        incomingReferences = uiState.incomingReferences,
                                        diaryPaperStyle = uiState.diaryPaperStyle,
                                        fontAssetName = uiState.defaultFontAssetName,
                                        calendarSystem = calendarSystem,
                                        locale = currentLocale,
                                    )
                                    pendingPdfRequest = req
                                    createPdfLauncher.launch(
                                        MeworiPdfExporter.buildDiaryPdfFileName(req.date, req.title),
                                    )
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(id = R.string.export_pdf_share)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Share,
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    showExportPdfMenu = false
                                    draftHolder.flushIfDirty()
                                    extraDraftHolder?.flushIfDirty()
                                    val resolvedExtraPages = uiState.extraPages.map { page ->
                                        if (activeExtraPage != null &&
                                            page.epochDay == activeExtraPage.epochDay &&
                                            page.pageIndex == activeExtraPage.pageIndex
                                        ) {
                                            page.copy(content = extraContentValue.text)
                                        } else {
                                            page
                                        }
                                    }
                                    val req = DiaryPdfRequest(
                                        date = uiState.date,
                                        title = draftHolder.title,
                                        content = draftHolder.content,
                                        mood = draftHolder.mood,
                                        extraPages = resolvedExtraPages,
                                        stickers = uiState.stickers,
                                        mediaAttachments = uiState.mediaAttachments,
                                        outgoingReferences = uiState.outgoingReferences,
                                        incomingReferences = uiState.incomingReferences,
                                        diaryPaperStyle = uiState.diaryPaperStyle,
                                        fontAssetName = uiState.defaultFontAssetName,
                                        calendarSystem = calendarSystem,
                                        locale = currentLocale,
                                    )
                                    isExportingPdf = true
                                    scope.launch {
                                        val result = withContext(Dispatchers.IO) {
                                            MeworiPdfExporter.exportDiaryToShareFile(context, req)
                                        }
                                        isExportingPdf = false
                                        result.onSuccess { file ->
                                            MeworiPdfExporter.sharePdfFile(context, file, pdfShareTitle)
                                        }.onFailure {
                                            android.widget.Toast.makeText(
                                                context,
                                                pdfErrorMessage,
                                                android.widget.Toast.LENGTH_SHORT,
                                            ).show()
                                        }
                                    }
                                },
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            isEditingLocked = !isEditingLocked
                        },
                    ) {
                        Icon(
                            imageVector = if (isEditingLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                            contentDescription = stringResource(
                                id = if (isEditingLocked) R.string.cd_unlock_editing else R.string.cd_lock_editing,
                            ),
                            tint = if (isEditingLocked) colors.sakuraDeep else colors.inkPrimary,
                        )
                    }
                    if (!isEditingLocked) {
                        IconButton(onClick = { showStickerSheet = true }) {
                            Icon(
                                imageVector = Icons.Outlined.EmojiEmotions,
                                contentDescription = stringResource(id = R.string.diary_add_sticker),
                                tint = if (hasSelectedDiarySticker) colors.sakuraDeep else colors.inkPrimary,
                            )
                        }
                    }
                    if (uiState.hasPersistedEntry && !isEditingLocked) {
                        IconButton(
                            onClick = { showDeleteEntryDialog = true },
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(id = R.string.action_delete),
                                tint = colors.inkSecondary,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.paperCream,
                ),
            )
        },
        bottomBar = {
            val activeSticker = if (!isEditingLocked && !isImeVisible) {
                activePageStickers.firstOrNull { it.id == selectedDiaryStickerId }
            } else {
                null
            }
            if (activeSticker != null) {
                StickerControlBar(
                    sticker = activeSticker,
                    onUpdate = viewModel::onUpdateStickerTransform,
                    onPreview = viewModel::onPreviewStickerTransform,
                    onDelete = {
                        selectedDiaryStickerId = null
                        viewModel.onDeleteSticker(activeSticker.id)
                    },
                    onDone = { selectedDiaryStickerId = null },
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(
                    state = scrollState,
                    enabled = !hasSelectedDiarySticker,
                )
                .padding(bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AnimatedVisibility(
                visible = isEditingLocked,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = colors.sakuraSoft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = colors.inkPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(id = R.string.editing_locked_banner),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.inkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = colors.paperSurface,
                border = BorderStroke(
                    width = 1.2.dp,
                    color = localMood?.let {
                        Color(it.colorArgb).copy(alpha = if (isDarkTheme) 0.45f else 0.7f)
                    } ?: colors.paperLine,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.onPreviousDay()
                        },
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = stringResource(id = R.string.cd_previous_day),
                            tint = colors.inkPrimary,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                                .semantics(mergeDescendants = true) {},
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = dayNumberText,
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = colors.sakuraDeep,
                                maxLines = 1,
                                softWrap = false,
                            )
                            Column {
                                Text(
                                    text = monthYearText,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = weekdayText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        localMood?.let { mood ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clip(MaterialTheme.shapes.small)
                                    .background(
                                        Color(mood.colorArgb).copy(
                                            alpha = if (isDarkTheme) 0.22f else 0.3f,
                                        ),
                                    )
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    text = mood.emoji,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.clearAndSetSemantics {},
                                )
                                Text(
                                    text = stringResource(id = mood.labelRes),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.onNextDay()
                        },
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(id = R.string.cd_next_day),
                            tint = colors.inkPrimary,
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(id = R.string.diary_mood_prompt),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.inkSecondary,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                MoodSelectorBar(
                    selectedMoodId = localMood?.id,
                    enabled = !isEditingLocked,
                    onSelectMood = { mood ->
                        if (uiState.isLoading || isEditingLocked) return@MoodSelectorBar
                        if (uiState.pageTurnSoundEnabled) soundPlayer.playSoftPop()
                        localMood = mood
                        draftHolder.mood = mood
                        draftHolder.dirty = false
                        hasLocalEdits = false
                        pendingMainSaves.enqueueIfChanged(
                            snapshot = DiaryPersistedSnapshot(
                                title = localTitle,
                                content = localContent,
                                mood = mood,
                            ),
                            currentPersisted = latestPersistedMainSnapshot,
                        )
                        viewModel.onSaveEntry(localTitle, localContent, mood, targetEpochDay = pageKey)
                    },
                )
            }

            val diaryDensity = LocalDensity.current
            val isDarkTheme = MeworiThemeTokens.isDarkTheme
            val isAmoled = MeworiThemeTokens.isAmoled
            val diaryPaperStyle = uiState.diaryPaperStyle
            val diaryStepDp = when (diaryPaperStyle) {
                DiaryPaperStyle.LINED,
                DiaryPaperStyle.SAKURA,
                DiaryPaperStyle.LAVENDER,
                -> 34.dp
                DiaryPaperStyle.DOTTED -> 28.dp
                DiaryPaperStyle.GRID -> 28.dp
                DiaryPaperStyle.PLAIN -> 24.dp
            }
            val diaryScaledStepDp = NotebookPaperGeometry.scaledStepDp(diaryStepDp, diaryDensity.fontScale)
            val diaryPaperVisual = resolveDiaryPaperStyle(
                style = diaryPaperStyle,
                colors = colors,
                isDarkTheme = isDarkTheme,
                isAmoled = isAmoled,
            )
            val diaryRuleColor = diaryPaperVisual.ruleColor
            val diaryLineHeightSp = with(diaryDensity) { diaryScaledStepDp.toSp() }
            val diaryAlignedStyle = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = activeFontFamily,
                color = colors.inkPrimary,
                lineHeight = diaryLineHeightSp,
                lineHeightStyle = LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Bottom,
                    trim = LineHeightStyle.Trim.None,
                ),
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            )
            var diaryTextLayout by remember(uiState.epochDay, diaryPaperStyle) {
                mutableStateOf<TextLayoutResult?>(null)
            }
            var diaryHintLayout by remember(uiState.epochDay, diaryPaperStyle) {
                mutableStateOf<TextLayoutResult?>(null)
            }
            val diaryTextMeasurer = rememberTextMeasurer()
            val diaryLanguage = androidx.compose.ui.text.intl.Locale.current.language.lowercase(java.util.Locale.ROOT)
            val usesTallDiaryScriptGap = diaryLanguage in setOf("ar", "ja", "ko", "zh")
            val diaryMetricSample = when (diaryLanguage) {
                "ar" -> "ا\nا"
                "ja" -> "あ\nあ"
                "ko" -> "한\n한"
                "zh" -> "字\n字"
                else -> "A\nA"
            }
            val diaryMeasuredStepPx = remember(diaryAlignedStyle, diaryDensity, diaryMetricSample) {
                val sample = diaryTextMeasurer.measure(
                    text = diaryMetricSample,
                    style = diaryAlignedStyle,
                )
                if (sample.lineCount >= 2) {
                    (sample.getLineBaseline(1) - sample.getLineBaseline(0)).takeIf { it > 0f }
                } else {
                    null
                }
            }
            val diaryPaperStyleLabel = stringResource(id = diaryPaperStyle.labelRes())

            if (uiState.extraPages.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        for (slot in 0 until uiState.totalPages) {
                            val selected = uiState.activePageSlot == slot
                            androidx.compose.material3.FilterChip(
                                selected = selected,
                                onClick = {
                                    if (uiState.pageTurnSoundEnabled) soundPlayer.playSoftPop()
                                    viewModel.onSelectPageSlot(slot)
                                },
                                label = {
                                    Text(
                                        text = stringResource(id = R.string.diary_page_tab, slot + 1),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.sakuraSoft,
                                    selectedLabelColor = colors.inkPrimary,
                                ),
                            )
                        }
                    }
                    if (!isEditingLocked) {
                        if (uiState.activePageSlot > 0) {
                            IconButton(onClick = { showDeleteExtraPageDialog = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(id = R.string.cd_delete_diary_page),
                                    tint = colors.alarmCoral,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        androidx.compose.material3.TextButton(
                            onClick = {
                                if (uiState.pageTurnSoundEnabled) soundPlayer.playSoftPop()
                                viewModel.onAddExtraPage()
                            },
                        ) {
                            Text(
                                text = stringResource(id = R.string.diary_add_page),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.sakuraDeep,
                            )
                        }
                    }
                }
            }

            val ribbonColor = when (diaryPaperStyle) {
                DiaryPaperStyle.LAVENDER -> colors.templateLavenderMargin
                else -> colors.sakuraDeep.copy(alpha = 0.82f)
            }
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = diaryPaperVisual.paperBackground,
                border = BorderStroke(1.1.dp, colors.notebookBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Subtle top-right bookmark ribbon echoing Mewori's notebook identity
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 18.dp)
                            .size(width = 20.dp, height = 28.dp)
                            .drawBehind {
                                val ribbon = Path().apply {
                                    moveTo(0f, 0f)
                                    lineTo(size.width, 0f)
                                    lineTo(size.width, size.height)
                                    lineTo(size.width / 2f, size.height * 0.76f)
                                    lineTo(0f, size.height)
                                    close()
                                }
                                drawPath(
                                    path = ribbon,
                                    color = ribbonColor,
                                )
                            },
                    )

                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 28.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val titleHint = stringResource(id = R.string.diary_title_hint)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (localTitle.isEmpty()) {
                                    Text(
                                        text = titleHint,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = activeFontFamily,
                                        ),
                                        color = colors.inkMuted,
                                        modifier = Modifier.clearAndSetSemantics {},
                                    )
                                }
                                key(pageKey) {
                                    BasicTextField(
                                        value = localTitle,
                                        onValueChange = {
                                            if (uiState.isLoading || isEditingLocked) return@BasicTextField
                                            hasLocalEdits = true
                                            localTitle = it
                                            draftHolder.title = it
                                            draftHolder.dirty = true
                                        },
                                        enabled = !uiState.isLoading,
                                        readOnly = isEditingLocked,
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = activeFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.inkPrimary,
                                        ),
                                        cursorBrush = SolidColor(colors.sakuraDeep),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .semantics {
                                                if (localTitle.isEmpty()) {
                                                    contentDescription = titleHint
                                                }
                                            },
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable(
                                        enabled = !isEditingLocked,
                                        role = Role.Button,
                                    ) {
                                        if (uiState.pageTurnSoundEnabled) soundPlayer.playSoftPop()
                                        showDiaryPaperSheet = true
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = if (isEditingLocked) {
                                        colors.paperElevated
                                    } else {
                                        colors.sakuraSoft.copy(alpha = 0.85f)
                                    },
                                    border = if (isEditingLocked) {
                                        BorderStroke(1.dp, colors.paperLine)
                                    } else {
                                        null
                                    },
                                ) {
                                    Text(
                                        text = diaryPaperStyleLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = if (isEditingLocked) colors.inkSecondary else colors.inkPrimary,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = if (diaryPaperStyle == DiaryPaperStyle.PLAIN) colors.notebookRule else diaryRuleColor)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 238.dp)
                                .drawBehind {
                                    if (diaryPaperStyle == DiaryPaperStyle.PLAIN) return@drawBehind
                                    val stepPx = diaryScaledStepDp.toPx()
                                    val effectiveStepPx = diaryMeasuredStepPx ?: stepPx
                                    val baselineGapPx = if (usesTallDiaryScriptGap) 4.dp.toPx() else 3.dp.toPx()
                                    val strokePx = 1.dp.toPx()
                                    val activeTextForLines = if (activeExtraPage != null) {
                                        extraContentValue.text
                                    } else {
                                        localContent
                                    }
                                    val layout = if (activeTextForLines.isEmpty()) {
                                        diaryHintLayout ?: diaryTextLayout
                                    } else {
                                        diaryTextLayout
                                    }

                                    val lineYs = mutableListOf<Float>()
                                    if (layout != null && layout.lineCount > 0) {
                                        val firstY = layout.getLineBaseline(0) + baselineGapPx
                                        if (diaryPaperStyle == DiaryPaperStyle.GRID || diaryPaperStyle == DiaryPaperStyle.DOTTED) {
                                            val aboveFirst = firstY - effectiveStepPx
                                            if (aboveFirst >= 2f) {
                                                lineYs += aboveFirst
                                            }
                                        }
                                        for (i in 0 until layout.lineCount) {
                                            lineYs += layout.getLineBaseline(i) + baselineGapPx
                                        }
                                        var nextY = lineYs.last() + effectiveStepPx
                                        while (nextY < size.height) {
                                            lineYs += nextY
                                            nextY += effectiveStepPx
                                        }
                                    } else {
                                        var y = effectiveStepPx
                                        while (y < size.height) {
                                            lineYs += y
                                            y += effectiveStepPx
                                        }
                                    }

                                    when (diaryPaperStyle) {
                                        DiaryPaperStyle.LINED,
                                        DiaryPaperStyle.SAKURA,
                                        DiaryPaperStyle.LAVENDER,
                                        -> {
                                            lineYs.forEach { y ->
                                                drawLine(
                                                    color = diaryRuleColor,
                                                    start = Offset(0f, y),
                                                    end = Offset(size.width, y),
                                                    strokeWidth = strokePx,
                                                )
                                            }
                                            if (diaryPaperStyle == DiaryPaperStyle.SAKURA) {
                                                val isRtl = layoutDirection == LayoutDirection.Rtl
                                                val blossomCenter = Offset(
                                                    x = if (isRtl) 24.dp.toPx() else size.width - 24.dp.toPx(),
                                                    y = (size.height - 24.dp.toPx()).coerceAtLeast(48.dp.toPx()),
                                                )
                                                val radius = 12.dp.toPx()
                                                for (i in 0 until 5) {
                                                    val angle = Math.toRadians(i * 72.0 - 90.0)
                                                    val petalCenter = Offset(
                                                        x = blossomCenter.x + (kotlin.math.cos(angle) * radius * 0.56).toFloat(),
                                                        y = blossomCenter.y + (kotlin.math.sin(angle) * radius * 0.56).toFloat(),
                                                    )
                                                    drawCircle(
                                                        color = diaryPaperVisual.accentBlossomColor,
                                                        radius = radius * 0.44f,
                                                        center = petalCenter,
                                                    )
                                                }
                                                drawCircle(
                                                    color = diaryPaperVisual.accentBlossomCenterColor,
                                                    radius = radius * 0.22f,
                                                    center = blossomCenter,
                                                )
                                            }
                                        }
                                        DiaryPaperStyle.DOTTED -> {
                                            val dotRadius = 1.25.dp.toPx()
                                            val xs = NotebookPaperGeometry.computeCenteredDotXs(
                                                widthPx = size.width,
                                                stepPx = effectiveStepPx,
                                                minEdgeInsetPx = 6.dp.toPx(),
                                            )
                                            lineYs.forEach { y ->
                                                xs.forEach { x ->
                                                    drawCircle(
                                                        color = diaryRuleColor,
                                                        radius = dotRadius,
                                                        center = Offset(x, y),
                                                    )
                                                }
                                            }
                                        }
                                        DiaryPaperStyle.GRID -> {
                                            val gridStroke = 0.85.dp.toPx()
                                            val xs = NotebookPaperGeometry.computeSquareGridXs(
                                                widthPx = size.width,
                                                stepPx = effectiveStepPx,
                                                anchorInsetPx = effectiveStepPx,
                                                isRtl = layoutDirection == LayoutDirection.Rtl,
                                            )
                                            xs.forEach { x ->
                                                drawLine(
                                                    color = diaryRuleColor,
                                                    start = Offset(x, 0f),
                                                    end = Offset(x, size.height),
                                                    strokeWidth = gridStroke,
                                                )
                                            }
                                            lineYs.forEach { y ->
                                                drawLine(
                                                    color = diaryRuleColor,
                                                    start = Offset(0f, y),
                                                    end = Offset(size.width, y),
                                                    strokeWidth = gridStroke,
                                                )
                                            }
                                        }
                                        DiaryPaperStyle.PLAIN -> Unit
                                    }
                                },
                        ) {
                            val extraBottomPx = with(diaryDensity) { 72.dp.toPx() }
                            val selectionEdgeMarginPx = with(diaryDensity) { 56.dp.toPx() }
                            fun bringDiaryOffsetIntoView(
                                layout: TextLayoutResult,
                                offset: Int,
                                topMarginPx: Float,
                                bottomMarginPx: Float,
                            ) {
                                val safeOffset = offset.coerceIn(0, layout.layoutInput.text.length)
                                val cursorRect = runCatching { layout.getCursorRect(safeOffset) }.getOrNull() ?: return
                                val padded = Rect(
                                    left = cursorRect.left,
                                    top = (cursorRect.top - topMarginPx).coerceAtLeast(0f),
                                    right = cursorRect.right,
                                    bottom = cursorRect.bottom + bottomMarginPx,
                                )
                                diaryBringIntoViewJob?.cancel()
                                diaryBringIntoViewJob = scope.launch {
                                    diaryBringIntoViewRequester.bringIntoView(padded)
                                }
                            }

                            val currentFieldValue = if (activeExtraPage != null) extraContentValue else localContentValue
                            val currentHintText = if (activeExtraPage != null) {
                                stringResource(id = R.string.diary_extra_page_hint)
                            } else {
                                stringResource(id = R.string.diary_content_hint)
                            }
                            if (currentFieldValue.text.isEmpty()) {
                                Text(
                                    text = currentHintText,
                                    style = diaryAlignedStyle.copy(color = colors.inkMuted),
                                    onTextLayout = { diaryHintLayout = it },
                                    modifier = Modifier.clearAndSetSemantics {},
                                )
                            }
                            key(pageKey, extraPageKey) {
                                BasicTextField(
                                    value = currentFieldValue,
                                    onValueChange = { updated ->
                                        if (uiState.isLoading || isEditingLocked) return@BasicTextField
                                        val previousText = currentFieldValue.text
                                        val previousSelection = currentFieldValue.selection
                                        val textChanged = updated.text != previousText
                                        if (activeExtraPage != null) {
                                            if (textChanged) {
                                                extraHasLocalEdits = true
                                                extraDraftHolder?.content = updated.text
                                                extraDraftHolder?.dirty = true
                                            }
                                            extraContentValue = updated
                                        } else {
                                            if (textChanged) {
                                                hasLocalEdits = true
                                                draftHolder.content = updated.text
                                                draftHolder.dirty = true
                                            }
                                            localContentValue = updated
                                        }

                                        if (textChanged && updated.selection.collapsed) {
                                            diaryPendingEditScroll = true
                                            diaryTextLayout?.let { layout ->
                                                if (updated.text.length <= layout.layoutInput.text.length) {
                                                    bringDiaryOffsetIntoView(
                                                        layout = layout,
                                                        offset = updated.selection.end,
                                                        topMarginPx = 0f,
                                                        bottomMarginPx = extraBottomPx,
                                                    )
                                                    diaryPendingEditScroll = false
                                                }
                                            }
                                        } else if (!textChanged && updated.selection != previousSelection && !updated.selection.collapsed) {
                                            diaryTextLayout?.let { layout ->
                                                val activeOffset = if (updated.selection.start != previousSelection.start) {
                                                    updated.selection.start
                                                } else {
                                                    updated.selection.end
                                                }
                                                bringDiaryOffsetIntoView(
                                                    layout = layout,
                                                    offset = activeOffset,
                                                    topMarginPx = selectionEdgeMarginPx,
                                                    bottomMarginPx = selectionEdgeMarginPx,
                                                )
                                            }
                                        }
                                    },
                                    textStyle = diaryAlignedStyle,
                                    enabled = !uiState.isLoading,
                                    readOnly = isEditingLocked,
                                    cursorBrush = SolidColor(colors.sakuraDeep),
                                    onTextLayout = { layout ->
                                        diaryTextLayout = layout
                                        if (diaryPendingEditScroll && currentFieldValue.selection.collapsed) {
                                            diaryPendingEditScroll = false
                                            bringDiaryOffsetIntoView(
                                                layout = layout,
                                                offset = currentFieldValue.selection.end,
                                                topMarginPx = 0f,
                                                bottomMarginPx = extraBottomPx,
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 238.dp)
                                        .bringIntoViewRequester(diaryBringIntoViewRequester)
                                        .semantics {
                                            if (currentFieldValue.text.isEmpty()) {
                                                contentDescription = currentHintText
                                            }
                                        },
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = if (uiState.showCornerCat) 72.dp else 0.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                val displayedWordCount = if (activeExtraPage != null) {
                                    extraWordCount
                                } else {
                                    wordCount
                                }
                                Text(
                                    text = pluralStringResource(R.plurals.diary_word_count, displayedWordCount, displayedWordCount),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary,
                                )

                                if (!isEditingLocked && uiState.extraPages.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(MaterialTheme.shapes.small)
                                            .clickable(role = Role.Button) {
                                                if (uiState.pageTurnSoundEnabled) soundPlayer.playSoftPop()
                                                viewModel.onAddExtraPage()
                                            }
                                            .padding(horizontal = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = stringResource(id = R.string.diary_add_page),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            color = colors.sakuraDeep,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Render corner cat ABOVE the lined/dotted diary paper rules so lines never slice through it,
                    // and fade it out while the keyboard is open so it never overlaps the typing cursor.
                    androidx.compose.animation.AnimatedVisibility(
                        visible = uiState.showCornerCat && !isImeVisible,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 6.dp, bottom = 2.dp),
                    ) {
                        BlackCatCornerSticker(
                            stickerId = uiState.cornerCatStickerId,
                            modifier = Modifier.size(width = 66.dp, height = 74.dp),
                        )
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = activePageStickers.isNotEmpty() && !isImeVisible,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.matchParentSize(),
                    ) {
                        StickerCanvasLayer(
                            stickers = activePageStickers,
                            isEditable = !isEditingLocked,
                            onStickerTransformed = viewModel::onUpdateStickerTransform,
                            onDeleteSticker = viewModel::onDeleteSticker,
                            externalSelectedStickerId = selectedDiaryStickerId,
                            onSelectedStickerIdChange = { selectedDiaryStickerId = it },
                            showControlBarInline = false,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            LinkPreviewCards(
                noteText = debouncedPreviewText,
                allowNetworkFetch = uiState.linkPreviewsEnabled,
                startPadding = 16.dp,
            )

            if (!isEditingLocked || uiState.mediaAttachments.isNotEmpty() || uiState.voiceNotes.isNotEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = colors.paperSurface,
                    border = BorderStroke(1.dp, colors.paperLine),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.diary_memories_section),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.inkPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )

                        MediaAttachmentsSection(
                            attachments = uiState.mediaAttachments,
                            onPickPhoto = {
                                pendingPickerEpochDay = uiState.epochDay
                                runCatching {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                }
                            },
                            onPickVideo = {
                                pendingPickerEpochDay = uiState.epochDay
                                runCatching {
                                    videoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
                                    )
                                }
                            },
                            onCapturePhoto = {
                                cameraController.launch(
                                    targetTag = CameraCaptureMode.PHOTO.name,
                                    mode = CameraCaptureMode.PHOTO,
                                    epochDay = uiState.epochDay,
                                )
                            },
                            onCaptureVideo = {
                                cameraController.launch(
                                    targetTag = CameraCaptureMode.VIDEO.name,
                                    mode = CameraCaptureMode.VIDEO,
                                    epochDay = uiState.epochDay,
                                )
                            },
                            onOpenAttachment = { viewingMedia = it },
                            onUpdateCaption = viewModel::onUpdateMediaCaption,
                            onDeleteAttachment = { item -> pendingDeleteMedia = item },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                            onPeekStart = { peekingItem = PeekPreviewItem.Media(it) },
                            onPeekEnd = { peekingItem = null },
                            readOnly = isEditingLocked,
                        )

                        VoiceNotesSection(
                            voiceNotes = uiState.voiceNotes,
                            isRecording = isRecording,
                            playingVoiceNoteId = playingVoiceNoteId,
                            voicePlayer = voicePlayer,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                            onPeekStart = { item ->
                                if (!isRecording) {
                                    if (playingVoiceNoteId != null) {
                                        VoicePlaybackService.stop(context)
                                    }
                                    peekingItem = PeekPreviewItem.Voice(item)
                                }
                            },
                            onPeekEnd = { peekingItem = null },
                            onToggleRecord = {
                                if (isRecording) {
                                    VoiceRecordingService.stop(context)
                                } else {
                                    val hasMic = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO,
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasMic) {
                                        VoiceRecordingService.start(context, uiState.epochDay, DiaryEntryViewModel.DIARY_MEDIA_PAGE_INDEX)
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            onAttachAudioFile = {
                                pendingPickerEpochDay = uiState.epochDay
                                runCatching {
                                    voiceAudioPickerLauncher.launch(
                                        AlarmSoundPickerHelper.buildSafAudioPickerIntent(allowMultiple = true),
                                    )
                                }
                            },
                            onTogglePlay = { item ->
                                if (playingVoiceNoteId == item.id) {
                                    VoicePlaybackService.stop(context)
                                } else {
                                    VoicePlaybackService.play(context, item.id, item.filePath)
                                }
                            },
                            onDeleteVoiceNote = { item -> pendingDeleteVoice = item },
                            readOnly = isEditingLocked,
                        )
                    }
                }
            }

            if (!isEditingLocked || uiState.outgoingReferences.isNotEmpty() || uiState.incomingReferences.isNotEmpty()) {
                DiaryReferencesSection(
                    outgoingReferences = uiState.outgoingReferences,
                    incomingReferences = uiState.incomingReferences,
                    onAddReferenceClick = { showReferencePicker = true },
                    onOpenLinkedDay = { targetEpochDay ->
                        if (uiState.pageTurnSoundEnabled) soundPlayer.playSoftPop()
                        viewModel.onNavigateToDay(targetEpochDay)
                    },
                    onDeleteReference = { id -> pendingDeleteReferenceId = id },
                    readOnly = isEditingLocked,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { onOpenPlannerDay(uiState.epochDay) },
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, colors.sakuraPink),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EditNote,
                        contentDescription = null,
                        tint = colors.sakuraDeep,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = stringResource(id = R.string.diary_open_planner_day),
                        color = colors.sakuraDeep,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }

    MediaPeekOverlay(item = peekingItem)
    }

    viewingMedia?.let { media ->
        val latest = uiState.mediaAttachments.firstOrNull { it.id == media.id } ?: media
        MediaViewerDialog(
            attachment = latest,
            onUpdateCaption = { caption -> viewModel.onUpdateMediaCaption(latest.id, caption) },
            onDismiss = { viewingMedia = null },
            readOnly = isEditingLocked,
            dateLabel = MeworiDateFormatter.formatFullDate(
                LocalDate.ofEpochDay(latest.epochDay),
                calendarSystem,
                currentLocale,
            ),
            sourceLabel = stringResource(id = R.string.gallery_source_diary),
        )
    }

    if (showDiaryPaperSheet) {
        DiaryPaperStyleSheet(
            selectedStyle = uiState.diaryPaperStyle,
            onSelectStyle = { style ->
                if (uiState.pageTurnSoundEnabled) soundPlayer.playSoftPop()
                viewModel.onDiaryPaperStyleChange(style)
            },
            onDismiss = { showDiaryPaperSheet = false },
        )
    }

    if (showStickerSheet) {
        StickerPickerSheet(
            recentStickerIds = uiState.recentStickerIds,
            onSelectSticker = { sticker ->
                if (uiState.pageTurnSoundEnabled) soundPlayer.playSoftPop()
                viewModel.onAddSticker(sticker)
                isEditingLocked = false
            },
            onDismiss = { showStickerSheet = false },
        )
    }

    pendingDeleteMedia?.let { media ->
        ConfirmDeleteDialog(
            message = stringResource(id = R.string.confirm_delete_media_message),
            onConfirm = {
                if (viewingMedia?.id == media.id) viewingMedia = null
                viewModel.onDeleteMedia(media)
                pendingDeleteMedia = null
            },
            onDismiss = { pendingDeleteMedia = null },
        )
    }

    pendingDeleteVoice?.let { voice ->
        ConfirmDeleteDialog(
            message = stringResource(id = R.string.confirm_delete_voice_note_message),
            onConfirm = {
                if (playingVoiceNoteId == voice.id) {
                    VoicePlaybackService.stop(context)
                }
                viewModel.onDeleteVoiceNote(voice)
                pendingDeleteVoice = null
            },
            onDismiss = { pendingDeleteVoice = null },
        )
    }

    pendingDeleteReferenceId?.let { refId ->
        ConfirmDeleteDialog(
            message = stringResource(id = R.string.confirm_delete_reference_message),
            onConfirm = {
                viewModel.onDeleteReference(refId)
                pendingDeleteReferenceId = null
            },
            onDismiss = { pendingDeleteReferenceId = null },
        )
    }

    if (showDeleteExtraPageDialog) {
        ConfirmDeleteDialog(
            message = stringResource(id = R.string.confirm_delete_extra_page_message),
            onConfirm = {
                showDeleteExtraPageDialog = false
                extraPendingSaves.clear()
                extraHasLocalEdits = false
                extraDraftHolder?.dirty = false
                viewModel.onDeleteActiveExtraPage()
            },
            onDismiss = { showDeleteExtraPageDialog = false },
        )
    }

    if (showDeleteEntryDialog) {
        ConfirmDeleteDialog(
            title = stringResource(id = R.string.diary_delete_confirm_title),
            message = stringResource(id = R.string.diary_delete_confirm_message),
            onConfirm = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                showDeleteEntryDialog = false
                if (playingVoiceNoteId != null && uiState.voiceNotes.any { it.id == playingVoiceNoteId }) {
                    VoicePlaybackService.stop(context)
                }
                selectedDiaryStickerId = null
                viewingMedia = null
                pendingMainSaves.clear()
                extraPendingSaves.clear()
                hasLocalEdits = false
                extraHasLocalEdits = false
                localTitle = ""
                localContentValue = TextFieldValue("")
                localMood = null
                draftHolder.title = ""
                draftHolder.content = ""
                draftHolder.mood = null
                draftHolder.dirty = false
                extraDraftHolder?.dirty = false
                viewModel.onDeleteEntry()
            },
            onDismiss = { showDeleteEntryDialog = false },
        )
    }

    if (showReferencePicker) {
        val alreadyLinked = remember(uiState.outgoingReferences) {
            uiState.outgoingReferences.map { it.linkedEpochDay }.toSet()
        }
        DiaryReferencePickerDialog(
            currentEpochDay = uiState.epochDay,
            linkableDays = uiState.linkableDays,
            alreadyLinkedEpochDays = alreadyLinked,
            onConfirm = { targetEpochDay, note ->
                viewModel.onAddReference(targetEpochDay, note)
                showReferencePicker = false
            },
            onDismiss = { showReferencePicker = false },
        )
    }
}

private val DIARY_WHITESPACE_REGEX = Regex("\\s+")

private class DiaryDraftHolder(
    val epochDay: Long,
    var title: String,
    var content: String,
    var mood: DailyMood?,
    var dirty: Boolean,
    var onSave: (String, String, DailyMood?, Long) -> Unit,
) {
    fun flushIfDirty() {
        if (dirty) {
            dirty = false
            onSave(title, content, mood, epochDay)
        }
    }
}

private class DiaryExtraPageDraftHolder(
    val epochDay: Long,
    val pageIndex: Int,
    var content: String,
    var dirty: Boolean,
    var onSave: (Long, Int, String) -> Unit,
) {
    fun flushIfDirty() {
        if (dirty) {
            dirty = false
            onSave(epochDay, pageIndex, content)
        }
    }
}
