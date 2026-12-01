package com.neniukov.composeenigma.ui.furniture

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.neniukov.composeenigma.R
import com.neniukov.composeenigma.ui.components.Glyph
import com.neniukov.composeenigma.ui.components.GlyphView
import com.neniukov.composeenigma.ui.theme.AlbaColors as C

private val FurniturePhotoShape = RoundedCornerShape(28.dp)

private data class FurniturePhotoKey(val productId: String)

@Composable
internal fun furniturePhotoTransition(product: FurnitureProduct, scope: SharedTransitionScope?): Modifier {
    if (scope == null) return Modifier
    val visibility = LocalNavAnimatedContentScope.current
    return with(scope) {
        Modifier.sharedBounds(
            sharedContentState = rememberSharedContentState(FurniturePhotoKey(product.id)),
            animatedVisibilityScope = visibility,
            boundsTransform = BoundsTransform { _, _ -> tween(480, easing = FastOutSlowInEasing) },
            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
            clipInOverlayDuringTransition = OverlayClip(FurniturePhotoShape),
        )
    }
}

@Composable
internal fun FurniturePhoto(
    product: FurnitureProduct,
    aspectRatio: Float,
    scope: SharedTransitionScope?,
    showDescription: Boolean = false,
) {
    Image(
        painterResource(product.photo),
        contentDescription = if (showDescription) stringResource(product.title) else null,
        contentScale = ContentScale.Crop,
        modifier = furniturePhotoTransition(product, scope)
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(FurniturePhotoShape)
            .background(C.Sand),
    )
}

@Composable
internal fun FurnitureHeader(backLabel: String, onBack: () -> Unit) {
    Row(
        Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(48.dp)
                .clip(CircleShape)
                .background(C.Paper)
                .border(1.dp, C.Line, CircleShape)
                .clickable(role = Role.Button, onClick = onBack)
                .semantics { contentDescription = backLabel },
            contentAlignment = Alignment.Center,
        ) {
            GlyphView(Glyph.Back, C.Ink, Modifier.size(20.dp))
        }
        Text(
            stringResource(R.string.alba_studio),
            fontFamily = FontFamily.Serif,
            fontSize = 20.sp,
            letterSpacing = (-0.7).sp,
            color = C.Ink,
        )
        Box(Modifier.size(48.dp))
    }
}
