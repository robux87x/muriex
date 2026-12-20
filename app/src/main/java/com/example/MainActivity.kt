package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.MusicPlayerScreen
import com.example.ui.MusicPlayerViewModel
import com.example.ui.MusicUiEvent
import com.example.ui.theme.NhacMp3Theme

class MainActivity : ComponentActivity() {
    private val viewModel: MusicPlayerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        setContent {
            NhacMp3Theme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val snackbarHostState = remember { SnackbarHostState() }

                val audioPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenMultipleDocuments(),
                ) { uris ->
                    if (uris.isNotEmpty()) {
                        viewModel.importAudioFiles(uris)
                    }
                }

                LaunchedEffect(Unit) {
                    viewModel.events.collect { event ->
                        when (event) {
                            is MusicUiEvent.ShowMessage -> {
                                snackbarHostState.showSnackbar(
                                    message = event.message,
                                    duration = SnackbarDuration.Short,
                                )
                            }
                        }
                    }
                }

                MusicPlayerScreen(
                    uiState = uiState,
                    snackbarHostState = snackbarHostState,
                    onPickMp3Click = {
                        audioPickerLauncher.launch(
                            arrayOf("audio/mpeg", "audio/mp3", "audio/*"),
                        )
                    },
                    onTrackClick = viewModel::playTrack,
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onSeekTo = viewModel::seekTo,
                    onSeekBy = viewModel::seekBy,
                    onPrevious = viewModel::playPrevious,
                    onNext = viewModel::playNext,
                    onSelectRepeatMode = viewModel::setRepeatMode,
                    onRemoveTrack = viewModel::removeTrack,
                    onClearAllTracks = viewModel::clearAllTracks,
                )
            }
        }
    }
}
