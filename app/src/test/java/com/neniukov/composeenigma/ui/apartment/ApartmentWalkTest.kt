package com.neniukov.composeenigma.ui.apartment

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ApartmentWalkTest {
    @Test
    fun `guided tour traverses every stop and returns through the open doors`() {
        val walk = ApartmentWalk(ApartmentCamera())
        for (stop in ApartmentStop.entries.drop(1) + ApartmentStop.Entrance) {
            walk.guide(stop)
            assertTrue(walk.guiding, "Route to $stop")
            repeat(420) {
                walk.advance(1f / 60f, 0f, 0f, reduceMotion = false)
                assertTrue(
                    ApartmentLayout.canStand(walk.camera.position, walk.entryProgress > .84f, walk.balconyProgress > .89f),
                    "Blocked position on the way to $stop: ${walk.camera.position}",
                )
            }
            assertFalse(walk.guiding, "Settled at $stop")
            assertEquals(stop, walk.camera.stop)
            assertEquals(stop.point, walk.camera.position)
            if (stop == ApartmentStop.Balcony) {
                assertTrue(walk.camera.entranceOpen)
                assertTrue(walk.camera.balconyOpen)
            }
        }
        assertEquals(0f, walk.entryProgress)
        assertEquals(0f, walk.balconyProgress)
    }

    @Test
    fun `closed doors furniture and balcony rail stop the player`() {
        assertFalse(ApartmentLayout.canStand(WalkPoint(0f, 0f), entranceOpen = false, balconyOpen = false))
        assertTrue(ApartmentLayout.canStand(WalkPoint(0f, 0f), entranceOpen = true, balconyOpen = false))
        assertFalse(ApartmentLayout.canStand(WalkPoint(-2f, 9.05f), entranceOpen = true, balconyOpen = false))
        assertTrue(ApartmentLayout.canStand(WalkPoint(-2f, 9.05f), entranceOpen = true, balconyOpen = true))
        assertFalse(ApartmentLayout.canStand(WalkPoint(0f, 9.05f), entranceOpen = true, balconyOpen = true))
        assertFalse(ApartmentLayout.canStand(WalkPoint(2.10f, 6f), entranceOpen = true, balconyOpen = true))
        assertFalse(ApartmentLayout.canStand(WalkPoint(-2f, 11.2f), entranceOpen = true, balconyOpen = true))
    }

    @Test
    fun `manual movement around furniture can rejoin the route`() {
        val walk = ApartmentWalk(ApartmentCamera(position = WalkPoint(1.21f, 8.53f), entranceOpen = true))
        walk.guide(ApartmentStop.Balcony)
        assertTrue(walk.guiding)
        walk.look(.30f, -.10f)
        assertFalse(walk.guiding)
        walk.guide(ApartmentStop.Balcony)
        repeat(360) { walk.advance(1f / 60f, 0f, 0f, reduceMotion = false) }
        assertEquals(ApartmentStop.Balcony.point, walk.camera.position)
    }

    @Test
    fun `reduced motion opens the door and settles at the selected stop immediately`() {
        val walk = ApartmentWalk(ApartmentCamera())
        walk.guide(ApartmentStop.Hall)
        val requiresMoreFrames = walk.advance(1f / 60f, 0f, 0f, reduceMotion = true)
        assertFalse(requiresMoreFrames)
        assertEquals(1f, walk.entryProgress)
        assertEquals(ApartmentStop.Hall.point, walk.camera.position)
        assertEquals(1.63f, walk.eyeHeight)
    }
}
