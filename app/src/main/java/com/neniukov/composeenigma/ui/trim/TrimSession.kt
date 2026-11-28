package com.neniukov.composeenigma.ui.trim

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import kotlin.math.roundToInt

internal class TrimSession(
    durationMs: Int = TrimSampleDurationMs,
    initialSelection: TrimSelection = if (durationMs == TrimSampleDurationMs) TrimSelection(2_000, 9_500)
                                      else TrimSelection(0, durationMs),
    initialViewport: TrimViewport = TrimViewport(5_500f.coerceAtMost(durationMs / 2f), 1f, durationMs),
    initialProject: TrimProject = TrimProject(listOf(TrimSelection(0, durationMs))),
) {
    var project by mutableStateOf(initialProject)
        private set
    val durationMs: Int get() = project.durationMs
    private var undoHistory by mutableStateOf(emptyList<TrimEdit>())
    private var redoHistory by mutableStateOf(emptyList<TrimEdit>())
    private var beforeHandleDrag: TrimEdit? = null
    val canUndo: Boolean get() = undoHistory.isNotEmpty()
    val canRedo: Boolean get() = redoHistory.isNotEmpty()
    val canDelete: Boolean get() = project.clips.size > 1
    val canSplit: Boolean get() = project.canSplit(previewTimeMs)

    var selection by mutableStateOf(initialSelection)
        private set
    var viewport by mutableStateOf(initialViewport)
        private set
    var activeHandle by mutableStateOf<TrimHandle?>(null)
        private set
    var interacting by mutableStateOf(false)
        private set
    var playing by mutableStateOf(false)
        private set
    var zoomAtGestureStart by mutableStateOf<Float?>(null)
        private set

    private var playbackRun = 0
    private var playbackClips = emptyList<TrimClip>()
    private var playbackIndex by mutableStateOf(0)

    val previewTimeMs: Int
        get() = activeHandle?.let { selection[it] } ?: viewport.centerMs.roundToInt()

    val request: TrimPreviewRequest
        get() = if (playing) TrimPreviewRequest.Play(playbackClips[playbackIndex].source.startMs, playbackRun)
        else {
            val time = previewTimeMs
            val atCut = project.clips.any { it.timelineStartMs == time } && time > 0
            val sample = if (atCut && (activeHandle == TrimHandle.End || time == selection.endMs)) time - 1 else time
            TrimPreviewRequest.Show(project.sourceTimeAt(sample), interacting)
        }

    fun beginGesture(handle: TrimHandle?) {
        finishGesture()
        if (handle != null) beforeHandleDrag = snapshotEdit()
        playing = false
        interacting = true
        activeHandle = handle
    }

    fun beginZoom() {
        activeHandle = null
        zoomAtGestureStart = viewport.zoom
    }

    fun finishGesture() {
        val before = changedHandleDrag()
        beforeHandleDrag = null
        if (before != null) recordEdit(before)
        activeHandle = null
        interacting = false
        zoomAtGestureStart = null
    }

    private fun changedHandleDrag(): TrimEdit? = beforeHandleDrag?.takeIf { it.selection != selection }

    fun thumbnailRequests(width: Float, preferredWidth: Float): List<TrimCell> =
        requestedFilmCells(width, preferredWidth).map { it.source }

    fun requestedFilmCells(width: Float, preferredWidth: Float): List<TrimFilmCell> =
        if (zoomAtGestureStart == null) project.filmCells(viewport.cells(width, preferredWidth)) else emptyList()

    fun exportSegments(): List<TrimSelection> = project.playbackClips(selection).map(TrimClip::source)

    fun split() {
        val time = previewTimeMs
        val next = project.split(time) ?: return
        commit(TrimEdit(next, selection, time))
    }

    fun deleteClip() {
        if (!canDelete) return
        val index = project.clipIndexAt(previewTimeMs)
        val clip = project.clips[index]
        val next = project.remove(index)
        fun shift(time: Int): Int = time - (time - clip.timelineStartMs).coerceIn(0, clip.source.lengthMs)
        val range = TrimSelection(shift(selection.startMs), shift(selection.endMs))
        val kept = if (range.lengthMs >= minOf(TrimMinimumSelectionMs, next.durationMs)) range
        else TrimSelection(0, next.durationMs)
        commit(TrimEdit(next, kept, clip.timelineStartMs))
    }

    fun undo() {
        finishGesture()
        val previous = undoHistory.lastOrNull() ?: return
        redoHistory = (redoHistory + snapshotEdit()).takeLast(HistoryLimit)
        undoHistory = undoHistory.dropLast(1)
        restoreEdit(previous)
    }

    fun redo() {
        finishGesture()
        val next = redoHistory.lastOrNull() ?: return
        undoHistory = (undoHistory + snapshotEdit()).takeLast(HistoryLimit)
        redoHistory = redoHistory.dropLast(1)
        restoreEdit(next)
    }

    private fun commit(edit: TrimEdit) {
        finishGesture()
        recordEdit(snapshotEdit())
        restoreEdit(edit)
    }

    private fun recordEdit(before: TrimEdit) {
        undoHistory = (undoHistory + before).takeLast(HistoryLimit)
        redoHistory = emptyList()
    }

    private fun snapshotEdit() = TrimEdit(project, selection, previewTimeMs)

    private fun restoreEdit(edit: TrimEdit) {
        pause()
        project = edit.project
        selection = edit.selection
        viewport = viewport.copy(
            durationMs = durationMs,
            centerMs = edit.cursorMs.coerceIn(0, durationMs).toFloat(),
        ).let { it.copy(zoom = it.zoom.coerceAtMost(it.maximumZoom)) }
    }


    fun seek(timeMs: Float) {
        playing = false
        viewport = viewport.copy(centerMs = timeMs.coerceIn(0f, durationMs.toFloat()))
    }

    fun pan(deltaX: Float, width: Float) {
        viewport = viewport.panBy(deltaX, width)
    }

    fun transform(previousX: Float, currentX: Float, factor: Float, width: Float) {
        activeHandle = null
        viewport = viewport.transform(previousX, currentX, factor, width)
    }

    fun stepZoom(increase: Boolean) {
        val factor = if (increase) 1.5f else 1f / 1.5f
        viewport = viewport.copy(zoom = (viewport.zoom * factor).coerceIn(1f, viewport.maximumZoom))
    }

    fun moveHandle(handle: TrimHandle, timeMs: Int): Boolean {
        val next = selection.move(handle, timeMs, durationMs)
        if (selection == next) return false
        if (beforeHandleDrag == null) recordEdit(snapshotEdit())
        playing = false
        selection = next
        return true
    }

    fun togglePlayback() {
        finishGesture()
        if (playing) {
            playing = false
        } else {
            playbackClips = project.playbackClips(selection)
            if (playbackClips.isEmpty()) return
            playbackIndex = 0
            viewport = viewport.copy(centerMs = selection.startMs.toFloat())
            playbackRun++
            playing = true
        }
    }

    fun onPlaybackPosition(sourceMs: Int) {
        if (!playing) return
        val clip = playbackClips[playbackIndex]
        val source = clip.source
        val elapsed = sourceMs.coerceIn(source.startMs, source.endMs) - source.startMs
        viewport = viewport.copy(centerMs = (clip.timelineStartMs + elapsed).toFloat())
        if (sourceMs >= source.endMs) {
            if (playbackIndex == playbackClips.lastIndex) playing = false
            else playbackIndex++
        }
    }

    fun pause() {
        playing = false
        finishGesture()
    }

    companion object {
        private const val HistoryLimit = 20

        val Saver = listSaver(
            save = { state: TrimSession ->
                val pending = state.changedHandleDrag()
                val undo = if (pending == null) state.undoHistory else (state.undoHistory + pending).takeLast(HistoryLimit)
                val redo = if (pending == null) state.redoHistory else emptyList()
                listOf(
                    state.snapshotEdit().encode(),
                    state.viewport.zoom,
                    ArrayList(undo.map(TrimEdit::encode)),
                    ArrayList(redo.map(TrimEdit::encode)),
                )
            },
            restore = { saved ->
                // Also read sessions saved before the timeline could contain multiple clips.
                val encoded = saved.first() as? IntArray
                if (encoded == null) {
                    val duration = saved[0] as Int
                    TrimSession(
                        durationMs = duration,
                        initialSelection = TrimSelection(saved[1] as Int, saved[2] as Int),
                        initialViewport = TrimViewport(saved[3] as Float, saved[4] as Float, duration),
                    )
                } else {
                    val edit = decodeTrimEdit(encoded)
                    val duration = edit.project.durationMs
                    TrimSession(
                        durationMs = duration,
                        initialSelection = edit.selection,
                        initialViewport = TrimViewport(edit.cursorMs.toFloat(), saved[1] as Float, duration),
                        initialProject = edit.project,
                    ).apply {
                        undoHistory = (saved[2] as List<*>).filterIsInstance<IntArray>().map(::decodeTrimEdit)
                        redoHistory = (saved[3] as List<*>).filterIsInstance<IntArray>().map(::decodeTrimEdit)
                    }
                }
            },
        )
    }
}

private data class TrimEdit(val project: TrimProject, val selection: TrimSelection, val cursorMs: Int) {
    fun encode(): IntArray = (listOf(selection.startMs, selection.endMs, cursorMs) +
        project.segments.flatMap { listOf(it.startMs, it.endMs) }).toIntArray()
}

private fun decodeTrimEdit(saved: IntArray): TrimEdit {
    val project = TrimProject(
        (3 until saved.size step 2).map { TrimSelection(saved[it], saved[it + 1]) },
    )
    return TrimEdit(project, TrimSelection(saved[0], saved[1]), saved[2])
}
