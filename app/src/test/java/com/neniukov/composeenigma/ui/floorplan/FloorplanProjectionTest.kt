package com.neniukov.composeenigma.ui.floorplan

import androidx.compose.ui.geometry.Size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FloorplanProjectionTest {
    @Test
    fun `tapping projected floors selects the same room throughout the tilt`() {
        for (size in listOf(Size(353f, 315f), Size(500f, 270f))) {
            for (tilt in listOf(0f, .25f, .5f, .75f, 1f)) {
                val projection = FloorplanProjection(size, tilt)
                for (room in FloorplanRoom.entries) {
                    val center = room.bounds.center
                    val tap = projection.project(center.x, center.y)
                    assertEquals(room, projection.roomAt(tap), "Room at tilt $tilt in $size")
                }
            }
        }
    }

    @Test
    fun `tapping outside the apartment leaves the selection alone`() {
        val projection = FloorplanProjection(Size(353f, 315f), tilt = 1f)
        assertNull(projection.roomAt(projection.project(-.4f, 4f)))
        assertNull(projection.roomAt(projection.project(5f, 8.4f)))
    }
}
