package com.neniukov.composeenigma.ui.furniture.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface FurnitureNavKey : NavKey {
    @Serializable
    data object Collection : FurnitureNavKey

    @Serializable
    data class Product(val id: String) : FurnitureNavKey
}
