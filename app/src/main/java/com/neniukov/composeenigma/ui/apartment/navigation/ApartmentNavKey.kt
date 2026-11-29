package com.neniukov.composeenigma.ui.apartment.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface ApartmentNavKey : NavKey {
    @Serializable
    data object Tour : ApartmentNavKey
}
