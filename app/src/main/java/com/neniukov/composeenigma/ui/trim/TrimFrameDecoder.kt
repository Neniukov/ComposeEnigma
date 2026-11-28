package com.neniukov.composeenigma.ui.trim

import android.media.MediaMetadataRetriever
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext

internal data class TrimThumbnail(
    val image: ImageBitmap,
    val origin: IntOffset = IntOffset.Zero,
    val size: IntSize = IntSize(image.width, image.height),
)

internal class TrimFrameCache {
    private val frames = LruCache<TrimCell, TrimThumbnail>(96)

    var snapshot by mutableStateOf<Map<TrimCell, TrimThumbnail>>(emptyMap())
        private set

    fun hasExact(cell: TrimCell): Boolean = frames.get(cell) != null

    fun put(cell: TrimCell, frame: ImageBitmap) {
        frames.put(cell, TrimThumbnail(frame))
        snapshot = frames.snapshot()
    }
}

@Composable
internal fun rememberTrimFrames(
    source: TrimMediaSource,
    session: TrimSession,
    enabled: Boolean,
    width: () -> Float,
    preferredCellWidth: Float,
): TrimFrameCache {
    val context = LocalContext.current.applicationContext
    val cache = remember(source) { TrimFrameCache() }
    LaunchedEffect(source, session, enabled, preferredCellWidth) {
        if (!enabled) return@LaunchedEffect
        val decoder = MediaMetadataRetriever()
        try {
            withContext(Dispatchers.IO) { source.connect(context, decoder) }
            snapshotFlow { session.requestedFilmCells(width(), preferredCellWidth) }
                .collectLatest { visibleCells ->
                    val center = session.viewport.centerMs
                    for (entry in visibleCells.sortedBy { kotlin.math.abs(it.timeline.sampleMs - center) }) {
                        val cell = entry.source
                        if (cache.hasExact(cell)) continue
                        val bitmap = withContext(Dispatchers.IO) {
                            try {
                                decoder.getScaledFrameAtTime(
                                    cell.sampleMs * 1_000L, MediaMetadataRetriever.OPTION_CLOSEST, 224, 176,
                                )
                            } catch (_: RuntimeException) {
                                null
                            }
                        }
                        if (bitmap != null) cache.put(cell, bitmap.asImageBitmap())
                    }
                }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // The player and import UI report errors opening a clip. The filmstrip
            // keeps its ruler and editing handles available if a decoder fails.
        } finally {
            withContext(NonCancellable + Dispatchers.IO) { decoder.release() }
        }
    }
    return cache
}
