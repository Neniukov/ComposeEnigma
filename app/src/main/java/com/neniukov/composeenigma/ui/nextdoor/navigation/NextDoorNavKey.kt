package com.neniukov.composeenigma.ui.nextdoor.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface NextDoorNavKey : NavKey {
    @Serializable
    @SerialName("the_next_door")
    data object Street : NextDoorNavKey
}
