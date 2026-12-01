package com.neniukov.composeenigma.ui.alba

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.neniukov.composeenigma.R
import com.neniukov.composeenigma.ui.theme.MotionStudiesTheme
import com.neniukov.composeenigma.ui.theme.AlbaColors as C

@Composable
internal fun AlbaFabricLoupe(photo: @Composable () -> Unit) {
    AlbaFabricLoupeContent(initiallyPinned = false, photo = photo)
}

@Composable
private fun AlbaFabricLoupeContent(initiallyPinned: Boolean, photo: @Composable () -> Unit) {
    val haptics = LocalHapticFeedback.current
    var pinned by remember { mutableStateOf(initiallyPinned) }
    var dragging by remember { mutableStateOf(false) }
    var point by remember { mutableStateOf(Offset.Unspecified) }
    val open = animateFloatAsState(if (pinned || dragging) 1f else 0f, label = "Fabric loupe")
    val label = stringResource(R.string.alba_loupe)

    Box(
        Modifier.fillMaxSize().pointerInput(haptics) {
            detectDragGesturesAfterLongPress(
                onDragStart = {
                    point = it
                    dragging = true
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                onDrag = { event, _ -> point = event.position },
                onDragEnd = { dragging = false },
                onDragCancel = { dragging = false },
            )
        },
    ) {
        photo()
        Box(
            Modifier.matchParentSize().clearAndSetSemantics {}.drawWithCache {
                val shape = Path()
                val maxRadius = minOf(size.minDimension * 0.25f, 88.dp.toPx())
                onDrawWithContent {
                    val fraction = open.value.coerceIn(0f, 1f)
                    if (fraction <= 0f || size.minDimension < 12.dp.toPx()) return@onDrawWithContent
                    val radius = fraction * maxRadius
                    val inset = radius + 5.dp.toPx()
                    val requested = if (point == Offset.Unspecified) center else point
                    val location = Offset(
                        requested.x.coerceIn(inset, size.width - inset),
                        requested.y.coerceIn(inset, size.height - inset),
                    )
                    shape.rewind()
                    shape.addOval(Rect(location, radius))
                    drawCircle(C.Ink, radius + 4.dp.toPx(), location + Offset(0f, 3.dp.toPx()), alpha = 0.22f * fraction)
                    clipPath(shape) {
                        val zoom = 1f + fraction * 1.8f
                        scale(zoom, zoom, pivot = location) { this@onDrawWithContent.drawContent() }
                    }
                    drawCircle(C.Paper, radius, location, alpha = fraction, style = Stroke(2.dp.toPx()))
                }
            },
        ) {
            photo()
        }
        Box(
            Modifier.align(Alignment.TopEnd).padding(10.dp).size(48.dp)
                .clip(CircleShape).background(if (pinned) C.Moss else C.Paper)
                .border(1.dp, C.Line, CircleShape)
                .toggleable(pinned, role = Role.Switch) {
                    if (it) point = Offset.Unspecified
                    pinned = it
                }
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center,
        ) {
            val ink = if (pinned) C.Paper else C.Ink
            Canvas(Modifier.size(21.dp)) {
                val stroke = 1.45.dp.toPx()
                val lens = Offset(size.width * 0.42f, size.height * 0.42f)
                drawCircle(ink, size.width * 0.27f, lens, style = Stroke(stroke))
                drawLine(ink, Offset(size.width * 0.61f, size.height * 0.61f),
                    Offset(size.width * 0.87f, size.height * 0.87f), stroke, StrokeCap.Round)
            }
        }
    }
}

@Preview(name = "Alba fabric loupe", widthDp = 353, heightDp = 353, apiLevel = 36)
@Composable
private fun AlbaLoupePreview() {
    MotionStudiesTheme {
        AlbaFabricLoupeContent(initiallyPinned = true) {
            AlbaFabricPhoto(AlbaFabric.Cocoa, AlbaMaterial.Linen, AlbaView.Detail, compactHeight = false,
                wave = { AlbaFabricWave(AlbaFabric.Cocoa, AlbaFabric.Cocoa) })
        }
    }
}
