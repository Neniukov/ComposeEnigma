package com.neniukov.composeenigma.ui.trim

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class TrimTimelineTest {
    @Test
    fun `pinch keeps the time under the same moving centroid`() {
        val original = TrimViewport(centerMs = 5_500f, zoom = 1.4f)
        val originalTime = original.timeAt(x = 119f, width = 354f)

        val next = original.transform(previousX = 119f, currentX = 144f, factor = 1.7f, width = 354f)

        assertEquals(originalTime, next.timeAt(x = 144f, width = 354f), 0.01f)
    }

    @Test
    fun `pinch scales existing cells and requests finer ones after release`() {
        val session = TrimSession()
        val width = 360f
        val cellWidth = 48f
        val original = session.thumbnailRequests(width, cellWidth)
        session.beginGesture(null)
        session.beginZoom()
        session.transform(width / 2, width / 2, 3f, width)

        assertTrue(session.thumbnailRequests(width, cellWidth).isEmpty())
        val heldCells = session.viewport.cells(width, cellWidth, checkNotNull(session.zoomAtGestureStart))
        assertTrue(heldCells.isNotEmpty())
        assertTrue(heldCells.all { it in original })

        session.finishGesture()
        val refined = session.thumbnailRequests(width, cellWidth)
        assertTrue(refined.first().endMs - refined.first().startMs < heldCells.first().endMs - heldCells.first().startMs)
    }

    @Test
    fun `fallback prefers a nearby cached image within the same time range`() {
        val coarse = TrimCell(2_000, 4_000)
        val finer = TrimCell(2_000, 2_500)
        val adjacent = TrimCell(1_500, 2_000)
        val target = TrimCell(2_000, 2_250)

        assertEquals(coarse, target.nearestCached(setOf(coarse, adjacent)))
        assertEquals(finer, target.nearestCached(setOf(coarse, finer, adjacent)))
        assertEquals(null, target.nearestCached(setOf(adjacent)))
    }

    @Test
    fun `panning and zooming stop at their supported limits`() {
        val viewport = TrimViewport(6_000f, 1f)
        assertEquals(0f, viewport.panBy(900f, 360f).centerMs)
        assertEquals(12_000f, viewport.panBy(-900f, 360f).centerMs)
        assertEquals(5f, viewport.transform(180f, 180f, 8f, 360f).zoom)
        assertEquals(1f, viewport.transform(180f, 180f, 0.2f, 360f).zoom)
    }

    @Test
    fun `trim handles cannot cross each other or leave the clip`() {
        val selection = TrimSelection(2_000, 9_500)
        assertEquals(9_000, selection.move(TrimHandle.Start, 30_000).startMs)
        assertEquals(2_500, selection.move(TrimHandle.End, 0).endMs)
        assertEquals(0, selection.move(TrimHandle.Start, -300).startMs)
        assertEquals(12_000, selection.move(TrimHandle.End, 30_000).endMs)
    }

    @Test
    fun `a short imported clip can use its full duration`() {
        val session = TrimSession(durationMs = 240, initialSelection = TrimSelection(0, 240))
        assertFalse(session.moveHandle(TrimHandle.Start, 120))
        assertFalse(session.moveHandle(TrimHandle.End, 100))
        session.seek(400f)
        assertEquals(240, session.previewTimeMs)
    }

    @Test
    fun `long imported clips request a bounded window and finer samples when zoomed`() {
        val viewport = TrimViewport(centerMs = 120_000f, zoom = 1f, durationMs = 240_000)
        val far = viewport.cells(width = 360f, preferredWidth = 48f)
        val close = viewport.copy(zoom = viewport.maximumZoom).cells(width = 360f, preferredWidth = 48f)

        assertTrue(far.size in 2..12)
        assertTrue(close.size in 2..12)
        assertTrue(close.first().endMs - close.first().startMs < far.first().endMs - far.first().startMs)
        assertTrue(close.all { it.sampleMs in 0..240_000 })
    }

    @Test
    fun `moving a handle previews its boundary without shifting the viewport`() {
        val session = TrimSession()
        session.beginGesture(TrimHandle.Start)
        assertTrue(session.moveHandle(TrimHandle.Start, 3_450))
        assertEquals(3_450, session.previewTimeMs)
        assertEquals(5_500f, session.viewport.centerMs)

        session.finishGesture()
        assertEquals(5_500, session.previewTimeMs)
    }

    @Test
    fun `playback begins at in and stops at out even when a frame passes it`() {
        val session = TrimSession()
        session.togglePlayback()
        assertEquals(2_000, assertIs<TrimPreviewRequest.Play>(session.request).timeMs)

        session.onPlaybackPosition(9_540)

        assertFalse(session.playing)
        assertEquals(9_500, session.previewTimeMs)
        assertIs<TrimPreviewRequest.Show>(session.request)
    }
}
