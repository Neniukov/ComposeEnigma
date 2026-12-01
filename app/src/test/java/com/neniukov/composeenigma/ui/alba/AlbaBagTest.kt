package com.neniukov.composeenigma.ui.alba

import kotlin.test.Test
import kotlin.test.assertEquals

class AlbaBagTest {
    @Test
    fun `the bag tracks size and fabric independently and totals their prices`() {
        val compactMist = AlbaVariant(AlbaSize.Compact, AlbaFabric.Mist)
        val compactRose = AlbaVariant(AlbaSize.Compact, AlbaFabric.Rose)
        val grandMist = AlbaVariant(AlbaSize.Grand, AlbaFabric.Mist)
        val bag = AlbaBag.empty().add(compactMist).add(compactMist).add(compactRose).add(grandMist)
        val restored = AlbaBag.restore(bag.save()).remove(compactMist)

        assertEquals(
            listOf(AlbaBagLine(compactMist, 1), AlbaBagLine(compactRose, 1), AlbaBagLine(grandMist, 1)),
            restored.lines,
        )
        assertEquals(3, restored.count)
        assertEquals(1900L, restored.subtotal)
        assertEquals(listOf(AlbaBagLine(compactRose, 1), AlbaBagLine(grandMist, 1)), restored.remove(compactMist).lines)
    }

    @Test
    fun `previous bags restore their shades as standard size`() {
        val restored = AlbaBag.restore(intArrayOf(1, 0, 2))

        assertEquals(
            listOf(
                AlbaBagLine(AlbaVariant(AlbaSize.Standard, AlbaFabric.Oat), 1),
                AlbaBagLine(AlbaVariant(AlbaSize.Standard, AlbaFabric.Clay), 2),
            ),
            restored.lines,
        )
        assertEquals(1920L, restored.subtotal)
    }
    @Test
    fun `matching size and color stay separate when the material differs`() {
        val linen = AlbaVariant(AlbaSize.Standard, AlbaFabric.Mist, AlbaMaterial.Linen)
        val velvet = linen.copy(material = AlbaMaterial.Velvet)
        val bag = AlbaBag.empty().add(linen).add(velvet).add(velvet)

        assertEquals(listOf(AlbaBagLine(linen, 1), AlbaBagLine(velvet, 2)), AlbaBag.restore(bag.save()).lines)
        assertEquals(listOf(AlbaBagLine(velvet, 2)), bag.remove(linen).lines)
    }

    @Test
    fun `bags saved before the material selector keep their combinations as boucle`() {
        val previous = IntArray(18).apply { this[17] = 2 }
        val restored = AlbaBag.restore(previous)

        assertEquals(
            listOf(AlbaBagLine(AlbaVariant(AlbaSize.Grand, AlbaFabric.Cocoa, AlbaMaterial.Boucle), 2)),
            restored.lines,
        )
    }

}
