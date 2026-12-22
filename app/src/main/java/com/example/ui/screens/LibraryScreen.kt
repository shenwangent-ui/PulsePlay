package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AmbientMixLevels
import com.example.model.EqProfile
import com.example.model.MixerPreset
import com.example.model.Track
import com.example.ui.components.SoundMixerStudioContent
import com.example.ui.components.TrackRowItem
import com.example.ui.viewmodel.LibraryTab
import com.example.ui.viewmodel.PulsePlayUiState

@Composable
fun LibraryScreen(
    uiState: PulsePlayUiState,
    onSelectTab: (LibraryTab) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (String) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onSelectEq: (EqProfile) -> Unit,
    onUpdateMixLevels: (AmbientMixLevels) -> Unit,
    onApplyPreset: (MixerPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val displayedTracks = remember(
        uiState.libraryTab,
        uiState.tracks,
        uiState.likedTrackIds,
        uiState.recentTrackIds
    ) {
        when (uiState.libraryTab) {
            LibraryTab.LIKED -> uiState.tracks.filter { it.id in uiState.likedTrackIds }
            LibraryTab.RECENT -> uiState.recentTrackIds.mapNotNull { id ->
                uiState.tracks.find { it.id == id }
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.nav_library),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Listening Stats Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatMiniCard(
                        icon = Icons.Rounded.Schedule,
                        value = "${uiState.totalMinutesListened} น.",
                        label = "ฟังสะสม",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    StatMiniCard(
                        icon = Icons.Rounded.Timer,
                        value = "${uiState.focusSessionsCompleted}",
                        label = "รอบโฟกัส",
                        accent = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f)
                    )
                    StatMiniCard(
                        icon = Icons.Rounded.Favorite,
                        value = "${uiState.likedTrackIds.size}",
                        label = "ถูกใจ",
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Multi-Layer Sound Studio Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(20.dp),
                    tonalElevation = 2.dp
                ) {
                    SoundMixerStudioContent(
                        eqProfile = uiState.eqProfile,
                        mixLevels = uiState.mixLevels,
                        onSelectEq = onSelectEq,
                        onUpdateMixLevels = onUpdateMixLevels,
                        onApplyPreset = onApplyPreset,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            // Segmented Tabs: Liked vs Recent
            item {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SegmentedButton(
                        selected = uiState.libraryTab == LibraryTab.LIKED,
                        onClick = { onSelectTab(LibraryTab.LIKED) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("library_tab_liked"),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Text(text = stringResource(R.string.tab_liked))
                    }
                    SegmentedButton(
                        selected = uiState.libraryTab == LibraryTab.RECENT,
                        onClick = { onSelectTab(LibraryTab.RECENT) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("library_tab_recent"),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Text(text = stringResource(R.string.tab_recent))
                    }
                }
            }

            if (displayedTracks.isEmpty()) {
                item {
                    val isLikedTab = uiState.libraryTab == LibraryTab.LIKED
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isLikedTab) Icons.Rounded.FavoriteBorder else Icons.Rounded.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = stringResource(
                                    if (isLikedTab) R.string.empty_liked_title else R.string.empty_recent_title
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(
                                    if (isLikedTab) R.string.empty_liked_desc else R.string.empty_recent_desc
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(displayedTracks, key = { it.id }) { track ->
                    TrackRowItem(
                        track = track,
                        isCurrent = uiState.currentTrack?.id == track.id,
                        isPlaying = uiState.isPlaying,
                        isLiked = track.id in uiState.likedTrackIds,
                        onPlayClick = { onPlayTrack(track, displayedTracks) },
                        onToggleLike = { onToggleLike(track.id) },
                        onPlayNext = { onPlayNext(track) },
                        onAddToQueue = { onAddToQueue(track) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StatMiniCard(
    icon: ImageVector,
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
