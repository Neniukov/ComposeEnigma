package com.neniukov.composeenigma.ui.trim

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.neniukov.composeenigma.R
import com.neniukov.composeenigma.ui.theme.MotionStudiesTheme
import kotlin.math.abs
import kotlin.math.roundToInt
import com.neniukov.composeenigma.ui.theme.TrimColors as C

private val FilmstripHeight = 94.dp
private val TrackTop = 32.dp
private val TrackBottom = 83.dp
private val HandleWidth = 18.dp

@Composable
internal fun TrimFilmstrip(
    session: TrimSession,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    source: TrimMediaSource? = null,
) {
    var filmstripWidth by remember { mutableIntStateOf(0) }
    val preferredCellWidth = with(LocalDensity.current) { 48.dp.toPx() }
    val atlas = if (source == null) ImageBitmap.imageResource(R.drawable.trim_frames) else null
    val frames = if (source != null) {
        rememberTrimFrames(source, session, enabled, { filmstripWidth.toFloat() }, preferredCellWidth)
    } else null
    val ruler = remember { TrimRuler() }
    val label = stringResource(R.string.trim_playhead_description)
    Canvas(
        modifier
            .fillMaxWidth()
            .height(FilmstripHeight)
            .onSizeChanged { filmstripWidth = it.width }
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(session.viewport.centerMs, 0f..session.durationMs.toFloat())
                if (enabled) setProgress { position ->
                    if (!position.isFinite()) false else {
                        session.seek(position)
                        true
                    }
                }
            }
            .editTimeline(session, enabled),
    ) {
        val viewport = session.viewport
        val selection = session.selection
        val top = TrackTop.toPx()
        val bottom = TrackBottom.toPx()
        val start = viewport.positionOf(0f, size.width)
        val end = viewport.positionOf(session.durationMs.toFloat(), size.width)
        val left = viewport.positionOf(selection.startMs.toFloat(), size.width)
        val right = viewport.positionOf(selection.endMs.toFloat(), size.width)
        val center = size.width / 2f

        clipRect {
            drawRect(C.Recess, Offset(0f, top), Size(size.width, bottom - top))
            with(ruler) { drawTicks(viewport, top) }
            if (start < size.width && end > 0f) {
                clipRect(start.coerceAtLeast(0f), top, end.coerceAtMost(size.width), bottom) {
                    val samplingZoom = session.zoomAtGestureStart ?: viewport.zoom
                    val cells = session.project.filmCells(viewport.cells(size.width, preferredCellWidth, samplingZoom))
                    val cached = frames?.snapshot.orEmpty()
                    drawFrames(viewport, top, bottom, cells) { cell ->
                        if (atlas != null) {
                            atlasFrame(atlas, cell.sampleMs)
                        } else {
                            cached[cell] ?: cell.nearestCached(cached.keys)?.let(cached::get)
                        }
                    }
                    drawRect(C.TrackMask, Offset(start, top), Size(left - start, bottom - top))
                    drawRect(C.TrackMask, Offset(right, top), Size(end - right, bottom - top))
                }
            }

            if (session.project.clips.size > 1) {
                val selectedClip = session.project.clipIndexAt(session.previewTimeMs)
                session.project.clips.forEachIndexed { index, clip ->
                    val x1 = viewport.positionOf(clip.timelineStartMs.toFloat(), size.width)
                    val x2 = viewport.positionOf(clip.timelineEndMs.toFloat(), size.width)
                    if (index == selectedClip) {
                        drawRect(C.Accent.copy(alpha = 0.17f), Offset(x1, top), Size(x2 - x1, bottom - top))
                    }
                    if (index > 0) {
                        drawLine(C.Cursor.copy(alpha = 0.85f), Offset(x1, top), Offset(x1, bottom), 1.5.dp.toPx())
                    }
                }
            }
            val edgeWidth = 2.dp.toPx()
            drawLine(C.Accent, Offset(left, top + edgeWidth / 2f), Offset(right, top + edgeWidth / 2f), edgeWidth)
            drawLine(C.Accent, Offset(left, bottom - edgeWidth / 2f), Offset(right, bottom - edgeWidth / 2f), edgeWidth)
            drawHandle(left, top, bottom, session.activeHandle == TrimHandle.Start)
            drawHandle(right, top, bottom, session.activeHandle == TrimHandle.End)

            val cursorColor = C.Cursor.copy(alpha = if (session.activeHandle == null) 1f else 0.40f)
            val cursorTop = 22.dp.toPx()
            drawLine(cursorColor, Offset(center, cursorTop), Offset(center, bottom + 8.dp.toPx()), 1.5.dp.toPx())
            val cap = ruler.cursor
            val capWidth = 4.dp.toPx()
            cap.rewind()
            cap.moveTo(center - capWidth, cursorTop - capWidth)
            cap.lineTo(center + capWidth, cursorTop - capWidth)
            cap.lineTo(center, cursorTop + 1.dp.toPx())
            cap.close()
            drawPath(cap, cursorColor)
        }
    }
}

