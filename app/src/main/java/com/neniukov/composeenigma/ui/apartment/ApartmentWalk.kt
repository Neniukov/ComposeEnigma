package com.neniukov.composeenigma.ui.apartment

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

internal data class WalkPoint(val x: Float, val z: Float) {
    fun distanceTo(other: WalkPoint): Float = hypot(x - other.x, z - other.z)
}

internal data class ApartmentCamera(
    val position: WalkPoint = WalkPoint(0f, -1.68f),
    val yaw: Float = 0f,
    val pitch: Float = 0f,
    val entranceOpen: Boolean = false,
    val balconyOpen: Boolean = false,
) {
    val stop: ApartmentStop
        get() = when {
            position.z < .16f -> ApartmentStop.Entrance
            position.z < 3.55f -> ApartmentStop.Hall
            position.z < 7.73f -> ApartmentStop.Living
            position.z < 9.14f -> ApartmentStop.Window
            else -> ApartmentStop.Balcony
        }
}

internal enum class ApartmentStop(val point: WalkPoint, val yaw: Float, val pitch: Float) {
    Entrance(WalkPoint(0f, -1.68f), 0f, -.04f),
    Hall(WalkPoint(0f, 1.85f), 0f, -.04f),
    Living(WalkPoint(-.88f, 5.12f), .92f, -.15f),
    Window(WalkPoint(-.92f, 8.04f), .14f, -.05f),
    Balcony(WalkPoint(-1.96f, 10.35f), .33f, -.055f);

    val next: ApartmentStop? get() = entries.getOrNull(ordinal + 1)
}

internal data class WalkBounds(val left: Float, val front: Float, val right: Float, val back: Float) {
    fun contains(point: WalkPoint, margin: Float = 0f): Boolean =
        point.x >= left - margin && point.x <= right + margin &&
            point.z >= front - margin && point.z <= back + margin
}

internal object ApartmentLayout {
    const val EntryLeft = -.59f
    const val EntryRight = .59f
    const val HallEnd = 3.42f
    const val Glazing = 9.05f
    const val BalconyLeft = -2.77f
    const val BalconyRight = -1.31f

    val sofa = WalkBounds(2.02f, 5.35f, 3.29f, 8.03f)
    val coffeeTable = WalkBounds(.57f, 5.98f, 1.63f, 7.34f)
    val mediaConsole = WalkBounds(-3.25f, 5.28f, -2.72f, 7.88f)
    val armchair = WalkBounds(1.65f, 3.84f, 2.68f, 4.83f)
    val hallCabinet = WalkBounds(-1.13f, .74f, -.76f, 2.36f)
    val balconySeat = WalkBounds(1.10f, 9.55f, 2.52f, 10.24f)

    private const val Radius = .19f
    private val floors = listOf(
        WalkBounds(-1.31f, -2.64f, 1.31f, 0f),
        WalkBounds(-1.12f, 0f, 1.12f, HallEnd),
        WalkBounds(-3.34f, HallEnd, 3.38f, Glazing),
        WalkBounds(-3.24f, Glazing, 3.28f, 11.18f),
    )
    private val obstacles = listOf(
        sofa, coffeeTable, mediaConsole, armchair, hallCabinet, balconySeat,
        WalkBounds(2.76f, 8.37f, 3.23f, 8.84f),
        WalkBounds(2.75f, 10.47f, 3.11f, 10.93f),
        WalkBounds(-3.10f, 10.72f, -2.76f, 11.07f),
    )

    fun canStand(point: WalkPoint, entranceOpen: Boolean, balconyOpen: Boolean): Boolean {
        if (!covered(point.x - Radius, point.z - Radius) || !covered(point.x + Radius, point.z - Radius) ||
            !covered(point.x - Radius, point.z + Radius) || !covered(point.x + Radius, point.z + Radius)
        ) return false
        if (abs(point.z) < Radius + .065f &&
            (!entranceOpen || point.x !in (EntryLeft + Radius)..(EntryRight - Radius))
        ) return false
        if (abs(point.z - Glazing) < Radius + .065f &&
            (!balconyOpen || point.x !in (BalconyLeft + Radius)..(BalconyRight - Radius))
        ) return false
        return obstacles.none { it.contains(point, Radius) }
    }

    private fun covered(x: Float, z: Float): Boolean {
        val edge = WalkPoint(x, z)
        return floors.any { it.contains(edge) }
    }

