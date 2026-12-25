package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.RecordingsRepository
import com.example.recording.MediaItem
import com.example.ui.LibraryFilter
import com.example.ui.components.GetCilpCard
import com.example.ui.components.MediaRowCard
import com.example.ui.theme.CrimsonPillBg
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CrimsonRoseText
import com.example.ui.theme.OutlineStrong
import com.example.ui.theme.SurfaceControl
import com.example.ui.theme.TextMuted

@Composable
fun LibraryScreen(
    recordings: List<MediaItem>,
    selectedFilter: LibraryFilter,
    isLoading: Boolean,
    recordingsRepo: RecordingsRepository,
    onFilterSelected: (LibraryFilter) -> Unit,
    onRefreshClick: () -> Unit,
    onOpenMedia: (MediaItem) -> Unit,
    onShareMedia: (MediaItem) -> Unit,
    onRequestDeleteMedia: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val filteredItems = when (selectedFilter) {
        LibraryFilter.ALL -> recordings
        LibraryFilter.VIDEOS -> recordings.filter { it.isVideo }
        LibraryFilter.SCREENSHOTS -> recordings.filter { !it.isVideo }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "library_header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                imageVector = Icons.Outlined.VideoLibrary,
                                contentDescription = null,
                                tint = CrimsonPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = stringResource(R.string.card_library_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }

                        IconButton(
                            onClick = onRefreshClick,
                            modifier = Modifier.testTag("refresh_library_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = stringResource(R.string.cd_refresh_library),
                                tint = CrimsonRoseText,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LibraryFilter.entries.forEach { filter ->
                            val isSelected = filter == selectedFilter
                            val count = when (filter) {
                                LibraryFilter.ALL -> recordings.size
                                LibraryFilter.VIDEOS -> recordings.count { it.isVideo }
                                LibraryFilter.SCREENSHOTS -> recordings.count { !it.isVideo }
                            }
                            FilterChip(
                                selected = isSelected,
                                onClick = { onFilterSelected(filter) },
                                label = {
                                    Text(
                                        text = "${filter.label} ($count)",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = SurfaceControl.copy(alpha = 0.5f),
                                    labelColor = TextMuted,
                                    selectedContainerColor = CrimsonPillBg,
                                    selectedLabelColor = CrimsonRoseText,
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) CrimsonPrimary else OutlineStrong,
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("library_filter_${filter.name.lowercase()}"),
                            )
                        }
                    }
                }
            }

            if (isLoading && filteredItems.isEmpty()) {
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = CrimsonPrimary)
                    }
                }
            } else if (filteredItems.isEmpty()) {
                item(key = "empty") {
                    GetCilpCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp, horizontal = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(CrimsonPillBg)
                                    .border(1.dp, OutlineStrong, RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.VideoLibrary,
                                    contentDescription = null,
                                    tint = CrimsonRoseText,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = stringResource(R.string.library_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.library_empty_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                items(
                    items = filteredItems,
                    key = { "${it.isVideo}_${it.id}" },
                ) { item ->
                    MediaRowCard(
                        item = item,
                        recordingsRepo = recordingsRepo,
                        onOpen = { onOpenMedia(item) },
                        onShare = { onShareMedia(item) },
                        onDelete = { onRequestDeleteMedia(item) },
                    )
                }
            }
        }
    }
}
