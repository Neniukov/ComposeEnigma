package com.neniukov.composeenigma.ui.darkroom

import androidx.compose.ui.geometry.Offset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DarkroomMotionTest {
    @Test
    fun `a downward wash exposes the top before the bottom and keeps the exposure after settling`() {
        val motion = DarkroomMotion()
        val mask = IntArray(EMULSION_COLUMNS * EMULSION_ROWS)
        motion.nudge(Offset(0f, 25f), startPass = true)
        repeat(31) { motion.advance(0.016f) }
        motion.copyEmulsionMask(mask)

        assertEquals(PrintStage.Developing, motion.stage)
        assertTrue(mask[18] ushr 24 > 0)
        assertEquals(0, mask[mask.lastIndex - 17] ushr 24)

        settle(motion)
        assertTrue(motion.progress in 0.25f..0.65f)
        motion.copyEmulsionMask(mask)
        assertTrue(mask[mask.lastIndex - 17] ushr 24 > 0)
    }

    @Test
    fun `automatic rocking finishes the print and a short pull drops it back`() {
        val motion = DarkroomMotion()
        motion.agitate()
        settle(motion)

        assertEquals(PrintStage.Ready, motion.stage)
        assertEquals(1f, motion.progress)
        motion.pullPrint(0.2f)
        motion.releasePrint()
        settle(motion)
        assertEquals(PrintStage.Ready, motion.stage)
        assertEquals(0f, motion.lift)

        motion.pullPrint(0.63f)
        motion.releasePrint()
        settle(motion)
        assertEquals(PrintStage.Lifted, motion.stage)
        assertEquals(1f, motion.lift)
    }

    @Test
    fun `a fresh print clears the developing pass and all exposure`() {
        val motion = DarkroomMotion()
        motion.agitate()
        repeat(45) { motion.advance(0.016f) }
        assertTrue(motion.progress > 0f)

        motion.newPrint()

        val mask = IntArray(EMULSION_COLUMNS * EMULSION_ROWS)
        motion.copyEmulsionMask(mask)
        assertTrue(mask.all { it == 0 })
        assertEquals(PrintStage.Fresh, motion.stage)
        assertEquals(0f, motion.progress)
        assertFalse(motion.animating)
    }

    @Test
    fun `a cancelled long pull returns to the tray without lifting the print`() {
        val motion = DarkroomMotion()
        motion.agitate()
        settle(motion)
        motion.pullPrint(0.65f)
        motion.cancelPull()
        settle(motion)

        assertEquals(PrintStage.Ready, motion.stage)
        assertEquals(0f, motion.lift)
    }

    @Test
    fun `disabled animations settle development and lifting in one frame`() {
        val motion = DarkroomMotion()
        motion.agitate()
        motion.advanceFrame(0.016f, durationScale = 0f)

        assertEquals(PrintStage.Ready, motion.stage)
        assertEquals(1f, motion.progress)
        assertFalse(motion.animating)

        motion.liftPrint()
        motion.advanceFrame(0.016f, durationScale = 0f)

        assertEquals(PrintStage.Lifted, motion.stage)
        assertEquals(1f, motion.lift)
        assertFalse(motion.animating)
    }

    private fun settle(motion: DarkroomMotion) {
        repeat(420) {
            if (!motion.animating) return
            motion.advance(0.016f)
        }
        error("Motion did not settle within 6.72 seconds")
    }
}
