package com.neniukov.composeenigma.ui.floorplan

import androidx.annotation.StringRes
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.neniukov.composeenigma.R

internal const val PlanWidth = 10f
internal const val PlanDepth = 8f
internal const val RoomDividerX = 5.8f
internal const val RoomDividerY = 4.8f

internal enum class FloorplanRoom(
    @param:StringRes val label: Int,
    @param:StringRes val description: Int,
    val area: Int,
    val bounds: Rect,
) {
    Living(R.string.floorplan_living, R.string.floorplan_living_detail, 46, Rect(0f, 0f, RoomDividerX, PlanDepth)),
    Bedroom(R.string.floorplan_bedroom, R.string.floorplan_bedroom_detail, 20, Rect(RoomDividerX, 0f, PlanWidth, RoomDividerY)),
    Bath(R.string.floorplan_bath, R.string.floorplan_bath_detail, 14, Rect(RoomDividerX, RoomDividerY, PlanWidth, PlanDepth)),
}

// An affine projection that can be inverted at floor height for touch input.
internal class FloorplanProjection(size: Size, tilt: Float) {
    private val zoom = minOf(size.width / 15.2f, size.height / 11.6f)
    private val origin = Offset(size.width / 2f, size.height / 2f + zoom * .55f * tilt)
    private val xx = 1f - .18f * tilt
    private val xy = -.60f * tilt
    private val yx = .40f * tilt
    private val yy = 1f - .47f * tilt

    fun project(x: Float, y: Float, z: Float = 0f): Offset {
        val dx = x - PlanWidth / 2f
        val dy = y - PlanDepth / 2f
        return origin + Offset(
            (xx * dx + xy * dy) * zoom,
            (yx * dx + yy * dy - z) * zoom,
        )
    }

    fun roomAt(position: Offset): FloorplanRoom? {
        val point = (position - origin) / zoom
        val determinant = xx * yy - xy * yx
        val floor = Offset(
            (yy * point.x - xy * point.y) / determinant + PlanWidth / 2f,
            (xx * point.y - yx * point.x) / determinant + PlanDepth / 2f,
        )
        return FloorplanRoom.entries.firstOrNull { it.bounds.contains(floor) }
    }
}
