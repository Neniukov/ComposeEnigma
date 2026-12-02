package com.neniukov.composeenigma.ui.express

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.util.lerp
import com.neniukov.composeenigma.R
import com.neniukov.composeenigma.ui.theme.ExpressColors as C
import androidx.compose.ui.unit.dp
import kotlin.math.abs

@Composable
internal fun ExpressArtwork(
    opening: State<Float>,
    coach: Coach,
    focusCabin: Int,
    modifier: Modifier = Modifier,
    carriage: State<Float>? = null,
    selected: List<Berth> = emptyList(),
    guide: State<Float>? = null,
) {
    Box(modifier.background(C.Deep)) {
        Image(
            painter = painterResource(R.drawable.night_express_valley),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.CenterEnd,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                val zoom = revealRamp(opening.value, 0.03f, 0.78f)
                scaleX = 1f + zoom * 0.18f
                scaleY = scaleX
                translationY = size.height * 0.036f * zoom
                translationX = ((carriage?.value ?: coach.number.toFloat()) - 5f) * size.width * -0.012f
            },
        )
        Box(Modifier.fillMaxSize().drawWithCache {
            val vignette = Brush.verticalGradient(
                listOf(C.Deep.copy(alpha = 0.02f), C.Deep.copy(alpha = 0.06f), C.Deep),
            )
            val cutaway = ExpressCutaway(size.width, size.height)
            onDrawBehind {
                drawRect(vignette)
                val phase = opening.value
                val darkness = revealRamp(phase, 0.16f, 0.66f) * 0.94f
                if (darkness > 0f) drawRect(C.Deep.copy(alpha = darkness))
                val side = 1f - revealRamp(phase, 0.19f, 0.47f)
                if (side > 0f) {
                    drawRails(1f - revealRamp(phase, 0.05f, 0.29f))
                    val position = carriage?.value ?: coach.number.toFloat()
                    if (carriage != null && phase < 0.30f) {
                        for (neighbor in expressCoaches) {
                            if (neighbor == coach) continue
                            val distance = neighbor.number - position
                            if (abs(distance) > 1.11f) continue
                            val visibility = lerp(0.61f, 1f, (1f - abs(distance)).coerceIn(0f, 1f))
                            drawTrain(visibility * (1f - revealRamp(phase, 0.05f, 0.30f)), neighbor.type, 0, distance)
                        }
                    }
                    drawTrain(side, coach.type, focusCabin, coach.number - position)
                }
                if (phase > 0f) {
                    val guiding = if (phase > 0.71f && selected.isNotEmpty()) guide?.value ?: 0f else 0f
                    cutaway.draw(this, phase, focusCabin, selected, guiding, coach.cabins.first().size)
                }
            }
        })
    }
}

private fun DrawScope.drawRails(alpha: Float) {
    if (alpha <= 0f) return
    val scale = size.width / 360f
    val ground = size.height * 0.67f + 46f * scale
    for (index in -2..18) {
        val start = index * 25f * scale
        drawLine(C.Track.copy(alpha = 0.88f * alpha), Offset(start - 9f * scale, ground + 16f * scale),
            Offset(start + 9f * scale, ground - 7f * scale), 5f * scale)
    }
    drawLine(C.CoachRoof.copy(alpha = 0.8f * alpha), Offset(0f, ground), Offset(size.width, ground), 2f * scale)
    drawLine(C.Copper.copy(alpha = 0.42f * alpha), Offset(0f, ground + 10f * scale),
        Offset(size.width, ground + 10f * scale), 1.2f * scale)
}

