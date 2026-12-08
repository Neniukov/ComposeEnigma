package com.neniukov.composeenigma.ui.nextdoor

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import com.neniukov.composeenigma.ui.theme.NextDoorColors as C

@Composable
internal fun NextDoorStreet(motion: NextDoorMotion, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val unit = min(size.width / 1000f, size.height / 1000f)
        translate((size.width - 1000f * unit) / 2f, (size.height - 1000f * unit) / 2f) {
            scale(unit, unit, Offset.Zero) { street(motion) }
        }
    }
}

@Composable
internal fun NextDoorCover(modifier: Modifier = Modifier) {
    val still = remember { NextDoorMotion() }
    Canvas(modifier) {
        drawRect(C.Background)
        scale(size.width / 1000f, size.height / 1000f, Offset.Zero) {
            street(still)
        }
    }
}

private fun DrawScope.street(m: NextDoorMotion) {
    val t = m.time
    glow(Offset(500f, 450f), 530f, C.Lilac, 0.13f)
    glow(Offset(230f, 680f), 380f, C.Teal, 0.08f)
    // Distant roofs and stars behind the intelligence hovering over the city.
    repeat(42) { i ->
        val x = (i * 137.51f + 15f) % 1000f
        val y = (i * 83.17f) % 560f
        drawCircle(C.White.copy(alpha = 0.14f + 0.2f * (0.5f + 0.5f * sin(t * 0.6f + i))), if (i % 6 == 0) 2f else 1f, Offset(x, y))
    }
    repeat(13) { i ->
        val x = i * 87f - 55f - (m.heroX - 500f) * 0.025f
        val top = 400f + sin(i * 4.3f) * 90f
        drawRect(C.Sky.copy(alpha = 0.55f), Offset(x, top), Size(78f, 720f - top))
        repeat(3) { row ->
            repeat(3) { col ->
                drawRect(C.Muted.copy(alpha = if ((i + row + col) % 3 == 0) 0.17f else 0.035f), Offset(x + 12f + col * 19f, top + 24f + row * 36f), Size(6f, 11f))
            }
        }
    }
    supermind(m)
    // Pavement fades into the night; reflections are broken into thin wet streaks.
    drawRect(Brush.verticalGradient(listOf(C.Sky.copy(alpha = 0.8f), C.Background), 714f, 1000f), Offset(0f, 714f), Size(1000f, 286f))
    drawLine(C.Edge.copy(alpha = 0.35f), Offset(0f, 719f), Offset(1000f, 719f), 2f)
    repeat(3) { i -> building(i, m) }
    futureStreet(m)
    repeat(64) { i ->
        val x = (i * 79.7f) % 1060f - 30f
        val y = 740f + (i * 47.8f) % 200f
        val col = C.Opportunities[((x / 333f).toInt()).coerceIn(0, 2)]
        val shimmer = 0.035f + 0.055f * (0.5f + 0.5f * sin(t + i))
        drawLine(col.copy(alpha = shimmer), Offset(x, y), Offset(x + 10f + i % 5 * 8f, y), 1.4f)
    }
    streetLamp(48f, 700f, t)
    // Foreground cobble joints and small leaves make the street feel hand-built.
    repeat(5) { i ->
        drawLine(C.Edge.copy(alpha = 0.12f), Offset(0f, 848f + i * 38f), Offset(1000f, 848f + i * 38f), 1f)
    }
    repeat(20) { i ->
        val x = (i * 167f) % 1000f
        val y = 760f + (i * 39f) % 200f
        drawLine(C.Amber.copy(alpha = 0.16f), Offset(x, y), Offset(x + 5f, y - 2f), 2f, StrokeCap.Round)
    }
    val arrival = if (m.chapter == DoorChapter.Welcomed) (m.chapterTime / 2.3f).coerceIn(0f, 1f) else 0f
    val heroY = 818f - arrival * 82f
    val heroScale = 1f - arrival * 0.4f
    if (arrival < 1f) {
        translate(m.heroX, heroY) {
            scale(heroScale, heroScale, Offset.Zero) { hero(m, 1f - arrival) }
        }
    }
    if (m.chapter == DoorChapter.Flying) paperPlane(m)
    if (m.chapter == DoorChapter.Welcomed) {
        val door = Offset(NextDoorMotion.doorX(m.selected), 690f)
        glow(door, 180f + arrival * 380f, C.Amber, 0.2f + arrival * 0.15f)
        repeat(26) { i ->
            val age = (m.chapterTime * 0.24f + i / 26f) % 1f
            val x = door.x + sin(i * 2.4f) * (40f + age * 190f)
            val y = 730f - age * 430f
            drawCircle(C.Amber.copy(alpha = (1f - age) * 0.8f), 1.6f + i % 3, Offset(x, y))
        }
    }
    m.light?.let { p ->
        glow(p, 205f, C.Amber, 0.14f)
        drawCircle(C.Amber.copy(alpha = 0.35f), 32f, p, style = Stroke(1.3f))
        drawCircle(C.White.copy(alpha = 0.75f), 3f, p)
        drawLine(Brush.linearGradient(listOf(C.Amber.copy(alpha = 0.04f), C.Amber.copy(alpha = 0.28f)), Offset(m.heroX, 745f), p), Offset(m.heroX + 20f * m.facing, 745f), p, 1.5f)
    }
    // Slow fireflies drift independently of the touch light.
    repeat(15) { i ->
        val p = Offset((i * 173f + sin(t * 0.3f + i) * 22f) % 1000f, 330f + (i * 97f) % 460f + sin(t * 0.7f + i) * 12f)
        val alpha = 0.15f + 0.35f * (0.5f + 0.5f * sin(t + i * 3f))
        glow(p, 9f, C.Amber, alpha * 0.4f)
        drawCircle(C.Amber.copy(alpha = alpha), 1.5f, p)
    }
}

