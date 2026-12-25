package com.example.data

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Size
import com.example.recording.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class RecordingsRepository(private val context: Context) {

    companion object {
        const val ALBUM_NAME = "GETCILP"
        const val RELATIVE_VIDEO_PATH = "Movies/$ALBUM_NAME"
        const val RELATIVE_IMAGE_PATH = "Pictures/$ALBUM_NAME"
        private const val SEVEN_DAYS_SECONDS = 7L * 24L * 60L * 60L
    }

    suspend fun loadRecordings(): List<MediaItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<MediaItem>()
        items.addAll(queryMedia(isVideo = true))
        items.addAll(queryMedia(isVideo = false))
        items.sortedByDescending { it.dateAddedSec }
    }

    private fun queryMedia(isVideo: Boolean): List<MediaItem> {
        val result = mutableListOf<MediaItem>()
        val collectionUri = if (isVideo) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }
        }

        val projection = buildList {
            add(MediaStore.MediaColumns._ID)
            add(MediaStore.MediaColumns.DISPLAY_NAME)
            add(MediaStore.MediaColumns.SIZE)
            add(MediaStore.MediaColumns.DATE_ADDED)
            add(MediaStore.MediaColumns.MIME_TYPE)
            if (isVideo) add(MediaStore.Video.VideoColumns.DURATION)
        }.toTypedArray()

        val selection: String
        val selectionArgs: Array<String>
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val targetPath = if (isVideo) "$RELATIVE_VIDEO_PATH/" else "$RELATIVE_IMAGE_PATH/"
            selection = "${MediaStore.MediaColumns.RELATIVE_PATH} = ? OR ${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?"
            selectionArgs = arrayOf(targetPath, "${ALBUM_NAME}_%")
        } else {
            selection = "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?"
            selectionArgs = arrayOf("${ALBUM_NAME}_%")
        }

        val sortOrder = "${MediaStore.MediaColumns.DATE_ADDED} DESC"

        runCatching {
            context.contentResolver.query(
                collectionUri,
                projection,
                selection,
                selectionArgs,
                sortOrder,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
                val durationCol = if (isVideo) cursor.getColumnIndex(MediaStore.Video.VideoColumns.DURATION) else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val name = cursor.getString(nameCol) ?: "GETCILP"
                    val size = cursor.getLong(sizeCol)
                    val dateAdded = cursor.getLong(dateCol)
                    val mime = cursor.getString(mimeCol) ?: if (isVideo) "video/mp4" else "image/png"
                    val duration = if (durationCol >= 0) cursor.getLong(durationCol) else 0L
                    val contentUri = ContentUris.withAppendedId(collectionUri, id)

                    if (size > 0L) {
                        result.add(
                            MediaItem(
                                id = id,
                                uri = contentUri,
                                displayName = name,
                                durationMs = duration,
                                sizeBytes = size,
                                dateAddedSec = dateAdded,
                                isVideo = isVideo,
                                mimeType = mime,
                            ),
                        )
                    }
                }
            }
        }

        if (result.isEmpty() && Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            result.addAll(queryLegacyDirectory(isVideo))
        }

        return result
    }

    @Suppress("DEPRECATION")
    private fun queryLegacyDirectory(isVideo: Boolean): List<MediaItem> {
        val baseDir = Environment.getExternalStoragePublicDirectory(
            if (isVideo) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_PICTURES,
        )
        val folder = File(baseDir, ALBUM_NAME)
        if (!folder.exists() || !folder.isDirectory) return emptyList()

        return folder.listFiles()
            ?.filter { file ->
                file.isFile && file.length() > 0L &&
                    (if (isVideo) file.extension.equals("mp4", true)
                    else file.extension.equals("png", true) || file.extension.equals("jpg", true))
            }
            ?.map { file ->
                MediaItem(
                    id = file.absolutePath.hashCode().toLong(),
                    uri = Uri.fromFile(file),
                    displayName = file.name,
                    durationMs = 0L,
                    sizeBytes = file.length(),
                    dateAddedSec = file.lastModified() / 1000L,
                    isVideo = isVideo,
                    mimeType = if (isVideo) "video/mp4" else "image/png",
                )
            }
            ?: emptyList()
    }

    suspend fun deleteItem(item: MediaItem): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            if (item.uri.scheme == "file") {
                val path = item.uri.path ?: return@withContext false
                File(path).delete()
            } else {
                context.contentResolver.delete(item.uri, null, null) > 0
            }
        }.getOrDefault(false)
    }

    suspend fun cleanupOlderThan7Days(): Int = withContext(Dispatchers.IO) {
        val cutoffSec = (System.currentTimeMillis() / 1000L) - SEVEN_DAYS_SECONDS
        val all = loadRecordings()
        var deletedCount = 0
        for (item in all) {
            if (item.dateAddedSec in 1L..cutoffSec) {
                if (deleteItem(item)) {
                    deletedCount++
                }
            }
        }
        deletedCount
    }

    suspend fun loadThumbnail(item: MediaItem): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && item.uri.scheme == "content") {
                context.contentResolver.loadThumbnail(item.uri, Size(320, 240), null)
            } else if (item.isVideo) {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, item.uri)
                    retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                } finally {
                    retriever.release()
                }
            } else {
                null
            }
        }.getOrNull()
    }
}
