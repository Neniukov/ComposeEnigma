package com.neniukov.composeenigma.ui.apartment

import android.content.res.AssetManager
import android.graphics.BitmapFactory
import android.opengl.GLES30 as GL
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import android.os.SystemClock
import android.util.Log
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.sin

internal class ApartmentRenderer(
    private val assets: AssetManager,
    initialCamera: ApartmentCamera,
    private val onFrame: (ApartmentCamera, Boolean, Boolean) -> Unit,
    private val onFailure: () -> Unit,
) : GLSurfaceView.Renderer {
    private val walk = ApartmentWalk(initialCamera)
    private var strafe = 0f
    private var forward = 0f
    private var reduceMotion = false
    private var previousFrame = 0L
    private var width = 1
    private var height = 1

    private val projection = FloatArray(16)
    private val view = FloatArray(16)
    private val viewProjection = FloatArray(16)
    private val sunProjection = FloatArray(16)
    private val identity = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }
    private val entrance = FloatArray(16)
    private val sliding = FloatArray(16)
    private val sun = Vec3(-.27f, .56f, .79f).unit()

    private var surface: SceneProgram? = null
    private var depth: DepthProgram? = null
    private var shadow: ShadowTarget? = null
    private var meshes: SceneMeshes? = null
    private var panorama = 0
    private var shadowEntry = -1f
    private var shadowBalcony = -1f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        surface = null
        meshes = null
        shadowEntry = -1f
        shadowBalcony = -1f
        previousFrame = 0L
        try {
            GL.glClearColor(.12f, .12f, .11f, 1f)
            GL.glEnable(GL.GL_DEPTH_TEST)
            GL.glDepthFunc(GL.GL_LEQUAL)
            surface = SceneProgram(
                createProgram(
                    assets.open("apartment/scene.vert").bufferedReader().use { it.readText() },
                    assets.open("apartment/scene.frag").bufferedReader().use { it.readText() },
                ),
            )
            depth = DepthProgram(createProgram(ShadowVertex, ShadowFragment))
            shadow = ShadowTarget.create()
            panorama = loadPanorama()
            meshes = SceneMeshes(ApartmentScene())
            val lightView = FloatArray(16)
            val lightLens = FloatArray(16)
            Matrix.setLookAtM(
                lightView, 0,
                sun.x * 22f, sun.y * 22f + 1.1f, sun.z * 22f + 4.6f,
                0f, 1.1f, 4.6f, 0f, 1f, 0f,
            )
            Matrix.orthoM(lightLens, 0, -8f, 8f, -7.8f, 7.8f, 9f, 35f)
            Matrix.multiplyMM(sunProjection, 0, lightLens, 0, lightView, 0)
        } catch (exception: Exception) {
            Log.e(LogTag, "Could not initialize the apartment renderer", exception)
            onFailure()
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        this.width = width.coerceAtLeast(1)
        this.height = height.coerceAtLeast(1)
        val aspect = this.width / this.height.toFloat()
        val vertical = Math.toDegrees((2f * atan(.73f / aspect)).toDouble()).toFloat().coerceIn(49f, 104f)
        Matrix.perspectiveM(projection, 0, vertical, aspect, .065f, 250f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val shader = surface ?: return
        val scene = meshes ?: return
        val now = SystemClock.elapsedRealtimeNanos()
        val seconds = if (previousFrame == 0L) 1f / 60f else ((now - previousFrame) * 1e-9f).coerceIn(0f, .042f)
        previousFrame = now
        val animate = walk.advance(seconds, strafe, forward, reduceMotion)
        updateModels()
        if (shadowEntry != walk.entryProgress || shadowBalcony != walk.balconyProgress) {
            redrawShadow(scene)
        }
        renderScene(shader, scene)
        onFrame(walk.camera, walk.guiding, animate)
        if (!animate) previousFrame = 0L
    }

    fun look(dx: Float, dy: Float) = walk.look(dx, dy)

    fun setMotion(x: Float, y: Float) {
        strafe = x
        forward = y
    }

    fun guide(destination: ApartmentStop) = walk.guide(destination)

    fun reduceMotion(value: Boolean) {
        reduceMotion = value
    }

    private fun updateModels() {
        val swing = smooth(walk.entryProgress) * 94f
        Matrix.setIdentityM(entrance, 0)
        Matrix.translateM(entrance, 0, ApartmentLayout.EntryRight, 0f, 0f)
        Matrix.rotateM(entrance, 0, swing, 0f, 1f, 0f)
        Matrix.setIdentityM(sliding, 0)
        Matrix.translateM(sliding, 0, smooth(walk.balconyProgress) * 1.44f, 0f, 0f)
    }

    private fun redrawShadow(scene: SceneMeshes) {
        val target = shadow ?: return
        val shader = depth ?: return
        GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, target.framebuffer)
        GL.glViewport(0, 0, ShadowTarget.Size, ShadowTarget.Size)
        GL.glDepthMask(true)
        GL.glClear(GL.GL_DEPTH_BUFFER_BIT)
        GL.glUseProgram(shader.id)
        GL.glUniformMatrix4fv(shader.sunProjection, 1, false, sunProjection, 0)
        GL.glEnable(GL.GL_POLYGON_OFFSET_FILL)
        GL.glPolygonOffset(1.7f, 2.4f)
        draw(scene.building, shader.model, identity)
        draw(scene.entrance, shader.model, entrance)
        draw(scene.balcony, shader.model, sliding)
        GL.glDisable(GL.GL_POLYGON_OFFSET_FILL)
        GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, 0)
        shadowEntry = walk.entryProgress
        shadowBalcony = walk.balconyProgress
    }

    private fun renderScene(shader: SceneProgram, scene: SceneMeshes) {
        val camera = walk.camera
        val x = camera.position.x
        val y = walk.eyeHeight
        val z = camera.position.z
        val forward = cos(camera.pitch)
        Matrix.setLookAtM(
            view, 0, x, y, z,
            x + sin(camera.yaw) * forward, y + sin(camera.pitch), z + cos(camera.yaw) * forward,
            0f, 1f, 0f,
        )
        Matrix.multiplyMM(viewProjection, 0, projection, 0, view, 0)
        GL.glViewport(0, 0, width, height)
        GL.glClear(GL.GL_COLOR_BUFFER_BIT or GL.GL_DEPTH_BUFFER_BIT)
        GL.glUseProgram(shader.id)
        GL.glUniformMatrix4fv(shader.viewProjection, 1, false, viewProjection, 0)
        GL.glUniformMatrix4fv(shader.sunProjection, 1, false, sunProjection, 0)
        GL.glUniform3f(shader.eye, x, y, z)
        GL.glUniform3f(shader.sun, sun.x, sun.y, sun.z)
        GL.glActiveTexture(GL.GL_TEXTURE0)
        GL.glBindTexture(GL.GL_TEXTURE_2D, shadow?.texture ?: 0)
        GL.glUniform1i(shader.shadow, 0)
        GL.glUniform1i(shader.hasShadow, if (shadow != null) 1 else 0)
        GL.glActiveTexture(GL.GL_TEXTURE1)
        GL.glBindTexture(GL.GL_TEXTURE_2D, panorama)
        GL.glUniform1i(shader.panorama, 1)

        draw(scene.building, shader.model, identity)
        draw(scene.entrance, shader.model, entrance)
        draw(scene.balcony, shader.model, sliding)
        draw(scene.exterior, shader.model, identity)
        GL.glEnable(GL.GL_BLEND)
        GL.glBlendFunc(GL.GL_SRC_ALPHA, GL.GL_ONE_MINUS_SRC_ALPHA)
        GL.glDepthMask(false)
        draw(scene.fixedGlass, shader.model, identity)
        draw(scene.movingGlass, shader.model, sliding)
        GL.glDepthMask(true)
        GL.glDisable(GL.GL_BLEND)
        GL.glBindVertexArray(0)
    }

    private fun loadPanorama(): Int {
        val bitmap = assets.open("apartment/balcony-panorama.jpg").use {
            checkNotNull(BitmapFactory.decodeStream(it)) { "Could not decode the balcony panorama" }
        }
        val id = IntArray(1)
        GL.glGenTextures(1, id, 0)
        GL.glBindTexture(GL.GL_TEXTURE_2D, id[0])
        try {
            GLUtils.texImage2D(GL.GL_TEXTURE_2D, 0, bitmap, 0)
            GL.glGenerateMipmap(GL.GL_TEXTURE_2D)
            GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_MIN_FILTER, GL.GL_LINEAR_MIPMAP_LINEAR)
            GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_MAG_FILTER, GL.GL_LINEAR)
            GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_WRAP_S, GL.GL_CLAMP_TO_EDGE)
            GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_WRAP_T, GL.GL_CLAMP_TO_EDGE)
        } finally {
            bitmap.recycle()
        }
        return id[0]
    }

    private fun draw(mesh: GpuMesh, location: Int, model: FloatArray) {
        GL.glUniformMatrix4fv(location, 1, false, model, 0)
        GL.glBindVertexArray(mesh.array)
        GL.glDrawArrays(GL.GL_TRIANGLES, 0, mesh.count)
    }

    private fun smooth(value: Float): Float = value * value * (3f - 2f * value)

    companion object {
        private const val LogTag = "ApartmentRenderer"
    }
}