private fun DrawScope.building(index: Int, m: NextDoorMotion) {
    val x = 72f + index * 310f
    val top = NextDoorMotion.roofY(index)
    val w = 246f
    val color = C.Opportunities[index]
    val selected = index == m.selected
    val status = m.companyStatus(index)
    val response = status == CompanySearchStatus.ApplicationSent ||
        selected && m.chapter == DoorChapter.Flying && m.chapterTime > 2.2f
    val emphasis = when {
        selected -> 1f
        status != CompanySearchStatus.New -> 0.68f
        else -> 0.28f
    }
    val window = NextDoorMotion.window(index)
    glow(window, if (selected) 200f else 110f, color, 0.12f * emphasis)
    // Narrow right wall and roof bevel give each miniature real depth.
    polygon(C.Shadow, Offset(x + w, top), Offset(x + w + 26f, top - 17f), Offset(x + w + 26f, 696f), Offset(x + w, 716f))
    polygon(C.Edge, Offset(x - 7f, top), Offset(x + 19f, top - 18f), Offset(x + w + 31f, top - 18f), Offset(x + w + 5f, top))
    drawRect(Brush.horizontalGradient(listOf(C.Facade, C.Sky), x, x + w), Offset(x, top), Size(w, 716f - top))
    drawLine(C.Edge, Offset(x, top), Offset(x, 716f), 2f)
    drawRect(C.Shadow, Offset(x - 8f, top + 5f), Size(w + 16f, 10f))
    drawLine(C.Muted.copy(alpha = 0.2f), Offset(x - 8f, top + 4f), Offset(x + w + 8f, top + 4f), 2f)
    // Thin brick courses and drainpipe.
    repeat(12) { r ->
        val y = top + 28f + r * 31f
        if (y < 708f) {
            drawLine(C.Muted.copy(alpha = 0.055f), Offset(x + 3f, y), Offset(x + w - 3f, y), 1f)
            repeat(4) { c ->
                val bx = x + 18f + c * 62f + (r % 2) * 26f
                if (bx < x + w - 8f) drawLine(C.Muted.copy(alpha = 0.04f), Offset(bx, y), Offset(bx, y + 30f), 1f)
            }
        }
    }
    drawLine(C.Edge, Offset(x + w - 12f, top + 15f), Offset(x + w - 12f, 713f), 4f)
    repeat(2) { row ->
        repeat(2) { col ->
            val wx = x + 30f + col * 115f
            val wy = top + 25f + row * 100f
            val lit = row == 1 || response || (index + col) % 3 == 0
            val alpha = if (response) (0.6f + 0.15f * sin(m.time * 2f + row + col)) else if (selected) 0.72f else 0.2f
            if (lit) glow(Offset(wx + 34f, wy + 43f), 78f, color, alpha * 0.22f)
            drawRoundRect(C.Shadow, Offset(wx - 5f, wy - 5f), Size(78f, 91f), CornerRadius(3f))
            drawRect(if (lit) Brush.verticalGradient(listOf(color.copy(alpha = alpha), color.copy(alpha = alpha * 0.25f)), wy, wy + 78f) else Brush.verticalGradient(listOf(C.Glass, C.Shadow)), Offset(wx, wy), Size(68f, 78f))
            if (lit) {
                // Curtains and a tiny desk silhouette inside each studio.
                drawRect(C.White.copy(alpha = 0.1f), Offset(wx + 4f, wy), Size(13f, 78f))
                drawRect(C.Shadow.copy(alpha = 0.6f), Offset(wx + 17f, wy + 59f), Size(45f, 5f))
                drawRect(C.Shadow.copy(alpha = 0.55f), Offset(wx + 27f, wy + 40f), Size(21f, 17f))
            }
            drawLine(C.Edge, Offset(wx + 34f, wy), Offset(wx + 34f, wy + 78f), 3f)
            drawLine(C.Edge, Offset(wx, wy + 31f), Offset(wx + 68f, wy + 31f), 3f)
            drawRect(C.Edge, Offset(wx - 7f, wy + 79f), Size(82f, 5f))
        }
    }
    val dx = NextDoorMotion.doorX(index)
    // Illuminated transom, recessed door and a little step.
    drawRoundRect(C.Shadow, Offset(dx - 39f, 587f), Size(78f, 128f), CornerRadius(34f, 34f))
    drawRoundRect(color.copy(alpha = if (response) 0.95f else 0.23f * emphasis), Offset(dx - 30f, 597f), Size(60f, 113f), CornerRadius(27f, 27f))
    if (!response) {
        drawRect(C.Shadow, Offset(dx - 26f, 634f), Size(52f, 76f))
        drawRect(C.Glass, Offset(dx - 20f, 641f), Size(40f, 58f))
        drawCircle(color.copy(alpha = 0.7f), 2.5f, Offset(dx + 15f, 671f))
    } else {
        glow(Offset(dx, 670f), 110f, color, 0.25f)
        polygon(color.copy(alpha = 0.12f), Offset(dx - 29f, 710f), Offset(dx + 29f, 710f), Offset(dx + 112f, 857f), Offset(dx - 112f, 857f))
    }
    drawRect(C.Edge, Offset(dx - 48f, 711f), Size(96f, 7f))
    drawRect(C.Sky, Offset(dx - 55f, 718f), Size(110f, 6f))
    // Neon lintel. The selected studio has a gently breathing halo.
    val signY = 565f
    glow(Offset(dx, signY), 80f, color, emphasis * (0.1f + 0.025f * sin(m.time * 1.7f)))
    drawRoundRect(C.Shadow, Offset(dx - 65f, signY - 12f), Size(130f, 27f), CornerRadius(4f))
    drawRoundRect(color.copy(alpha = emphasis * 0.7f), Offset(dx - 65f, signY - 12f), Size(130f, 27f), CornerRadius(4f), style = Stroke(1f))
    // Abstract logo marks instead of tiny illegible lettering.
    repeat(3) { j ->
        drawLine(color.copy(alpha = emphasis), Offset(dx - 25f + j * 20f, signY + 4f), Offset(dx - 15f + j * 20f, signY - 4f), 3f, StrokeCap.Round)
    }
    val progressColor = if (status == CompanySearchStatus.ApplicationSent) C.Amber else color
    val progressY = 585f
    drawLine(C.Line.copy(alpha = emphasis * 0.75f), Offset(dx - 13f, progressY), Offset(dx + 13f, progressY), 2f)
    repeat(3) { stage ->
        val complete = status.ordinal > stage
        val point = Offset(dx - 13f + stage * 13f, progressY)
        if (complete) glow(point, 25f, progressColor, 0.28f * emphasis)
        drawCircle(
            if (complete) progressColor.copy(alpha = emphasis) else C.Line.copy(alpha = 0.8f),
            if (complete) 3.1f else 2.1f,
            point,
        )
    }
    repeat(17) { r ->
        val ry = 738f + r * 9f
        val rw = 30f + r * 3f + sin(r * 2f + m.time) * 13f
        drawLine(color.copy(alpha = emphasis * (0.12f - r * 0.0055f)), Offset(dx - rw, ry), Offset(dx + rw, ry), 3f, StrokeCap.Round)
    }
    // Rooftop antenna and chimney.
    drawRect(C.Sky, Offset(x + 38f, top - 50f), Size(28f, 33f))
    drawLine(C.Edge, Offset(x + 190f, top - 18f), Offset(x + 190f, top - 66f), 2f)
    drawLine(C.Edge, Offset(x + 173f, top - 50f), Offset(x + 207f, top - 50f), 2f)
    repeat(3) { i ->
        val age = (m.time * 0.13f + i / 3f) % 1f
        glow(Offset(x + 51f + sin(age * 4f + index) * 15f, top - 53f - age * 85f), 12f + age * 18f, C.Muted, (1f - age) * 0.035f)
    }
}

