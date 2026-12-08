package com.neniukov.composeenigma.ui.nextdoor

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

internal enum class DoorChapter { Exploring, Flying, Welcomed }
internal enum class CompanySearchStatus { New, Explored, RoleViewed, ApplicationSent }

/** All coordinates are in the street's 1000 × 1000 drawing space. */
@Stable
internal class NextDoorMotion {
    var selected by mutableIntStateOf(0)
        private set
    var chapter by mutableStateOf(DoorChapter.Exploring)
        private set
    var time by mutableFloatStateOf(0f)
        private set
    var chapterTime by mutableFloatStateOf(0f)
        private set
    var heroX by mutableFloatStateOf(460f)
        private set
    var stride by mutableFloatStateOf(0f)
        private set
    var speed by mutableFloatStateOf(0f)
        private set
    var facing by mutableFloatStateOf(1f)
        private set
    var light by mutableStateOf<Offset?>(null)
        private set
    var planeStart by mutableStateOf(Offset.Zero)
        private set
    private var companyStatusBits by mutableIntStateOf(CompanySearchStatus.Explored.ordinal)
    val viewedCount: Int get() = (0..2).count { companyStatus(it) != CompanySearchStatus.New }
    private var targetX = doorX(0)
    private var idleTime = 0f

    fun choose(index: Int) {
        if (chapter != DoorChapter.Exploring) return
        selected = index.coerceIn(0, 2)
        advanceCompanyStatus(selected, CompanySearchStatus.Explored)
        targetX = doorX(selected)
        idleTime = 0f
    }

    fun viewRole() {
        if (chapter == DoorChapter.Exploring) advanceCompanyStatus(selected, CompanySearchStatus.RoleViewed)
    }

    fun companyStatus(index: Int): CompanySearchStatus {
        val shift = index.coerceIn(0, 2) * STATUS_BITS
        return CompanySearchStatus.entries[(companyStatusBits shr shift) and STATUS_MASK]
    }

    private fun advanceCompanyStatus(index: Int, next: CompanySearchStatus) {
        val safeIndex = index.coerceIn(0, 2)
        val current = companyStatus(safeIndex)
        if (next.ordinal <= current.ordinal) return
        val shift = safeIndex * STATUS_BITS
        companyStatusBits = (companyStatusBits and (STATUS_MASK shl shift).inv()) or (next.ordinal shl shift)
    }

    fun touch(position: Offset) {
        if (chapter != DoorChapter.Exploring) return
        if (!position.x.isFinite() || !position.y.isFinite()) return
        light = Offset(position.x.coerceIn(30f, 970f), position.y.coerceIn(0f, 1000f))
        targetX = position.x.coerceIn(90f, 910f)
        idleTime = 0f
        if (position.y in 260f..700f) {
            selected = (position.x / 333.34f).toInt().coerceIn(0, 2)
            advanceCompanyStatus(selected, CompanySearchStatus.Explored)
        }
    }

    fun release() { light = null }

    fun send() {
        if (chapter != DoorChapter.Exploring) return
        light = null
        planeStart = Offset(heroX + 24f * facing, 727f)
        targetX = doorX(selected)
        chapterTime = 0f
        chapter = DoorChapter.Flying
    }

    fun reset() {
        chapter = DoorChapter.Exploring
        chapterTime = 0f
        idleTime = 0f
        targetX = doorX(selected)
    }

    fun step(elapsed: Float) {
        if (!elapsed.isFinite()) return
        val dt = elapsed.coerceIn(0f, 0.05f)
        time += dt
        chapterTime += dt
        idleTime += dt
        if (chapter == DoorChapter.Exploring && light == null && idleTime > 5f) {
            targetX = (doorX(selected) + sin(time * 0.45f) * 115f).coerceIn(90f, 910f)
        }
        val delta = targetX - heroX
        speed += ((delta * 3.2f).coerceIn(-150f, 150f) - speed) * (1f - exp(-dt * 7f))
        heroX = (heroX + speed * dt).coerceIn(70f, 930f)
        if (abs(speed) > 4f) facing = if (speed > 0f) 1f else -1f
        stride += abs(speed) * dt * 0.065f
        if (chapter == DoorChapter.Flying && chapterTime >= 3.8f && abs(targetX - heroX) < 8f) {
            advanceCompanyStatus(selected, CompanySearchStatus.ApplicationSent)
            chapter = DoorChapter.Welcomed
            chapterTime = 0f
        }
    }

    companion object {
        private const val STATUS_BITS = 2
        private const val STATUS_MASK = (1 shl STATUS_BITS) - 1

        fun doorX(index: Int): Float = 195f + index.coerceIn(0, 2) * 310f
        fun roofY(index: Int): Float = when (index.coerceIn(0, 2)) { 0 -> 337f; 1 -> 248f; else -> 310f }
        fun window(index: Int) = Offset(doorX(index) + 56f, roofY(index) + 164f)
    }
}
