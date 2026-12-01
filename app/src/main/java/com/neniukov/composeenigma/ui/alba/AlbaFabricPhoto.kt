package com.neniukov.composeenigma.ui.alba

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import kotlin.math.hypot

private const val PhotoEdge = 624f
private const val WaveFeather = 76f

private val fabricFilters by lazy {
    AlbaFabric.entries.map { option ->
        option.photoShift.takeUnless { it == Color.White }?.let(::fabricFilter)
    }
}

internal data class AlbaFabricWave(val from: AlbaFabric, val to: AlbaFabric, val progress: Float = 1f)

@Composable
internal fun rememberAlbaFabricWave(fabric: AlbaFabric): () -> AlbaFabricWave {
    val requestedFabric by rememberUpdatedState(fabric)
    var activeWave by remember { mutableStateOf(AlbaFabricWave(fabric, fabric)) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        // The active wave finishes while snapshotFlow keeps the latest requested swatch.
        snapshotFlow { requestedFabric }.collect { target ->
            val previous = activeWave.to
            if (target != previous) {
                activeWave = AlbaFabricWave(previous, previous)
                progress.snapTo(0f)
                activeWave = AlbaFabricWave(previous, target)
                progress.animateTo(1f, tween(durationMillis = 620, easing = FastOutSlowInEasing))
            }
        }
    }

    return remember { { activeWave.copy(progress = progress.value) } }
}

@Composable
internal fun AlbaFabricPhoto(
    fabric: AlbaFabric,
    material: AlbaMaterial,
    view: AlbaView,
    compactHeight: Boolean,
    wave: () -> AlbaFabricWave,
    previousMaterial: AlbaMaterial = material,
    drapeProgress: () -> Float = { 1f },
    shot: AlbaShot? = null,
    modifier: Modifier = Modifier,
) {
    val backdrop = painterResource(AlbaMaterial.Boucle.photo(view))
    val incoming = painterResource(shot?.photo(material) ?: material.photo(view))
    val outgoing = if (material == previousMaterial) incoming else {
        painterResource(shot?.photo(previousMaterial) ?: previousMaterial.photo(view))
    }
    val description = stringResource(view.description, stringResource(fabric.label), stringResource(material.label))

    Spacer(
        modifier
            .fillMaxSize()
            .semantics {
                contentDescription = description
                role = Role.Image
            }
            .drawWithCache {
                val photoSize = Size(PhotoEdge, PhotoEdge)
                val scale = maxOf(size.width, size.height) / PhotoEdge
                val left = (size.width - PhotoEdge * scale) / 2f
                val bottomAligned = compactHeight && view != AlbaView.Detail
                val verticalSpace = size.height - PhotoEdge * scale
                val top = if (bottomAligned) verticalSpace else verticalSpace / 2f
                val currentMask = shot?.mask(material)
                val previousMask = if (material != previousMaterial) shot?.mask(previousMaterial) else currentMask
                val upholstery = currentMask?.fabric ?: upholsteryPath(view)
                val bounds = upholstery.getBounds()
                val drape = AlbaDrape(bounds)
                val layerPaint = Paint()

                onDrawBehind {
                    val frame = wave()
                    withTransform({
                        translate(left, top)
                        scale(scale, scale, pivot = Offset.Zero)
                    }) {
                        val progress = drapeProgress()
                        val settled = previousMaterial == material || progress >= 1f
                        val outerPainter = if (settled) incoming else outgoing
                        val mask = if (settled) currentMask else previousMask
                        if (mask == null) {
                            with(backdrop) { draw(photoSize) }
                        } else {
                            clipPath(mask.chair) { with(outerPainter) { draw(photoSize) } }
                        }
                        clipPath(mask?.fabric ?: upholstery) {
                            drawUpholstery(outerPainter, photoSize, bounds, frame, layerPaint)
                            if (!settled && progress > 0f) {
                                drape.place(progress)
                                clipPath(drape.revealed) {
                                    drawUpholstery(incoming, photoSize, bounds, frame, layerPaint)
                                }
                                drape.drawFold(this, progress)
                            }
                        }
                    }
                }
            },
    )
}