private fun DrawScope.hero(m: NextDoorMotion, alpha: Float) {
    val moving = (abs(m.speed) / 75f).coerceIn(0f, 1f)
    val swing = sin(m.stride) * 15f * moving
    val bounce = abs(cos(m.stride)) * 3f * moving + sin(m.time * 2f) * 1.2f
    drawOval(C.Shadow.copy(alpha = alpha * 0.7f), Offset(-38f, -4f), Size(76f, 14f))
    glow(Offset(0f, -32f), 92f, C.Amber, 0.075f * alpha)
    scale(m.facing, 1f, Offset.Zero) {
        translate(0f, -bounce) {
            fun limb(color: Color, from: Offset, to: Offset, width: Float) = drawLine(color.copy(alpha = alpha), from, to, width, StrokeCap.Round)
            limb(C.Trousers.copy(alpha = 0.65f), Offset(-6f, -47f), Offset(-10f - swing, -9f), 13f)
            limb(C.White, Offset(-12f - swing, -5f), Offset(1f - swing, -5f), 9f)
            limb(C.Trousers, Offset(7f, -47f), Offset(8f + swing, -9f), 14f)
            limb(C.White, Offset(6f + swing, -5f), Offset(22f + swing, -5f), 9f)
            // Backpack lags behind the stride; jacket catches a warm rim light.
            drawRoundRect(C.Backpack.copy(alpha = alpha), Offset(-29f - swing * 0.08f, -92f), Size(25f, 44f), CornerRadius(9f))
            drawLine(C.Teal.copy(alpha = 0.45f * alpha), Offset(-25f, -85f), Offset(-25f, -61f), 2f)
            drawRoundRect(Brush.horizontalGradient(listOf(C.Coat.copy(alpha = alpha), C.Amber.copy(alpha = alpha)), -14f, 17f), Offset(-16f, -96f), Size(37f, 53f), CornerRadius(14f, 10f))
            drawLine(C.Backpack.copy(alpha = alpha), Offset(-6f, -92f), Offset(-9f, -55f), 5f, StrokeCap.Round)
            limb(C.Coat, Offset(13f, -84f), Offset(24f - swing * 0.55f, -57f), 10f)
            drawCircle(C.Skin.copy(alpha = alpha), 5.5f, Offset(24f - swing * 0.55f, -55f))
            drawRoundRect(C.Skin.copy(alpha = alpha), Offset(-5f, -108f), Size(13f, 18f), CornerRadius(5f))
            drawOval(C.Skin.copy(alpha = alpha), Offset(-17f, -139f), Size(40f, 41f))
            drawCircle(C.Skin.copy(alpha = alpha), 5f, Offset(23f, -116f))
            drawOval(C.Hair.copy(alpha = alpha), Offset(-20f, -145f), Size(43f, 24f))
            drawRoundRect(C.Hair.copy(alpha = alpha), Offset(-19f, -136f), Size(12f, 28f), CornerRadius(7f))
            drawCircle(C.Hair.copy(alpha = alpha), 2f, Offset(13f, -121f))
            drawLine(C.Hair.copy(alpha = 0.4f * alpha), Offset(13f, -109f), Offset(18f, -110f), 1.5f, StrokeCap.Round)
            // Short scarf trails away from the direction of travel.
            drawRoundRect(C.Teal.copy(alpha = alpha), Offset(-12f, -100f), Size(33f, 7f), CornerRadius(3f))
            limb(C.Teal, Offset(-10f, -97f), Offset(-29f, -88f + sin(m.stride) * 3f), 6f)
        }
    }
}

