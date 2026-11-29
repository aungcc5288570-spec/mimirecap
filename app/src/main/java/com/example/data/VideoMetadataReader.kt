package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.MAX_VIDEO_DURATION_MS
import com.example.model.SelectedVideoInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface VideoInspectionResult {
    data class Valid(val info: SelectedVideoInfo) : VideoInspectionResult
    data class TooLong(val durationMs: Long) : VideoInspectionResult
    data object Unreadable : VideoInspectionResult
}

class VideoMetadataReader(private val context: Context) {

    suspend fun inspect(uri: Uri): VideoInspectionResult = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var displayName = "video.mp4"
        var fileSizeBytes: Long? = null

        runCatching {
            resolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx >= 0) {
                        cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let {
                            displayName = it
                        }
                    }
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        fileSizeBytes = cursor.getLong(sizeIdx)
                    }
                }
            }
        }

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?: return@withContext VideoInspectionResult.Unreadable

            if (durationMs <= 0L) {
                return@withContext VideoInspectionResult.Unreadable
            }

            if (durationMs > MAX_VIDEO_DURATION_MS) {
                return@withContext VideoInspectionResult.TooLong(durationMs)
            }

            val rawWidth = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull()
            val rawHeight = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull()
            val rotationDeg = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            val rawFrame = runCatching {
                retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }.getOrNull()
            val (width, height) = if (rawWidth != null && rawWidth > 0 && rawHeight != null && rawHeight > 0) {
                CanvasLayoutMath.computeDisplayDimensions(rawWidth, rawHeight, rotationDeg)
            } else {
                rawFrame?.width to rawFrame?.height
            }
            val thumbnail = rawFrame?.let { scaleThumbnail(it) }

            VideoInspectionResult.Valid(
                SelectedVideoInfo(
                    uri = uri,
                    displayName = displayName,
                    durationMs = durationMs,
                    fileSizeBytes = fileSizeBytes,
                    width = width,
                    height = height,
                    thumbnail = thumbnail,
                )
            )
        } catch (_: Exception) {
            VideoInspectionResult.Unreadable
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun scaleThumbnail(bitmap: Bitmap): Bitmap {
        val maxDimension = 480
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDimension && height <= maxDimension) return bitmap

        val ratio = width.toFloat() / height.toFloat()
        val targetW: Int
        val targetH: Int
        if (width >= height) {
            targetW = maxDimension
            targetH = (maxDimension / ratio).toInt().coerceAtLeast(1)
        } else {
            targetH = maxDimension
            targetW = (maxDimension * ratio).toInt().coerceAtLeast(1)
        }
        val scaled = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        if (scaled != bitmap) {
            bitmap.recycle()
        }
        return scaled
    }
}
