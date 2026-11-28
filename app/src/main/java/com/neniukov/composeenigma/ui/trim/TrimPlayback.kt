package com.neniukov.composeenigma.ui.trim

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal enum class TrimVideoStatus { Preparing, Ready, Failed }

internal sealed interface TrimPreviewRequest {
    val timeMs: Int

    data class Show(override val timeMs: Int, val scrubbing: Boolean) : TrimPreviewRequest
    data class Play(override val timeMs: Int, val run: Int) : TrimPreviewRequest
}

/** Owned by one editor screen. Texture and MediaPlayer callbacks run on the main thread. */
internal class TrimPlayback(private val context: Context, private val source: TrimMediaSource) : TextureView.SurfaceTextureListener {
    private var media: MediaPlayer? = null
    private var output: Surface? = null
    private var attachedTexture: SurfaceTexture? = null
    private var prepared = false
    private var running = false
    private var desired: TrimPreviewRequest? = null
    private var seeking: TrimPreviewRequest? = null
    private var applied: TrimPreviewRequest? = null

    var status by mutableStateOf(TrimVideoStatus.Preparing)
        private set
    var hasFrame by mutableStateOf(false)
        private set

    fun positionFor(request: TrimPreviewRequest): Int? =
        if (running && applied == request) media?.currentPosition else null

    suspend fun open() {
        releasePlayer()
        status = TrimVideoStatus.Preparing
        hasFrame = false
        try {
            withContext(Dispatchers.IO) {
                source.open(context).use { asset ->
                    withContext(Dispatchers.Main.immediate) { prepare(asset) }
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            fail()
        }
    }

    private fun prepare(asset: AssetFileDescriptor) {
        val player = MediaPlayer()
        media = player
        player.setOnPreparedListener {
            if (it == media) {
                prepared = true
                if (output != null) {
                    status = TrimVideoStatus.Ready
                    pump()
                }
            }
        }
        player.setOnSeekCompleteListener { completed ->
            if (completed == media) {
                val request = seeking
                seeking = null
                applied = request
                if (request is TrimPreviewRequest.Play && request == desired && output != null) {
                    completed.start()
                    running = true
                }
                pump()
            }
        }
        player.setOnErrorListener { failed, _, _ ->
            if (failed == media) fail()
            true
        }
        if (asset.declaredLength < 0) player.setDataSource(asset.fileDescriptor)
        else player.setDataSource(asset.fileDescriptor, asset.startOffset, asset.declaredLength)
        player.setSurface(output)
        player.prepareAsync()
    }

    fun submit(request: TrimPreviewRequest) {
        if (request != desired && running) {
            media?.pause()
            running = false
            applied = null
        }
        desired = request
        pump()
    }

    fun suspendPlayback() {
        if (running) media?.pause()
        running = false
        desired = null
        applied = null
    }

    fun close() {
        suspendPlayback()
        releasePlayer()
        output?.release()
        output = null
        attachedTexture = null
    }

    override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) {
        val previousOutput = output
        attachedTexture = texture
        output = Surface(texture)
        media?.setSurface(output)
        previousOutput?.release()
        applied = null
        if (prepared) {
            status = TrimVideoStatus.Ready
            pump()
        }
    }

    override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) = Unit

    override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
        if (attachedTexture !== texture) return true
        attachedTexture = null
        if (running) media?.pause()
        running = false
        media?.setSurface(null)
        output?.release()
        output = null
        applied = null
        hasFrame = false
        if (status != TrimVideoStatus.Failed) status = TrimVideoStatus.Preparing
        return true
    }

    override fun onSurfaceTextureUpdated(texture: SurfaceTexture) {
        if (texture === attachedTexture && prepared) hasFrame = true
    }

    private fun pump() {
        val player = media ?: return
        val request = desired ?: return
        if (!prepared || output == null || seeking != null || request == applied) return

        seeking = request
        player.seekTo(request.timeMs.toLong().coerceIn(0L, (player.duration - 1L).coerceAtLeast(0L)), MediaPlayer.SEEK_CLOSEST)
    }

    private fun fail() {
        releasePlayer()
        status = TrimVideoStatus.Failed
        hasFrame = false
    }

    private fun releasePlayer() {
        media?.release()
        media = null
        prepared = false
        running = false
        seeking = null
        applied = null
    }
}
