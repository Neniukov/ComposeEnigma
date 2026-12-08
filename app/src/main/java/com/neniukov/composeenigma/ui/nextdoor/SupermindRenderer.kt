package com.neniukov.composeenigma.ui.nextdoor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import com.neniukov.composeenigma.ui.theme.NextDoorColors as C

private const val Tau = (PI * 2).toFloat()

private fun mindCenter(m: NextDoorMotion): Offset {
    val touch = m.light
    return Offset(500f + ((touch?.x ?: 500f) - 500f) * 0.055f, 139f + sin(m.time * 0.65f) * 8f)
}

/** The orbital entity and its links sit behind the roofs, so the city retains depth. */
internal fun DrawScope.supermind(m: NextDoorMotion) {
    val t = m.time
    val center = mindCenter(m)
    val awake = if (m.light != null) 1f else 0.5f
    val answer = m.chapter != DoorChapter.Exploring
    val breath = 0.5f + 0.5f * sin(t * 1.1f)
    doorGlow(center, 350f, C.Plasma, 0.16f + awake * 0.04f)
    doorGlow(center, 180f, C.Electric, 0.12f + breath * 0.07f)

    // Aurora-like magnetic ribbons reach out into the surrounding sky.
    repeat(8) { strand ->
        val path = Path()
        repeat(49) { j ->
            val x = j / 48f * 1000f
            val y = 120f + strand * 14f + sin(x * 0.006f + t * 0.23f + strand * 0.26f) * 65f
            if (j == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, if (strand % 2 == 0) C.Electric.copy(alpha = 0.025f) else C.Plasma.copy(alpha = 0.04f), style = Stroke(11f))
        drawPath(path, C.Electric.copy(alpha = 0.035f), style = Stroke(1f))
    }

    repeat(3) { i ->
        val end = Offset(NextDoorMotion.doorX(i), NextDoorMotion.roofY(i) - 24f)
        val color = C.Opportunities[i]
        val active = i == m.selected
        val path = Path().apply {
            moveTo(center.x, center.y + 52f)
            cubicTo(center.x + (end.x - center.x) * 0.8f, center.y + 30f, end.x, end.y - 100f, end.x, end.y)
        }
        drawPath(path, color.copy(alpha = if (active) 0.25f else 0.09f), style = Stroke(1.3f))
        // Travelling thoughts flow from the intelligence down into each studio.
        repeat(if (active) 4 else 2) { packet ->
            val p = (t * (if (answer) 0.35f else 0.14f) + packet / 4f + i * 0.16f) % 1f
            val u = 1f - p
            val point = center.copy(y = center.y + 52f) * (u * u * u) +
                Offset(center.x + (end.x - center.x) * 0.8f, center.y + 30f) * (3f * u * u * p) +
                Offset(end.x, end.y - 100f) * (3f * u * p * p) + end * (p * p * p)
            doorGlow(point, 18f, color, if (active) 0.3f else 0.1f)
            drawCircle(color.copy(alpha = if (active) 0.9f else 0.4f), if (active) 2.6f else 1.5f, point)
        }
        drawOval(color.copy(alpha = if (active) 0.6f else 0.2f), Offset(end.x - 35f, end.y - 7f), Size(70f, 14f), style = Stroke(1.2f))
    }

    // Three inclined orbits, with foreground and background arcs in different light.
    repeat(3) { orbit ->
        rotate(-22f + orbit * 24f + sin(t * 0.12f) * 5f, center) {
            val rx = 196f + orbit * 18f
            val ry = 35f + orbit * 11f
            val color = if (orbit == 1) C.Electric else C.Plasma
            drawOval(color.copy(alpha = 0.18f), center - Offset(rx, ry), Size(rx * 2f, ry * 2f), style = Stroke(1.1f))
            repeat(3) { satellite ->
                val angle = t * (0.24f + orbit * 0.09f) + satellite * Tau / 3f + orbit
                val p = center + Offset(cos(angle) * rx, sin(angle) * ry)
                doorGlow(p, 22f, color, 0.3f)
                drawCircle(C.Ice.copy(alpha = 0.8f), 2.7f, p)
                drawLine(color.copy(alpha = 0.65f), p - Offset(7f, 0f), p + Offset(7f, 0f), 1f)
            }
        }
    }

    // A luminous sphere made of meridians and pulsing neural nodes.
    val radius = 75f + breath * 4f
    drawCircle(Brush.radialGradient(listOf(C.Electric.copy(alpha = 0.11f), C.Plasma.copy(alpha = 0.08f), C.Background.copy(alpha = 0.78f)), center, radius), radius, center)
    drawCircle(C.Electric.copy(alpha = 0.36f), radius, center, style = Stroke(1.1f))
    repeat(5) { meridian ->
        val angle = t * 0.24f + meridian * PI.toFloat() / 5f
        val width = (cos(angle) * radius).let { if (it < 0f) -it else it }.coerceAtLeast(2f)
        drawOval(C.Electric.copy(alpha = 0.15f), center - Offset(width, radius), Size(width * 2f, radius * 2f), style = Stroke(0.9f))
        val yy = (meridian - 2f) * 24f
        val halfWidth = kotlin.math.sqrt((radius * radius - yy * yy).coerceAtLeast(1f))
        drawOval(C.Plasma.copy(alpha = 0.25f), center + Offset(-halfWidth, yy - 10f), Size(halfWidth * 2f, 20f), style = Stroke(1f))
    }
    repeat(38) { i ->
        val latitude = -1f + 2f * (i + 0.5f) / 38f
        val r = kotlin.math.sqrt(1f - latitude * latitude)
        val angle = i * 2.39996f + t * 0.3f
        val z = sin(angle) * r
        val p = center + Offset(cos(angle) * r * radius, latitude * radius)
        if (z > -0.25f) {
            val alpha = (0.4f + z * 0.5f).coerceIn(0f, 1f)
            drawLine(C.Electric.copy(alpha = alpha * 0.1f), p, center, 0.7f)
            drawCircle(C.Ice.copy(alpha = alpha), 1.5f + z.coerceAtLeast(0f), p)
        }
    }
    // The central lens follows the touch: something in the city is looking back.
    val gaze = m.light?.let { Offset((it.x - 500f) * 0.025f, (it.y - 400f) * 0.012f) } ?: Offset(sin(t * 0.4f) * 5f, 0f)
    val iris = center + gaze
    drawOval(C.Electric.copy(alpha = 0.16f), center - Offset(47f, 21f), Size(94f, 42f))
    drawOval(C.Ice.copy(alpha = 0.6f), center - Offset(47f, 21f), Size(94f, 42f), style = Stroke(1.4f))
    doorGlow(iris, 43f, C.Electric, 0.55f)
    drawCircle(C.Electric.copy(alpha = 0.8f), 17f + breath * 2f, iris, style = Stroke(2f))
    drawCircle(C.Ice, 7f + breath * 2f, iris)
    drawCircle(C.Ice.copy(alpha = 0.7f), 2f, iris + Offset(-4f, -4f))

    // Impossible floating prisms slowly roll above the old rooftops.
    repeat(2) { i ->
        val p = Offset(if (i == 0) 142f else 861f, 190f + sin(t * 0.55f + i * 3f) * 15f)
        val color = if (i == 0) C.Electric else C.Plasma
        doorGlow(p, 80f, color, 0.12f)
        rotate(sin(t * 0.3f + i) * 13f, p) {
            val outline = Path().apply {
                moveTo(p.x, p.y - 32f); lineTo(p.x + 19f, p.y)
                lineTo(p.x, p.y + 36f); lineTo(p.x - 19f, p.y); close()
            }
            drawPath(outline, color.copy(alpha = 0.09f))
            drawPath(outline, color.copy(alpha = 0.65f), style = Stroke(1.4f))
            drawLine(color.copy(alpha = 0.4f), p - Offset(0f, 32f), p + Offset(0f, 36f), 1f)
            drawLine(color.copy(alpha = 0.4f), p - Offset(19f, 0f), p + Offset(19f, 0f), 1f)
        }
    }
}

/** Holograms on the facades and a magnetic field under the traveller's feet. */
internal fun DrawScope.futureStreet(m: NextDoorMotion) {
    val t = m.time
    repeat(3) { i ->
        val color = C.Opportunities[i]
        val x = 72f + i * 310f
        val top = NextDoorMotion.roofY(i)
        val active = i == m.selected
        val alpha = if (active) 0.7f else 0.2f
        drawLine(color.copy(alpha = alpha), Offset(x - 6f, top + 4f), Offset(x + 247f, top + 4f), 1.8f)
        drawLine(color.copy(alpha = alpha * 0.45f), Offset(x + 246f, top + 16f), Offset(x + 246f, 709f), 1.2f)
        // A scan line travels up the studio, with discrete encoded marks along its edge.
        val scan = 706f - ((t * 0.09f + i * 0.32f) % 1f) * (700f - top)
        drawLine(color.copy(alpha = alpha * 0.11f), Offset(x + 4f, scan), Offset(x + 241f, scan), 8f)
        drawLine(color.copy(alpha = alpha * 0.4f), Offset(x + 4f, scan), Offset(x + 241f, scan), 0.8f)
        repeat(9) { mark ->
            val yy = top + 44f + mark * 32f
            drawLine(color.copy(alpha = alpha * (0.4f + 0.3f * sin(t + mark))), Offset(x + 8f, yy), Offset(x + 12f + (mark % 3) * 3f, yy), 1.5f)
        }
    }

    // Perspective floor grid is deliberately faint so the shoes remain readable.
    repeat(11) { i ->
        drawLine(C.Electric.copy(alpha = 0.055f), Offset(500f + (i - 5) * 37f, 724f), Offset(500f + (i - 5) * 230f, 986f), 0.8f)
    }
    repeat(7) { i ->
        val p = (i / 7f + t * 0.035f) % 1f
        val y = 724f + p * p * 266f
        drawLine(C.Electric.copy(alpha = 0.03f + p * 0.035f), Offset(20f, y), Offset(980f, y), 0.8f)
    }
    val floor = Offset(m.heroX, 827f)
    val accent = C.Opportunities[m.selected]
    doorGlow(floor, 125f, accent, 0.09f)
    drawOval(accent.copy(alpha = 0.28f), floor - Offset(62f, 15f), Size(124f, 30f), style = Stroke(1.2f))
    repeat(8) { i ->
        val angle = i * Tau / 8f + t * 0.32f
        val p = floor + Offset(cos(angle) * 63f, sin(angle) * 16f)
        drawCircle(accent.copy(alpha = 0.6f), 1.8f, p)
    }
    m.light?.let { touch ->
        repeat(3) { i ->
            val phase = (t * 0.55f + i / 3f) % 1f
            val radius = 18f + phase * 110f
            drawCircle(C.Electric.copy(alpha = (1f - phase) * 0.3f), radius, touch, style = Stroke(1f))
        }
        val end = Offset(m.heroX, 810f)
        val path = Path().apply {
            moveTo(touch.x, touch.y)
            cubicTo(touch.x + sin(t) * 50f, touch.y - 90f, end.x + 100f, end.y - 60f, end.x, end.y)
        }
        drawPath(path, C.Electric.copy(alpha = 0.35f), style = Stroke(1.4f, cap = StrokeCap.Round))
    }
}