private fun atlasFrame(atlas: ImageBitmap, timeMs: Int): TrimThumbnail {
    val index = (timeMs / 250).coerceIn(0, 47)
    return TrimThumbnail(atlas, IntOffset(index % 8 * 112, index / 8 * 64), IntSize(112, 64))
}

private inline fun DrawScope.drawFrames(
    viewport: TrimViewport,
    top: Float,
    bottom: Float,
    cells: List<TrimFilmCell>,
    frameAt: (TrimCell) -> TrimThumbnail?,
) {
    val height = (bottom - top).roundToInt()
    if (height <= 0) return
    for (cell in cells) {
        val left = viewport.positionOf(cell.timeline.startMs.toFloat(), size.width).roundToInt()
        val right = viewport.positionOf(cell.timeline.endMs.toFloat(), size.width).roundToInt()
        val width = right - left - 1
        if (width <= 0) continue
        val frame = frameAt(cell.source)
        if (frame == null) {
            drawRect(C.Panel, Offset(left.toFloat(), top), Size(width.toFloat(), height.toFloat()))
            continue
        }
        val aspect = width.toFloat() / height
        val sourceWidth = (frame.size.height * aspect).roundToInt().coerceIn(1, frame.size.width)
        val sourceHeight = (frame.size.width / aspect).roundToInt().coerceIn(1, frame.size.height)
        drawImage(
            image = frame.image,
            srcOffset = frame.origin + IntOffset((frame.size.width - sourceWidth) / 2, (frame.size.height - sourceHeight) / 2),
            srcSize = IntSize(sourceWidth, sourceHeight),
            dstOffset = IntOffset(left, top.roundToInt()),
            dstSize = IntSize(width, height),
        )
    }
}

private fun DrawScope.drawHandle(x: Float, top: Float, bottom: Float, active: Boolean) {
    val half = HandleWidth.toPx() / 2
    if (x < -half || x > size.width + half) return
    drawRoundRect(
        if (active) C.Text else C.Accent,
        topLeft = Offset(x - half, top),
        size = Size(half * 2f, bottom - top),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx()),
    )
    val middle = (top + bottom) / 2f
    repeat(2) { index ->
        val grip = x + (index * 2 - 1) * 2.dp.toPx()
        drawLine(C.AccentText, Offset(grip, middle - 6.dp.toPx()), Offset(grip, middle + 6.dp.toPx()), 1.3.dp.toPx())
    }
}

private class TrimRuler {
    val cursor = Path()
    private val labels = mutableMapOf<Int, String>()
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = C.Secondary.toArgb()
        typeface = Typeface.MONOSPACE
        textAlign = Paint.Align.CENTER
    }

    fun DrawScope.drawTicks(viewport: TrimViewport, top: Float) {
        val visibleStart = viewport.timeAt(0f, size.width).coerceAtLeast(0f)
        val visibleEnd = viewport.timeAt(size.width, size.width).coerceAtMost(viewport.durationMs.toFloat())
        val step = trimTimeStep((visibleEnd - visibleStart) * 53.dp.toPx() / size.width)
        val subdivision = step / 4
        val first = (visibleStart / subdivision).toLong() * subdivision
        ink.textSize = 10.dp.toPx()
        for (tick in first..visibleEnd.toLong() step subdivision.toLong()) {
            val ms = tick.toInt()
            val x = viewport.positionOf(ms.toFloat(), size.width)
            if (x < -20.dp.toPx() || x > size.width + 20.dp.toPx()) continue
            val major = ms % step == 0
            val length = if (major) 7.dp.toPx() else 4.dp.toPx()
            drawLine(C.Stroke, Offset(x, top - length - 3.dp.toPx()), Offset(x, top - 3.dp.toPx()))
            if (major) {
                if (labels.size > 100) labels.clear()
                val label = labels.getOrPut(ms) {
                    if (ms % 1000 == 0) trimTimecode(ms).substringBeforeLast('.')
                    else trimTimecode(ms).trimEnd('0')
                }
                val margin = ink.measureText(label) / 2 + 5.dp.toPx()
                if (x >= margin && x <= size.width - margin) {
                    drawIntoCanvas { canvas -> canvas.nativeCanvas.drawText(label, x, 14.dp.toPx(), ink) }
                }
            }
        }
    }
}

