package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.RecordingsRepository
import com.example.recording.CaptureStatus
import com.example.recording.MediaItem
import com.example.ui.theme.CardBottom
import com.example.ui.theme.CardTop
import com.example.ui.theme.CrimsonCore
import com.example.ui.theme.CrimsonPillBg
import com.example.ui.theme.CrimsonPillBorder
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CrimsonRoseText
import com.example.ui.theme.CrimsonSoftInfoBg
import com.example.ui.theme.CrimsonSoftInfoBorder
import com.example.ui.theme.CrimsonSoftInfoText
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LiveAmber
import com.example.ui.theme.OutlineHairline
import com.example.ui.theme.SavedEmerald
import com.example.ui.theme.TextMuted
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
}

fun formatShortDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val m = totalSec / 60L
    val s = totalSec % 60L
    return if (totalSec >= 3600L) {
        val h = totalSec / 3600L
        String.format(Locale.US, "%d:%02d:%02d", h, (totalSec % 3600L) / 60L, s)
    } else {
        String.format(Locale.US, "%02d:%02d", m, s)
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        else -> String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
    }
}

fun formatRelativeDate(epochSec: Long): String {
    if (epochSec <= 0L) return ""
    val nowSec = System.currentTimeMillis() / 1000L
    val diffSec = (nowSec - epochSec).coerceAtLeast(0L)
    return when {
        diffSec < 60 -> "Just now"
        diffSec < 3600 -> "${diffSec / 60}m ago"
        diffSec < 86400 -> "${diffSec / 3600}h ago"
        diffSec < 86400 * 7 -> "${diffSec / 86400}d ago"
        else -> SimpleDateFormat("MMM d", Locale.US).format(Date(epochSec * 1000L))
    }
}

@Composable
fun BrandLogo(
    customLogoPath: String?,
    size: Dp,
    cornerRadius: Dp,
    showGlow: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val glowMod = if (showGlow) {
        Modifier.shadow(
            elevation = 20.dp,
            shape = RoundedCornerShape(cornerRadius),
            ambientColor = CrimsonCore.copy(alpha = 0.5f),
            spotColor = CrimsonCore.copy(alpha = 0.55f),
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(glowMod)
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color.White),
        contentAlignment = Alignment.Center,
    ) {
        val customFile = customLogoPath?.let(::File)?.takeIf { it.exists() }
        if (customFile != null) {
            AsyncImage(
                model = customFile,
                contentDescription = stringResource(R.string.cd_brand_logo),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.getcilp_logo),
                contentDescription = stringResource(R.string.cd_brand_logo),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun GetCilpCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(21.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(CardTop, CardBottom)))
            .border(1.dp, OutlineHairline, shape)
            .padding(18.dp),
    ) {
        Column(content = content)
    }
}

@Composable
fun PulsingDot(
    color: Color,
    isPulsing: Boolean,
    size: Dp = 8.dp,
    modifier: Modifier = Modifier,
) {
    val alpha = if (isPulsing) {
        val transition = rememberInfiniteTransition(label = "pulse_dot")
        val anim by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "dot_alpha",
        )
        anim
    } else {
        1f
    }

    Box(
        modifier = modifier
            .size(size)
            .alpha(alpha)
            .clip(CircleShape)
            .background(color),
    )
}

@Composable
fun StatusBadgePill(
    status: CaptureStatus,
    modifier: Modifier = Modifier,
) {
    val (label, dotColor, bgColor, borderColor, textColor, pulse) = when (status) {
        CaptureStatus.RECORDING -> StatusStyle("REC", CrimsonPrimary, Color(0xFF3A0E13), CrimsonPrimary.copy(alpha = 0.7f), Color(0xFFFFD0D4), true)
        CaptureStatus.PAUSED -> StatusStyle("PAUSED", LiveAmber, Color(0xFF2D220D), LiveAmber.copy(alpha = 0.55f), Color(0xFFFFE1A6), false)
        CaptureStatus.COUNTDOWN -> StatusStyle("STARTING", LiveAmber, Color(0xFF2D220D), LiveAmber.copy(alpha = 0.55f), Color(0xFFFFE1A6), true)
        CaptureStatus.SAVED -> StatusStyle("SAVED", SavedEmerald, Color(0xFF102A1E), SavedEmerald.copy(alpha = 0.5f), Color(0xFFB4F3D2), false)
        CaptureStatus.IDLE, CaptureStatus.ERROR -> StatusStyle("READY", CrimsonPrimary, CrimsonPillBg, CrimsonPillBorder, CrimsonRoseText, false)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PulsingDot(color = dotColor, isPulsing = pulse, size = 7.dp)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = textColor,
            )
        }
    }
}

private data class StatusStyle(
    val label: String,
    val dotColor: Color,
    val bgColor: Color,
    val borderColor: Color,
    val textColor: Color,
    val pulse: Boolean,
)

@Composable
fun InfoBanner(
    text: String,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CrimsonSoftInfoBg)
            .border(1.dp, CrimsonSoftInfoBorder, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = CrimsonSoftInfoText,
        )
    }
}

@Composable
fun MediaRowCard(
    item: MediaItem,
    recordingsRepo: RecordingsRepository,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val thumbnail by produceState<Bitmap?>(initialValue = null, key1 = item.uri) {
        if (item.isVideo) {
            value = recordingsRepo.loadThumbnail(item)
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
            .testTag("recording_item_card_${item.id}"),
        shape = RoundedCornerShape(16.dp),
        color = CardTop.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, OutlineHairline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(width = 60.dp, height = 52.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Color(0xFF35151A)),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    !item.isVideo -> {
                        AsyncImage(
                            model = item.uri,
                            contentDescription = item.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    thumbnail != null -> {
                        Image(
                            bitmap = thumbnail!!.asImageBitmap(),
                            contentDescription = item.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.6f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.cd_play_recording),
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    else -> {
                        Icon(
                            imageVector = if (item.isVideo) Icons.Outlined.Videocam else Icons.Outlined.Image,
                            contentDescription = null,
                            tint = CrimsonRoseText,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val metaParts = buildList {
                    if (item.isVideo && item.durationMs > 0L) add(formatShortDuration(item.durationMs))
                    if (!item.isVideo) add("PNG")
                    add(formatFileSize(item.sizeBytes))
                    val rel = formatRelativeDate(item.dateAddedSec)
                    if (rel.isNotEmpty()) add(rel)
                }
                Text(
                    text = metaParts.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                    ),
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(
                onClick = onShare,
                modifier = Modifier.testTag("share_recording_${item.id}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = stringResource(R.string.cd_share_recording),
                    tint = TextMuted,
                    modifier = Modifier.size(20.dp),
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_recording_${item.id}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(R.string.cd_delete_recording),
                    tint = CrimsonRoseText,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