private fun DrawScope.paperPlane(m: NextDoorMotion) {
    val p = (m.chapterTime / 2.2f).coerceIn(0f, 1f)
    if (p >= 1f) return
    val start = m.planeStart
    val end = NextDoorMotion.window(m.selected)
    fun point(at: Float): Offset {
        val u = 1f - at
        return start * (u * u) + Offset(500f, 90f) * (2f * u * at) + end * (at * at)
    }
    repeat(28) { i ->
        val a = (p - i * 0.012f).coerceAtLeast(0f)
        val b = (a - 0.012f).coerceAtLeast(0f)
        drawLine(C.Amber.copy(alpha = (1f - i / 28f) * 0.6f), point(a), point(b), 2.5f, StrokeCap.Round)
    }
    val pos = point(p)
    glow(pos, 42f, C.Amber, 0.25f)
    translate(pos.x, pos.y) {
        val tangent = point((p + 0.01f).coerceAtMost(1f)) - pos
        rotate(atan2(tangent.y, tangent.x) * 180f / Math.PI.toFloat(), Offset.Zero) {
            polygon(C.White, Offset(-19f, -10f), Offset(22f, 0f), Offset(-15f, 14f), Offset(-6f, 1f))
            polygon(C.Amber, Offset(-6f, 1f), Offset(22f, 0f), Offset(-15f, 14f))
            drawLine(C.Shadow.copy(alpha = 0.35f), Offset(-6f, 1f), Offset(22f, 0f), 1f)
        }
    }
}

