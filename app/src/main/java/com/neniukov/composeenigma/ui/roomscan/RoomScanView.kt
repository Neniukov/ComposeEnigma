package com.neniukov.composeenigma.ui.roomscan

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.ConsoleMessage
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import java.io.IOException

internal enum class RoomScanStatus { Loading, Walking, Exploring, Failed }

internal data class RoomScanFile(val uri: Uri, val extension: String, val camera: List<Double>? = null) {
    companion object {
        fun selected(context: Context, uri: Uri): RoomScanFile? {
            if (uri.scheme != "content") return null
            val filename = try {
                context.contentResolver.query(
                    uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null,
                )?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
            } catch (_: SecurityException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
            val extension = filename?.substringAfterLast('.', "")?.lowercase()
            return when (extension) {
                "ply" -> RoomScanFile(uri, extension, readScanCamera(context, uri))
                "sog" -> RoomScanFile(uri, extension)
                else -> null
            }
        }

        // The optional PLY comment stores position, target, then vertical FOV in viewer coordinates.
        private fun readScanCamera(context: Context, uri: Uri): List<Double>? {
            val header = try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val bytes = ByteArray(4096)
                    var count = 0
                    while (count < bytes.size) {
                        val read = stream.read(bytes, count, bytes.size - count)
                        if (read <= 0) break
                        count += read
                    }
                    bytes.decodeToString(endIndex = count)
                }
            } catch (_: IOException) {
                null
            } catch (_: SecurityException) {
                null
            } ?: return null
            if (!header.startsWith("ply")) return null
            val line = header.substringBefore("end_header").lineSequence()
                .firstOrNull { it.startsWith("comment walkthrough_camera ") } ?: return null
            val values = line.removePrefix("comment walkthrough_camera ").trim().split(Regex("\\s+"))
                .map { it.toDoubleOrNull()?.takeIf(Double::isFinite) ?: return null }
            return values.takeIf { it.size == 7 && it.last() in 30.0..110.0 }
        }
    }
}

internal class RoomScanView(
    context: Context,
    private val scan: RoomScanFile?,
    private val onStatus: (RoomScanStatus) -> Unit,
) : WebView(context) {
    private var running = false
    private var rendererGone = false
    private val entryUrl = if (scan == null) EntryUrl else Uri.parse(EntryUrl).buildUpon().apply {
        appendQueryParameter("scan", scan.extension)
        scan.camera?.let { appendQueryParameter("camera", it.joinToString(",")) }
    }.build().toString()

    init {
        setBackgroundColor(android.graphics.Color.BLACK)
        @Suppress("SetJavaScriptEnabled")
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        settings.blockNetworkLoads = true

        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                request.url.toString() != entryUrl

            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse =
                localAsset(request.url)

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (request.isForMainFrame) onStatus(RoomScanStatus.Failed)
            }

            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                rendererGone = true
                onStatus(RoomScanStatus.Failed)
                return true
            }
        }

        webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(message: ConsoleMessage): Boolean {
                val status = if (message.sourceId().startsWith(Origin)) {
                    when (message.message()) {
                        "EnigmaRoom:walk" -> RoomScanStatus.Walking
                        "EnigmaRoom:fly" -> RoomScanStatus.Exploring
                        "EnigmaRoom:failed" -> RoomScanStatus.Failed
                        else -> null
                    }
                } else null
                if (status == null) return super.onConsoleMessage(message)
                onStatus(status)
                return true
            }
        }
        loadUrl(entryUrl)
    }

    fun setRunning(active: Boolean) {
        if (rendererGone || running == active) return
        running = active
        if (active) {
            onResume()
        } else {
            move(0f, 0f)
            onPause()
        }
    }

    fun move(x: Float, forward: Float) {
        if (!rendererGone) evaluateJavascript("window.enigmaRoom?.move($x,$forward)", null)
    }

    fun reset() {
        if (!rendererGone) evaluateJavascript("window.enigmaRoom?.reset()", null)
    }

    fun dispose() {
        if (!rendererGone) stopLoading()
        destroy()
    }

    private fun localAsset(uri: Uri): WebResourceResponse {
        val path = uri.path
        if (uri.scheme != "https" || uri.host != Host) return missing()
        if (scan != null && path == "/roomscan/imported.${scan.extension}") {
            return try {
                val input = context.contentResolver.openInputStream(scan.uri) ?: return missing()
                WebResourceResponse("application/octet-stream", null, input)
            } catch (_: IOException) {
                missing()
            } catch (_: SecurityException) {
                missing()
            }
        }
        if (path !in Assets) return missing()
        val asset = checkNotNull(path).removePrefix("/")
        val mime = when (asset.substringAfterLast('.')) {
            "html" -> "text/html"
            "js" -> "text/javascript"
            "css" -> "text/css"
            "json" -> "application/json"
            "webp" -> "image/webp"
            else -> "application/octet-stream"
        }
        return try {
            WebResourceResponse(mime, null, context.assets.open(asset))
        } catch (_: IOException) {
            missing()
        }
    }

    private fun missing(): WebResourceResponse =
        WebResourceResponse("text/plain", "UTF-8", 404, "Not Found", emptyMap(), null)

    companion object {
        private const val Host = "appassets.androidplatform.net"
        private const val Origin = "https://$Host/roomscan/"
        private const val EntryUrl = "${Origin}walk.html"
        private val Assets = setOf(
            "/roomscan/walk.html", "/roomscan/walk.js",
            "/roomscan/viewer/index.js", "/roomscan/viewer/index.css",
            "/roomscan/sample/settings.json", "/roomscan/sample/meta.json",
            "/roomscan/sample/means_l.webp", "/roomscan/sample/means_u.webp",
            "/roomscan/sample/scales.webp", "/roomscan/sample/quats.webp", "/roomscan/sample/sh0.webp",
            "/roomscan/sample/shN_centroids.webp", "/roomscan/sample/shN_labels.webp",
            "/roomscan/sample/scene.voxel.json", "/roomscan/sample/scene.voxel.bin",
        )
    }
}
