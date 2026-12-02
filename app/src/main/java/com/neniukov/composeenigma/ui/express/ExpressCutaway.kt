package com.neniukov.composeenigma.ui.express

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.util.lerp
import com.neniukov.composeenigma.ui.theme.ExpressColors as C
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun revealRamp(value: Float, start: Float, end: Float): Float =
    ((value - start) / (end - start)).coerceIn(0f, 1f)

private fun smooth(value: Float): Float = value * value * (3f - 2f * value)

internal fun cabinReveal(phase: Float, cabin: Int): Float {
    val start = 0.665f + (cabin - 1) * 0.076f
    return smooth(revealRamp(phase, start, start + 0.15f))
}

/** Reuses paths and brushes while the opening timeline changes only their coordinates. */
internal class ExpressCutaway(private val width: Float, private val height: Float) {
    private val roof = Path()
    private val grid = Path()
    private val roofPaint = Brush.horizontalGradient(
        listOf(C.Deep, C.CoachRoof, C.DarkTeal, C.Deep),
        startX = -width * 0.18f,
        endX = width * 1.18f,
    )
    private val planPaint = Brush.horizontalGradient(
        listOf(C.CabinFloor, C.Deep, C.CabinFloor),
        startX = width * 0.12f,
        endX = width * 0.88f,
    )
    private val glowRadius = width * 0.19f
    private val glow = Brush.radialGradient(
        0f to C.Brass.copy(alpha = 0.84f),
        0.22f to C.Copper.copy(alpha = 0.38f),
        1f to Color.Transparent,
        center = Offset.Zero,
        radius = glowRadius,
    )
    private val scanDepth = height * 0.20f
    private val scanLight = Brush.verticalGradient(
        0f to Color.Transparent,
        0.74f to C.Patina.copy(alpha = 0.20f),
        0.96f to C.Brass.copy(alpha = 0.58f),
        1f to Color.Transparent,
        startY = -scanDepth,
        endY = 0f,
    )
    private val thin = width * 0.0022f
    private val halo = Stroke(width * 0.0034f)
    private var cx = 0f
    private var cy = 0f
    private var longitudinal = 0f
    private var lateral = 0f
    private var sine = 0f
    private var cosine = 1f

    fun draw(
        scope: DrawScope,
        phase: Float,
        focus: Int,
        selected: List<Berth>,
        guiding: Float,
        capacity: Int,
    ) = with(scope) {
        val wake = revealRamp(phase, 0f, 0.21f)
        val spin = smooth(revealRamp(phase, 0.17f, 0.69f))
        val scan = revealRamp(phase, 0.64f, 0.994f)
        val angle = spin * PI.toFloat() * 0.5f
        sine = sin(angle)
        cosine = cos(angle)
        val finish = smooth(revealRamp(phase, 0.45f, 0.73f))
        cx = width * 0.5f
        cy = height * lerp(0.67f, 0.50f, spin)
        longitudinal = lerp(width * 0.403f, height * 0.452f, spin)
        lateral = width * lerp(0.103f, 0.375f, spin)
        if (phase > 0.21f) {
            drawEtching(finish)
            val hullAlpha = smooth(revealRamp(phase, 0.21f, 0.43f))
            if (spin < 0.998f) {
                quad(point(-1f, -1f), point(1f, -1f), point(1f, 1f), point(-1f, 1f))
                drawPath(roof, planPaint, alpha = hullAlpha)
                drawPath(roof, C.Patina, alpha = hullAlpha * 0.8f, style = halo)
            }
            val interior = smooth(revealRamp(phase, 0.52f, 0.73f))
            if (interior > 0f) drawInterior(interior, focus)
            if (guiding > 0f) {
                drawBerthGuide(selected, minOf(guiding, revealRamp(phase, 0.71f, 0.992f)), capacity)
            }
            drawRoofPanels(phase, hullAlpha)
        }
        if (phase < 0.89f) drawWindowBeacon(phase, wake, focus)
        if (phase in 0.64f..<0.994f) drawScan(scan)
    }

