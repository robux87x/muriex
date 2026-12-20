package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build

interface AudioPlayerListener {
    fun onPrepared(durationMs: Long, autoStart: Boolean)
    fun onCompletion()
    fun onError(uriString: String)
    fun onAudioFocusPaused()
}

class AudioPlayerController(
    private val context: Context,
    private val listener: AudioPlayerListener,
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var mediaPlayer: MediaPlayer? = null
    private var isPrepared = false
    private var currentSessionId = 0
    private var focusRequest: AudioFocusRequest? = null

    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            -> {
                if (isPlaying()) {
                    pause()
                    listener.onAudioFocusPaused()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                runCatching { mediaPlayer?.setVolume(0.25f, 0.25f) }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                runCatching { mediaPlayer?.setVolume(1.0f, 1.0f) }
            }
        }
    }

    fun loadAndPlay(
        uriString: String,
        autoStart: Boolean,
        startPositionMs: Long = 0L,
    ) {
        releasePlayerOnly()
        isPrepared = false
        val sessionId = ++currentSessionId

        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(audioAttributes)
                setOnPreparedListener { preparedPlayer ->
                    if (sessionId != currentSessionId) return@setOnPreparedListener
                    isPrepared = true
                    val duration = runCatching { preparedPlayer.duration.toLong().coerceAtLeast(0L) }
                        .getOrDefault(0L)
                    if (startPositionMs > 0L && duration > 0L) {
                        val clamped = startPositionMs.coerceIn(0L, duration)
                        runCatching { preparedPlayer.seekTo(clamped.toInt()) }
                    }
                    if (autoStart) {
                        requestAudioFocus()
                        runCatching { preparedPlayer.start() }
                    }
                    listener.onPrepared(durationMs = duration, autoStart = autoStart)
                }
                setOnCompletionListener {
                    if (sessionId != currentSessionId || !isPrepared) return@setOnCompletionListener
                    listener.onCompletion()
                }
                setOnErrorListener { _, _, _ ->
                    if (sessionId != currentSessionId) return@setOnErrorListener true
                    isPrepared = false
                    listener.onError(uriString)
                    true
                }
                setDataSource(context, Uri.parse(uriString))
                prepareAsync()
            }
            mediaPlayer = player
        } catch (_: Exception) {
            isPrepared = false
            listener.onError(uriString)
        }
    }

    fun resume(): Boolean {
        val player = mediaPlayer ?: return false
        if (!isPrepared) return false
        requestAudioFocus()
        return runCatching {
            player.setVolume(1.0f, 1.0f)
            player.start()
            true
        }.getOrDefault(false)
    }

    fun pause() {
        val player = mediaPlayer ?: return
        if (!isPrepared) return
        runCatching {
            if (player.isPlaying) {
                player.pause()
            }
        }
    }

    fun seekTo(positionMs: Long): Long {
        val player = mediaPlayer ?: return 0L
        if (!isPrepared) return 0L
        val duration = getDurationMs()
        val target = if (duration > 0L) positionMs.coerceIn(0L, duration) else positionMs.coerceAtLeast(0L)
        runCatching {
            player.seekTo(target.toInt())
        }
        return target
    }

    fun restartAndPlay() {
        val player = mediaPlayer ?: return
        if (!isPrepared) return
        requestAudioFocus()
        runCatching {
            player.seekTo(0)
            player.start()
        }
    }

    fun isPlaying(): Boolean {
        val player = mediaPlayer ?: return false
        if (!isPrepared) return false
        return runCatching { player.isPlaying }.getOrDefault(false)
    }

    fun isTrackPrepared(): Boolean = isPrepared

    fun getCurrentPositionMs(): Long {
        val player = mediaPlayer ?: return 0L
        if (!isPrepared) return 0L
        return runCatching { player.currentPosition.toLong().coerceAtLeast(0L) }.getOrDefault(0L)
    }

    fun getDurationMs(): Long {
        val player = mediaPlayer ?: return 0L
        if (!isPrepared) return 0L
        return runCatching { player.duration.toLong().coerceAtLeast(0L) }.getOrDefault(0L)
    }

    fun stopAndClear() {
        currentSessionId++
        isPrepared = false
        releasePlayerOnly()
        abandonAudioFocus()
    }

    fun release() {
        stopAndClear()
    }

    private fun releasePlayerOnly() {
        mediaPlayer?.let { player ->
            runCatching { player.setOnPreparedListener(null) }
            runCatching { player.setOnCompletionListener(null) }
            runCatching { player.setOnErrorListener(null) }
            runCatching {
                if (player.isPlaying) player.stop()
            }
            runCatching { player.reset() }
            runCatching { player.release() }
        }
        mediaPlayer = null
    }

    private fun requestAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(audioAttributes)
                .setOnAudioFocusChangeListener(audioFocusChangeListener)
                .build()
                .also { focusRequest = it }
            audioManager.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                audioFocusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN,
            )
        }
    }

    private fun abandonAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(audioFocusChangeListener)
        }
    }
}
