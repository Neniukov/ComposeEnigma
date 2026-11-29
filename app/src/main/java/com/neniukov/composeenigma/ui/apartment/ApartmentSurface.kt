package com.neniukov.composeenigma.ui.apartment

import android.app.ActivityManager
import android.content.Context
import android.opengl.GLSurfaceView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue

internal enum class TourRenderStatus { Loading, Ready, Failed, Unsupported }

internal data class TourPresentation(
    val stop: ApartmentStop,
    val guiding: Boolean = false,
    val render: TourRenderStatus = TourRenderStatus.Loading,
)

internal class ApartmentSession(initial: ApartmentCamera = ApartmentCamera()) {
    @Volatile var camera = initial
        private set
    @Volatile var surface: ApartmentSurface? = null
        private set

    var presentation by mutableStateOf(TourPresentation(initial.stop))
        private set

    fun attach(view: ApartmentSurface) {
        surface = view
    }

    fun release(view: ApartmentSurface) {
        if (surface === view) surface = null
    }

    fun record(view: ApartmentSurface, pose: ApartmentCamera) {
        if (surface === view) camera = pose
    }

    fun publish(view: ApartmentSurface, state: TourPresentation) {
        if (surface === view) presentation = state
    }

    fun setStatus(status: TourRenderStatus) {
        presentation = TourPresentation(camera.stop, render = status)
    }

    companion object {
        val Saver = Saver<ApartmentSession, FloatArray>(
            save = { session ->
                val pose = session.camera
                floatArrayOf(
                    pose.position.x, pose.position.z, pose.yaw, pose.pitch,
                    if (pose.entranceOpen) 1f else 0f,
                    if (pose.balconyOpen) 1f else 0f,
                )
            },
            restore = { state ->
                ApartmentSession(
                    ApartmentCamera(WalkPoint(state[0], state[1]), state[2], state[3], state[4] > 0f, state[5] > 0f),
                )
            },
        )
    }
}

internal class ApartmentSurface(context: Context, private val session: ApartmentSession) : GLSurfaceView(context) {
    private var lastPresentation: TourPresentation? = null
    private var running = false
    private var reducedMotion = false

    private val apartmentRenderer = ApartmentRenderer(
        context.assets, session.camera,
        onFrame = { camera, guiding, animate ->
            session.record(this, camera)
            val presentation = TourPresentation(camera.stop, guiding, TourRenderStatus.Ready)
            if (lastPresentation != presentation) {
                lastPresentation = presentation
                post { session.publish(this, presentation) }
            }
            if (animate) postOnAnimation { if (running) requestRender() }
        },
        onFailure = {
            lastPresentation = null
            post { session.publish(this, TourPresentation(session.camera.stop, render = TourRenderStatus.Failed)) }
        },
    )

    init {
        setEGLContextClientVersion(3)
        setEGLConfigChooser(8, 8, 8, 8, 24, 0)
        preserveEGLContextOnPause = true
        setRenderer(apartmentRenderer)
        renderMode = RENDERMODE_WHEN_DIRTY
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun setRunning(active: Boolean) {
        if (active == running) return
        running = active
        if (active) {
            onResume()
            requestRender()
        } else {
            move(0f, 0f)
            onPause()
        }
    }

    fun look(dx: Float, dy: Float) = dispatch { look(dx, dy) }
    fun move(strafe: Float, forward: Float) = dispatch { setMotion(strafe, forward) }
    fun guide(stop: ApartmentStop) = dispatch { guide(stop) }
    fun setReducedMotion(reduced: Boolean) {
        if (reduced == reducedMotion) return
        reducedMotion = reduced
        dispatch { reduceMotion(reduced) }
    }

    private fun dispatch(action: ApartmentRenderer.() -> Unit) {
        queueEvent { apartmentRenderer.action() }
        requestRender()
    }

    companion object {
        fun supported(context: Context): Boolean =
            (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager)
                .deviceConfigurationInfo.reqGlEsVersion >= 0x00030000
    }
}
