package com.neniukov.composeenigma.ui.darkroom.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface DarkroomNavKey : NavKey {
    @Serializable
    data object Darkroom : DarkroomNavKey
}
