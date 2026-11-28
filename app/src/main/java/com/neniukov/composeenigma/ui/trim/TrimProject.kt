package com.neniukov.composeenigma.ui.trim

internal data class TrimClip(val source: TrimSelection, val timelineStartMs: Int) {
    val timelineEndMs: Int get() = timelineStartMs + source.lengthMs

    fun sourceTimeAt(timelineMs: Int): Int = source.startMs + (timelineMs - timelineStartMs)

    fun intersect(startMs: Int, endMs: Int): TrimClip? {
        val start = maxOf(startMs, timelineStartMs)
        val end = minOf(endMs, timelineEndMs)
        return if (start < end) TrimClip(TrimSelection(sourceTimeAt(start), sourceTimeAt(end)), start)
        else null
    }
}

internal data class TrimFilmCell(val timeline: TrimCell, val source: TrimCell)

internal data class TrimProject(val segments: List<TrimSelection>) {
    init {
        require(segments.isNotEmpty())
    }

    val clips: List<TrimClip> = buildList {
        var start = 0
        for (segment in segments) {
            add(TrimClip(segment, start))
            start += segment.lengthMs
        }
    }
    val durationMs: Int get() = clips.last().timelineEndMs

    fun clipIndexAt(timeMs: Int): Int =
        clips.indexOfFirst { timeMs < it.timelineEndMs }.takeIf { it >= 0 } ?: clips.lastIndex

    fun canSplit(timeMs: Int): Boolean {
        val clip = clips[clipIndexAt(timeMs)]
        return timeMs - clip.timelineStartMs >= MinimumSplitMs && clip.timelineEndMs - timeMs >= MinimumSplitMs
    }

    fun split(timeMs: Int): TrimProject? {
        if (!canSplit(timeMs)) return null
        val index = clipIndexAt(timeMs)
        val clip = clips[index]
        val sourceTime = clip.sourceTimeAt(timeMs)
        val updated = segments.toMutableList()
        updated[index] = TrimSelection(clip.source.startMs, sourceTime)
        updated.add(index + 1, TrimSelection(sourceTime, clip.source.endMs))
        return TrimProject(updated)
    }

    fun remove(index: Int): TrimProject = TrimProject(segments.filterIndexed { i, _ -> index != i })

    fun sourceTimeAt(timeMs: Int): Int = clips[clipIndexAt(timeMs)].sourceTimeAt(timeMs)

    fun playbackClips(selection: TrimSelection): List<TrimClip> = buildList {
        for (clip in clips) {
            val selected = clip.intersect(selection.startMs, selection.endMs) ?: continue
            val previous = lastOrNull()
            if (previous != null && previous.source.endMs == selected.source.startMs) {
                set(lastIndex, previous.copy(source = previous.source.copy(endMs = selected.source.endMs)))
            } else {
                add(selected)
            }
        }
    }

    fun filmCells(cells: List<TrimCell>): List<TrimFilmCell> = buildList {
        for (cell in cells) {
            var index = clipIndexAt(cell.startMs)
            while (index < clips.size && clips[index].timelineStartMs < cell.endMs) {
                val part = clips[index].intersect(cell.startMs, cell.endMs)
                if (part != null) {
                    add(TrimFilmCell(
                        TrimCell(part.timelineStartMs, part.timelineEndMs),
                        TrimCell(part.source.startMs, part.source.endMs),
                    ))
                }
                index++
            }
        }
    }

    private companion object {
        const val MinimumSplitMs = 100
    }
}
