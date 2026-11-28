package com.neniukov.composeenigma.ui.trim

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import com.neniukov.composeenigma.R
import java.io.File
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

internal data class TrimExportRequest(val segments: List<TrimSelection>, val destination: Uri)

internal suspend fun exportTrimSelection(context: Context, media: TrimMedia, request: TrimExportRequest) {
    val (segments, destination) = request
    require(destination != media.source.uri)
    var scratch: File? = null
    var saved = false
    try {
        withContext(Dispatchers.IO) {
            scratch = File.createTempFile("video-trim-", ".mp4", context.cacheDir)
        }
        val file = checkNotNull(scratch)
        encodeTrimSelection(context, media, segments, file)
        withContext(Dispatchers.IO) {
            val output = context.contentResolver.openOutputStream(destination, "wt")
                ?: throw IOException("Could not open the selected destination")
            output.use { target ->
                file.inputStream().use { input ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        target.write(buffer, 0, read)
                    }
                }
            }
            saved = true
        }
    } finally {
        withContext(NonCancellable + Dispatchers.IO) {
            scratch?.delete()
            if (!saved) {
                runCatching { DocumentsContract.deleteDocument(context.contentResolver, destination) }
            }
        }
    }
}

@OptIn(UnstableApi::class)
private suspend fun encodeTrimSelection(
    context: Context,
    media: TrimMedia,
    segments: List<TrimSelection>,
    output: File,
) = withContext(Dispatchers.Main.immediate) {
    val input = media.source.uri ?: Uri.Builder()
        .scheme(ContentResolver.SCHEME_ANDROID_RESOURCE)
        .authority(context.packageName)
        .appendPath(R.raw.trim_darwin_harbour.toString())
        .build()
    val items = segments.map { range ->
        val clip = MediaItem.ClippingConfiguration.Builder()
            .setStartPositionMs(range.startMs.toLong())
            .setEndPositionMs(range.endMs.toLong())
            .build()
        EditedMediaItem.Builder(
            MediaItem.Builder().setUri(input).setClippingConfiguration(clip).build(),
        ).build()
    }
    val sequence = if (media.hasAudio) EditedMediaItemSequence.withAudioAndVideoFrom(items)
    else EditedMediaItemSequence.withVideoFrom(items)
    val composition = Composition.Builder(sequence).build()
    val transformer = Transformer.Builder(context)
        .setVideoMimeType(MimeTypes.VIDEO_H264)
        .setAudioMimeType(MimeTypes.AUDIO_AAC)
        .build()

    try {
        suspendCancellableCoroutine<Unit> { completion ->
            transformer.addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    if (completion.isActive) completion.resume(Unit)
                }

                override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                    if (completion.isActive) completion.resumeWithException(exportException)
                }
            })
            transformer.start(composition, output.absolutePath)
        }
    } finally {
        transformer.removeAllListeners()
        transformer.cancel()
    }
}