    fun walk(from: WalkPoint, dx: Float, dz: Float, entry: Boolean, balcony: Boolean): WalkPoint {
        val alongX = WalkPoint(from.x + dx, from.z).takeIf { canStand(it, entry, balcony) } ?: from
        return WalkPoint(alongX.x, alongX.z + dz).takeIf { canStand(it, entry, balcony) } ?: alongX
    }

    // A short grid search lets guided travel start anywhere, including after free exploration.
    fun path(from: WalkPoint, to: WalkPoint, entry: Boolean, balcony: Boolean): List<WalkPoint> {
        if (clearLine(from, to, entry, balcony)) return listOf(to)

        val step = .16f
        val width = 48
        val depth = 90
        val originX = -3.76f
        val originZ = -2.83f
        fun point(cell: Int) = WalkPoint(originX + cell % width * step, originZ + cell / width * step)
        val startX = ((from.x - originX) / step).roundToInt()
        val startZ = ((from.z - originZ) / step).roundToInt()
        val parents = IntArray(width * depth) { -1 }
        val queue = ArrayDeque<Int>()
        for (z in (startZ - 1)..(startZ + 1)) {
            for (x in (startX - 1)..(startX + 1)) {
                if (x !in 0 until width || z !in 0 until depth) continue
                val cell = z * width + x
                if (clearLine(from, point(cell), entry, balcony)) {
                    parents[cell] = cell
                    queue.addLast(cell)
                }
            }
        }
        val directions = intArrayOf(1, -1, width, -width)
        while (queue.isNotEmpty()) {
            var cell = queue.removeFirst()
            val here = point(cell)
            if (here.distanceTo(to) < .65f && clearLine(here, to, entry, balcony)) {
                val route = mutableListOf(to)
                while (parents[cell] != cell) {
                    route.add(point(cell))
                    cell = parents[cell]
                }
                route.add(point(cell))
                route.reverse()
                return shortenPath(from, route, entry, balcony)
            }
            for (direction in directions) {
                val neighbor = cell + direction
                if (neighbor in parents.indices && parents[neighbor] < 0 &&
                    here.distanceTo(point(neighbor)) < step * 1.2f &&
                    clearLine(here, point(neighbor), entry, balcony)
                ) {
                    parents[neighbor] = cell
                    queue.addLast(neighbor)
                }
            }
        }
        return emptyList()
    }

    private fun shortenPath(
        from: WalkPoint,
        path: List<WalkPoint>,
        entry: Boolean,
        balcony: Boolean,
    ): List<WalkPoint> {
        var current = from
        var index = 0
        val result = mutableListOf<WalkPoint>()
        while (index < path.size) {
            val farthest = (path.lastIndex downTo index).first { clearLine(current, path[it], entry, balcony) }
            current = path[farthest]
            result.add(current)
            index = farthest + 1
        }
        return result
    }

    private fun clearLine(from: WalkPoint, to: WalkPoint, entry: Boolean, balcony: Boolean): Boolean {
        val steps = ceil(from.distanceTo(to) / .07f).toInt().coerceAtLeast(1)
        return (1..steps).all { step ->
            val t = step.toFloat() / steps
            canStand(WalkPoint(blend(from.x, to.x, t), blend(from.z, to.z, t)), entry, balcony)
        }
    }
}

internal class ApartmentWalk(start: ApartmentCamera) {
    var camera = start
        private set
    var entryProgress = if (start.entranceOpen) 1f else 0f
        private set
    var balconyProgress = if (start.balconyOpen) 1f else 0f
        private set
    var guiding = false
        private set
    var eyeHeight = 1.63f
        private set

    private var route = ArrayDeque<WalkPoint>()
    private var target: ApartmentStop? = null
    private var stepPhase = 0f
    private var bob = 0f

    fun guide(destination: ApartmentStop) {
        camera = camera.copy(
            entranceOpen = camera.entranceOpen || destination != ApartmentStop.Entrance,
            balconyOpen = camera.balconyOpen || destination == ApartmentStop.Balcony,
        )
        val path = ApartmentLayout.path(camera.position, destination.point, camera.entranceOpen, camera.balconyOpen)
        if (path.isEmpty()) return
        route = ArrayDeque(path)
        target = destination
        guiding = true
    }

