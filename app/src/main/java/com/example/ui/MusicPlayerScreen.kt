package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.RepeatMode
import com.example.data.TrackEntity
import com.example.ui.components.EmptyPlaylistState
import com.example.ui.components.NowPlayingCard
import com.example.ui.components.PlaylistSection

@Composable
fun MusicPlayerScreen(
    uiState: MusicPlayerUiState,
    snackbarHostState: SnackbarHostState,
    onPickMp3Click: () -> Unit,
    onTrackClick: (TrackEntity) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSelectRepeatMode: (RepeatMode) -> Unit,
    onRemoveTrack: (TrackEntity) -> Unit,
    onClearAllTracks: () -> Unit,
) {
    var showClearDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = RoundedCornerShape(14.dp),
                )
            }
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val isExpanded = maxWidth >= 700.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (isExpanded) 28.dp else 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Minimal Top Header
                PlayerHeader(
                    isImporting = uiState.isImporting,
                    showAddButton = uiState.tracks.isNotEmpty(),
                    onAddClick = onPickMp3Click,
                )

                Spacer(modifier = Modifier.height(10.dp))

                AnimatedContent(
                    targetState = uiState.tracks.isEmpty(),
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "content_switch",
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) { isEmpty ->
                    if (isEmpty) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            contentAlignment = Alignment.Center,
                        ) {
                            EmptyPlaylistState(
                                onPickFilesClick = onPickMp3Click,
                                modifier = Modifier
                                    .widthIn(max = 520.dp)
                                    .padding(vertical = 16.dp),
                            )
                        }
                    } else if (isExpanded) {
                        // Canonical side-by-side two-pane layout for tablets / foldables
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState()),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                NowPlayingCard(
                                    uiState = uiState,
                                    isExpandedLayout = true,
                                    onTogglePlayPause = onTogglePlayPause,
                                    onSeekTo = onSeekTo,
                                    onSeekBy = onSeekBy,
                                    onPrevious = onPrevious,
                                    onNext = onNext,
                                    onSelectRepeatMode = onSelectRepeatMode,
                                )
                            }

                            PlaylistSection(
                                tracks = uiState.tracks,
                                currentTrackId = uiState.currentTrackId,
                                isPlaying = uiState.isPlaying,
                                onTrackClick = onTrackClick,
                                onRemoveTrack = onRemoveTrack,
                                onClearAllClick = { showClearDialog = true },
                                modifier = Modifier
                                    .weight(1.1f)
                                    .fillMaxHeight(),
                            )
                        }
                    } else {
                        // Compact vertical layout for phones
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 600.dp)
                                .align(Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            NowPlayingCard(
                                uiState = uiState,
                                isExpandedLayout = false,
                                onTogglePlayPause = onTogglePlayPause,
                                onSeekTo = onSeekTo,
                                onSeekBy = onSeekBy,
                                onPrevious = onPrevious,
                                onNext = onNext,
                                onSelectRepeatMode = onSelectRepeatMode,
                            )

                            PlaylistSection(
                                tracks = uiState.tracks,
                                currentTrackId = uiState.currentTrackId,
                                isPlaying = uiState.isPlaying,
                                onTrackClick = onTrackClick,
                                onRemoveTrack = onRemoveTrack,
                                onClearAllClick = { showClearDialog = true },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = {
                Text(
                    text = stringResource(R.string.dialog_clear_title),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.dialog_clear_message),
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearAllTracks()
                    },
                    modifier = Modifier.testTag("confirm_clear_button"),
                ) {
                    Text(
                        text = stringResource(R.string.action_confirm_clear),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearDialog = false },
                    modifier = Modifier.testTag("cancel_clear_button"),
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        )
    }
}

@Composable
private fun PlayerHeader(
    isImporting: Boolean,
    showAddButton: Boolean,
    onAddClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )

        if (showAddButton) {
            FilledTonalButton(
                onClick = onAddClick,
                enabled = !isImporting,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("header_add_mp3_button"),
            ) {
                if (isImporting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_add_tracks),
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_add_mp3),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}
