package com.neniukov.composeenigma.ui.trim

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

internal const val TrimSampleDurationMs = 12_000
internal const val TrimMinimumSelectionMs = 500

internal enum class TrimHandle { Start, End }

internal data class TrimSelection(val startMs: Int, val endMs: Int) {
    val lengthMs: Int get() = endMs - startMs

    fun move(handle: TrimHandle, requestedMs: Int, durationMs: Int = TrimSampleDurationMs): TrimSelection {
        val minimum = minOf(TrimMinimumSelectionMs, durationMs)
        return when (handle) {
            TrimHandle.Start -> copy(startMs = requestedMs.coerceIn(0, endMs - minimum))
            TrimHandle.End -> copy(endMs = requestedMs.coerceIn(startMs + minimum, durationMs))
        }
    }

    operator fun get(handle: TrimHandle): Int = when (handle) {
        TrimHandle.Start -> startMs
        TrimHandle.End -> endMs
    }
}

internal data class TrimViewport(
    val centerMs: Float,
    val zoom: Float,
    val durationMs: Int = TrimSampleDurationMs,
) {
    val maximumZoom: Float get() = maxOf(5f, durationMs / 2_500f)

    fun timeAt(x: Float, width: Float): Float = centerMs + (x - width / 2f) / pixelsPerMs(width)

    fun positionOf(timeMs: Float, width: Float): Float = width / 2f + (timeMs - centerMs) * pixelsPerMs(width)

    fun panBy(deltaX: Float, width: Float): TrimViewport =
        copy(centerMs = (centerMs - deltaX / pixelsPerMs(width)).coerceIn(0f, durationMs.toFloat()))

    fun transform(previousX: Float, currentX: Float, factor: Float, width: Float): TrimViewport {
        val anchor = timeAt(previousX, width)
        val adjusted = copy(zoom = (zoom * factor).coerceIn(1f, maximumZoom))
        return adjusted.copy(
            centerMs = (anchor - (currentX - width / 2f) / adjusted.pixelsPerMs(width))
                .coerceIn(0f, durationMs.toFloat()),
        )
    }

    fun cells(width: Float, preferredWidth: Float, samplingZoom: Float = zoom): List<TrimCell> {
        if (width <= 0f) return emptyList()
        val step = trimTimeStep(preferredWidth / pixelsPerMs(width, samplingZoom))
        val visibleStart = timeAt(0f, width).coerceAtLeast(0f)
        val visibleEnd = timeAt(width, width).coerceAtMost(durationMs.toFloat())
        val first = floor(visibleStart / step).toLong() * step
        return (first until ceil(visibleEnd).toLong() step step.toLong()).map { start ->
            val end = (start + step).coerceAtMost(durationMs.toLong())
            TrimCell(start.toInt(), end.toInt())
        }
    }

    private fun pixelsPerMs(width: Float, scale: Float = zoom): Float =
        width * 0.88f * scale / durationMs
}

internal data class TrimCell(val startMs: Int, val endMs: Int) {
    val sampleMs: Int get() = startMs + (endMs - startMs) / 2

    fun nearestCached(candidates: Set<TrimCell>): TrimCell? {
        var nearest: TrimCell? = null
        var distance = Int.MAX_VALUE
        for (candidate in candidates) {
            if (candidate.startMs >= endMs || candidate.endMs <= startMs) continue
            val candidateDistance = abs(candidate.sampleMs - sampleMs)
            if (candidateDistance < distance) {
                nearest = candidate
                distance = candidateDistance
            }
        }
        return nearest
    }
}

internal fun trimTimeStep(idealMs: Float): Int {
    var step = 250
    while (step < idealMs && step < 1_000_000_000) step *= 2
    return step
}
