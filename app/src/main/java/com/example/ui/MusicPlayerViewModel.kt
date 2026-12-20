package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.audio.AudioPlayerController
import com.example.audio.AudioPlayerListener
import com.example.audio.RepeatMode
import com.example.data.MusicDatabase
import com.example.data.MusicRepository
import com.example.data.TrackEntity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MusicPlayerViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val repository = MusicRepository(
        context = appContext,
        trackDao = MusicDatabase.getInstance(appContext).trackDao(),
    )

    private val _uiState = MutableStateFlow(
        MusicPlayerUiState(repeatMode = repository.getRepeatMode()),
    )
    val uiState: StateFlow<MusicPlayerUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<MusicUiEvent>()
    val events: SharedFlow<MusicUiEvent> = _events.asSharedFlow()

    private var progressJob: Job? = null
    private var pendingAutoPlayFirstImport = false
    private var restoredLastTrackOnce = false
    private var loadedTrackId: Long? = null

    private val audioListener: AudioPlayerListener = object : AudioPlayerListener {
        override fun onPrepared(durationMs: Long, autoStart: Boolean) {
            _uiState.update { state ->
                val resolvedDuration = if (durationMs > 0L) durationMs else state.durationMs
                state.copy(
                    isPreparing = false,
                    isPlaying = autoStart,
                    durationMs = resolvedDuration,
                    currentPositionMs = if (autoStart) audioController.getCurrentPositionMs() else state.currentPositionMs,
                )
            }
            if (autoStart) {
                startProgressUpdates()
            } else {
                stopProgressUpdates()
            }
        }

        override fun onCompletion() {
            handleTrackCompleted()
        }

        override fun onError(uriString: String) {
            stopProgressUpdates()
            _uiState.update {
                it.copy(
                    isPlaying = false,
                    isPreparing = false,
                )
            }
            emitMessage(appContext.getString(R.string.msg_playback_error))
        }

        override fun onAudioFocusPaused() {
            stopProgressUpdates()
            _uiState.update { it.copy(isPlaying = false) }
        }
    }

    private val audioController = AudioPlayerController(
        context = appContext,
        listener = audioListener,
    )

    init {
        viewModelScope.launch {
            repository.tracksFlow.collect { tracks ->
                val previousState = _uiState.value
                val currentId = previousState.currentTrackId

                if (tracks.isEmpty()) {
                    restoredLastTrackOnce = true
                    audioController.stopAndClear()
                    stopProgressUpdates()
                    loadedTrackId = null
                    _uiState.update {
                        it.copy(
                            tracks = emptyList(),
                            currentTrackId = null,
                            isPlaying = false,
                            isPreparing = false,
                            currentPositionMs = 0L,
                            durationMs = 0L,
                        )
                    }
                    return@collect
                }

                // Update track list
                _uiState.update { it.copy(tracks = tracks) }

                // Restore last track or first track once on startup without auto-playing
                if (!restoredLastTrackOnce && currentId == null) {
                    restoredLastTrackOnce = true
                    val lastId = repository.getLastTrackId()
                    val initialTrack = tracks.firstOrNull { it.id == lastId } ?: tracks.first()
                    selectTrack(initialTrack, autoPlay = false)
                    return@collect
                }

                // Auto-play newly added track when playlist was previously empty
                if (pendingAutoPlayFirstImport) {
                    pendingAutoPlayFirstImport = false
                    val trackToPlay = tracks.firstOrNull()
                    if (trackToPlay != null) {
                        selectTrack(trackToPlay, autoPlay = true)
                    }
                    return@collect
                }

                // Handle case where current track was deleted
                if (currentId != null && tracks.none { it.id == currentId }) {
                    val wasPlaying = previousState.isPlaying
                    val fallbackIndex = previousState.currentIndex.coerceIn(0, tracks.lastIndex)
                    selectTrack(tracks[fallbackIndex], autoPlay = wasPlaying)
                }
            }
        }
    }

    fun importAudioFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val wasEmpty = _uiState.value.tracks.isEmpty()

        if (wasEmpty) {
            pendingAutoPlayFirstImport = true
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true) }
            val result = repository.importAudioUris(uris)
            _uiState.update { it.copy(isImporting = false) }

            when {
                result.addedTracks.isNotEmpty() -> {
                    val message = if (result.addedTracks.size == 1) {
                        appContext.getString(R.string.msg_added_one_track, result.addedTracks.first().title)
                    } else {
                        appContext.getString(R.string.msg_added_tracks, result.addedTracks.size)
                    }
                    emitMessage(message)
                }
                result.skippedDuplicates > 0 -> {
                    pendingAutoPlayFirstImport = false
                    emitMessage(appContext.getString(R.string.msg_duplicates_skipped))
                }
                result.failedCount > 0 -> {
                    pendingAutoPlayFirstImport = false
                    emitMessage(appContext.getString(R.string.msg_import_error))
                }
                else -> {
                    pendingAutoPlayFirstImport = false
                }
            }
        }
    }

    fun playTrack(track: TrackEntity) {
        if (_uiState.value.currentTrackId == track.id && loadedTrackId == track.id && audioController.isTrackPrepared()) {
            togglePlayPause()
        } else {
            selectTrack(track, autoPlay = true)
        }
    }

    fun togglePlayPause() {
        val state = _uiState.value
        val currentTrack = state.currentTrack ?: state.tracks.firstOrNull() ?: return

        if (state.isPreparing) return

        if (state.isPlaying) {
            audioController.pause()
            stopProgressUpdates()
            _uiState.update { it.copy(isPlaying = false) }
        } else {
            if (loadedTrackId == currentTrack.id && audioController.isTrackPrepared()) {
                val resumed = audioController.resume()
                if (resumed) {
                    _uiState.update { it.copy(isPlaying = true) }
                    startProgressUpdates()
                }
            } else {
                selectTrack(currentTrack, autoPlay = true)
            }
        }
    }

    fun seekTo(positionMs: Long) {
        val duration = _uiState.value.durationMs
        val clamped = if (duration > 0L) positionMs.coerceIn(0L, duration) else positionMs.coerceAtLeast(0L)
        if (audioController.isTrackPrepared()) {
            val actual = audioController.seekTo(clamped)
            _uiState.update { it.copy(currentPositionMs = actual) }
        } else {
            _uiState.update { it.copy(currentPositionMs = clamped) }
        }
    }

    fun seekBy(deltaMs: Long) {
        val current = if (audioController.isTrackPrepared()) {
            audioController.getCurrentPositionMs()
        } else {
            _uiState.value.currentPositionMs
        }
        seekTo(current + deltaMs)
    }

    fun playPrevious() {
        val state = _uiState.value
        val tracks = state.tracks
        if (tracks.isEmpty()) return

        // If past 3 seconds, restart the current track
        if (state.currentPositionMs > 3000L && audioController.isTrackPrepared()) {
            seekTo(0L)
            return
        }

        val currentIdx = state.currentIndex
        val prevIdx = when {
            currentIdx <= 0 -> tracks.lastIndex
            else -> currentIdx - 1
        }
        selectTrack(tracks[prevIdx], autoPlay = true)
    }

    fun playNext() {
        val state = _uiState.value
        val tracks = state.tracks
        if (tracks.isEmpty()) return

        val currentIdx = state.currentIndex
        val nextIdx = if (currentIdx < 0 || currentIdx >= tracks.lastIndex) 0 else currentIdx + 1
        selectTrack(tracks[nextIdx], autoPlay = true)
    }

    fun setRepeatMode(mode: RepeatMode) {
        repository.setRepeatMode(mode)
        _uiState.update { it.copy(repeatMode = mode) }
    }

    fun cycleRepeatMode() {
        setRepeatMode(_uiState.value.repeatMode.next())
    }

    fun removeTrack(track: TrackEntity) {
        viewModelScope.launch {
            repository.removeTrack(track.id)
            emitMessage(appContext.getString(R.string.msg_track_removed))
        }
    }

    fun clearAllTracks() {
        viewModelScope.launch {
            repository.clearAllTracks()
            emitMessage(appContext.getString(R.string.msg_playlist_cleared))
        }
    }

    private fun handleTrackCompleted() {
        val state = _uiState.value
        val tracks = state.tracks
        if (tracks.isEmpty()) {
            stopProgressUpdates()
            _uiState.update { it.copy(isPlaying = false, currentPositionMs = 0L) }
            return
        }

        when (state.repeatMode) {
            RepeatMode.REPEAT_ONE -> {
                _uiState.update { it.copy(currentPositionMs = 0L, isPlaying = true) }
                audioController.restartAndPlay()
                startProgressUpdates()
            }
            RepeatMode.REPEAT_ALL -> {
                val nextIdx = if (state.currentIndex < 0 || state.currentIndex >= tracks.lastIndex) {
                    0
                } else {
                    state.currentIndex + 1
                }
                selectTrack(tracks[nextIdx], autoPlay = true)
            }
            RepeatMode.AUTO_NEXT -> {
                val currentIdx = state.currentIndex
                if (currentIdx in 0 until tracks.lastIndex) {
                    selectTrack(tracks[currentIdx + 1], autoPlay = true)
                } else {
                    stopProgressUpdates()
                    _uiState.update {
                        it.copy(
                            isPlaying = false,
                            currentPositionMs = 0L,
                        )
                    }
                }
            }
        }
    }

    private fun selectTrack(track: TrackEntity, autoPlay: Boolean) {
        stopProgressUpdates()
        loadedTrackId = track.id
        repository.setLastTrackId(track.id)

        _uiState.update {
            it.copy(
                currentTrackId = track.id,
                isPreparing = autoPlay,
                isPlaying = false,
                currentPositionMs = 0L,
                durationMs = track.durationMs,
            )
        }

        audioController.loadAndPlay(
            uriString = track.uri,
            autoStart = autoPlay,
            startPositionMs = 0L,
        )
    }

    private fun startProgressUpdates() {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            while (isActive) {
                if (audioController.isTrackPrepared() && audioController.isPlaying()) {
                    val pos = audioController.getCurrentPositionMs()
                    val dur = audioController.getDurationMs()
                    _uiState.update { state ->
                        state.copy(
                            currentPositionMs = pos,
                            durationMs = if (dur > 0L) dur else state.durationMs,
                        )
                    }
                }
                delay(250L)
            }
        }
    }

    private fun stopProgressUpdates() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun emitMessage(message: String) {
        viewModelScope.launch {
            _events.emit(MusicUiEvent.ShowMessage(message))
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopProgressUpdates()
        audioController.release()
    }
}
