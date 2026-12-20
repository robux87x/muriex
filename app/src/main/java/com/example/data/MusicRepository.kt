package com.example.data

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.R
import com.example.audio.RepeatMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

data class ImportResult(
    val addedTracks: List<TrackEntity>,
    val skippedDuplicates: Int,
    val failedCount: Int,
)

class MusicRepository(
    private val context: Context,
    private val trackDao: TrackDao,
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val tracksFlow: Flow<List<TrackEntity>> = trackDao.observeAllTracks()

    fun getRepeatMode(): RepeatMode {
        val raw = prefs.getString(KEY_REPEAT_MODE, RepeatMode.REPEAT_ALL.name)
        return RepeatMode.entries.firstOrNull { it.name == raw } ?: RepeatMode.REPEAT_ALL
    }

    fun setRepeatMode(mode: RepeatMode) {
        prefs.edit().putString(KEY_REPEAT_MODE, mode.name).apply()
    }

    fun getLastTrackId(): Long = prefs.getLong(KEY_LAST_TRACK_ID, -1L)

    fun setLastTrackId(trackId: Long) {
        prefs.edit().putLong(KEY_LAST_TRACK_ID, trackId).apply()
    }

    suspend fun importAudioUris(uris: List<Uri>): ImportResult = withContext(Dispatchers.IO) {
        val existingUris = trackDao.getAllUris().toHashSet()
        val toInsert = mutableListOf<TrackEntity>()
        var skippedDuplicates = 0
        var failedCount = 0
        val now = System.currentTimeMillis()
        val defaultArtist = context.getString(R.string.unknown_artist)

        uris.forEachIndexed { index, uri ->
            val uriString = uri.toString()
            if (!existingUris.add(uriString)) {
                skippedDuplicates++
                return@forEachIndexed
            }

            tryPersistReadPermission(uri)

            val entity = extractTrackMetadata(
                uri = uri,
                defaultArtist = defaultArtist,
                addedAt = now + index,
            )
            if (entity != null) {
                toInsert.add(entity)
            } else {
                existingUris.remove(uriString)
                failedCount++
            }
        }

        if (toInsert.isNotEmpty()) {
            trackDao.insertTracks(toInsert)
        }

        ImportResult(
            addedTracks = toInsert,
            skippedDuplicates = skippedDuplicates,
            failedCount = failedCount,
        )
    }

    suspend fun removeTrack(trackId: Long) {
        trackDao.deleteTrackById(trackId)
    }

    suspend fun clearAllTracks() {
        trackDao.clearAll()
        prefs.edit().remove(KEY_LAST_TRACK_ID).apply()
    }

    private fun tryPersistReadPermission(uri: Uri) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
    }

    private fun extractTrackMetadata(
        uri: Uri,
        defaultArtist: String,
        addedAt: Long,
    ): TrackEntity? {
        val displayName = queryDisplayName(uri)
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val metaTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
            val metaArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtLeast(0L)
                ?: 0L

            val title = metaTitle ?: cleanFileName(displayName)
            val artist = metaArtist ?: defaultArtist

            TrackEntity(
                uri = uri.toString(),
                title = title,
                artist = artist,
                durationMs = durationMs,
                addedAt = addedAt,
            )
        } catch (_: Exception) {
            // Fallback if metadata extraction fails but URI is readable
            if (!displayName.isNullOrBlank()) {
                TrackEntity(
                    uri = uri.toString(),
                    title = cleanFileName(displayName),
                    artist = defaultArtist,
                    durationMs = 0L,
                    addedAt = addedAt,
                )
            } else {
                null
            }
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val columnIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (columnIndex >= 0) cursor.getString(columnIndex) else null
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    private fun cleanFileName(rawName: String?): String {
        if (rawName.isNullOrBlank()) return "MP3"
        val withoutExt = rawName.substringBeforeLast('.')
        return withoutExt.ifBlank { rawName }.replace('_', ' ').trim()
    }

    private companion object {
        const val PREFS_NAME = "nhac_mp3_prefs"
        const val KEY_REPEAT_MODE = "repeat_mode"
        const val KEY_LAST_TRACK_ID = "last_track_id"
    }
}