private class SceneMeshes(scene: ApartmentScene) {
    val building = GpuMesh(scene.building)
    val entrance = GpuMesh(scene.entranceLeaf)
    val balcony = GpuMesh(scene.glazedLeaf)
    val fixedGlass = GpuMesh(scene.fixedGlass)
    val movingGlass = GpuMesh(scene.movingGlass)
    val exterior = GpuMesh(scene.exterior)
}

private class GpuMesh(mesh: ApartmentMesh) {
    val array: Int
    val count: Int

    init {
        val values = mesh.vertices()
        count = values.size / ApartmentMesh.Stride
        val bytes = values.size * Float.SIZE_BYTES
        val vertices = ByteBuffer.allocateDirect(bytes).order(ByteOrder.nativeOrder()).asFloatBuffer()
        vertices.put(values).position(0)
        val ids = IntArray(1)
        GL.glGenVertexArrays(1, ids, 0)
        array = ids[0]
        GL.glBindVertexArray(array)
        GL.glGenBuffers(1, ids, 0)
        GL.glBindBuffer(GL.GL_ARRAY_BUFFER, ids[0])
        GL.glBufferData(GL.GL_ARRAY_BUFFER, bytes, vertices, GL.GL_STATIC_DRAW)
        val stride = ApartmentMesh.Stride * Float.SIZE_BYTES
        for (attribute in 0..3) {
            GL.glEnableVertexAttribArray(attribute)
            GL.glVertexAttribPointer(
                attribute, if (attribute == 3) 1 else 3, GL.GL_FLOAT, false, stride,
                attribute * 3 * Float.SIZE_BYTES,
            )
        }
        GL.glBindVertexArray(0)
        GL.glBindBuffer(GL.GL_ARRAY_BUFFER, 0)
    }
}