    private fun DrawScope.drawBerthGuide(selected: List<Berth>, progress: Float, capacity: Int) {
        val start = height * 0.083f
        val cabinHeight = height * 0.744f / 3f
        val cabinTop = height * 0.132f
        val half = capacity / 2
        var lastStop = start
        for (berth in selected) {
            val slot = (berth.number - 1) % half
            val y = cabinTop + (berth.cabin - 1 + (slot + 0.5f) / half) * cabinHeight
            lastStop = maxOf(lastStop, y)
        }
        val head = lerp(start, lastStop, progress)
        val spine = cx - width * 0.025f
        drawLine(C.Brass, Offset(spine, start), Offset(spine, head), width * 0.015f, alpha = 0.15f)
        drawLine(C.Brass, Offset(spine, start), Offset(spine, head), thin, alpha = 0.76f)
        for (berth in selected) {
            val index = (berth.number - 1) % capacity
            val y = cabinTop + (berth.cabin - 1 + (index % half + 0.5f) / half) * cabinHeight
            val sweep = revealRamp(head + height * 0.06f * progress, y, y + height * 0.06f)
            if (sweep <= 0f) continue
            val side = if (index >= half) 1f else -1f
            val x = spine + side * width * 0.095f * sweep
            drawLine(C.Brass, Offset(spine, y), Offset(x, y), thin, alpha = 0.87f * sweep)
            drawCircle(C.Brass, width * 0.005f, Offset(spine, y), alpha = sweep)
        }
    }

    private fun point(u: Float, v: Float, rise: Float = 0f): Offset =
        Offset(cx + u * longitudinal * cosine + v * lateral * sine + rise * cosine * 0.22f,
            cy + u * longitudinal * sine - v * lateral * cosine - rise)

    private fun quad(a: Offset, b: Offset, c: Offset, d: Offset) {
        roof.rewind()
        roof.moveTo(a.x, a.y)
        roof.lineTo(b.x, b.y)
        roof.lineTo(c.x, c.y)
        roof.lineTo(d.x, d.y)
        roof.close()
    }

    private fun DrawScope.drawRoofPanels(phase: Float, alpha: Float) {
        if (phase >= 0.93f) return
        for (bay in 0..2) {
            val start = 0.40f + bay * 0.052f
            val hinge = smooth(revealRamp(phase, start, start + 0.40f))
            val angle = hinge * 2.62f
            val panelAlpha = alpha * (1f - revealRamp(hinge, 0.72f, 1f))
            if (panelAlpha <= 0f) continue
            val front = -0.96f + bay * 0.645f
            val rear = front + 0.627f
            val rise = width * 0.14f * sin(angle)
            for (side in -1..1 step 2) {
                val edge = side * 0.975f
                val inner = side * (0.975f - 0.958f * cos(angle))
                val drift = side * hinge * hinge * 0.13f
                val a = point(front, edge + drift, width * 0.025f)
                val b = point(rear, edge + drift, width * 0.025f)
                val c = point(rear - 0.035f * hinge, inner + drift, width * 0.026f + rise)
                val d = point(front + 0.035f * hinge, inner + drift, width * 0.026f + rise)
                quad(a, b, c, d)
                drawPath(roof, roofPaint, alpha = panelAlpha * 0.97f)
                drawPath(roof, C.Patina, alpha = panelAlpha * 0.64f, style = halo)
                drawLine(C.Brass, d, c, strokeWidth = width * 0.005f, alpha = panelAlpha * (0.38f + hinge * 0.4f))
                for (rib in 1..3) {
                    val along = rib * 0.25f
                    drawLine(C.Patina, a + (b - a) * along, d + (c - d) * along,
                        strokeWidth = thin, alpha = panelAlpha * 0.32f)
                }
            }
        }
    }