private fun DrawScope.drawUpholstery(
    painter: Painter,
    photoSize: Size,
    bounds: Rect,
    wave: AlbaFabricWave,
    layerPaint: Paint,
) {
    val complete = wave.progress >= 1f || wave.from == wave.to
    val baseFilter = fabricFilters[(if (complete) wave.to else wave.from).ordinal]
    with(painter) { draw(photoSize, colorFilter = baseFilter) }
    if (complete || wave.progress <= 0f) return

    val endRadius = hypot(bounds.width / 2f, bounds.height / 2f) + WaveFeather
    val front = endRadius * wave.progress
    val innerStop = (1f - WaveFeather / front).coerceAtLeast(0f)
    val centerAlpha = (front / WaveFeather).coerceAtMost(1f)
    val mask = Brush.radialGradient(
        innerStop to Color.Black.copy(alpha = centerAlpha),
        1f to Color.Transparent,
        center = bounds.center,
        radius = front,
    )
    val canvas = drawContext.canvas
    canvas.saveLayer(bounds, layerPaint)
    try {
        with(painter) { draw(photoSize, colorFilter = fabricFilters[wave.to.ordinal]) }
        drawRect(brush = mask, topLeft = bounds.topLeft, size = bounds.size, blendMode = BlendMode.DstIn)
    } finally {
        canvas.restore()
    }
}

@Composable
internal fun AlbaFabricTexture(fabric: AlbaFabric, material: AlbaMaterial, modifier: Modifier = Modifier) {
    val texture = painterResource(material.detail)
    Spacer(
        modifier.drawWithCache {
            // Sample the center of the photographed armrest so each chip shows the same weave.
            val sampleScale = size.minDimension / 136f
            val textureSize = Size(PhotoEdge * sampleScale, PhotoEdge * sampleScale)
            onDrawBehind {
                drawRect(fabric.swatch)
                translate(left = -138f * sampleScale, top = -186f * sampleScale) {
                    with(texture) { draw(textureSize, colorFilter = fabricFilters[fabric.ordinal]) }
                }
            }
        },
    )
}

private fun fabricFilter(shift: Color): ColorFilter {
    // Per-channel offsets preserve the lighting and fabric texture of the oat reference photo.
    val matrix = ColorMatrix().apply {
        this[0, 4] = (shift.red - 1f) * 255f
        this[1, 4] = (shift.green - 1f) * 255f
        this[2, 4] = (shift.blue - 1f) * 255f
    }
    return ColorFilter.colorMatrix(matrix)
}

internal fun upholsteryPath(view: AlbaView): Path = Path().apply {
    // The outlines use the source photo coordinates so the fabric mask follows the crop.
    when (view) {
        AlbaView.Chair -> {
            moveTo(115f, 466f)
            cubicTo(87f, 449f, 75f, 411f, 68f, 348f)
            cubicTo(60f, 286f, 62f, 223f, 94f, 190f)
            cubicTo(137f, 145f, 258f, 151f, 346f, 178f)
            cubicTo(390f, 190f, 415f, 212f, 461f, 217f)
            cubicTo(538f, 228f, 561f, 267f, 561f, 329f)
            cubicTo(562f, 390f, 545f, 445f, 515f, 459f)
            cubicTo(448f, 474f, 338f, 490f, 248f, 490f)
            cubicTo(190f, 490f, 139f, 479f, 115f, 466f)
        }
        AlbaView.Room -> {
            moveTo(104f, 464f)
            cubicTo(76f, 447f, 63f, 399f, 62f, 311f)
            cubicTo(57f, 249f, 77f, 211f, 126f, 194f)
            cubicTo(194f, 171f, 269f, 186f, 327f, 211f)
            cubicTo(363f, 225f, 388f, 232f, 418f, 239f)
            cubicTo(472f, 253f, 501f, 283f, 502f, 336f)
            cubicTo(504f, 387f, 491f, 442f, 465f, 457f)
            cubicTo(413f, 469f, 293f, 492f, 205f, 486f)
            cubicTo(155f, 482f, 125f, 477f, 104f, 464f)
        }
        AlbaView.Detail -> {
            moveTo(62f, 0f)
            lineTo(PhotoEdge, 0f)
            lineTo(PhotoEdge, 563f)
            cubicTo(492f, 581f, 393f, 584f, 294f, 568f)
            cubicTo(226f, 558f, 150f, 530f, 113f, 499f)
            cubicTo(49f, 448f, 13f, 334f, 14f, 193f)
            cubicTo(13f, 111f, 26f, 42f, 61f, 0f)
        }
    }
    close()
}
