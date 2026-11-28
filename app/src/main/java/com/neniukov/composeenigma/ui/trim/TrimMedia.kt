package com.neniukov.composeenigma.ui.trim

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.neniukov.composeenigma.R
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class TrimMediaSource(val uri: Uri? = null) {
    fun open(context: Context): AssetFileDescriptor =
        if (uri == null) context.resources.openRawResourceFd(R.raw.trim_darwin_harbour)
        else context.contentResolver.openAssetFileDescriptor(uri, "r")
            ?: throw IOException("Video could not be opened")

    fun connect(context: Context, decoder: MediaMetadataRetriever) {
        open(context).use { asset ->
            if (asset.declaredLength < 0) decoder.setDataSource(asset.fileDescriptor)
            else decoder.setDataSource(asset.fileDescriptor, asset.startOffset, asset.declaredLength)
        }
    }

    suspend fun read(context: Context): TrimMedia = withContext(Dispatchers.IO) {
        val decoder = MediaMetadataRetriever()
        try {
            connect(context, decoder)
            val duration = decoder.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toIntOrNull()
            val width = decoder.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull()
            val height = decoder.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull()
            if (duration == null || duration <= 0 || width == null || width <= 0 || height == null || height <= 0) {
                throw IOException("Missing video metadata")
            }
            val rotation = decoder.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
            val portraitRotated = rotation == "90" || rotation == "270"
            val name = if (uri == null) context.getString(R.string.trim_clip_name) else {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                } ?: context.getString(R.string.trim_selected_clip)
            }
            TrimMedia(
                this@TrimMediaSource, name, duration,
                if (portraitRotated) height.toFloat() / width else width.toFloat() / height,
                hasAudio = decoder.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes",
            )
        } finally {
            decoder.release()
        }
    }
}

internal data class TrimMedia(
    val source: TrimMediaSource,
    val title: String,
    val durationMs: Int,
    val aspectRatio: Float,
    val hasAudio: Boolean,
)
