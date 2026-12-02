package com.neniukov.composeenigma.ui.express.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface ExpressNavKey : NavKey {
    @Serializable
    data object Express : ExpressNavKey
}
