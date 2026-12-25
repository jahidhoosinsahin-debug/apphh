package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoDelete
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.recording.AudioSourceOption
import com.example.recording.CountdownOption
import com.example.recording.FrameRate
import com.example.recording.RecorderSettings
import com.example.recording.VideoQuality
import com.example.ui.components.BrandLogo
import com.example.ui.components.GetCilpCard
import com.example.ui.components.InfoBanner
import com.example.ui.theme.CrimsonPillBg
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CrimsonRoseText
import com.example.ui.theme.CrimsonSoftInfoBorder
import com.example.ui.theme.OutlineStrong
import com.example.ui.theme.SurfaceControl
import com.example.ui.theme.SurfaceInput
import com.example.ui.theme.TextMuted

@Composable
fun SettingsScreen(
    settings: RecorderSettings,
    onQualitySelected: (VideoQuality) -> Unit,
    onFrameRateSelected: (FrameRate) -> Unit,
    onAudioSourceSelected: (AudioSourceOption) -> Unit,
    onCountdownSelected: (CountdownOption) -> Unit,
    onAutoDeleteToggled: (Boolean) -> Unit,
    onCleanNowClick: () -> Unit,
    onPickLogoClick: () -> Unit,
    onResetLogoClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
            item(key = "settings_main") {
                GetCilpCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = null,
                            tint = CrimsonPrimary,
                            modifier = Modifier.size(19.dp),
                        )
                        Text(
                            text = stringResource(R.string.card_settings_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OptionSelectorGroup(
                        icon = Icons.Outlined.HighQuality,
                        title = stringResource(R.string.label_quality),
                        options = VideoQuality.entries.map { it to it.label },
                        selected = settings.quality,
                        onSelect = onQualitySelected,
                        testTagPrefix = "quality_option",
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OptionSelectorGroup(
                        icon = Icons.Outlined.Speed,
                        title = stringResource(R.string.label_frame_rate),
                        options = FrameRate.entries.map { it to it.label },
                        selected = settings.frameRate,
                        onSelect = onFrameRateSelected,
                        testTagPrefix = "fps_option",
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OptionSelectorGroup(
                        icon = Icons.Outlined.GraphicEq,
                        title = stringResource(R.string.label_audio),
                        options = AudioSourceOption.entries.map { it to it.label },
                        selected = settings.audioSource,
                        onSelect = onAudioSourceSelected,
                        testTagPrefix = "audio_option",
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OptionSelectorGroup(
                        icon = Icons.Outlined.Timer,
                        title = stringResource(R.string.label_countdown),
                        options = CountdownOption.entries.map { it to it.label },
                        selected = settings.countdown,
                        onSelect = onCountdownSelected,
                        testTagPrefix = "countdown_option",
                    )
                }
            }

            // Custom Brand Logo card
            item(key = "logo_card") {
                GetCilpCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        BrandLogo(
                            customLogoPath = settings.customLogoPath,
                            size = 56.dp,
                            cornerRadius = 15.dp,
                            showGlow = false,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "App Logo",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (settings.customLogoPath != null) "Custom logo active" else "Using default GETCILP logo",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val dashedShape = RoundedCornerShape(13.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(dashedShape)
                            .background(CrimsonPillBg.copy(alpha = 0.45f))
                            .border(1.dp, CrimsonSoftInfoBorder, dashedShape)
                            .clickable(onClick = onPickLogoClick)
                            .testTag("upload_logo_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AddPhotoAlternate,
                                contentDescription = null,
                                tint = CrimsonRoseText,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.upload_logo),
                                style = MaterialTheme.typography.labelLarge,
                                color = CrimsonRoseText,
                            )
                        }
                    }

                    if (settings.customLogoPath != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(
                            onClick = onResetLogoClick,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .testTag("reset_logo_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.RestartAlt,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.reset_logo),
                                color = TextMuted,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }

            // Storage & Auto-cleanup card
            item(key = "storage_card") {
                GetCilpCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoDelete,
                                contentDescription = null,
                                tint = CrimsonPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.label_auto_delete),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (settings.autoDelete7Days) {
                                        stringResource(R.string.auto_delete_7_days)
                                    } else {
                                        stringResource(R.string.auto_delete_off)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted,
                                )
                            }
                        }

                        Switch(
                            checked = settings.autoDelete7Days,
                            onCheckedChange = onAutoDeleteToggled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = CrimsonPrimary,
                                uncheckedThumbColor = TextMuted,
                                uncheckedTrackColor = SurfaceInput,
                                uncheckedBorderColor = OutlineStrong,
                            ),
                            modifier = Modifier.testTag("auto_delete_switch"),
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = onCleanNowClick,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, OutlineStrong),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("clean_now_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CleaningServices,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = CrimsonRoseText,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.btn_clean_now),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    InfoBanner(text = stringResource(R.string.settings_storage_info))
                }
            }
        }
    }
}

@Composable
private fun <T> OptionSelectorGroup(
    icon: ImageVector,
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    testTagPrefix: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(SurfaceInput)
            .border(1.dp, OutlineStrong.copy(alpha = 0.7f), RoundedCornerShape(13.dp))
            .padding(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = TextMuted,
            )
        }
        Spacer(modifier = Modifier.height(9.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelect(value) }
                        .testTag("${testTagPrefix}_${label.lowercase().replace(" ", "_")}"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) CrimsonPillBg else SurfaceControl.copy(alpha = 0.55f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isSelected) CrimsonPrimary else OutlineStrong,
                    ),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (isSelected) CrimsonRoseText else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