private class SceneProgram(val id: Int) {
    val model = GL.glGetUniformLocation(id, "uModel")
    val viewProjection = GL.glGetUniformLocation(id, "uViewProjection")
    val sunProjection = GL.glGetUniformLocation(id, "uSunProjection")
    val eye = GL.glGetUniformLocation(id, "uEye")
    val sun = GL.glGetUniformLocation(id, "uSun")
    val shadow = GL.glGetUniformLocation(id, "uShadow")
    val hasShadow = GL.glGetUniformLocation(id, "uHasShadow")
    val panorama = GL.glGetUniformLocation(id, "uPanorama")
}

private class DepthProgram(val id: Int) {
    val model = GL.glGetUniformLocation(id, "uModel")
    val sunProjection = GL.glGetUniformLocation(id, "uSunProjection")
}

private data class ShadowTarget(val framebuffer: Int, val texture: Int) {
    companion object {
        const val Size = 1536

        fun create(): ShadowTarget? {
            val ids = IntArray(1)
            GL.glGenTextures(1, ids, 0)
            val texture = ids[0]
            GL.glBindTexture(GL.GL_TEXTURE_2D, texture)
            GL.glTexImage2D(GL.GL_TEXTURE_2D, 0, GL.GL_DEPTH_COMPONENT24, Size, Size, 0,
                GL.GL_DEPTH_COMPONENT, GL.GL_UNSIGNED_INT, null)
            GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_MIN_FILTER, GL.GL_NEAREST)
            GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_MAG_FILTER, GL.GL_NEAREST)
            GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_WRAP_S, GL.GL_CLAMP_TO_EDGE)
            GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_WRAP_T, GL.GL_CLAMP_TO_EDGE)
            GL.glGenFramebuffers(1, ids, 0)
            val framebuffer = ids[0]
            GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, framebuffer)
            GL.glFramebufferTexture2D(GL.GL_FRAMEBUFFER, GL.GL_DEPTH_ATTACHMENT, GL.GL_TEXTURE_2D, texture, 0)
            GL.glDrawBuffers(1, intArrayOf(GL.GL_NONE), 0)
            GL.glReadBuffer(GL.GL_NONE)
            val complete = GL.glCheckFramebufferStatus(GL.GL_FRAMEBUFFER) == GL.GL_FRAMEBUFFER_COMPLETE
            GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, 0)
            GL.glBindTexture(GL.GL_TEXTURE_2D, 0)
            if (!complete) {
                GL.glDeleteFramebuffers(1, intArrayOf(framebuffer), 0)
                GL.glDeleteTextures(1, intArrayOf(texture), 0)
                Log.w("ApartmentRenderer", "The window shadow buffer is unavailable")
                return null
            }
            return ShadowTarget(framebuffer, texture)
        }
    }
}

