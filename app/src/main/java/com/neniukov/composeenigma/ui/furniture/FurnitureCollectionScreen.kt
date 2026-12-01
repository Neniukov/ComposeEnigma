package com.neniukov.composeenigma.ui.furniture

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neniukov.composeenigma.R
import com.neniukov.composeenigma.ui.alba.albaPrice
import com.neniukov.composeenigma.ui.components.Glyph
import com.neniukov.composeenigma.ui.components.GlyphView
import com.neniukov.composeenigma.ui.theme.MotionStudiesTheme
import com.neniukov.composeenigma.ui.theme.AlbaColors as C

@Composable
internal fun FurnitureCollectionScreen(
    onOpen: (FurnitureProduct) -> Unit,
    onBack: () -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
) {
    Column(
        Modifier.fillMaxSize().background(C.Linen).windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FurnitureHeader(stringResource(R.string.alba_back), onBack)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    stringResource(R.string.furniture_collection_title),
                    Modifier.semantics { heading() },
                    color = C.Ink,
                    fontFamily = FontFamily.Serif,
                    fontSize = 46.sp,
                    lineHeight = 50.sp,
                    letterSpacing = (-1.5).sp,
                )
                FurnitureCard(FurnitureProduct.Alba, 1.42f, sharedTransitionScope, onOpen)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FurnitureCard(FurnitureProduct.Mysa, 1f, sharedTransitionScope, onOpen, Modifier.weight(1f))
                    FurnitureCard(FurnitureProduct.Noma, 1f, sharedTransitionScope, onOpen, Modifier.weight(1f))
                }
                FurnitureCard(FurnitureProduct.Sora, 1.55f, sharedTransitionScope, onOpen)
            }
        }
    }
}

@Composable
private fun FurnitureCard(
    product: FurnitureProduct,
    aspectRatio: Float,
    sharedTransitionScope: SharedTransitionScope?,
    onOpen: (FurnitureProduct) -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = stringResource(product.title)
    val price = albaPrice(product.price)
    val priceLabel = if (product == FurnitureProduct.Alba) stringResource(R.string.furniture_from_price, price) else price
    Column(
        modifier.fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(C.Paper)
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.furniture_open_product, name),
                onClick = { onOpen(product) },
            ),
    ) {
        FurniturePhoto(product, aspectRatio, sharedTransitionScope)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(name, color = C.Ink, fontFamily = FontFamily.Serif, fontSize = 24.sp, lineHeight = 27.sp)
                Text(stringResource(product.type), color = C.Muted, fontSize = 12.sp, lineHeight = 16.sp)
                Text(priceLabel, color = C.Moss, fontSize = 13.sp, lineHeight = 17.sp)
            }
            Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                GlyphView(Glyph.Arrow, C.Moss, Modifier.size(18.dp))
            }
        }
    }
}

@Preview(name = "Furniture collection", widthDp = 393, heightDp = 852, apiLevel = 36)
@Preview(name = "Furniture collection compact", widthDp = 360, heightDp = 640, apiLevel = 36)
@Composable
private fun FurnitureCollectionPreview() {
    MotionStudiesTheme { FurnitureCollectionScreen(onOpen = {}, onBack = {}) }
}

@Preview(name = "Furniture collection full", widthDp = 393, heightDp = 1130, apiLevel = 36)
@Composable
private fun FurnitureFullCollectionPreview() {
    FurnitureCollectionPreview()
}
