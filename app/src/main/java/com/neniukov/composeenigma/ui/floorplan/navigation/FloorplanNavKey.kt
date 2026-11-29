package com.neniukov.composeenigma.ui.floorplan.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface FloorplanNavKey : NavKey {
    @Serializable
    data object Studio : FloorplanNavKey
}
