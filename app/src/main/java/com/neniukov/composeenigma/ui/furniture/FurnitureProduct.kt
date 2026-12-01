package com.neniukov.composeenigma.ui.furniture

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.neniukov.composeenigma.R
import com.neniukov.composeenigma.ui.alba.AlbaSize

internal enum class FurnitureProduct(
    val id: String,
    @param:StringRes val title: Int,
    @param:StringRes val type: Int,
    @param:DrawableRes val photo: Int,
    val price: Long,
) {
    Alba("alba", R.string.alba_title, R.string.furniture_alba_type, R.drawable.alba_oat, AlbaSize.Compact.price),
    Mysa("mysa", R.string.furniture_mysa, R.string.furniture_mysa_type, R.drawable.furniture_mysa, 1180),
    Noma("noma", R.string.furniture_noma, R.string.furniture_noma_type, R.drawable.furniture_noma, 290),
    Sora("sora", R.string.furniture_sora, R.string.furniture_sora_type, R.drawable.furniture_sora, 860),
}