private fun createProgram(vertexSource: String, fragmentSource: String): Int {
    fun compile(kind: Int, source: String): Int {
        val shader = GL.glCreateShader(kind)
        GL.glShaderSource(shader, source)
        GL.glCompileShader(shader)
        val status = IntArray(1)
        GL.glGetShaderiv(shader, GL.GL_COMPILE_STATUS, status, 0)
        check(status[0] == GL.GL_TRUE) { GL.glGetShaderInfoLog(shader) }
        return shader
    }
    val vertex = compile(GL.GL_VERTEX_SHADER, vertexSource)
    val fragment = compile(GL.GL_FRAGMENT_SHADER, fragmentSource)
    val id = GL.glCreateProgram()
    GL.glAttachShader(id, vertex)
    GL.glAttachShader(id, fragment)
    GL.glLinkProgram(id)
    val status = IntArray(1)
    GL.glGetProgramiv(id, GL.GL_LINK_STATUS, status, 0)
    GL.glDeleteShader(vertex)
    GL.glDeleteShader(fragment)
    check(status[0] == GL.GL_TRUE) { GL.glGetProgramInfoLog(id) }
    return id
}

private const val ShadowVertex = """#version 300 es
layout(location = 0) in vec3 aPoint;
uniform mat4 uModel;
uniform mat4 uSunProjection;
void main() {
    gl_Position = uSunProjection * uModel * vec4(aPoint, 1.0);
}
"""

private const val ShadowFragment = """#version 300 es
precision mediump float;
void main() {}
"""