private fun DrawScope.drawTrain(alpha: Float, type: CoachClass, focusCabin: Int, position: Float) {
    val scale = size.width / 360f
    val middle = size.height * 0.67f
    val length = 290f * scale
    val depth = 67f * scale
    val center = Offset(size.width * (0.5f + position * 0.84f), middle)
    val left = center.x - length * 0.5f
    val top = center.y - depth * 0.5f
    val scaleStroke = scale.coerceAtLeast(0.35f)
    val middleTone = when (type) {
        CoachClass.Comfort -> C.DarkTeal
        CoachClass.Classic -> C.CoachBody
        CoachClass.Private -> C.PrivateBody
    }
    val wheelY = top + depth - 2f * scale
    for (wheel in listOf(0.15f, 0.19f, 0.81f, 0.85f)) {
        val x = left + length * wheel
        drawCircle(C.Deep.copy(alpha = alpha), 9f * scale, Offset(x, wheelY))
        drawCircle(C.CoachRoof.copy(alpha = alpha), 4.6f * scale, Offset(x, wheelY), style = Stroke(scaleStroke))
    }
    val roofTop = top - 5f * scale
    drawRoundRect(
        Brush.verticalGradient(
            listOf(C.CoachRoof.copy(alpha = alpha), middleTone.copy(alpha = alpha), C.Deep.copy(alpha = alpha)),
            startY = roofTop, endY = top + depth,
        ),
        topLeft = Offset(left, roofTop),
        size = Size(length, depth + 5f * scale),
        cornerRadius = CornerRadius(12f * scale),
    )
    drawRoundRect(C.Line.copy(alpha = alpha), Offset(left, roofTop), Size(length, depth + 5f * scale),
        CornerRadius(12f * scale), style = Stroke(scaleStroke))
    drawRoundRect(C.DarkTeal.copy(alpha = alpha * 0.52f), Offset(left, top + depth * 0.62f), Size(length, depth * 0.22f),
        CornerRadius(2f * scale))
    drawLine(C.Copper.copy(alpha = 0.78f * alpha), Offset(left + 6f * scale, top + depth * 0.62f),
        Offset(left + length - 6f * scale, top + depth * 0.62f), 1.4f * scaleStroke)
    drawLine(C.Patina.copy(alpha = 0.32f * alpha), Offset(left + length * 0.08f, roofTop + 4f * scale),
        Offset(left + length * 0.91f, roofTop + 4f * scale), scaleStroke, StrokeCap.Round)
    for (door in listOf(0.033f, 0.895f)) {
        val origin = Offset(left + length * door, top + depth * 0.12f)
        drawRoundRect(C.Deep.copy(alpha = alpha * 0.75f), origin, Size(length * 0.069f, depth * 0.75f),
            CornerRadius(3f * scale))
        drawRoundRect(C.Line.copy(alpha = alpha), origin, Size(length * 0.069f, depth * 0.75f),
            CornerRadius(3f * scale), style = Stroke(scaleStroke))
        drawRoundRect(C.Window.copy(alpha = 0.23f * alpha), origin + Offset(length * 0.013f, depth * 0.12f),
            Size(length * 0.042f, depth * 0.18f), CornerRadius(1.7f * scale))
    }
    val private = type == CoachClass.Private
    val windowsPerCabin = if (private) 1 else 2
    for (index in 0 until 3 * windowsPerCabin) {
        val glow = index / windowsPerCabin + 1 == focusCabin
        val windowWidth = length * if (private) 0.171f else 0.087f
        val x = left + length * if (private) (0.166f + index * 0.246f) else (0.139f + index * 0.123f)
        val y = top + depth * 0.24f
        val origin = Offset(x, y)
        val windowHeight = depth * 0.30f
        val light = if (glow) C.Brass else C.Window
        if (glow) {
            val glowCenter = origin + Offset(windowWidth * 0.5f, windowHeight * 0.52f)
            drawCircle(
                Brush.radialGradient(listOf(C.Brass.copy(alpha = 0.18f * alpha), Color.Transparent),
                    center = glowCenter, radius = windowWidth * 1.18f),
                radius = windowWidth * 1.18f, center = glowCenter,
            )
        }
        drawRoundRect(C.Deep.copy(alpha = alpha), origin - Offset(2f * scale, 2f * scale),
            Size(windowWidth + 4f * scale, windowHeight + 4f * scale), CornerRadius(4f * scale))
        drawRoundRect(
            Brush.verticalGradient(listOf(light.copy(alpha = alpha), C.Curtain.copy(alpha = alpha)),
                startY = y, endY = y + windowHeight),
            origin, Size(windowWidth, windowHeight), CornerRadius(2.7f * scale),
        )
        drawRoundRect(C.Curtain.copy(alpha = 0.5f * alpha), origin, Size(windowWidth * 0.21f, windowHeight),
            CornerRadius(2.1f * scale))
        drawLine(C.Brass.copy(alpha = 0.35f * alpha), Offset(x + windowWidth * 0.68f, y + 2f * scale),
            Offset(x + windowWidth * 0.68f, y + windowHeight - 2f * scale), 0.7f * scaleStroke)
    }
}

@Composable
internal fun ExpressCover(modifier: Modifier = Modifier) {
    val closed = androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    ExpressArtwork(closed, expressCoaches.first(), focusCabin = 1, modifier.clip(RoundedCornerShape(13.dp)))
}
