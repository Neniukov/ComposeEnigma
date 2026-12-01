package com.neniukov.composeenigma.ui.alba

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.neniukov.composeenigma.R
import com.neniukov.composeenigma.ui.theme.AlbaColors as C

internal enum class AlbaFabric(
    @param:StringRes val label: Int,
    val swatch: Color,
    val photoShift: Color,
) {
    Oat(R.string.alba_oat, C.Oat, Color.White),
    Sage(R.string.alba_sage, C.Sage, C.SagePhotoShift),
    Clay(R.string.alba_clay, C.Clay, C.ClayPhotoShift),
    Mist(R.string.alba_mist, C.Mist, C.MistPhotoShift),
    Rose(R.string.alba_rose, C.Rose, C.RosePhotoShift),
    Cocoa(R.string.alba_cocoa, C.Cocoa, C.CocoaPhotoShift),
}

internal enum class AlbaMaterial(
    @param:StringRes val label: Int,
    @param:DrawableRes val chair: Int,
    @param:DrawableRes val detail: Int,
    @param:DrawableRes val room: Int,
) {
    Boucle(R.string.alba_boucle, R.drawable.alba_oat, R.drawable.alba_oat_detail, R.drawable.alba_oat_room),
    Linen(R.string.alba_linen, R.drawable.alba_linen, R.drawable.alba_linen_detail, R.drawable.alba_linen_room),
    Velvet(R.string.alba_velvet, R.drawable.alba_velvet, R.drawable.alba_velvet_detail, R.drawable.alba_velvet_room);

    @DrawableRes
    fun photo(view: AlbaView): Int = when (view) {
        AlbaView.Chair -> chair
        AlbaView.Detail -> detail
        AlbaView.Room -> room
    }
}

internal enum class AlbaSize(
    @param:StringRes val label: Int,
    val width: Int,
    val depth: Int,
    val height: Int,
    val price: Long,
) {
    Compact(R.string.alba_size_compact, width = 74, depth = 78, height = 69, price = 560),
    Standard(R.string.alba_size_standard, width = 82, depth = 86, height = 72, price = 640),
    Grand(R.string.alba_size_grand, width = 96, depth = 94, height = 76, price = 780),
}

internal data class AlbaVariant(
    val size: AlbaSize,
    val fabric: AlbaFabric,
    val material: AlbaMaterial = AlbaMaterial.Boucle,
) {
    val cartIndex: Int
        get() = (material.ordinal * AlbaSize.entries.size + size.ordinal) * AlbaFabric.entries.size + fabric.ordinal
}

internal data class AlbaBagLine(val variant: AlbaVariant, val count: Int)

internal class AlbaBag private constructor(private val quantities: IntArray) {
    val count: Int get() = quantities.sum()
    val lines: List<AlbaBagLine>
        get() = variants.mapNotNull { variant ->
            quantities[variant.cartIndex].takeIf { it > 0 }?.let { AlbaBagLine(variant, it) }
        }
    val subtotal: Long
        get() = variants.sumOf { it.size.price * quantities[it.cartIndex] }

    fun add(variant: AlbaVariant): AlbaBag = AlbaBag(
        quantities.copyOf().apply { this[variant.cartIndex]++ },
    )

    fun remove(variant: AlbaVariant): AlbaBag = AlbaBag(
        quantities.copyOf().apply {
            val index = variant.cartIndex
            this[index] = (this[index] - 1).coerceAtLeast(0)
        },
    )

    fun save(): IntArray = quantities.copyOf()

    companion object {
        private const val LegacyFabricCount = 3
        private val variants = AlbaMaterial.entries.flatMap { material ->
            AlbaSize.entries.flatMap { size ->
                AlbaFabric.entries.map { fabric -> AlbaVariant(size, fabric, material) }
            }
        }

        fun empty(): AlbaBag = AlbaBag(IntArray(variants.size))

        fun restore(saved: IntArray): AlbaBag {
            if (saved.size == LegacyFabricCount) {
                // Earlier versions stored the three original fabrics without a size.
                val quantities = IntArray(variants.size)
                val standardStart = AlbaVariant(AlbaSize.Standard, AlbaFabric.Oat).cartIndex
                saved.copyInto(quantities, destinationOffset = standardStart)
                return AlbaBag(quantities)
            }
            return AlbaBag(saved.copyOf(variants.size))
        }
    }
}