    private fun DrawScope.drawInterior(alpha: Float, focus: Int) {
        val x = width * 0.125f
        val y = height * 0.048f
        val body = Size(width * 0.75f, height * 0.904f)
        val corner = CornerRadius(width * 0.055f)
        drawRoundRect(C.Patina, Offset(x - width * 0.018f, y + height * 0.014f),
            Size(body.width + width * 0.036f, body.height - height * 0.028f),
            corner, alpha = alpha * 0.22f)
        drawRoundRect(planPaint, Offset(x, y), body, corner, alpha = alpha)
        drawRoundRect(C.Patina, Offset(x, y), body, corner, alpha = alpha * 0.63f, style = halo)
        for (rail in -1..1 step 2) {
            val trackX = cx + rail * width * 0.057f
            drawLine(C.Line, Offset(trackX, y * 1.45f), Offset(trackX, height - y * 1.45f),
                thin, alpha = alpha)
        }
        val first = height * 0.132f
        val cabinHeight = height * 0.744f / 3f
        for (bay in 0..2) {
            val top = first + bay * cabinHeight
            val accent = if (bay + 1 == focus) C.Brass else C.Patina
            for (rail in -1..1 step 2) {
                val outer = cx + rail * width * 0.367f
                val inner = cx + rail * width * 0.062f
                if (bay > 0) drawLine(C.Patina, Offset(outer, top), Offset(inner, top), thin, alpha = alpha * 0.49f)
                drawLine(accent, Offset(outer, top + cabinHeight * 0.30f), Offset(outer, top + cabinHeight * 0.70f),
                    width * 0.008f, cap = StrokeCap.Round, alpha = alpha * 0.88f)
                for (bolt in 0..2) {
                    drawCircle(accent, width * 0.0028f,
                        Offset(outer - rail * width * 0.020f, top + cabinHeight * (0.33f + bolt * 0.17f)),
                        alpha = alpha * 0.72f)
                }
            }
        }
    }

    private fun DrawScope.drawEtching(alpha: Float) {
        if (alpha <= 0f) return
        grid.rewind()
        val margin = width * 0.042f
        for (tick in 0..24) {
            val y = height * (0.065f + tick * 0.036f)
            val length = width * if (tick % 4 == 0) 0.039f else 0.017f
            grid.moveTo(margin, y)
            grid.lineTo(margin + length, y)
            grid.moveTo(width - margin, y)
            grid.lineTo(width - margin - length, y)
        }
        drawPath(grid, C.Patina, alpha = alpha * 0.36f, style = halo)
    }

    private fun DrawScope.drawWindowBeacon(phase: Float, wake: Float, focus: Int) {
        val fade = smooth(revealRamp(phase, 0.55f, 0.89f))
        val strength = smooth(wake) * (1f - fade)
        if (strength <= 0f) return
        val along = -0.51f + (focus - 1) * 0.50f
        val anchor = point(along, -0.31f - sine * 0.67f, width * 0.020f * sine)
        translate(anchor.x, anchor.y) {
            drawCircle(glow, glowRadius, Offset.Zero, alpha = strength)
            drawCircle(C.Brass, width * lerp(0.015f, 0.072f, wake), Offset.Zero, alpha = strength * 0.76f, style = halo)
            drawLine(C.Brass, Offset(-width * 0.091f, 0f), Offset(width * 0.091f, 0f),
                thin, alpha = strength * 0.8f)
            drawLine(C.Brass, Offset(0f, -width * 0.054f), Offset(0f, width * 0.054f),
                thin, alpha = strength * 0.8f)
        }
    }

    private fun DrawScope.drawScan(progress: Float) {
        val y = height * lerp(0.12f, 1.08f, progress)
        val alpha = smooth(revealRamp(progress, 0f, 0.19f)) * (1f - smooth(revealRamp(progress, 0.80f, 1f)))
        translate(top = y) {
            drawRect(scanLight, Offset(width * 0.074f, -scanDepth), Size(width * 0.852f, scanDepth), alpha = alpha)
            drawLine(C.Brass, Offset(width * 0.064f, 0f), Offset(width * 0.936f, 0f),
                strokeWidth = width * 0.005f, alpha = alpha * 0.88f)
            for (side in -1..1 step 2) {
                val point = Offset(width * (0.5f + side * 0.438f), 0f)
                drawCircle(C.Brass, width * 0.015f, point, alpha = alpha * 0.42f)
                drawCircle(C.Brass, width * 0.005f, point, alpha = alpha)
            }
        }
    }
}
