package com.neniukov.composeenigma.ui.alba

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.sin
import com.neniukov.composeenigma.ui.theme.AlbaColors as C

internal class AlbaDrape(private val bounds: Rect) {
    val revealed = Path()
    private val fold = Path()
    private val shade = Path()

    fun place(progress: Float) {
        val height = bounds.height
        val left = bounds.left - 2f
        val right = bounds.right + 2f
        val front = bounds.top + height * (-0.26f + progress * 1.52f)
        val sway = sin(progress * PI).toFloat()

        revealed.rewind()
        revealed.moveTo(left, bounds.top - height)
        revealed.lineTo(right, bounds.top - height)
        revealed.lineTo(right, front - height * 0.13f)
        revealed.traceEdge(front, sway)
        revealed.close()

        fold.rewind()
        val litFront = front - height * 0.023f
        fold.moveTo(right, litFront - height * 0.13f)
        fold.traceEdge(litFront, sway)

        shade.rewind()
        val shadowFront = front + height * 0.025f
        shade.moveTo(right, shadowFront - height * 0.13f)
        shade.traceEdge(shadowFront, sway)
    }

    fun drawFold(scope: DrawScope, progress: Float) = with(scope) {
        val strength = sin(progress * PI).toFloat().coerceAtLeast(0f)
        val height = bounds.height
        drawPath(shade, C.Ink, alpha = 0.12f * strength, style = Stroke(height * 0.072f, cap = StrokeCap.Round))
        drawPath(shade, C.Ink, alpha = 0.10f * strength, style = Stroke(height * 0.038f, cap = StrokeCap.Round))
        drawPath(fold, C.Paper, alpha = 0.19f * strength, style = Stroke(height * 0.038f, cap = StrokeCap.Round))
        drawPath(fold, C.Paper, alpha = 0.27f * strength, style = Stroke(height * 0.012f, cap = StrokeCap.Round))
    }

    private fun Path.traceEdge(front: Float, sway: Float) {
        val width = bounds.width
        val height = bounds.height
        val left = bounds.left
        cubicTo(
            left + width * 0.81f, front - height * (0.17f + 0.12f * sway),
            left + width * 0.70f, front + height * 0.17f * sway,
            left + width * 0.48f, front + height * (0.025f + 0.06f * sway),
        )
        cubicTo(
            left + width * 0.30f, front - height * 0.09f * sway,
            left + width * 0.13f, front + height * (0.07f + 0.05f * sway),
            left - 2f, front + height * 0.12f,
        )
    }
}