private fun Modifier.editTimeline(session: TrimSession, enabled: Boolean): Modifier =
    pointerInput(session, enabled) {
        if (!enabled) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown()
            val width = size.width.toFloat()
            if (width <= 0f) return@awaitEachGesture
            val startX = session.viewport.positionOf(session.selection.startMs.toFloat(), width)
            val endX = session.viewport.positionOf(session.selection.endMs.toFloat(), width)
            val startDistance = abs(startX - down.position.x)
            val endDistance = abs(endX - down.position.x)
            val threshold = 22.dp.toPx()
            val handle = if (down.position.y in TrackTop.toPx()..TrackBottom.toPx()) {
                when {
                    startDistance <= threshold && startDistance <= endDistance -> TrimHandle.Start
                    endDistance <= threshold -> TrimHandle.End
                    else -> null
                }
            } else null
            val grabOffset =
                handle?.let { session.selection[it] - session.viewport.timeAt(down.position.x, width) } ?: 0f
            val slop = viewConfiguration.touchSlop

            session.beginGesture(handle)
            down.consume()
            var transformed = false
            var dragged = false
            try {
                while (true) {
                    val event = awaitPointerEvent()
                    if (event.changes.any { it.isConsumed }) break
                    val pressed = event.changes.filter { it.pressed }
                    if (pressed.size >= 2 && !transformed) {
                        transformed = true
                        session.beginZoom()
                    }
                    val continuing = pressed.filter { it.previousPressed }
                    when {
                        continuing.size >= 2 -> {
                            val (first, second) = continuing
                            val previousDistance = (first.previousPosition - second.previousPosition).getDistance()
                            val distance = (first.position - second.position).getDistance()
                            if (previousDistance >= 1f && distance >= 1f) {
                                val previousCenter = (first.previousPosition.x + second.previousPosition.x) / 2f
                                val center = (first.position.x + second.position.x) / 2f
                                session.transform(previousCenter, center, distance / previousDistance, width)
                            }
                        }

                        pressed.size == 1 -> {
                            val finger = pressed.first()
                            if (transformed) {
                                if (finger.previousPressed) session.pan(
                                    finger.position.x - finger.previousPosition.x,
                                    width,
                                )
                            } else {
                                val startedDragging = !dragged && abs(finger.position.x - down.position.x) >= slop
                                if (startedDragging) dragged = true
                                if (dragged && handle != null) {
                                    session.moveHandle(
                                        handle,
                                        (session.viewport.timeAt(finger.position.x, width) + grabOffset).roundToInt(),
                                    )
                                } else if (dragged) {
                                    val previousX = if (startedDragging) down.position.x else finger.previousPosition.x
                                    session.pan(finger.position.x - previousX, width)
                                }
                            }
                        }

                        pressed.isEmpty() -> {
                            if (!dragged && !transformed && handle == null) {
                                session.seek(session.viewport.timeAt(down.position.x, width))
                            }
                            event.changes.forEach { it.consume() }
                            break
                        }
                    }
                    event.changes.forEach { it.consume() }
                }
            } finally {
                session.finishGesture()
            }
        }
    }

@Preview(name = "Filmstrip at 1×", group = "Video Trim", widthDp = 353, apiLevel = 36)
@Composable
private fun TrimFilmstripPreview() {
    MotionStudiesTheme {
        val session = remember { TrimSession() }
        TrimFilmstrip(session, enabled = true, modifier = Modifier.background(C.Panel))
    }
}

@Preview(name = "Filmstrip at 3×", group = "Video Trim", widthDp = 353, apiLevel = 36)
@Composable
private fun TrimFilmstripZoomedPreview() {
    MotionStudiesTheme {
        val session = remember { TrimSession(initialViewport = TrimViewport(centerMs = 4_000f, zoom = 3f)) }
        TrimFilmstrip(session, enabled = true, modifier = Modifier.background(C.Panel))
    }
}
