package com.neniukov.composeenigma.ui.darkroom

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

internal const val DARKROOM_WIDTH = 360f
internal const val DARKROOM_HEIGHT = 404f
internal const val EMULSION_COLUMNS = 36
internal const val EMULSION_ROWS = 44

internal enum class PrintStage { Fresh, Developing, Ready, Lifted }

internal class DarkroomMotion {
    private val emulsion = FloatArray(EMULSION_COLUMNS * EMULSION_ROWS)
    private val mottling = FloatArray(emulsion.size) { index ->
        val x = (index % EMULSION_COLUMNS).toFloat()
        val y = (index / EMULSION_COLUMNS).toFloat()
        0.94f + 0.06f * sin(x * 0.73f + y * 0.38f) + 0.04f * sin(y * 0.95f - x * 0.41f)
    }
    private var autoPasses = 0
    private var liftingByHand = false
    private var liftTarget = 0f
    private var liftVelocity = 0f
    private var washTime = WASH_DURATION
    private var pendingDirection: Offset? = null

    var stage by mutableStateOf(PrintStage.Fresh)
        private set
    var progress by mutableFloatStateOf(0f)
        private set
    var animating by mutableStateOf(false)
        private set
    var frame by mutableIntStateOf(0)
        private set

    var direction = Offset(0f, 1f)
        private set
    var tilt = Offset.Zero
        private set
    var lift = 0f
        private set
    var dripTime = DRIP_END
        private set

    val waveStrength: Float
        get() = (washTime * 10f).coerceIn(0f, 1f) *
            ((WASH_DURATION - washTime) * 5f).coerceIn(0f, 1f)

    fun nudge(drag: Offset, startPass: Boolean) {
        val distance = drag.getDistance()
        if (distance < 0.5f || stage == PrintStage.Lifted || lift > 0f) return
        if (startPass) {
            val heading = drag / distance
            if (washTime >= WASH_DURATION) {
                startWash(heading)
            } else if (stage == PrintStage.Developing) {
                pendingDirection = heading
            }
        }
        tilt = (tilt + drag * 0.013f).let {
            Offset(it.x.coerceIn(-1f, 1f), it.y.coerceIn(-1f, 1f))
        }
        animating = true
    }

    fun agitate() {
        if (stage == PrintStage.Ready || stage == PrintStage.Lifted) return
        autoPasses = 3
        if (washTime >= WASH_DURATION) startWash(Offset(0.21f, 0.98f))
    }

    private fun startWash(heading: Offset) {
        direction = heading
        washTime = 0f
        if (stage == PrintStage.Fresh) stage = PrintStage.Developing
        animating = true
    }

    fun pullPrint(fraction: Float) {
        if (stage != PrintStage.Ready) return
        liftingByHand = true
        liftVelocity = 0f
        lift = fraction.coerceIn(0f, 0.92f)
        frame++
    }

    fun releasePrint() {
        if (!liftingByHand) return
        liftingByHand = false
        if (lift >= 0.28f) liftPrint() else animating = true
    }

    fun cancelPull() {
        if (!liftingByHand) return
        liftingByHand = false
        animating = true
    }

    fun liftPrint() {
        if (stage != PrintStage.Ready) return
        liftingByHand = false
        liftTarget = 1f
        dripTime = -0.18f
        stage = PrintStage.Lifted
        animating = true
    }

    fun newPrint() {
        emulsion.fill(0f)
        stage = PrintStage.Fresh
        progress = 0f
        animating = false
        autoPasses = 0
        washTime = WASH_DURATION
        pendingDirection = null
        tilt = Offset.Zero
        lift = 0f
        liftTarget = 0f
        liftVelocity = 0f
        liftingByHand = false
        dripTime = DRIP_END
        frame++
    }

    fun advanceFrame(seconds: Float, durationScale: Float) {
        if (durationScale > 0f) {
            advance((seconds / durationScale).coerceAtMost(0.04f))
            return
        }
        if (stage == PrintStage.Developing) completeDevelopment()
        washTime = WASH_DURATION
        tilt = Offset.Zero
        if (!liftingByHand) {
            lift = liftTarget
            liftVelocity = 0f
        }
        dripTime = DRIP_END
        animating = false
        frame++
    }

    fun advance(seconds: Float) {
        if (washTime < WASH_DURATION) {
            washTime = (washTime + seconds).coerceAtMost(WASH_DURATION)
            if (stage == PrintStage.Developing) exposeEmulsion(seconds)
            tilt += direction * (waveStrength * seconds * 0.85f)
            if (washTime == WASH_DURATION && stage == PrintStage.Developing) {
                autoPasses = (autoPasses - 1).coerceAtLeast(0)
                val next = pendingDirection ?: (-direction).takeIf { autoPasses > 0 }
                pendingDirection = null
                if (next != null) startWash(next)
            }
        }

        tilt *= exp(-4.8f * seconds)
        if (tilt.getDistance() < 0.003f) tilt = Offset.Zero

        if (!liftingByHand) {
            liftVelocity += ((liftTarget - lift) * 76f - liftVelocity * 13f) * seconds
            lift = (lift + liftVelocity * seconds).coerceIn(0f, 1.03f)
            if (abs(lift - liftTarget) < 0.002f && abs(liftVelocity) < 0.025f) {
                lift = liftTarget
                liftVelocity = 0f
            }
        }

        dripTime = (dripTime + seconds).coerceAtMost(DRIP_END)
        animating = washTime < WASH_DURATION || tilt != Offset.Zero ||
            (!liftingByHand && (lift != liftTarget || liftVelocity != 0f)) || dripTime < DRIP_END
        frame++
    }

    private fun exposeEmulsion(seconds: Float) {
        var sum = 0f
        for (row in 0 until EMULSION_ROWS) {
            val y = (row + 0.5f) / EMULSION_ROWS * 2f - 1f
            for (column in 0 until EMULSION_COLUMNS) {
                val x = (column + 0.5f) / EMULSION_COLUMNS * 2f - 1f
                val index = row * EMULSION_COLUMNS + column
                val distance = waveDistance(x, y)
                val wetness = (1f - abs(distance) / 0.36f).coerceAtLeast(0f)
                val developed = (emulsion[index] + wetness * seconds * 3.1f * mottling[index]).coerceAtMost(1f)
                emulsion[index] = developed
                sum += developed
            }
        }
        progress = sum / emulsion.size
        if (progress >= 0.984f) completeDevelopment()
    }

    private fun completeDevelopment() {
        emulsion.fill(1f)
        progress = 1f
        autoPasses = 0
        pendingDirection = null
        stage = PrintStage.Ready
    }

    fun waveDistance(x: Float, y: Float): Float {
        val across = x * direction.y - y * direction.x
        val front = washTime / WASH_DURATION * 3.9f - 1.95f
        return x * direction.x + y * direction.y - front +
            0.10f * sin(across * 5.2f + washTime * 5f) + 0.035f * sin(across * 14f - washTime * 8f)
    }

    fun copyEmulsionMask(pixels: IntArray) {
        for (index in emulsion.indices) {
            val exposed = emulsion[index]
            val opacity = exposed * (0.70f + 0.30f * exposed)
            pixels[index] = (opacity * 255f + 0.5f).toInt() shl 24
        }
    }

    private companion object {
        const val WASH_DURATION = 1.45f
        const val DRIP_END = 1.3f
    }
}
