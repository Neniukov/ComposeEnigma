package com.neniukov.composeenigma.ui.roomscan.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface RoomScanNavKey : NavKey {
    @Serializable
    data object Walkthrough : RoomScanNavKey
}
