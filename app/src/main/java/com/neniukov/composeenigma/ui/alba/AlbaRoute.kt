package com.neniukov.composeenigma.ui.alba

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

private val AlbaBagSaver = Saver<AlbaBag, IntArray>(
    save = { it.save() },
    restore = AlbaBag::restore,
)

@Composable
internal fun AlbaRoute(onBack: () -> Unit, galleryModifier: Modifier = Modifier) {
    var fabric by rememberSaveable { mutableStateOf(AlbaFabric.Oat) }
    var cart by rememberSaveable(stateSaver = AlbaBagSaver) { mutableStateOf(AlbaBag.empty()) }
    var cartOpen by rememberSaveable { mutableStateOf(false) }
    var size by rememberSaveable { mutableStateOf(AlbaSize.Standard) }
    var material by rememberSaveable { mutableStateOf(AlbaMaterial.Boucle) }

    AlbaScreen(
        fabric = fabric,
        material = material,
        selectedSize = size,
        cartCount = cart.count,
        onFabricSelected = { fabric = it },
        onMaterialSelected = { material = it },
        onSizeSelected = { size = it },
        onAdd = { cart = cart.add(AlbaVariant(size, fabric, material)) },
        onOpenCart = { cartOpen = true },
        onBack = onBack,
        galleryModifier = galleryModifier,
    )
    if (cartOpen) {
        AlbaCart(
            cart = cart,
            onRemove = { cart = cart.remove(it) },
            onDismiss = { cartOpen = false },
        )
    }
}
