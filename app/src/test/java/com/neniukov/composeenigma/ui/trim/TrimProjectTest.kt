package com.neniukov.composeenigma.ui.trim

import androidx.compose.runtime.saveable.SaverScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class TrimProjectTest {
    @Test
    fun `deleting a middle clip closes the timeline and keeps the source ranges for export`() {
        val session = cutOutMiddle()

        assertEquals(8_000, session.durationMs)
        assertEquals(TrimSelection(2_000, 5_500), session.selection)
        assertEquals(listOf(TrimSelection(2_000, 3_000), TrimSelection(7_000, 9_500)), session.exportSegments())
        assertEquals(7_000, session.request.timeMs)
        assertEquals(
            listOf(
                TrimFilmCell(TrimCell(2_500, 3_000), TrimCell(2_500, 3_000)),
                TrimFilmCell(TrimCell(3_000, 3_500), TrimCell(7_000, 7_500)),
            ),
            session.project.filmCells(listOf(TrimCell(2_500, 3_500))),
        )
    }

    @Test
    fun `playback crosses the cut and stops at the mapped out point`() {
        val session = cutOutMiddle()
        session.togglePlayback()
        assertEquals(2_000, assertIs<TrimPreviewRequest.Play>(session.request).timeMs)

        session.onPlaybackPosition(3_000)
        assertEquals(7_000, assertIs<TrimPreviewRequest.Play>(session.request).timeMs)
        assertEquals(3_000, session.previewTimeMs)

        session.onPlaybackPosition(8_500)
        assertEquals(4_500, session.previewTimeMs)

        session.onPlaybackPosition(9_500)
        assertFalse(session.playing)
        assertEquals(5_500, session.previewTimeMs)
    }

    @Test
    fun `undo and redo treat a handle drag after a split as one edit`() {
        val session = TrimSession()
        session.seek(4_000f)
        session.split()

        session.beginGesture(TrimHandle.Start)
        session.moveHandle(TrimHandle.Start, 2_500)
        session.moveHandle(TrimHandle.Start, 3_000)
        session.finishGesture()

        session.undo()
        assertEquals(TrimSelection(2_000, 9_500), session.selection)
        assertTrue(session.canDelete)
        assertEquals(4_000, session.previewTimeMs)
        session.redo()
        assertEquals(TrimSelection(3_000, 9_500), session.selection)
        session.undo()
        session.undo()
        assertFalse(session.canDelete)
        assertFalse(session.canUndo)
    }

    @Test
    fun `a drag back to the original boundary preserves redo and discrete adjustments are undoable`() {
        val session = TrimSession()
        session.moveHandle(TrimHandle.End, 8_000)
        session.undo()
        assertEquals(9_500, session.selection.endMs)

        session.beginGesture(TrimHandle.End)
        session.moveHandle(TrimHandle.End, 8_500)
        session.moveHandle(TrimHandle.End, 9_500)
        session.finishGesture()

        assertFalse(session.canUndo)
        assertTrue(session.canRedo)
        session.redo()
        assertEquals(8_000, session.selection.endMs)
    }

    @Test
    fun `saved session restores undo and redo across edits`() {
        val session = cutOutMiddle()
        session.undo()
        val saved = with(TrimSession.Saver) { SaverScope { true }.save(session) }
        val restored = assertNotNull(TrimSession.Saver.restore(assertNotNull(saved)))

        assertEquals(12_000, restored.durationMs)
        assertEquals(listOf(TrimSelection(2_000, 9_500)), restored.exportSegments())
        assertTrue(restored.canUndo)
        assertTrue(restored.canRedo)
        restored.redo()
        assertEquals(8_000, restored.durationMs)
        restored.undo()
        restored.seek(4_000f)
        restored.split()
        assertFalse(restored.canRedo)
    }

    private fun cutOutMiddle(): TrimSession = TrimSession().apply {
        seek(3_000f)
        split()
        seek(7_000f)
        split()
        seek(5_000f)
        deleteClip()
    }
}
