package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.RepeatMode
import com.example.ui.MusicPlayerUiState
import com.example.ui.formatDuration

@Composable
fun NowPlayingCard(
    uiState: MusicPlayerUiState,
    isExpandedLayout: Boolean,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSelectRepeatMode: (RepeatMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = uiState.currentTrack

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val safeDurationMs = uiState.durationMs.coerceAtLeast(0L)
    val playbackFraction = if (safeDurationMs > 0L) {
        (uiState.currentPositionMs.toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val displayedFraction = if (isDragging) dragFraction else playbackFraction
    val displayedPositionMs = if (isDragging) {
        (dragFraction * safeDurationMs).toLong()
    } else {
        uiState.currentPositionMs
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("now_playing_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = if (isExpandedLayout) 28.dp else 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = track?.title ?: stringResource(R.string.no_track_selected),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(16.dp))

            val seekBarDesc = stringResource(R.string.cd_seek_bar)
            Slider(
                value = displayedFraction,
                onValueChange = { fraction ->
                    isDragging = true
                    dragFraction = fraction
                },
                onValueChangeFinished = {
                    if (safeDurationMs > 0L) {
                        onSeekTo((dragFraction * safeDurationMs).toLong())
                    }
                    isDragging = false
                },
                enabled = track != null && safeDurationMs > 0L,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    disabledThumbColor = MaterialTheme.colorScheme.outlineVariant,
                    disabledActiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
                    disabledInactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = seekBarDesc }
                    .testTag("seek_slider"),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatDuration(displayedPositionMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isDragging) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                Text(
                    text = formatDuration(safeDurationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { onSeekBy(-10_000L) },
                    enabled = track != null,
                    modifier = Modifier.testTag("rewind_10_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Replay10,
                        contentDescription = stringResource(R.string.cd_rewind_10),
                        tint = if (track != null) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        modifier = Modifier.size(26.dp),
                    )
                }

                IconButton(
                    onClick = onPrevious,
                    enabled = uiState.tracks.isNotEmpty(),
                    modifier = Modifier.testTag("previous_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = stringResource(R.string.cd_previous),
                        tint = if (uiState.tracks.isNotEmpty()) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        modifier = Modifier.size(34.dp),
                    )
                }

                PlayPauseButton(
                    isPlaying = uiState.isPlaying,
                    isPreparing = uiState.isPreparing,
                    enabled = track != null,
                    onClick = onTogglePlayPause,
                )

                IconButton(
                    onClick = onNext,
                    enabled = uiState.tracks.isNotEmpty(),
                    modifier = Modifier.testTag("next_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.cd_next),
                        tint = if (uiState.tracks.isNotEmpty()) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        modifier = Modifier.size(34.dp),
                    )
                }

                IconButton(
                    onClick = { onSeekBy(10_000L) },
                    enabled = track != null,
                    modifier = Modifier.testTag("forward_10_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Forward10,
                        contentDescription = stringResource(R.string.cd_forward_10),
                        tint = if (track != null) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        modifier = Modifier.size(26.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            RepeatModeSelector(
                selectedMode = uiState.repeatMode,
                onSelectMode = onSelectRepeatMode,
            )
        }
    }
}

@Composable
private fun PlayPauseButton(
    isPlaying: Boolean,
    isPreparing: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "play_scale",
    )

    val activeContentColor = if (enabled) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val borderColor = if (enabled) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline
    }

    Surface(
        onClick = onClick,
        enabled = enabled && !isPreparing,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = activeContentColor,
        border = BorderStroke(1.5.dp, borderColor),
        interactionSource = interactionSource,
        modifier = Modifier
            .size(64.dp)
            .scale(scale)
            .testTag("play_pause_button"),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (isPreparing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(26.dp),
                    color = activeContentColor,
                    strokeWidth = 2.5.dp,
                )
            } else {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(if (isPlaying) R.string.cd_pause else R.string.cd_play),
                    modifier = Modifier.size(34.dp),
                )
            }
        }
    }
}

@Composable
fun RepeatModeSelector(
    selectedMode: RepeatMode,
    onSelectMode: (RepeatMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectorDesc = stringResource(R.string.cd_repeat_selector)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = selectorDesc },
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.background,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            RepeatSegment(
                label = stringResource(R.string.repeat_mode_auto_next),
                icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                selected = selectedMode == RepeatMode.AUTO_NEXT,
                onClick = { onSelectMode(RepeatMode.AUTO_NEXT) },
                testTag = "repeat_auto_next_button",
                modifier = Modifier.weight(1f),
            )
            RepeatSegment(
                label = stringResource(R.string.repeat_mode_all),
                icon = Icons.Rounded.Repeat,
                selected = selectedMode == RepeatMode.REPEAT_ALL,
                onClick = { onSelectMode(RepeatMode.REPEAT_ALL) },
                testTag = "repeat_all_button",
                modifier = Modifier.weight(1f),
            )
            RepeatSegment(
                label = stringResource(R.string.repeat_mode_one),
                icon = Icons.Rounded.RepeatOne,
                selected = selectedMode == RepeatMode.REPEAT_ONE,
                onClick = { onSelectMode(RepeatMode.REPEAT_ONE) },
                testTag = "repeat_one_button",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun RepeatSegment(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "repeat_bg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 180),
        label = "repeat_fg",
    )

    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "repeat_border",
    )

    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.padding(start = 4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
