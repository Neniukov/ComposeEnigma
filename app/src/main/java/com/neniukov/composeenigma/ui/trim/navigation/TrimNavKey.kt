package com.neniukov.composeenigma.ui.trim.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface TrimNavKey : NavKey {
    @Serializable
    data object VideoTrim : TrimNavKey
}
