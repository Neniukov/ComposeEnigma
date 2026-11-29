package com.neniukov.composeenigma.ui.apartment

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

internal data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(other: Vec3) = Vec3(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: Vec3) = Vec3(x - other.x, y - other.y, z - other.z)
    operator fun times(value: Float) = Vec3(x * value, y * value, z * value)
    fun unit(): Vec3 = this * (1f / sqrt(x * x + y * y + z * z).coerceAtLeast(.00001f))
    fun cross(other: Vec3) = Vec3(y * other.z - z * other.y, z * other.x - x * other.z, x * other.y - y * other.x)
    fun rotated(yaw: Float) = Vec3(x * cos(yaw) + z * sin(yaw), y, z * cos(yaw) - x * sin(yaw))
}

internal enum class Surface {
    Plaster, OakFloor, Walnut, Linen, Stone, Metal, Rug, Leaf, Glow, Glass, Exterior, Art, Sky, Screen,
}

internal data class Finish(val color: Int, val surface: Surface) {
    val linear = Vec3(
        ((color shr 16 and 255) / 255f).pow(2.2f),
        ((color shr 8 and 255) / 255f).pow(2.2f),
        ((color and 255) / 255f).pow(2.2f),
    )
}

internal class ApartmentMesh {
    private var values = FloatArray(8192)
    private var length = 0
    fun vertices(): FloatArray = values.copyOf(length)

    fun box(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        finish: Finish,
        radius: Float = 0f,
        yaw: Float = 0f,
    ) {
        val center = Vec3((x1 + x2) / 2f, (y1 + y2) / 2f, (z1 + z2) / 2f)
        val half = Vec3((x2 - x1) / 2f, (y2 - y1) / 2f, (z2 - z1) / 2f)
        val bevel = radius.coerceAtMost(minOf(half.x, half.y, half.z) * .91f)
        for (axis in 0..2) {
            val a = (axis + 1) % 3
            val b = (axis + 2) % 3
            val edgeA = ticks(half.at(a), bevel)
            val edgeB = ticks(half.at(b), bevel)
            for (sign in intArrayOf(-1, 1)) {
                val normal = components(axis, sign.toFloat(), 0f, 0f)
                for (i in 0 until edgeA.lastIndex) {
                    for (j in 0 until edgeB.lastIndex) {
                        val p0 = components(axis, half.at(axis) * sign, edgeA[i], edgeB[j])
                        val p1 = components(axis, half.at(axis) * sign, edgeA[i + 1], edgeB[j])
                        val p2 = components(axis, half.at(axis) * sign, edgeA[i + 1], edgeB[j + 1])
                        val p3 = components(axis, half.at(axis) * sign, edgeA[i], edgeB[j + 1])
                        val points = if (sign > 0) arrayOf(p0, p1, p2, p0, p2, p3) else arrayOf(p0, p2, p1, p0, p3, p2)
                        for (point in points) {
                            val core = Vec3(
                                point.x.coerceIn(-half.x + bevel, half.x - bevel),
                                point.y.coerceIn(-half.y + bevel, half.y - bevel),
                                point.z.coerceIn(-half.z + bevel, half.z - bevel),
                            )
                            val n = if (bevel > 0f) (point - core).unit() else normal
                            vertex(center + (core + n * bevel).rotated(yaw), n.rotated(yaw), finish)
                        }
                    }
                }
            }
        }
    }

    fun tube(start: Vec3, end: Vec3, bottomRadius: Float, topRadius: Float, finish: Finish, sides: Int = 14) {
        val axis = (end - start).unit()
        val u = axis.cross(if (abs(axis.y) < .8f) Vec3(0f, 1f, 0f) else Vec3(0f, 0f, 1f)).unit()
        val v = axis.cross(u)
        for (index in 0 until sides) {
            val a = direction(index, sides, u, v)
            val b = direction(index + 1, sides, u, v)
            val p = start + a * bottomRadius
            val q = start + b * bottomRadius
            val r = end + b * topRadius
            val s = end + a * topRadius
            vertex(p, a, finish)
            vertex(q, b, finish)
            vertex(r, b, finish)
            vertex(p, a, finish)
            vertex(r, b, finish)
            vertex(s, a, finish)
            if (bottomRadius > .0001f) triangle(start, q, p, axis * -1f, finish)
            if (topRadius > .0001f) triangle(end, s, r, axis, finish)
        }
    }

    fun ellipsoid(center: Vec3, scale: Vec3, finish: Finish, yaw: Float = 0f, rings: Int = 9, sides: Int = 16) {
        fun point(ring: Int, side: Int): Vec3 {
            val latitude = PI.toFloat() * ring / rings
            val longitude = 2f * PI.toFloat() * side / sides
            return Vec3(sin(latitude) * cos(longitude), cos(latitude), sin(latitude) * sin(longitude))
        }
        fun emit(direction: Vec3) {
            val local = Vec3(direction.x * scale.x, direction.y * scale.y, direction.z * scale.z)
            val normal = Vec3(direction.x / scale.x, direction.y / scale.y, direction.z / scale.z).unit()
            vertex(center + local.rotated(yaw), normal.rotated(yaw), finish)
        }
        for (ring in 0 until rings) {
            for (side in 0 until sides) {
                val a = point(ring, side)
                val b = point(ring, side + 1)
                val c = point(ring + 1, side + 1)
                val d = point(ring + 1, side)
                emit(a)
                emit(b)
                emit(c)
                emit(a)
                emit(c)
                emit(d)
            }
        }
    }

    fun quad(a: Vec3, b: Vec3, c: Vec3, d: Vec3, normal: Vec3, finish: Finish) {
        triangle(a, b, c, normal, finish)
        triangle(a, c, d, normal, finish)
    }

    private fun triangle(a: Vec3, b: Vec3, c: Vec3, normal: Vec3, finish: Finish) {
        vertex(a, normal, finish)
        vertex(b, normal, finish)
        vertex(c, normal, finish)
    }

    private fun vertex(point: Vec3, normal: Vec3, finish: Finish) {
        if (length + Stride > values.size) values = values.copyOf(values.size * 2)
        values[length++] = point.x
        values[length++] = point.y
        values[length++] = point.z
        values[length++] = normal.x
        values[length++] = normal.y
        values[length++] = normal.z
        values[length++] = finish.linear.x
        values[length++] = finish.linear.y
        values[length++] = finish.linear.z
        values[length++] = finish.surface.ordinal.toFloat()
    }

    private fun ticks(half: Float, radius: Float): FloatArray =
        if (radius == 0f) floatArrayOf(-half, half)
        else floatArrayOf(-half, -half + radius * .42f, -half + radius, half - radius, half - radius * .42f, half)

    private fun Vec3.at(axis: Int) = when (axis) {
        0 -> x
        1 -> y
        else -> z
    }

    private fun components(axis: Int, axisValue: Float, first: Float, second: Float) = when (axis) {
        0 -> Vec3(axisValue, first, second)
        1 -> Vec3(second, axisValue, first)
        else -> Vec3(first, second, axisValue)
    }

    private fun direction(index: Int, sides: Int, u: Vec3, v: Vec3): Vec3 {
        val angle = 2f * PI.toFloat() * index / sides
        return u * cos(angle) + v * sin(angle)
    }

    companion object {
        const val Stride = 10
    }
}
