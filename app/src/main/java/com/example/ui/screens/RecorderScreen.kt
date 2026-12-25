package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.FiberManualRecord
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.ScreenShare
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.RecordingsRepository
import com.example.recording.CaptureStatus
import com.example.recording.MediaItem
import com.example.recording.RecorderSettings
import com.example.recording.RecordingSessionState
import com.example.ui.components.BrandLogo
import com.example.ui.components.GetCilpCard
import com.example.ui.components.InfoBanner
import com.example.ui.components.MediaRowCard
import com.example.ui.components.PulsingDot
import com.example.ui.components.formatDuration
import com.example.ui.theme.CrimsonDeep
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CrimsonRoseText
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LiveAmber
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.OutlineStrong
import com.example.ui.theme.SavedEmerald
import com.example.ui.theme.SurfaceControl
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSubtle

@Composable
fun RecorderScreen(
    settings: RecorderSettings,
    sessionState: RecordingSessionState,
    timerMs: Long,
    recentItems: List<MediaItem>,
    recordingsRepo: RecordingsRepository,
    onStartClick: () -> Unit,
    onCancelCountdown: () -> Unit,
    onStopClick: () -> Unit,
    onPauseResumeClick: () -> Unit,
    onScreenshotClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenMedia: (MediaItem) -> Unit,
    onShareMedia: (MediaItem) -> Unit,
    onRequestDeleteMedia: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isActive = sessionState.status == CaptureStatus.RECORDING || sessionState.status == CaptureStatus.PAUSED
    val isCountdown = sessionState.status == CaptureStatus.COUNTDOWN
    val isPaused = sessionState.status == CaptureStatus.PAUSED

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Hero section
            item(key = "hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    BrandLogo(
                        customLogoPath = settings.customLogoPath,
                        size = 76.dp,
                        cornerRadius = 20.dp,
                        showGlow = true,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = buildAnnotatedString {
                            append(stringResource(R.string.hero_title_prefix))
                            withStyle(SpanStyle(color = CrimsonPrimary)) {
                                append(stringResource(R.string.hero_title_accent))
                            }
                        },
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.hero_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 460.dp),
                    )
                }
            }

            // Preview + Controls Card
            item(key = "preview_card") {
                GetCilpCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ScreenShare,
                                contentDescription = null,
                                tint = CrimsonPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.card_preview_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        // Compact settings summary pill
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50.dp))
                                .clickable(onClick = onOpenSettings)
                                .testTag("quick_settings_chip"),
                            shape = RoundedCornerShape(50.dp),
                            color = SurfaceControl.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, OutlineStrong),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = null,
                                    tint = CrimsonRoseText,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "${settings.quality.shortLabel} • ${settings.frameRate.fps}fps",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Screen Preview Stage
                    PreviewStage(
                        sessionState = sessionState,
                        onCancelCountdown = onCancelCountdown,
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Status + Tabular Timer row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val (statusLabel, dotColor, pulse) = when (sessionState.status) {
                            CaptureStatus.RECORDING -> Triple(stringResource(R.string.status_recording), CrimsonPrimary, true)
                            CaptureStatus.PAUSED -> Triple(stringResource(R.string.status_paused), LiveAmber, false)
                            CaptureStatus.COUNTDOWN -> Triple("Starting in ${sessionState.countdownRemaining}s", LiveAmber, true)
                            CaptureStatus.SAVED -> Triple(stringResource(R.string.status_saved), SavedEmerald, false)
                            CaptureStatus.IDLE, CaptureStatus.ERROR -> Triple(stringResource(R.string.status_not_recording), Color(0xFF666670), false)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PulsingDot(color = dotColor, isPulsing = pulse, size = 9.dp)
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = if (isActive) MaterialTheme.colorScheme.onSurface else TextMuted,
                            )
                        }

                        Text(
                            text = formatDuration(timerMs),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                                fontSize = 18.sp,
                            ),
                            color = if (sessionState.status == CaptureStatus.RECORDING) CrimsonRoseText else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("recording_timer_text"),
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 2x2 Action Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PrimaryStartButton(
                            enabled = !isActive && !isCountdown,
                            onClick = onStartClick,
                            modifier = Modifier.weight(1f),
                        )
                        SecondaryActionButton(
                            label = stringResource(R.string.action_stop),
                            icon = Icons.Rounded.Stop,
                            enabled = isActive,
                            onClick = onStopClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stop_recording_button"),
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SecondaryActionButton(
                            label = if (isPaused) stringResource(R.string.action_resume) else stringResource(R.string.action_pause),
                            icon = if (isPaused) Icons.Rounded.PlayArrow else Icons.Outlined.Pause,
                            enabled = isActive,
                            onClick = onPauseResumeClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pause_resume_button"),
                        )
                        SecondaryActionButton(
                            label = stringResource(R.string.action_screenshot),
                            icon = Icons.Outlined.PhotoCamera,
                            enabled = isActive && !sessionState.isCapturingScreenshot,
                            onClick = onScreenshotClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("screenshot_button"),
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    InfoBanner(text = stringResource(R.string.native_mode_info))
                }
            }

            // Quick status readout chips row
            item(key = "quick_specs") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SpecTile(
                        icon = Icons.Outlined.FiberManualRecord,
                        label = stringResource(R.string.label_quality),
                        value = settings.quality.shortLabel,
                        onClick = onOpenSettings,
                        modifier = Modifier.weight(1f),
                    )
                    SpecTile(
                        icon = Icons.Outlined.Speed,
                        label = stringResource(R.string.label_frame_rate),
                        value = "${settings.frameRate.fps} fps",
                        onClick = onOpenSettings,
                        modifier = Modifier.weight(1f),
                    )
                    SpecTile(
                        icon = if (settings.audioSource.useMic) Icons.Outlined.Mic else Icons.Outlined.MicOff,
                        label = stringResource(R.string.label_audio),
                        value = if (settings.audioSource.useMic) "Mic" else "Muted",
                        onClick = onOpenSettings,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Recent Recordings preview section
            item(key = "recent_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.card_library_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (recentItems.isNotEmpty()) {
                        TextButton(
                            onClick = onOpenLibrary,
                            modifier = Modifier.testTag("view_all_recordings_button"),
                        ) {
                            Text(
                                text = "View all",
                                color = CrimsonRoseText,
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = CrimsonRoseText,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            if (recentItems.isEmpty()) {
                item(key = "recent_empty") {
                    GetCilpCard {
                        Text(
                            text = stringResource(R.string.library_empty_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                        )
                    }
                }
            } else {
                items(items = recentItems.take(3), key = { "${it.isVideo}_${it.id}" }) { item ->
                    MediaRowCard(
                        item = item,
                        recordingsRepo = recordingsRepo,
                        onOpen = { onOpenMedia(item) },
                        onShare = { onShareMedia(item) },
                        onDelete = { onRequestDeleteMedia(item) },
                    )
                }
            }

            item(key = "footer") {
                Text(
                    text = stringResource(R.string.footer_text),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSubtle,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun PreviewStage(
    sessionState: RecordingSessionState,
    onCancelCountdown: () -> Unit,
) {
    val stageShape = RoundedCornerShape(14.dp)
    val isRecording = sessionState.status == CaptureStatus.RECORDING
    val borderColor = when (sessionState.status) {
        CaptureStatus.RECORDING -> CrimsonPrimary.copy(alpha = 0.7f)
        CaptureStatus.PAUSED -> LiveAmber.copy(alpha = 0.5f)
        else -> OutlineStrong
    }

    val pulseAlpha = if (isRecording) {
        val transition = rememberInfiniteTransition(label = "stage_glow")
        val a by transition.animateFloat(
            initialValue = 0.14f,
            targetValue = 0.34f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "glow_alpha",
        )
        a
    } else {
        0f
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(stageShape)
            .background(ObsidianDeep)
            .border(1.dp, borderColor, stageShape),
        contentAlignment = Alignment.Center,
    ) {
        if (isRecording) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(CrimsonPrimary.copy(alpha = pulseAlpha), Color.Transparent),
                        ),
                    ),
            )
        }

        AnimatedContent(
            targetState = sessionState.status,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
            label = "preview_stage_content",
        ) { status ->
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                when (status) {
                    CaptureStatus.COUNTDOWN -> {
                        Text(
                            text = "${sessionState.countdownRemaining}",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 52.sp,
                            ),
                            color = CrimsonPrimary,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(onClick = onCancelCountdown) {
                            Text(text = "Cancel", color = TextMuted)
                        }
                    }
                    CaptureStatus.RECORDING -> {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(CrimsonPrimary.copy(alpha = 0.18f))
                                .border(1.5.dp, CrimsonPrimary, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FiberManualRecord,
                                contentDescription = null,
                                tint = CrimsonPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.card_preview_active_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.card_preview_active_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            textAlign = TextAlign.Center,
                        )
                    }
                    CaptureStatus.PAUSED -> {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(LiveAmber.copy(alpha = 0.16f))
                                .border(1.5.dp, LiveAmber, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Pause,
                                contentDescription = null,
                                tint = LiveAmber,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.card_preview_paused_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.card_preview_paused_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            textAlign = TextAlign.Center,
                        )
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceControl.copy(alpha = 0.55f))
                                .border(1.dp, OutlineStrong, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ScreenShare,
                                contentDescription = null,
                                tint = CrimsonRoseText,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.card_preview_empty_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.card_preview_empty_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrimaryStartButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .height(50.dp)
            .alpha(if (enabled) 1f else 0.35f)
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(CrimsonPrimary, CrimsonDeep)))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("start_recording_button"),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.FiberManualRecord,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(R.string.btn_start_recording),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SecondaryActionButton(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = SurfaceControl,
            contentColor = Color.White,
            disabledContainerColor = SurfaceControl.copy(alpha = 0.45f),
            disabledContentColor = Color.White.copy(alpha = 0.35f),
        ),
        contentPadding = PaddingValues(horizontal = 10.dp),
        modifier = modifier.height(50.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
        )
    }
}

@Composable
private fun SpecTile(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = CrimsonRoseText,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 1,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}
