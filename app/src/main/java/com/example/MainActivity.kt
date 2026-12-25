package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.FiberManualRecord
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.recording.MediaItem
import com.example.recording.ScreenRecordService
import com.example.ui.AppTab
import com.example.ui.MainViewModel
import com.example.ui.components.BrandLogo
import com.example.ui.components.StatusBadgePill
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.RecorderScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CardBottom
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.CrimsonPillBg
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CrimsonRoseText
import com.example.ui.theme.CrimsonSubtleText
import com.example.ui.theme.GetCilpTheme
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TextMuted

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(CardBottom.toArgb()),
        )

        setContent {
            GetCilpTheme {
                GetCilpApp(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshLibrary()
    }
}

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val appDestinations = listOf(
    NavDestination(
        tab = AppTab.RECORDER,
        labelRes = R.string.tab_recorder,
        selectedIcon = Icons.Filled.FiberManualRecord,
        unselectedIcon = Icons.Outlined.FiberManualRecord,
        testTag = "nav_recorder",
    ),
    NavDestination(
        tab = AppTab.SETTINGS,
        labelRes = R.string.tab_settings,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings",
    ),
    NavDestination(
        tab = AppTab.LIBRARY,
        labelRes = R.string.tab_library,
        selectedIcon = Icons.Filled.VideoLibrary,
        unselectedIcon = Icons.Outlined.VideoLibrary,
        testTag = "nav_library",
    ),
)

@Composable
private fun GetCilpApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sessionState by viewModel.sessionState.collectAsStateWithLifecycle()
    val timerMs by viewModel.displayTimerMs.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val libraryFilter by viewModel.libraryFilter.collectAsStateWithLifecycle()
    val recordings by viewModel.recordings.collectAsStateWithLifecycle()
    val isLoadingLibrary by viewModel.isLoadingLibrary.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var pendingDeleteItem by remember { mutableStateOf<MediaItem?>(null) }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back from secondary tabs returns to Recorder home
    BackHandler(enabled = currentTab != AppTab.RECORDER) {
        viewModel.selectTab(AppTab.RECORDER)
    }

    val mediaProjectionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val capturedData = result.data!!
            viewModel.runCountdownThen {
                val startIntent = Intent(context, ScreenRecordService::class.java).apply {
                    action = ScreenRecordService.ACTION_START
                    putExtra(ScreenRecordService.EXTRA_RESULT_CODE, result.resultCode)
                    putExtra(ScreenRecordService.EXTRA_RESULT_DATA, capturedData)
                    putExtra(ScreenRecordService.EXTRA_QUALITY, settings.quality.name)
                    putExtra(ScreenRecordService.EXTRA_FPS, settings.frameRate.fps)
                    putExtra(ScreenRecordService.EXTRA_USE_MIC, settings.audioSource.useMic)
                }
                ContextCompat.startForegroundService(context, startIntent)
            }
        } else {
            viewModel.showMessage(context.getString(R.string.msg_capture_denied))
        }
    }

    val launchProjectionPrompt = {
        val manager = context.getSystemService(MediaProjectionManager::class.java)
        mediaProjectionLauncher.launch(manager.createScreenCaptureIntent())
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { _ ->
        launchProjectionPrompt()
    }

    val pickLogoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.saveCustomLogo(uri)
        }
    }

    val onStartRecordingClick: () -> Unit = {
        val missingPermissions = buildList {
            if (settings.audioSource.useMic &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.RECORD_AUDIO)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }

        if (missingPermissions.isNotEmpty()) {
            permissionsLauncher.launch(missingPermissions.toTypedArray())
        } else {
            launchProjectionPrompt()
        }
    }

    val onStopClick: () -> Unit = {
        val intent = Intent(context, ScreenRecordService::class.java).apply {
            action = ScreenRecordService.ACTION_STOP
        }
        context.startService(intent)
    }

    val onPauseResumeClick: () -> Unit = {
        val intent = Intent(context, ScreenRecordService::class.java).apply {
            action = ScreenRecordService.ACTION_PAUSE_RESUME
        }
        context.startService(intent)
    }

    val onScreenshotClick: () -> Unit = {
        val intent = Intent(context, ScreenRecordService::class.java).apply {
            action = ScreenRecordService.ACTION_SCREENSHOT
        }
        context.startService(intent)
    }

    val onOpenMedia: (MediaItem) -> Unit = { item ->
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(item.uri, item.mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(Intent.createChooser(viewIntent, item.displayName)) }
            .onFailure { viewModel.showMessage("No app found to open this file.") }
    }

    val onShareMedia: (MediaItem) -> Unit = { item ->
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = item.mimeType
            putExtra(Intent.EXTRA_STREAM, item.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(Intent.createChooser(shareIntent, "Share ${item.displayName}")) }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(CrimsonGlow.copy(alpha = 0.85f), Color.Transparent),
                        center = Offset(size.width * 0.5f, 0f),
                        radius = size.maxDimension * 0.48f,
                    ),
                )
            },
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        BrandLogo(
                            customLogoPath = settings.customLogoPath,
                            size = 42.dp,
                            cornerRadius = 12.dp,
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.brand_name),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = stringResource(R.string.brand_tagline),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = CrimsonSubtleText,
                            )
                        }
                    }

                    StatusBadgePill(status = sessionState.status)
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        modifier = Modifier.navigationBarsPadding(),
                        containerColor = CardBottom.copy(alpha = 0.96f),
                        tonalElevation = 0.dp,
                    ) {
                        appDestinations.forEach { dest ->
                            val selected = currentTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CrimsonRoseText,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = CrimsonPillBg,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                ),
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = CardBottom.copy(alpha = 0.9f),
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        appDestinations.forEach { dest ->
                            val selected = currentTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CrimsonRoseText,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = CrimsonPillBg,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                ),
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "tab_content",
                    modifier = Modifier.weight(1f),
                ) { tab ->
                    when (tab) {
                        AppTab.RECORDER -> RecorderScreen(
                            settings = settings,
                            sessionState = sessionState,
                            timerMs = timerMs,
                            recentItems = recordings,
                            recordingsRepo = viewModel.recordingsRepo,
                            onStartClick = onStartRecordingClick,
                            onCancelCountdown = viewModel::cancelCountdown,
                            onStopClick = onStopClick,
                            onPauseResumeClick = onPauseResumeClick,
                            onScreenshotClick = onScreenshotClick,
                            onOpenSettings = { viewModel.selectTab(AppTab.SETTINGS) },
                            onOpenLibrary = { viewModel.selectTab(AppTab.LIBRARY) },
                            onOpenMedia = onOpenMedia,
                            onShareMedia = onShareMedia,
                            onRequestDeleteMedia = { pendingDeleteItem = it },
                        )
                        AppTab.SETTINGS -> SettingsScreen(
                            settings = settings,
                            onQualitySelected = viewModel::setQuality,
                            onFrameRateSelected = viewModel::setFrameRate,
                            onAudioSourceSelected = viewModel::setAudioSource,
                            onCountdownSelected = viewModel::setCountdown,
                            onAutoDeleteToggled = viewModel::setAutoDelete7Days,
                            onCleanNowClick = viewModel::runManualCleanup,
                            onPickLogoClick = {
                                pickLogoLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            onResetLogoClick = viewModel::resetCustomLogo,
                        )
                        AppTab.LIBRARY -> LibraryScreen(
                            recordings = recordings,
                            selectedFilter = libraryFilter,
                            isLoading = isLoadingLibrary,
                            recordingsRepo = viewModel.recordingsRepo,
                            onFilterSelected = viewModel::selectFilter,
                            onRefreshClick = viewModel::refreshLibrary,
                            onOpenMedia = onOpenMedia,
                            onShareMedia = onShareMedia,
                            onRequestDeleteMedia = { pendingDeleteItem = it },
                        )
                    }
                }
            }
        }
    }

    pendingDeleteItem?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteItem = null },
            shape = RoundedCornerShape(21.dp),
            containerColor = CardBottom,
            title = {
                Text(
                    text = stringResource(R.string.dialog_delete_title),
                    style = MaterialTheme.typography.titleMedium,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.dialog_delete_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteItem = null },
                    modifier = Modifier.testTag("dialog_delete_cancel"),
                ) {
                    Text(stringResource(R.string.dialog_cancel), color = TextMuted)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteRecording(target)
                        pendingDeleteItem = null
                    },
                    modifier = Modifier.testTag("dialog_delete_confirm"),
                ) {
                    Text(stringResource(R.string.dialog_delete_confirm), color = CrimsonPrimary)
                }
            },
        )
    }
}