    fun look(dx: Float, dy: Float) {
        stopGuidance()
        camera = camera.copy(
            yaw = wrapAngle(camera.yaw - dx),
            pitch = (camera.pitch + dy).coerceIn(-1.18f, 1.18f),
        )
    }

    fun stopGuidance() {
        guiding = false
        route.clear()
        target = null
    }

    fun advance(seconds: Float, strafe: Float, forward: Float, reduceMotion: Boolean): Boolean {
        val entryDelta = if (reduceMotion) 1f else seconds * 1.85f
        val balconyDelta = if (reduceMotion) 1f else seconds * 1.6f
        entryProgress = doorProgress(entryProgress, camera.entranceOpen, entryDelta)
        balconyProgress = doorProgress(balconyProgress, camera.balconyOpen, balconyDelta)
        val old = camera.position
        val walking = abs(strafe) + abs(forward) > .035f
        if (walking) {
            stopGuidance()
            val distance = 2.0f * seconds
            val x = (sin(camera.yaw) * forward - cos(camera.yaw) * strafe) * distance
            val z = (cos(camera.yaw) * forward + sin(camera.yaw) * strafe) * distance
            camera = camera.copy(position = ApartmentLayout.walk(old, x, z, entryProgress > .84f, balconyProgress > .89f))
        } else if (guiding) {
            advanceGuide(seconds, reduceMotion)
        }
        val moved = old.distanceTo(camera.position)
        if (moved > .001f) stepPhase = (stepPhase + moved * 8.6f) % (2f * PI.toFloat())
        bob = blend(bob, if (moved > .001f && !reduceMotion) .017f else 0f, 1f - exp(-seconds * 13f))
        eyeHeight = 1.63f + sin(stepPhase) * bob
        return guiding || walking || bob > .0008f ||
            entryProgress != doorProgress(entryProgress, camera.entranceOpen, 1f) ||
            balconyProgress != doorProgress(balconyProgress, camera.balconyOpen, 1f)
    }

    private fun advanceGuide(seconds: Float, reduceMotion: Boolean) {
        val destination = target ?: return
        if ((camera.entranceOpen && entryProgress < .86f) || (camera.balconyOpen && balconyProgress < .90f)) return
        if (reduceMotion) {
            finishGuide(destination)
            return
        }
        val next = route.firstOrNull()
        val old = camera.position
        val distance = next?.distanceTo(old) ?: 0f
        val t = 1f - exp(-seconds * 5.2f)
        val position = if (next != null && distance > .015f) {
            val progress = (seconds * 2.45f / distance).coerceAtMost(1f)
            WalkPoint(blend(old.x, next.x, progress), blend(old.z, next.z, progress))
        } else {
            if (next != null) route.removeFirst()
            next ?: old
        }
        val toward = if (next != null && distance > .12f) {
            atan2(next.x - old.x, next.z - old.z)
        } else destination.yaw
        val framing = if (route.size <= 1) (1f - distance / 1.7f).coerceIn(0f, 1f) else 0f
        val yaw = turnToward(camera.yaw, turnToward(toward, destination.yaw, framing), t)
        val pitch = blend(camera.pitch, destination.pitch, t)
        camera = camera.copy(position = position, yaw = yaw, pitch = pitch)
        if (route.isEmpty() && abs(wrapAngle(destination.yaw - yaw)) < .014f &&
            abs(destination.pitch - pitch) < .01f
        ) {
            finishGuide(destination)
        }
    }

    private fun finishGuide(destination: ApartmentStop) {
        val returning = destination == ApartmentStop.Entrance
        camera = camera.copy(
            position = destination.point,
            yaw = destination.yaw,
            pitch = destination.pitch,
            entranceOpen = camera.entranceOpen && !returning,
            balconyOpen = camera.balconyOpen && !returning,
        )
        stopGuidance()
    }

    private fun doorProgress(progress: Float, open: Boolean, increment: Float): Float =
        (progress + if (open) increment else -increment).coerceIn(0f, 1f)
}

internal fun blend(a: Float, b: Float, t: Float): Float = a + (b - a) * t

private fun turnToward(a: Float, b: Float, t: Float): Float = wrapAngle(a + wrapAngle(b - a) * t)

private fun wrapAngle(value: Float): Float {
    val pi = PI.toFloat()
    return ((value + pi) % (2f * pi) + 2f * pi) % (2f * pi) - pi
}
