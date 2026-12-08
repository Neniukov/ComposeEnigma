package com.neniukov.composeenigma.ui.nextdoor

import androidx.compose.ui.geometry.Offset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NextDoorMotionTest {
    @Test
    fun `explored companies count distinct roles from controls and window gestures`() {
        val motion = NextDoorMotion()
        assertEquals(0, motion.selected)
        assertEquals(1, motion.viewedCount)
        repeat(4) { motion.choose(1) }
        assertEquals(2, motion.viewedCount)
        motion.touch(Offset(850f, 800f))
        assertEquals(2, motion.viewedCount)
        motion.touch(Offset(850f, 400f))
        assertEquals(3, motion.viewedCount)
        motion.send()
        motion.choose(0)
        assertEquals(2, motion.selected)
        assertEquals(3, motion.viewedCount)
        repeat(350) { motion.step(1f / 60f) }
        motion.reset()
        assertEquals(3, motion.viewedCount)
    }

    @Test
    fun `each company keeps its search stage through the application arrival`() {
        val motion = NextDoorMotion()
        assertEquals(CompanySearchStatus.Explored, motion.companyStatus(0))
        assertEquals(CompanySearchStatus.New, motion.companyStatus(1))

        motion.choose(1)
        assertEquals(CompanySearchStatus.Explored, motion.companyStatus(1))
        motion.viewRole()
        assertEquals(CompanySearchStatus.RoleViewed, motion.companyStatus(1))
        motion.choose(2)
        assertEquals(CompanySearchStatus.RoleViewed, motion.companyStatus(1))
        assertEquals(CompanySearchStatus.Explored, motion.companyStatus(2))

        motion.choose(1)
        motion.send()
        repeat(300) { motion.step(1f / 60f) }
        assertEquals(DoorChapter.Welcomed, motion.chapter)
        assertEquals(CompanySearchStatus.ApplicationSent, motion.companyStatus(1))
        assertEquals(CompanySearchStatus.Explored, motion.companyStatus(2))

        motion.reset()
        assertEquals(CompanySearchStatus.ApplicationSent, motion.companyStatus(1))
    }

    @Test
    fun `extreme touch stays inside the street and release clears the light`() {
        val motion = NextDoorMotion()
        motion.touch(Offset(-10000f, 500f))
        repeat(240) { motion.step(1f / 60f) }
        assertEquals(0, motion.selected)
        assertTrue(motion.heroX in 70f..100f)
        motion.touch(Offset(Float.NaN, 0f))
        motion.step(Float.NaN)
        assertTrue(motion.heroX.isFinite())
        motion.release()
        assertNull(motion.light)
    }

    @Test
    fun `flight keeps its studio and cannot restart from repeated taps`() {
        val motion = NextDoorMotion()
        motion.choose(2)
        motion.send()
        repeat(60) { motion.step(1f / 60f) }
        val elapsed = motion.chapterTime
        val start = motion.planeStart
        motion.choose(0)
        motion.touch(Offset(40f, 400f))
        motion.send()
        assertEquals(2, motion.selected)
        assertEquals(elapsed, motion.chapterTime)
        assertEquals(start, motion.planeStart)
        assertNull(motion.light)
        repeat(180) { motion.step(1f / 60f) }
        assertEquals(DoorChapter.Welcomed, motion.chapter)
        assertEquals(NextDoorMotion.doorX(2), motion.heroX, 3f)
    }

    @Test
    fun `another walk restores exploration and permits another studio`() {
        val motion = NextDoorMotion()
        motion.send()
        repeat(250) { motion.step(1f / 60f) }
        motion.reset()
        motion.choose(0)
        assertEquals(DoorChapter.Exploring, motion.chapter)
        assertEquals(0f, motion.chapterTime)
        assertEquals(0, motion.selected)
        motion.send()
        assertEquals(DoorChapter.Flying, motion.chapter)
    }

    @Test
    fun `a stalled frame cannot skip the story`() {
        val motion = NextDoorMotion()
        motion.send()
        motion.step(3600f)
        assertEquals(DoorChapter.Flying, motion.chapter)
        assertEquals(0.05f, motion.chapterTime)
        motion.step(-10f)
        assertEquals(0.05f, motion.chapterTime)
    }
}
