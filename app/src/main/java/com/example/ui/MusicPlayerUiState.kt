package com.example.ui

import com.example.audio.RepeatMode
import com.example.data.TrackEntity

data class MusicPlayerUiState(
    val tracks: List<TrackEntity> = emptyList(),
    val currentTrackId: Long? = null,
    val isPlaying: Boolean = false,
    val isPreparing: Boolean = false,
    val isImporting: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val repeatMode: RepeatMode = RepeatMode.REPEAT_ALL,
) {
    val currentTrack: TrackEntity?
        get() = tracks.firstOrNull { it.id == currentTrackId }

    val currentIndex: Int
        get() = tracks.indexOfFirst { it.id == currentTrackId }

    val canSkipPrevious: Boolean
        get() = tracks.size > 1 || currentPositionMs > 3000L

    val canSkipNext: Boolean
        get() = tracks.size > 1
}

sealed interface MusicUiEvent {
    data class ShowMessage(val message: String) : MusicUiEvent
}