private fun DrawScope.streetLamp(x: Float, y: Float, t: Float) {
    drawLine(C.Shadow, Offset(x, y), Offset(x, y - 230f), 8f, StrokeCap.Round)
    drawLine(C.Edge, Offset(x - 2f, y), Offset(x - 2f, y - 230f), 2f)
    drawLine(C.Edge, Offset(x - 2f, y - 230f), Offset(x + 30f, y - 230f), 5f, StrokeCap.Round)
    val light = Offset(x + 30f, y - 220f)
    glow(light, 100f, C.Amber, 0.15f + sin(t) * 0.015f)
    polygon(C.Amber.copy(alpha = 0.035f), light + Offset(-9f, 0f), light + Offset(9f, 0f), Offset(x + 110f, y + 30f), Offset(x - 80f, y + 30f))
    drawRoundRect(C.Amber, light - Offset(13f, 4f), Size(26f, 8f), CornerRadius(3f))
    drawOval(C.Amber.copy(alpha = 0.07f), Offset(x - 65f, y + 10f), Size(190f, 24f))
}

internal fun DrawScope.doorGlow(center: Offset, radius: Float, color: Color, alpha: Float) {
    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = alpha.coerceIn(0f, 1f)), Color.Transparent), center, radius), radius, center)
}

private fun DrawScope.glow(center: Offset, radius: Float, color: Color, alpha: Float) = doorGlow(center, radius, color, alpha)

private fun DrawScope.polygon(color: Color, a: Offset, b: Offset, c: Offset, d: Offset = a) {
    drawPath(Path().apply {
        moveTo(a.x, a.y)
        lineTo(b.x, b.y)
        lineTo(c.x, c.y)
        lineTo(d.x, d.y)
        close()
    }, color)
}
