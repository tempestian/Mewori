package com.mewori.app.feature.settings

import android.Manifest
import android.app.Activity
import android.os.Build
import android.os.CancellationSignal
import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.mewori.app.core.alarm.AlarmSoundPickerHelper
import com.mewori.app.core.alarm.AlarmSoundPreviewPlayer
import com.mewori.app.core.util.BackupExportError
import com.mewori.app.core.util.LocalPhotoStorage
import com.mewori.app.domain.model.StickerCatalog
import com.mewori.app.domain.model.StickerPackId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mewori.app.BuildConfig
import com.mewori.app.R
import com.mewori.app.core.permission.AlarmPermissionHelper
import com.mewori.app.core.permission.BatteryOptimizationHelper
import com.mewori.app.core.util.AppLocaleManager
import com.mewori.app.core.util.AppLockHelper
import com.mewori.app.core.util.AssetFontLoader
import com.mewori.app.core.util.AutoBackupSyncManager
import com.mewori.app.core.util.MeworiDateFormatter
import com.mewori.app.data.local.datastore.AppColorTheme
import com.mewori.app.data.local.datastore.AppIconVariant
import com.mewori.app.data.local.datastore.AppLanguage
import com.mewori.app.data.local.datastore.CalendarSystem
import com.mewori.app.ui.components.MeworiDatePickerDialog
import com.mewori.app.data.local.datastore.PageTurnStyle
import com.mewori.app.data.local.datastore.PaperToneMode
import com.mewori.app.data.local.datastore.ThemeMode
import com.mewori.app.data.local.datastore.UserPreferences
import com.mewori.app.domain.model.PageTemplate
import com.mewori.app.feature.dailypage.components.DiaryPaperStylePickerGrid
import com.mewori.app.feature.dailypage.components.PageTemplatePickerGrid
import com.mewori.app.feature.settings.components.ColorSpectrumDialog
import com.mewori.app.ui.components.AppIconPreview
import com.mewori.app.ui.theme.MeworiThemeTokens
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    onAppLockSessionUnlocked: () -> Unit = {},
    isAppLocked: Boolean = false,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val backupStatus by viewModel.backupStatus.collectAsStateWithLifecycle()
    val storageSummary by viewModel.storageSummary.collectAsStateWithLifecycle()
    val cacheClearStatus by viewModel.cacheClearStatus.collectAsStateWithLifecycle()
    val pendingEncryptedImportUri by viewModel.pendingEncryptedImportUri.collectAsStateWithLifecycle()
    val importPasswordError by viewModel.importPasswordError.collectAsStateWithLifecycle()
    val autoBackupPasswordSet by viewModel.autoBackupPasswordSet.collectAsStateWithLifecycle()
    val colors = MeworiThemeTokens.colors
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var showPeriodDatePicker by remember { mutableStateOf(false) }
    var showLanguagePicker by rememberSaveable { mutableStateOf(false) }
    var pickingColorTarget by remember { mutableStateOf<String?>(null) }
    var showExportPasswordDialog by remember { mutableStateOf(false) }
    var showAutoBackupPasswordDialog by remember { mutableStateOf(false) }
    var pendingExportRequiresEncryption by rememberSaveable { mutableStateOf(false) }
    var alarmStatus by remember { mutableStateOf(AlarmPermissionHelper.checkStatus(context)) }
    var isBatteryUnrestricted by remember {
        mutableStateOf(BatteryOptimizationHelper.isIgnoringBatteryOptimizations(context))
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        alarmStatus = AlarmPermissionHelper.checkStatus(context)
        if (!granted && !AlarmPermissionHelper.shouldShowNotificationRationale(context)) {
            AlarmPermissionHelper.openAppNotificationSettings(context)
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(com.mewori.app.core.util.BackupManager.BACKUP_MIME_TYPE),
    ) { uri ->
        AutoBackupSyncManager.endManualBackupPicker()
        val requiresEncryption = pendingExportRequiresEncryption
        pendingExportRequiresEncryption = false
        if (uri == null) {
            viewModel.clearPendingExportPassword()
        } else if (!viewModel.onExportBackupToUri(uri, requiresEncryption)) {
            showExportPasswordDialog = true
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        AutoBackupSyncManager.endManualBackupPicker()
        if (uri != null) {
            viewModel.onSelectBackupForImport(uri)
        }
    }

    val autoBackupFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { treeUri ->
        if (treeUri != null) {
            viewModel.onAutoBackupFolderSelected(treeUri)
        }
    }

    val coroutineScope = rememberCoroutineScope()
    val alarmPreviewPlayer = remember(context) { AlarmSoundPreviewPlayer(context) }
    var isDefaultAlarmPreviewPlaying by remember { mutableStateOf(false) }

    val defaultRingtoneLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = AlarmSoundPickerHelper.extractRingtoneUri(result.data)
            if (uri != null) {
                coroutineScope.launch {
                    val title = withContext(Dispatchers.IO) {
                        AlarmSoundPickerHelper.resolveSoundTitle(context, uri)
                    }
                    viewModel.onDefaultAlarmSoundSelected(uri.toString(), title)
                }
            }
        }
    }

    val defaultDeviceAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data
            if (uri != null) {
                AlarmSoundPickerHelper.takePersistableReadPermission(context, uri)
                coroutineScope.launch {
                    val title = withContext(Dispatchers.IO) {
                        AlarmSoundPickerHelper.resolveSoundTitle(context, uri)
                    }
                    val importedPath = LocalPhotoStorage.importAlarmSound(context, uri)
                    val soundSource = importedPath ?: uri.toString()
                    viewModel.onDefaultAlarmSoundSelected(soundSource, title)
                }
            }
        }
    }

    DisposableEffect(alarmPreviewPlayer) {
        onDispose {
            alarmPreviewPlayer.stop()
            isDefaultAlarmPreviewPlaying = false
        }
    }

    LaunchedEffect(prefs.defaultAlarmSoundUri) {
        if (isDefaultAlarmPreviewPlaying) {
            alarmPreviewPlayer.stop()
            isDefaultAlarmPreviewPlaying = false
        }
    }

    var deviceSecure by remember { mutableStateOf(AppLockHelper.isDeviceSecure(context)) }
    var appLockAuthSignal by remember { mutableStateOf<CancellationSignal?>(null) }
    var systemEffectiveLanguage by remember {
        mutableStateOf(AppLanguage.fromTag(AppLocaleManager.currentEffectiveLanguageTag(context)))
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val effective = AppLanguage.fromTag(AppLocaleManager.currentEffectiveLanguageTag(context))
            systemEffectiveLanguage = effective
            viewModel.onSyncSystemLanguage(effective)
        }
    }

    val legacyAppLockLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            onAppLockSessionUnlocked()
            viewModel.onAppLockChange(true)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            appLockAuthSignal?.cancel()
            appLockAuthSignal = null
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                alarmStatus = AlarmPermissionHelper.checkStatus(context)
                isBatteryUnrestricted = BatteryOptimizationHelper.isIgnoringBatteryOptimizations(context)
                deviceSecure = AppLockHelper.isDeviceSecure(context)
                val effective = AppLanguage.fromTag(AppLocaleManager.currentEffectiveLanguageTag(context))
                systemEffectiveLanguage = effective
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    viewModel.onSyncSystemLanguage(effective)
                }
                viewModel.refreshStorageSummary()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val oemGuidance = remember(context) { BatteryOptimizationHelper.manufacturerGuidance(context) }
    val availableFonts = remember(context) { AssetFontLoader.availableFonts(context) }
    val selectedTemplate = PageTemplate.fromId(prefs.defaultTemplateId)
    val currentLocale = androidx.compose.ui.text.intl.Locale.current.platformLocale

    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = colors.sakuraSoft,
        selectedLabelColor = colors.inkPrimary,
    )

    val isBackupLocked = backupStatus == BackupUiStatus.BUSY ||
        com.mewori.app.core.util.BackupManager.isRestartPending

    BackHandler(enabled = isBackupLocked) {}

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.paperCream,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(id = R.string.settings_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        enabled = !isBackupLocked,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.cd_back),
                            tint = colors.inkPrimary,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.paperCream,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SettingsSectionCard(title = stringResource(id = R.string.settings_appearance_section)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(id = R.string.settings_theme_title),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.inkPrimary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = prefs.themeMode == ThemeMode.SYSTEM,
                            onClick = { viewModel.onThemeModeChange(ThemeMode.SYSTEM) },
                            label = { Text(text = stringResource(id = R.string.settings_theme_system)) },
                            colors = chipColors,
                        )
                        FilterChip(
                            selected = prefs.themeMode == ThemeMode.LIGHT,
                            onClick = { viewModel.onThemeModeChange(ThemeMode.LIGHT) },
                            label = { Text(text = stringResource(id = R.string.settings_theme_light)) },
                            colors = chipColors,
                        )
                        FilterChip(
                            selected = prefs.themeMode == ThemeMode.DARK,
                            onClick = { viewModel.onThemeModeChange(ThemeMode.DARK) },
                            label = { Text(text = stringResource(id = R.string.settings_theme_dark)) },
                            colors = chipColors,
                        )
                        FilterChip(
                            selected = prefs.themeMode == ThemeMode.AMOLED,
                            onClick = { viewModel.onThemeModeChange(ThemeMode.AMOLED) },
                            label = { Text(text = stringResource(id = R.string.settings_theme_amoled)) },
                            colors = chipColors,
                        )
                    }
                }

                HorizontalDivider(color = colors.paperLine)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(id = R.string.settings_color_palette_title),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.inkPrimary,
                    )
                    Text(
                        text = stringResource(id = R.string.settings_color_palette_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                    )
                    val availablePalettes = remember {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            AppColorTheme.entries
                        } else {
                            AppColorTheme.entries.filterNot { it == AppColorTheme.WALLPAPER }
                        }
                    }
                    val activePalette = if (
                        prefs.colorTheme == AppColorTheme.WALLPAPER &&
                        Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                    ) {
                        AppColorTheme.SAKURA
                    } else {
                        prefs.colorTheme
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        availablePalettes.forEach { palette ->
                            val isSelected = activePalette == palette
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.onColorThemeChange(palette) },
                                leadingIcon = {
                                    if (palette == AppColorTheme.WALLPAPER) {
                                        Icon(
                                            imageVector = Icons.Outlined.AutoAwesome,
                                            contentDescription = null,
                                            tint = if (isSelected) colors.inkPrimary else colors.inkSecondary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(Color(palette.previewColorArgb))
                                                .border(
                                                    width = if (isSelected) 1.5.dp else 1.dp,
                                                    color = if (isSelected) colors.inkPrimary else colors.paperLine,
                                                    shape = CircleShape,
                                                ),
                                        )
                                    }
                                },
                                label = { Text(text = stringResource(id = palette.labelRes)) },
                                colors = chipColors,
                            )
                        }
                    }
                }

                HorizontalDivider(color = colors.paperLine)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(id = R.string.settings_app_icon_title),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.inkPrimary,
                    )
                    Text(
                        text = stringResource(id = R.string.settings_app_icon_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        listOf(
                            true to R.string.settings_app_icon_style_cat,
                            false to R.string.settings_app_icon_style_minimal,
                        ).forEach { (showCat, labelRes) ->
                            val previewVariant = AppIconVariant.resolve(prefs.colorTheme, showCat)
                            val isSelected = prefs.appIconShowCat == showCat
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = if (isSelected) colors.sakuraSoft.copy(alpha = 0.45f) else colors.paperElevated,
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) colors.sakuraDeep else colors.paperLine,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(MaterialTheme.shapes.medium)
                                    .selectable(
                                        selected = isSelected,
                                        role = Role.RadioButton,
                                        onClick = { viewModel.onAppIconShowCatChange(showCat) },
                                    ),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    AppIconPreview(
                                        variant = previewVariant,
                                        size = 48.dp,
                                        cornerRadius = 12.dp,
                                        borderColor = colors.paperLine,
                                    )
                                    Text(
                                        text = stringResource(id = labelRes),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.inkPrimary,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = colors.paperLine)

                ToggleSettingRow(
                    title = stringResource(id = R.string.settings_corner_cat_title),
                    description = stringResource(id = R.string.settings_corner_cat_desc),
                    checked = prefs.showCornerCat,
                    onCheckedChange = viewModel::onShowCornerCatChange,
                )

                if (prefs.showCornerCat) {
                    val catStickers = remember {
                        val allCats = StickerCatalog.allStickers.filter { it.packId == StickerPackId.MEWORI_CATS }
                        val defaultCat = allCats.firstOrNull { it.id == UserPreferences.DEFAULT_CORNER_CAT_STICKER_ID }
                        if (defaultCat != null) {
                            listOf(defaultCat) + allCats.filterNot { it.id == defaultCat.id }
                        } else {
                            allCats
                        }
                    }
                    val selectedCatIndex = remember(catStickers, prefs.cornerCatStickerId) {
                        catStickers.indexOfFirst { it.id == prefs.cornerCatStickerId }.coerceAtLeast(0)
                    }
                    val catRowState = rememberLazyListState(initialFirstVisibleItemIndex = selectedCatIndex)
                    val isDarkTheme = MeworiThemeTokens.isDarkTheme
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(id = R.string.settings_corner_cat_style_title),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkPrimary,
                        )
                        Text(
                            text = stringResource(id = R.string.settings_corner_cat_style_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                        LazyRow(
                            state = catRowState,
                            modifier = Modifier.selectableGroup(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 2.dp),
                        ) {
                            items(catStickers, key = { it.id }) { catSticker ->
                                val selected = prefs.cornerCatStickerId == catSticker.id
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = if (selected) colors.sakuraSoft.copy(alpha = 0.55f) else colors.paperElevated,
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) colors.sakuraDeep else colors.paperLine,
                                    ),
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clip(MaterialTheme.shapes.small)
                                        .selectable(
                                            selected = selected,
                                            role = Role.RadioButton,
                                            onClick = { viewModel.onCornerCatStickerChange(catSticker.id) },
                                        ),
                                ) {
                                    Image(
                                        painter = painterResource(id = catSticker.resolveDrawableRes(isDarkTheme)),
                                        contentDescription = stringResource(id = catSticker.labelRes),
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(6.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = colors.paperLine)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(id = R.string.settings_paper_tone_title),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.inkPrimary,
                    )
                    Text(
                        text = stringResource(id = R.string.settings_paper_tone_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = prefs.paperToneMode == PaperToneMode.CLASSIC_NOTEBOOK,
                            onClick = { viewModel.onPaperToneModeChange(PaperToneMode.CLASSIC_NOTEBOOK) },
                            label = { Text(text = stringResource(id = R.string.settings_paper_tone_classic)) },
                            colors = chipColors,
                        )
                        FilterChip(
                            selected = prefs.paperToneMode == PaperToneMode.THEME_MATCHED,
                            onClick = { viewModel.onPaperToneModeChange(PaperToneMode.THEME_MATCHED) },
                            label = { Text(text = stringResource(id = R.string.settings_paper_tone_themed)) },
                            colors = chipColors,
                        )
                    }
                }

                HorizontalDivider(color = colors.paperLine)

                val selectedLanguage = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    systemEffectiveLanguage
                } else {
                    prefs.appLanguage
                }
                val selectedLanguageLabel = selectedLanguage.nativeLabel
                    ?: stringResource(id = R.string.settings_language_system)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .clickable(role = Role.Button) { showLanguagePicker = true }
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.sakuraSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Language,
                            contentDescription = null,
                            tint = colors.inkPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.settings_language_title),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.inkPrimary,
                        )
                        Text(
                            text = selectedLanguageLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.inkSecondary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            SettingsSectionCard(title = stringResource(id = R.string.settings_notebook_section)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(id = R.string.settings_default_font_title),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.inkPrimary,
                    )
                    Text(
                        text = stringResource(id = R.string.settings_default_font_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        availableFonts.forEach { fontOption ->
                            val previewFamily = remember(fontOption.id) {
                                AssetFontLoader.resolveFontFamily(context, fontOption.id)
                            }
                            FilterChip(
                                selected = prefs.defaultFontAssetName == fontOption.id,
                                onClick = { viewModel.onDefaultFontChange(fontOption.id) },
                                label = {
                                    Text(
                                        text = fontOption.label,
                                        fontFamily = previewFamily,
                                    )
                                },
                                colors = chipColors,
                            )
                        }
                    }
                }

                HorizontalDivider(color = colors.paperLine)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(id = R.string.settings_default_template_title),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.inkPrimary,
                    )
                    PageTemplatePickerGrid(
                        selectedTemplate = selectedTemplate,
                        onSelectTemplate = viewModel::onDefaultTemplateChange,
                    )
                }

                HorizontalDivider(color = colors.paperLine)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(id = R.string.settings_diary_paper_style_title),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.inkPrimary,
                    )
                    DiaryPaperStylePickerGrid(
                        selectedStyle = prefs.diaryPaperStyle,
                        onSelectStyle = viewModel::onDiaryPaperStyleChange,
                    )
                }

                HorizontalDivider(color = colors.paperLine)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(id = R.string.settings_page_turn_style_title),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.inkPrimary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = prefs.pageTurnStyle == PageTurnStyle.HORIZONTAL_FLIP,
                            onClick = {
                                viewModel.onPageTurnStyleChange(PageTurnStyle.HORIZONTAL_FLIP)
                            },
                            label = {
                                Text(text = stringResource(id = R.string.settings_page_turn_horizontal))
                            },
                            colors = chipColors,
                        )
                        FilterChip(
                            selected = prefs.pageTurnStyle == PageTurnStyle.VERTICAL_SCROLL,
                            onClick = {
                                viewModel.onPageTurnStyleChange(PageTurnStyle.VERTICAL_SCROLL)
                            },
                            label = {
                                Text(text = stringResource(id = R.string.settings_page_turn_vertical))
                            },
                            colors = chipColors,
                        )
                    }
                }

                HorizontalDivider(color = colors.paperLine)

                ToggleSettingRow(
                    title = stringResource(id = R.string.settings_page_turn_sound_title),
                    description = stringResource(id = R.string.settings_page_turn_sound_desc),
                    checked = prefs.pageTurnSoundEnabled,
                    onCheckedChange = viewModel::onPageTurnSoundChange,
                )

                HorizontalDivider(color = colors.paperLine)

                ToggleSettingRow(
                    title = stringResource(id = R.string.settings_link_previews_title),
                    description = stringResource(id = R.string.settings_link_previews_desc),
                    checked = prefs.linkPreviewsEnabled,
                    onCheckedChange = viewModel::onLinkPreviewsChange,
                )
            }

            SettingsSectionCard(title = stringResource(id = R.string.settings_wellness_section)) {
                ToggleSettingRow(
                    title = stringResource(id = R.string.settings_cycle_tracking_title),
                    description = stringResource(id = R.string.settings_cycle_tracking_desc),
                    checked = prefs.cycleTrackingEnabled,
                    onCheckedChange = viewModel::onCycleTrackingChange,
                )

                if (prefs.cycleTrackingEnabled) {
                    HorizontalDivider(color = colors.paperLine)

                    val lastDateText = prefs.lastPeriodStartEpochDay?.let {
                        MeworiDateFormatter.formatFullDate(
                            LocalDate.ofEpochDay(it),
                            prefs.calendarSystem,
                            currentLocale,
                        )
                    } ?: stringResource(id = R.string.cycle_not_set)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(id = R.string.cycle_last_start_short),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.inkPrimary,
                            )
                            Text(
                                text = lastDateText,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary,
                            )
                        }
                        OutlinedButton(
                            onClick = { showPeriodDatePicker = true },
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, colors.sakuraPink),
                        ) {
                            Text(
                                text = stringResource(id = R.string.cycle_pick_date),
                                color = colors.sakuraDeep,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }

                    val cycleLengthLabel = pluralStringResource(
                        R.plurals.cycle_length_label,
                        prefs.cycleLengthDays,
                        prefs.cycleLengthDays,
                    )
                    val canDecreaseCycle = prefs.cycleLengthDays > com.mewori.app.core.util.CycleCalculator.MIN_CYCLE_LENGTH_DAYS
                    val canIncreaseCycle = prefs.cycleLengthDays < com.mewori.app.core.util.CycleCalculator.MAX_CYCLE_LENGTH_DAYS
                    val decreaseLabel = stringResource(id = R.string.cd_decrease)
                    val increaseLabel = stringResource(id = R.string.cd_increase)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = cycleLengthLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkPrimary,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.onCycleLengthChange(prefs.cycleLengthDays - 1)
                                },
                                enabled = canDecreaseCycle,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = "$cycleLengthLabel, $decreaseLabel",
                                    tint = if (canDecreaseCycle) colors.inkPrimary else colors.inkPrimary.copy(alpha = 0.38f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.onCycleLengthChange(prefs.cycleLengthDays + 1)
                                },
                                enabled = canIncreaseCycle,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "$cycleLengthLabel, $increaseLabel",
                                    tint = if (canIncreaseCycle) colors.inkPrimary else colors.inkPrimary.copy(alpha = 0.38f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    val periodDurationLabel = pluralStringResource(
                        R.plurals.cycle_duration_label,
                        prefs.periodDurationDays,
                        prefs.periodDurationDays,
                    )
                    val canDecreasePeriod = prefs.periodDurationDays > 2
                    val canIncreasePeriod = prefs.periodDurationDays < 10
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = periodDurationLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkPrimary,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.onPeriodDurationChange(prefs.periodDurationDays - 1)
                                },
                                enabled = canDecreasePeriod,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = "$periodDurationLabel, $decreaseLabel",
                                    tint = if (canDecreasePeriod) colors.inkPrimary else colors.inkPrimary.copy(alpha = 0.38f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.onPeriodDurationChange(prefs.periodDurationDays + 1)
                                },
                                enabled = canIncreasePeriod,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "$periodDurationLabel, $increaseLabel",
                                    tint = if (canIncreasePeriod) colors.inkPrimary else colors.inkPrimary.copy(alpha = 0.38f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = colors.paperLine)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(MaterialTheme.shapes.small)
                            .clickable(role = Role.Button) { pickingColorTarget = "cycle" }
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                        ) {
                            Text(
                                text = stringResource(id = R.string.settings_cycle_color_title),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.inkPrimary,
                            )
                            Text(
                                text = stringResource(id = R.string.settings_cycle_color_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(prefs.cycleColorArgb))
                                    .border(1.5.dp, colors.paperLine, CircleShape),
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.inkSecondary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(MaterialTheme.shapes.small)
                            .clickable(role = Role.Button) { pickingColorTarget = "fertile" }
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(id = R.string.settings_fertile_color_title),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.inkPrimary,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(prefs.fertileColorArgb))
                                    .border(1.5.dp, colors.paperLine, CircleShape),
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.inkSecondary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }

            SettingsSectionCard(title = stringResource(id = R.string.settings_calendar_section)) {
                ToggleSettingRow(
                    title = stringResource(id = R.string.settings_week_start_title),
                    description = stringResource(id = R.string.settings_week_start_desc),
                    checked = prefs.weekStartsOnMonday,
                    onCheckedChange = viewModel::onWeekStartsOnMondayChange,
                )

                HorizontalDivider(color = colors.paperLine)

                ToggleSettingRow(
                    title = stringResource(id = R.string.settings_time_format_12h_title),
                    description = stringResource(id = R.string.settings_time_format_12h_desc),
                    checked = !prefs.use24HourTime,
                    onCheckedChange = { use12Hour -> viewModel.onUse24HourTimeChange(!use12Hour) },
                )

                HorizontalDivider(color = colors.paperLine)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(id = R.string.settings_calendar_system_title),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.inkPrimary,
                    )
                    Text(
                        text = stringResource(id = R.string.settings_calendar_system_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = prefs.calendarSystem == CalendarSystem.GREGORIAN,
                            onClick = { viewModel.onCalendarSystemChange(CalendarSystem.GREGORIAN) },
                            label = { Text(text = stringResource(id = R.string.calendar_system_gregorian)) },
                            colors = chipColors,
                        )
                        FilterChip(
                            selected = prefs.calendarSystem == CalendarSystem.SOLAR_HIJRI,
                            onClick = { viewModel.onCalendarSystemChange(CalendarSystem.SOLAR_HIJRI) },
                            label = { Text(text = stringResource(id = R.string.calendar_system_solar_hijri)) },
                            colors = chipColors,
                        )
                        FilterChip(
                            selected = prefs.calendarSystem == CalendarSystem.LUNAR_HIJRI,
                            onClick = { viewModel.onCalendarSystemChange(CalendarSystem.LUNAR_HIJRI) },
                            label = { Text(text = stringResource(id = R.string.calendar_system_lunar_hijri)) },
                            colors = chipColors,
                        )
                    }
                }
            }

            SettingsSectionCard(title = stringResource(id = R.string.settings_alarm_reliability_title)) {
                StatusSettingRow(
                    title = stringResource(id = R.string.permission_notifications_title),
                    isOk = alarmStatus.hasNotificationPermission,
                    actionLabel = stringResource(id = R.string.permission_action_allow),
                    onAction = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !AlarmPermissionHelper.hasRuntimeNotificationPermission(context)
                        ) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            AlarmPermissionHelper.openAppNotificationSettings(context)
                        }
                    },
                )

                HorizontalDivider(color = colors.paperLine)

                StatusSettingRow(
                    title = stringResource(id = R.string.permission_exact_alarm_title),
                    isOk = alarmStatus.canScheduleExactAlarms,
                    actionLabel = stringResource(id = R.string.permission_action_settings),
                    onAction = {
                        AlarmPermissionHelper.openExactAlarmSettings(context)
                    },
                )

                HorizontalDivider(color = colors.paperLine)

                StatusSettingRow(
                    title = stringResource(id = R.string.permission_fullscreen_title),
                    isOk = alarmStatus.canUseFullScreenIntent,
                    actionLabel = stringResource(id = R.string.permission_action_settings),
                    onAction = {
                        AlarmPermissionHelper.openFullScreenIntentSettings(context)
                    },
                )

                HorizontalDivider(color = colors.paperLine)

                StatusSettingRow(
                    title = stringResource(id = R.string.settings_battery_optimization_title),
                    isOk = isBatteryUnrestricted,
                    actionLabel = stringResource(id = R.string.permission_action_settings),
                    onAction = {
                        BatteryOptimizationHelper.openBatteryOptimizationSettings(context)
                    },
                )

                HorizontalDivider(color = colors.paperLine)

                Text(
                    text = stringResource(id = R.string.settings_snooze_duration_title),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.inkPrimary,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    UserPreferences.ALLOWED_SNOOZE_MINUTES.forEach { minutes ->
                        FilterChip(
                            selected = prefs.alarmSnoozeMinutes == minutes,
                            onClick = { viewModel.onAlarmSnoozeMinutesChange(minutes) },
                            label = {
                                Text(
                                    text = stringResource(
                                        id = R.string.settings_snooze_minutes_option,
                                        minutes,
                                    ),
                                )
                            },
                            colors = chipColors,
                        )
                    }
                }

                HorizontalDivider(color = colors.paperLine)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(id = R.string.settings_default_alarm_sound_title),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.inkPrimary,
                    )
                    Text(
                        text = stringResource(id = R.string.settings_default_alarm_sound_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = prefs.defaultAlarmSoundTitle
                                ?: stringResource(id = R.string.task_editor_sound_default),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = {
                                if (isDefaultAlarmPreviewPlaying) {
                                    alarmPreviewPlayer.stop()
                                    isDefaultAlarmPreviewPlaying = false
                                } else {
                                    isDefaultAlarmPreviewPlaying = alarmPreviewPlayer.play(prefs.defaultAlarmSoundUri) {
                                        isDefaultAlarmPreviewPlaying = false
                                    }
                                }
                            },
                        ) {
                            Icon(
                                imageVector = if (isDefaultAlarmPreviewPlaying) {
                                    Icons.Outlined.Stop
                                } else {
                                    Icons.Outlined.PlayArrow
                                },
                                contentDescription = stringResource(
                                    id = if (isDefaultAlarmPreviewPlaying) {
                                        R.string.cd_stop_preview_alarm_sound
                                    } else {
                                        R.string.cd_preview_alarm_sound
                                    },
                                ),
                                tint = colors.sakuraDeep,
                            )
                        }
                        if (prefs.defaultAlarmSoundUri != null) {
                            TextButton(
                                onClick = { viewModel.onDefaultAlarmSoundSelected(null, null) },
                            ) {
                                Text(
                                    text = stringResource(id = R.string.task_editor_sound_reset),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary,
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (isDefaultAlarmPreviewPlaying) {
                                    alarmPreviewPlayer.stop()
                                    isDefaultAlarmPreviewPlaying = false
                                }
                                runCatching {
                                    defaultRingtoneLauncher.launch(
                                        AlarmSoundPickerHelper.buildRingtonePickerIntent(
                                            context = context,
                                            currentUriString = prefs.defaultAlarmSoundUri,
                                        ),
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, colors.paperLine),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MusicNote,
                                contentDescription = null,
                                tint = colors.sakuraDeep,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(id = R.string.task_editor_pick_ringtone),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                if (isDefaultAlarmPreviewPlaying) {
                                    alarmPreviewPlayer.stop()
                                    isDefaultAlarmPreviewPlaying = false
                                }
                                runCatching {
                                    defaultDeviceAudioLauncher.launch(
                                        AlarmSoundPickerHelper.buildSafAudioPickerIntent(),
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, colors.paperLine),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LibraryMusic,
                                contentDescription = null,
                                tint = colors.sakuraDeep,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(id = R.string.task_editor_pick_song),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                HorizontalDivider(color = colors.paperLine)

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = colors.paperElevated,
                    border = BorderStroke(1.dp, colors.paperLine),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = oemGuidance,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                        OutlinedButton(
                            onClick = {
                                AlarmPermissionHelper.openAppDetailsSettings(context)
                            },
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, colors.sakuraPink),
                        ) {
                            Text(
                                text = stringResource(id = R.string.settings_open_app_info),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.sakuraDeep,
                            )
                        }
                    }
                }
            }

            SettingsSectionCard(title = stringResource(id = R.string.settings_privacy_backup_section)) {
                ToggleSettingRow(
                    title = stringResource(id = R.string.settings_app_lock_title),
                    description = stringResource(
                        id = if (deviceSecure) {
                            R.string.settings_app_lock_desc
                        } else {
                            R.string.settings_app_lock_unavailable
                        },
                    ),
                    checked = prefs.appLockEnabled && deviceSecure,
                    enabled = deviceSecure,
                    onCheckedChange = { enabled ->
                        if (!deviceSecure) return@ToggleSettingRow
                        if (enabled) {
                            appLockAuthSignal?.cancel()
                            appLockAuthSignal = AppLockHelper.authenticate(
                                context = context,
                                onSuccess = {
                                    appLockAuthSignal = null
                                    onAppLockSessionUnlocked()
                                    viewModel.onAppLockChange(true)
                                },
                                onFailure = {
                                    appLockAuthSignal = null
                                },
                                onLegacyCredentialRequired = { intent ->
                                    runCatching { legacyAppLockLauncher.launch(intent) }
                                },
                            )
                        } else {
                            viewModel.onAppLockChange(false)
                        }
                    },
                )

                HorizontalDivider(color = colors.paperLine)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(id = R.string.settings_backup_title),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.inkPrimary,
                    )
                    Text(
                        text = stringResource(id = R.string.settings_backup_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                    )
                    val lastBackupText = prefs.lastBackupAtMillis?.let { millis ->
                        val formatted = MeworiDateFormatter.formatDateTime(
                            instant = Instant.ofEpochMilli(millis),
                            zoneId = ZoneId.systemDefault(),
                            calendarSystem = prefs.calendarSystem,
                            locale = currentLocale,
                            use24Hour = prefs.use24HourTime,
                        )
                        stringResource(id = R.string.settings_backup_last_date, formatted)
                    } ?: stringResource(id = R.string.settings_backup_never)
                    Text(
                        text = lastBackupText,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (prefs.lastBackupAtMillis != null) colors.sakuraDeep else colors.inkSecondary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                showExportPasswordDialog = true
                            },
                            enabled = !isBackupLocked,
                            shape = MaterialTheme.shapes.small,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.sakuraDeep,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        ) {
                            Text(
                                text = stringResource(id = R.string.settings_backup_export),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                AutoBackupSyncManager.beginManualBackupPicker()
                                runCatching {
                                    importBackupLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                                }.onFailure {
                                    AutoBackupSyncManager.endManualBackupPicker()
                                }
                            },
                            enabled = !isBackupLocked,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, colors.sakuraPink),
                        ) {
                            Text(
                                text = stringResource(id = R.string.settings_backup_import),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.sakuraDeep,
                            )
                        }
                    }

                    if (isBackupLocked) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.extraSmall),
                            color = colors.sakuraDeep,
                            trackColor = colors.sakuraSoft,
                        )
                    }

                    val statusText = when (backupStatus) {
                        BackupUiStatus.IDLE -> null
                        BackupUiStatus.BUSY -> stringResource(id = R.string.settings_backup_busy)
                        BackupUiStatus.EXPORT_SUCCESS -> stringResource(id = R.string.settings_backup_export_ok)
                        BackupUiStatus.IMPORT_SUCCESS -> stringResource(id = R.string.settings_backup_import_ok)
                        BackupUiStatus.TOO_LARGE -> stringResource(id = R.string.settings_backup_too_large)
                        BackupUiStatus.STORAGE_FULL -> stringResource(id = R.string.settings_backup_storage_full)
                        BackupUiStatus.PERMISSION_DENIED -> stringResource(id = R.string.settings_backup_permission_denied)
                        BackupUiStatus.IO_ERROR -> stringResource(id = R.string.settings_backup_io_error)
                        BackupUiStatus.EXPORT_PASSWORD_LOST -> stringResource(id = R.string.settings_backup_password_lost)
                        BackupUiStatus.FAILED -> stringResource(id = R.string.settings_backup_failed)
                    }
                    val isBackupErrorStatus = backupStatus == BackupUiStatus.FAILED ||
                        backupStatus == BackupUiStatus.TOO_LARGE ||
                        backupStatus == BackupUiStatus.STORAGE_FULL ||
                        backupStatus == BackupUiStatus.PERMISSION_DENIED ||
                        backupStatus == BackupUiStatus.IO_ERROR ||
                        backupStatus == BackupUiStatus.EXPORT_PASSWORD_LOST
                    if (statusText != null) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isBackupErrorStatus) {
                                colors.alarmCoral
                            } else {
                                colors.sakuraDeep
                            },
                        )
                    }
                }

                HorizontalDivider(color = colors.paperLine)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToggleSettingRow(
                        title = stringResource(id = R.string.settings_auto_backup_title),
                        description = stringResource(id = R.string.settings_auto_backup_desc),
                        checked = prefs.autoBackupEnabled && prefs.autoBackupFolderUri != null,
                        enabled = !isBackupLocked,
                        onCheckedChange = { enabled ->
                            if (enabled && prefs.autoBackupFolderUri == null) {
                                runCatching { autoBackupFolderLauncher.launch(null) }
                            } else {
                                viewModel.onAutoBackupEnabledChange(enabled)
                            }
                        },
                    )
                    val connectedFolderName = remember(prefs.autoBackupFolderUri) {
                        AutoBackupSyncManager.resolveFolderDisplayName(prefs.autoBackupFolderUri)
                    }
                    Text(
                        text = if (prefs.autoBackupFolderUri != null) {
                            stringResource(id = R.string.settings_auto_backup_folder_selected, connectedFolderName)
                        } else {
                            stringResource(id = R.string.settings_auto_backup_folder_none)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (prefs.autoBackupFolderUri != null) colors.sakuraDeep else colors.inkSecondary,
                    )
                    Text(
                        text = stringResource(
                            id = if (autoBackupPasswordSet) {
                                R.string.settings_auto_backup_encrypted_status
                            } else {
                                R.string.settings_auto_backup_unencrypted_warning
                            },
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = when {
                            autoBackupPasswordSet -> colors.sakuraDeep
                            prefs.autoBackupFolderUri != null -> colors.alarmCoral
                            else -> colors.inkSecondary
                        },
                    )
                    val lastAutoBackupError = prefs.autoBackupLastError
                    if (prefs.autoBackupEnabled && prefs.autoBackupFolderUri != null && lastAutoBackupError != null) {
                        val errorHeader = prefs.autoBackupLastErrorAtMillis?.let { millis ->
                            val formatted = MeworiDateFormatter.formatDateTime(
                                instant = Instant.ofEpochMilli(millis),
                                zoneId = ZoneId.systemDefault(),
                                calendarSystem = prefs.calendarSystem,
                                locale = currentLocale,
                                use24Hour = prefs.use24HourTime,
                            )
                            stringResource(id = R.string.settings_auto_backup_last_error_dated, formatted)
                        } ?: stringResource(id = R.string.settings_auto_backup_last_error_title)
                        val errorReason = stringResource(
                            id = when (lastAutoBackupError) {
                                BackupExportError.TOO_LARGE -> R.string.settings_backup_too_large
                                BackupExportError.INSUFFICIENT_STORAGE -> R.string.settings_backup_storage_full
                                BackupExportError.PERMISSION_DENIED -> R.string.settings_backup_permission_denied
                                BackupExportError.IO_ERROR -> R.string.settings_backup_io_error
                                BackupExportError.FAILED,
                                BackupExportError.NONE,
                                -> R.string.settings_backup_failed
                            },
                        )
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = colors.alarmCoral.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, colors.alarmCoral.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = errorHeader,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.alarmCoral,
                                    )
                                    Text(
                                        text = errorReason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkPrimary,
                                    )
                                }
                                TextButton(
                                    onClick = viewModel::onDismissAutoBackupError,
                                    enabled = !isBackupLocked,
                                ) {
                                    Text(
                                        text = stringResource(id = R.string.action_close),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.alarmCoral,
                                    )
                                }
                            }
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { runCatching { autoBackupFolderLauncher.launch(null) } },
                            enabled = !isBackupLocked,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, colors.sakuraPink),
                        ) {
                            Text(
                                text = stringResource(
                                    id = if (prefs.autoBackupFolderUri != null) {
                                        R.string.settings_auto_backup_change_folder
                                    } else {
                                        R.string.settings_auto_backup_pick_folder
                                    },
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.sakuraDeep,
                            )
                        }
                        if (prefs.autoBackupFolderUri != null) {
                            OutlinedButton(
                                onClick = { showAutoBackupPasswordDialog = true },
                                enabled = !isBackupLocked,
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(
                                    1.dp,
                                    if (autoBackupPasswordSet) colors.paperLine else colors.sakuraPink,
                                ),
                            ) {
                                Text(
                                    text = stringResource(
                                        id = if (autoBackupPasswordSet) {
                                            R.string.settings_auto_backup_change_password
                                        } else {
                                            R.string.settings_auto_backup_set_password
                                        },
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (autoBackupPasswordSet) colors.inkPrimary else colors.sakuraDeep,
                                )
                            }
                            OutlinedButton(
                                onClick = viewModel::onAutoBackupExportNow,
                                enabled = !isBackupLocked,
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, colors.paperLine),
                            ) {
                                Text(
                                    text = stringResource(id = R.string.settings_auto_backup_sync_now),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.inkPrimary,
                                )
                            }
                            OutlinedButton(
                                onClick = viewModel::onAutoBackupImportFromFolder,
                                enabled = !isBackupLocked,
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, colors.paperLine),
                            ) {
                                Text(
                                    text = stringResource(id = R.string.settings_auto_backup_check_now),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.inkPrimary,
                                )
                            }
                            TextButton(
                                onClick = viewModel::onClearAutoBackupFolder,
                                enabled = !isBackupLocked,
                            ) {
                                Text(
                                    text = stringResource(id = R.string.settings_auto_backup_clear_folder),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.alarmCoral,
                                )
                            }
                        }
                    }
                }
            }

            SettingsSectionCard(title = stringResource(id = R.string.settings_storage_section)) {
                StorageUsageRow(
                    label = stringResource(id = R.string.settings_storage_total),
                    sizeText = Formatter.formatShortFileSize(context, storageSummary.totalMediaBytes),
                    emphasize = true,
                )
                StorageUsageRow(
                    label = stringResource(id = R.string.settings_storage_photos_videos),
                    sizeText = Formatter.formatShortFileSize(context, storageSummary.photosAndVideosBytes),
                )
                StorageUsageRow(
                    label = stringResource(id = R.string.settings_storage_voice),
                    sizeText = Formatter.formatShortFileSize(context, storageSummary.voiceNotesBytes),
                )
                StorageUsageRow(
                    label = stringResource(id = R.string.settings_storage_alarm_sounds),
                    sizeText = Formatter.formatShortFileSize(context, storageSummary.alarmSoundsBytes),
                )

                HorizontalDivider(color = colors.paperLine)

                StorageUsageRow(
                    label = stringResource(id = R.string.settings_storage_temp_cache),
                    sizeText = Formatter.formatShortFileSize(context, storageSummary.tempCacheBytes),
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = { viewModel.onClearTemporaryCache() },
                        enabled = !isBackupLocked,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, colors.sakuraPink),
                    ) {
                        Text(
                            text = stringResource(id = R.string.settings_storage_clear_cache),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.sakuraDeep,
                        )
                    }
                    val clearStatusText = when (cacheClearStatus) {
                        CacheClearStatus.IDLE -> null
                        CacheClearStatus.CLEARED -> stringResource(id = R.string.settings_storage_cache_cleared)
                        CacheClearStatus.ALREADY_EMPTY -> stringResource(id = R.string.settings_storage_cache_empty)
                    }
                    if (clearStatusText != null) {
                        Text(
                            text = clearStatusText,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.sakuraDeep,
                        )
                    }
                }
            }

            SettingsSectionCard(title = stringResource(id = R.string.settings_about_section)) {
                Text(
                    text = stringResource(
                        id = R.string.settings_version_label,
                        BuildConfig.VERSION_NAME,
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.inkPrimary,
                )
                Text(
                    text = stringResource(id = R.string.settings_offline_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (!isAppLocked && showPeriodDatePicker) {
        val todayEpoch = LocalDate.now().toEpochDay()
        val initialEpoch = (prefs.lastPeriodStartEpochDay ?: todayEpoch).coerceAtMost(todayEpoch)
        MeworiDatePickerDialog(
            initialEpochDay = initialEpoch,
            maxEpochDay = todayEpoch,
            weekStartsOnMonday = prefs.weekStartsOnMonday,
            onConfirm = { picked ->
                viewModel.onLastPeriodStartChange(picked.coerceAtMost(todayEpoch))
                showPeriodDatePicker = false
            },
            onDismiss = { showPeriodDatePicker = false },
        )
    }


    if (!isAppLocked && pickingColorTarget == "cycle") {
        ColorSpectrumDialog(
            title = stringResource(id = R.string.settings_cycle_color_title),
            initialColorArgb = prefs.cycleColorArgb,
            onColorSelected = { argb ->
                viewModel.onCycleColorChange(argb)
                pickingColorTarget = null
            },
            onDismiss = { pickingColorTarget = null },
        )
    } else if (!isAppLocked && pickingColorTarget == "fertile") {
        ColorSpectrumDialog(
            title = stringResource(id = R.string.settings_fertile_color_title),
            initialColorArgb = prefs.fertileColorArgb,
            onColorSelected = { argb ->
                viewModel.onFertileColorChange(argb)
                pickingColorTarget = null
            },
            onDismiss = { pickingColorTarget = null },
        )
    }

    if (!isAppLocked && showAutoBackupPasswordDialog) {
        var password by rememberSaveable { mutableStateOf("") }
        var confirmPassword by rememberSaveable { mutableStateOf("") }
        var mismatchError by rememberSaveable { mutableStateOf(false) }
        var tooShortError by rememberSaveable { mutableStateOf(false) }
        var showPassword by rememberSaveable { mutableStateOf(false) }
        var showConfirmPassword by rememberSaveable { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAutoBackupPasswordDialog = false },
            containerColor = colors.paperSurface,
            shape = MaterialTheme.shapes.large,
            title = {
                Text(
                    text = stringResource(id = R.string.settings_auto_backup_password_dialog_title),
                    color = colors.inkPrimary,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(id = R.string.settings_auto_backup_password_dialog_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            mismatchError = false
                            tooShortError = false
                        },
                        label = { Text(text = stringResource(id = R.string.settings_backup_password_label)) },
                        singleLine = true,
                        isError = tooShortError,
                        supportingText = if (tooShortError) {
                            { Text(text = stringResource(id = R.string.settings_backup_password_too_short)) }
                        } else {
                            null
                        },
                        visualTransformation = if (showPassword) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) {
                                        Icons.Outlined.VisibilityOff
                                    } else {
                                        Icons.Outlined.Visibility
                                    },
                                    contentDescription = stringResource(id = R.string.settings_backup_password_label),
                                    tint = colors.inkSecondary,
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.sakuraDeep,
                            unfocusedBorderColor = colors.paperLine,
                            errorBorderColor = colors.alarmCoral,
                        ),
                    )
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            mismatchError = false
                        },
                        label = {
                            Text(text = stringResource(id = R.string.settings_backup_password_confirm_label))
                        },
                        singleLine = true,
                        isError = mismatchError,
                        supportingText = if (mismatchError) {
                            { Text(text = stringResource(id = R.string.settings_backup_password_mismatch)) }
                        } else {
                            null
                        },
                        visualTransformation = if (showConfirmPassword) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = { showConfirmPassword = !showConfirmPassword }) {
                                Icon(
                                    imageVector = if (showConfirmPassword) {
                                        Icons.Outlined.VisibilityOff
                                    } else {
                                        Icons.Outlined.Visibility
                                    },
                                    contentDescription = stringResource(
                                        id = R.string.settings_backup_password_confirm_label,
                                    ),
                                    tint = colors.inkSecondary,
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.sakuraDeep,
                            unfocusedBorderColor = colors.paperLine,
                            errorBorderColor = colors.alarmCoral,
                        ),
                    )
                    if (autoBackupPasswordSet) {
                        TextButton(
                            onClick = {
                                viewModel.onClearAutoBackupPassword()
                                showAutoBackupPasswordDialog = false
                            },
                        ) {
                            Text(
                                text = stringResource(id = R.string.settings_auto_backup_password_remove),
                                color = colors.alarmCoral,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (!com.mewori.app.core.util.BackupManager.isValidBackupPassword(password)) {
                            tooShortError = true
                            return@Button
                        }
                        if (password != confirmPassword) {
                            mismatchError = true
                            return@Button
                        }
                        if (viewModel.onSetAutoBackupPassword(password)) {
                            showAutoBackupPasswordDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.sakuraDeep,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text(text = stringResource(id = R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAutoBackupPasswordDialog = false }) {
                    Text(
                        text = stringResource(id = R.string.action_cancel),
                        color = colors.inkSecondary,
                    )
                }
            },
        )
    }

    if (!isAppLocked && showExportPasswordDialog) {
        var password by rememberSaveable { mutableStateOf("") }
        var confirmPassword by rememberSaveable { mutableStateOf("") }
        var mismatchError by rememberSaveable { mutableStateOf(false) }
        var tooShortError by rememberSaveable { mutableStateOf(false) }
        var showPassword by rememberSaveable { mutableStateOf(false) }
        var showConfirmPassword by rememberSaveable { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showExportPasswordDialog = false },
            containerColor = colors.paperSurface,
            shape = MaterialTheme.shapes.large,
            title = {
                Text(
                    text = stringResource(id = R.string.settings_backup_password_export_title),
                    color = colors.inkPrimary,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(id = R.string.settings_backup_password_export_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            mismatchError = false
                            tooShortError = false
                        },
                        label = { Text(text = stringResource(id = R.string.settings_backup_password_label)) },
                        singleLine = true,
                        isError = tooShortError,
                        supportingText = if (tooShortError) {
                            { Text(text = stringResource(id = R.string.settings_backup_password_too_short)) }
                        } else {
                            null
                        },
                        visualTransformation = if (showPassword) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) {
                                        Icons.Outlined.VisibilityOff
                                    } else {
                                        Icons.Outlined.Visibility
                                    },
                                    contentDescription = stringResource(id = R.string.settings_backup_password_label),
                                    tint = colors.inkSecondary,
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.sakuraDeep,
                            unfocusedBorderColor = colors.paperLine,
                            errorBorderColor = colors.alarmCoral,
                        ),
                    )
                    if (password.isNotEmpty()) {
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = {
                                confirmPassword = it
                                mismatchError = false
                            },
                            label = {
                                Text(text = stringResource(id = R.string.settings_backup_password_confirm_label))
                            },
                            singleLine = true,
                            isError = mismatchError,
                            supportingText = if (mismatchError) {
                                { Text(text = stringResource(id = R.string.settings_backup_password_mismatch)) }
                            } else {
                                null
                            },
                            visualTransformation = if (showConfirmPassword) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            trailingIcon = {
                                IconButton(onClick = { showConfirmPassword = !showConfirmPassword }) {
                                    Icon(
                                        imageVector = if (showConfirmPassword) {
                                            Icons.Outlined.VisibilityOff
                                        } else {
                                            Icons.Outlined.Visibility
                                        },
                                        contentDescription = stringResource(id = R.string.settings_backup_password_confirm_label),
                                        tint = colors.inkSecondary,
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.sakuraDeep,
                                unfocusedBorderColor = colors.paperLine,
                                errorBorderColor = colors.alarmCoral,
                            ),
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (password.isNotEmpty() && !com.mewori.app.core.util.BackupManager.isValidBackupPassword(password)) {
                            tooShortError = true
                            return@Button
                        }
                        if (password.isNotEmpty() && password != confirmPassword) {
                            mismatchError = true
                            return@Button
                        }
                        val sanitizedPassword = password.takeIf { it.isNotEmpty() }
                        viewModel.prepareBackupExport(sanitizedPassword)
                        pendingExportRequiresEncryption = sanitizedPassword != null
                        showExportPasswordDialog = false
                        val fileName = "mewori_backup_${LocalDate.now()}.${com.mewori.app.core.util.BackupManager.BACKUP_EXTENSION}"
                        AutoBackupSyncManager.beginManualBackupPicker()
                        runCatching {
                            exportBackupLauncher.launch(fileName)
                        }.onFailure {
                            AutoBackupSyncManager.endManualBackupPicker()
                            pendingExportRequiresEncryption = false
                            viewModel.clearPendingExportPassword()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.sakuraDeep,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text(text = stringResource(id = R.string.settings_backup_continue))
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportPasswordDialog = false }) {
                    Text(
                        text = stringResource(id = R.string.action_cancel),
                        color = colors.inkSecondary,
                    )
                }
            },
        )
    }

    if (!isAppLocked) {
        pendingEncryptedImportUri?.let {
            var unlockPassword by remember(it) { mutableStateOf("") }
            var showUnlockPassword by remember(it) { mutableStateOf(false) }

            AlertDialog(
                onDismissRequest = {
                    if (backupStatus != BackupUiStatus.BUSY) {
                        viewModel.onDismissEncryptedImport()
                    }
                },
                containerColor = colors.paperSurface,
                shape = MaterialTheme.shapes.large,
                title = {
                    Text(
                        text = stringResource(id = R.string.settings_backup_password_import_title),
                        color = colors.inkPrimary,
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(id = R.string.settings_backup_password_import_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                        OutlinedTextField(
                            value = unlockPassword,
                            onValueChange = {
                                unlockPassword = it
                                if (importPasswordError) {
                                    viewModel.onClearImportPasswordError()
                                }
                            },
                            label = { Text(text = stringResource(id = R.string.settings_backup_password_label)) },
                            singleLine = true,
                            isError = importPasswordError,
                            supportingText = if (importPasswordError) {
                                { Text(text = stringResource(id = R.string.settings_backup_wrong_password)) }
                            } else {
                                null
                            },
                            visualTransformation = if (showUnlockPassword) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            trailingIcon = {
                                IconButton(onClick = { showUnlockPassword = !showUnlockPassword }) {
                                    Icon(
                                        imageVector = if (showUnlockPassword) {
                                            Icons.Outlined.VisibilityOff
                                        } else {
                                            Icons.Outlined.Visibility
                                        },
                                        contentDescription = stringResource(id = R.string.settings_backup_password_label),
                                        tint = colors.inkSecondary,
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.sakuraDeep,
                                unfocusedBorderColor = colors.paperLine,
                                errorBorderColor = colors.alarmCoral,
                            ),
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { viewModel.onConfirmEncryptedImport(unlockPassword) },
                        enabled = unlockPassword.isNotEmpty() && backupStatus != BackupUiStatus.BUSY,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.sakuraDeep,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Text(text = stringResource(id = R.string.settings_backup_unlock))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = viewModel::onDismissEncryptedImport,
                        enabled = backupStatus != BackupUiStatus.BUSY,
                    ) {
                        Text(
                            text = stringResource(id = R.string.action_cancel),
                            color = colors.inkSecondary,
                        )
                    }
                },
            )
        }

        if (showLanguagePicker) {
            val selectedLanguage = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                systemEffectiveLanguage
            } else {
                prefs.appLanguage
            }
            LanguagePickerBottomSheet(
                selectedLanguage = selectedLanguage,
                currentLocale = currentLocale,
                onSelectLanguage = { language ->
                    showLanguagePicker = false
                    systemEffectiveLanguage = language
                    AppLocaleManager.applyLanguage(context, language.tag)
                    viewModel.onAppLanguageChange(language)
                },
                onDismiss = { showLanguagePicker = false },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguagePickerBottomSheet(
    selectedLanguage: AppLanguage,
    currentLocale: Locale,
    onSelectLanguage: (AppLanguage) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MeworiThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val languages = remember { AppLanguage.selectableLanguages }
    val systemLanguageCaption = remember(currentLocale) {
        AppLocaleManager.systemLocale()
            .getDisplayName(currentLocale)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(currentLocale) else it.toString() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = colors.paperSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.settings_language_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.inkPrimary,
                )
                Text(
                    text = stringResource(id = R.string.settings_language_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                )
            }

            HorizontalDivider(color = colors.paperLine.copy(alpha = 0.6f))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                contentPadding = PaddingValues(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(
                    items = languages,
                    key = { it.name },
                ) { language ->
                    val isSelected = language == selectedLanguage
                    val primaryLabel = language.nativeLabel
                        ?: stringResource(id = R.string.settings_language_system)
                    val secondaryLabel = remember(language, currentLocale, primaryLabel, systemLanguageCaption) {
                        if (language == AppLanguage.SYSTEM) {
                            systemLanguageCaption.takeIf { it.isNotBlank() && !it.equals(primaryLabel, ignoreCase = true) }
                        } else {
                            val tag = language.tag ?: return@remember null
                            val localizedName = Locale.forLanguageTag(tag)
                                .getDisplayName(currentLocale)
                                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(currentLocale) else it.toString() }
                            localizedName.takeIf { it.isNotBlank() && !it.equals(primaryLabel, ignoreCase = true) }
                        }
                    }

                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = if (isSelected) colors.sakuraSoft else colors.paperElevated,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) colors.sakuraDeep else colors.paperLine,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(MaterialTheme.shapes.small)
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = { onSelectLanguage(language) },
                            ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = primaryLabel,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = colors.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (secondaryLabel != null) {
                                    Text(
                                        text = secondaryLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = colors.inkPrimary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val colors = MeworiThemeTokens.colors
    Surface(
        shape = MaterialTheme.shapes.large,
        color = colors.paperSurface,
        border = BorderStroke(1.dp, colors.paperLine),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.inkPrimary,
                modifier = Modifier.semantics { heading() },
            )
            content()
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val colors = MeworiThemeTokens.colors
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(MaterialTheme.shapes.small)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = { newValue ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(newValue)
                },
            )
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) colors.inkPrimary else colors.inkPrimary.copy(alpha = 0.5f),
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = if (enabled) colors.inkSecondary else colors.inkSecondary.copy(alpha = 0.5f),
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = colors.sakuraDeep,
                uncheckedThumbColor = colors.inkSecondary,
                uncheckedTrackColor = colors.paperElevated,
                uncheckedBorderColor = colors.paperLine,
            ),
        )
    }
}

@Composable
private fun StatusSettingRow(
    title: String,
    isOk: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    val colors = MeworiThemeTokens.colors

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.inkPrimary,
            )
            Text(
                text = stringResource(
                    id = if (isOk) R.string.settings_status_active else R.string.settings_status_needed,
                ),
                style = MaterialTheme.typography.labelSmall,
                color = if (isOk) colors.inkSecondary else colors.inkPrimary,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(if (isOk) colors.softMint else colors.alarmCoral.copy(alpha = 0.18f))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }

        if (!isOk) {
            Button(
                onClick = onAction,
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.sakuraDeep,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Text(text = actionLabel, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun StorageUsageRow(
    label: String,
    sizeText: String,
    emphasize: Boolean = false,
) {
    val colors = MeworiThemeTokens.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = if (emphasize) {
                MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
            } else {
                MaterialTheme.typography.bodyMedium
            },
            color = if (emphasize) colors.inkPrimary else colors.inkSecondary,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        )
        Text(
            text = sizeText,
            style = if (emphasize) {
                MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
            } else {
                MaterialTheme.typography.bodyMedium
            },
            color = if (emphasize) colors.sakuraDeep else colors.inkPrimary,
        )
    }
}
