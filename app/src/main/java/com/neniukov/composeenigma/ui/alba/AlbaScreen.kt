package com.neniukov.composeenigma.ui.alba

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neniukov.composeenigma.R
import com.neniukov.composeenigma.ui.components.Glyph
import com.neniukov.composeenigma.ui.components.GlyphView
import com.neniukov.composeenigma.ui.theme.MotionStudiesTheme
import com.neniukov.composeenigma.ui.theme.AlbaColors as C

@Composable
internal fun AlbaScreen(
    fabric: AlbaFabric,
    material: AlbaMaterial,
    selectedSize: AlbaSize,
    cartCount: Int,
    onFabricSelected: (AlbaFabric) -> Unit,
    onMaterialSelected: (AlbaMaterial) -> Unit,
    onSizeSelected: (AlbaSize) -> Unit,
    onAdd: () -> Unit,
    onOpenCart: () -> Unit,
    onBack: () -> Unit,
    galleryModifier: Modifier = Modifier,
) {
    val compactHeight = LocalConfiguration.current.screenHeightDp < 700
    Column(
        Modifier
            .fillMaxSize()
            .background(C.Linen)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AlbaHeader(cartCount, onOpenCart, onBack)
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier.widthIn(max = 510.dp).fillMaxWidth().padding(top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(if (compactHeight) 14.dp else 20.dp),
            ) {
                AlbaGalleryAmbientLight(fabric) {
                    Box(galleryModifier.fillMaxWidth()) {
                        AlbaGallery(fabric, material, selectedSize, compactHeight, onSizeSelected)
                    }
                }
                AlbaIntro()
                AlbaMaterialPicker(material, fabric, onMaterialSelected)
                AlbaSwatches(fabric, material, onFabricSelected)
                AlbaSizePicker(selectedSize, onSizeSelected)
                AlbaSpecifications(selectedSize, material)
            }
        }
        AlbaPurchaseBar(selectedSize.price, onAdd)
    }
}

@Composable
private fun AlbaGalleryAmbientLight(fabric: AlbaFabric, content: @Composable () -> Unit) {
    val tint = animateColorAsState(
        targetValue = fabric.swatch,
        animationSpec = tween(920, easing = FastOutSlowInEasing),
        label = "Alba gallery ambient light",
    )
    Box(
        Modifier.fillMaxWidth().drawBehind {
            val color = tint.value
            drawAmbientLight(color, Offset(4.dp.toPx(), size.height * 0.30f), 24.dp.toPx(), size.height * 0.37f, 0.22f)
            drawAmbientLight(color, Offset(size.width - 4.dp.toPx(), size.height * 0.63f), 24.dp.toPx(), size.height * 0.41f, 0.23f)
            drawAmbientLight(color, Offset(size.width * 0.58f, size.height - 4.dp.toPx()), size.width * 0.49f, 17.dp.toPx(), 0.14f)
        },
    ) {
        content()
    }
}

private fun DrawScope.drawAmbientLight(
    tint: Color,
    center: Offset,
    radiusX: Float,
    radiusY: Float,
    opacity: Float,
) {
    if (radiusX <= 0f || radiusY <= 0f) return
    val wash = Brush.radialGradient(
        0f to tint.copy(alpha = opacity),
        0.45f to tint.copy(alpha = opacity * 0.60f),
        0.77f to tint.copy(alpha = opacity * 0.15f),
        1f to tint.copy(alpha = 0f),
        center = center,
        radius = radiusX,
    )
    scale(scaleX = 1f, scaleY = radiusY / radiusX, pivot = center) {
        drawCircle(brush = wash, radius = radiusX, center = center)
    }
}

@Composable
private fun AlbaHeader(cartCount: Int, onOpenCart: () -> Unit, onBack: () -> Unit) {
    val backLabel = stringResource(R.string.furniture_back)
    val bagLabel = pluralStringResource(R.plurals.alba_bag_count, cartCount, cartCount)
    Row(
        Modifier.widthIn(max = 550.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(48.dp)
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
        Row(
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(C.Paper)
                .border(1.dp, C.Line, CircleShape)
                .clickable(role = Role.Button, onClick = onOpenCart)
                .semantics { contentDescription = bagLabel },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BagGlyph()
            AnimatedContent(
                targetState = cartCount,
                transitionSpec = {
                    ((fadeIn() + slideInVertically(spring()) { it / 2 }) togetherWith
                        (fadeOut() + slideOutVertically(spring()) { -it / 2 }))
                        .using(SizeTransform(clip = false))
                },
                label = "Bag quantity",
            ) { count ->
                if (count > 0) {
                    Text(
                        if (count > 99) stringResource(R.string.alba_bag_max) else count.toString(),
                        Modifier
                            .padding(start = 2.dp)
                            .clearAndSetSemantics {},
                        color = C.Moss,
                        fontSize = 9.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun BagGlyph() {
    Canvas(Modifier.size(19.dp)) {
        val unit = size.width / 20
        val line = 1.3f * unit
        drawRect(
            C.Ink,
            topLeft = Offset(3.5f * unit, 7.2f * unit),
            size = Size(13f * unit, 10.3f * unit),
            style = Stroke(line),
        )
        drawArc(
            C.Ink, 180f, 180f, false,
            topLeft = Offset(7f * unit, 3f * unit),
            size = Size(6f * unit, 7.8f * unit),
            style = Stroke(line, cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun AlbaIntro() {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            stringResource(R.string.alba_type),
            color = C.Muted,
            fontSize = 10.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 2.3.sp,
        )
        Text(
            stringResource(R.string.alba_title),
            color = C.Ink,
            fontFamily = FontFamily.Serif,
            fontSize = 46.sp,
            lineHeight = 49.sp,
            letterSpacing = (-1.1).sp,
        )
        Text(
            stringResource(R.string.alba_intro),
            color = C.Muted,
            fontSize = 14.sp,
            lineHeight = 21.sp,
        )
    }
}

@Composable
private fun AlbaPurchaseBar(price: Long, onAdd: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(C.Paper), horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalDivider(color = C.Line)
        Row(
            Modifier.widthIn(max = 550.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedContent(
                targetState = price,
                modifier = Modifier.weight(1f),
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "Alba price",
            ) { amount ->
                Text(
                    albaPrice(amount),
                    fontFamily = FontFamily.Serif,
                    fontSize = 26.sp,
                    lineHeight = 30.sp,
                    color = C.Ink,
                )
            }
            Button(
                onClick = onAdd,
                modifier = Modifier.weight(2f).heightIn(min = 52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = C.Moss, contentColor = C.Paper),
            ) {
                Text(
                    stringResource(R.string.alba_add),
                    Modifier.weight(1f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                GlyphView(Glyph.Arrow, C.Paper, Modifier.size(18.dp))
            }
        }
    }
}

@Preview(name = "Alba", widthDp = 393, heightDp = 852, apiLevel = 36)
@Preview(name = "Alba compact", widthDp = 360, heightDp = 640, apiLevel = 36)
@Composable
private fun AlbaPreview() {
    MotionStudiesTheme {
        AlbaRoute(onBack = {})
    }
}

internal class AlbaAmbientPreviewFabrics : PreviewParameterProvider<AlbaFabric> {
    override val values = sequenceOf(AlbaFabric.Mist, AlbaFabric.Clay)
}

@Preview(name = "Alba ambient light", widthDp = 393, heightDp = 852, apiLevel = 36)
@Composable
private fun AlbaAmbientPreview(@PreviewParameter(AlbaAmbientPreviewFabrics::class) fabric: AlbaFabric) {
    MotionStudiesTheme {
        AlbaScreen(
            fabric = fabric,
            material = AlbaMaterial.Boucle,
            selectedSize = AlbaSize.Standard,
            cartCount = 0,
            onFabricSelected = {},
            onMaterialSelected = {},
            onSizeSelected = {},
            onAdd = {},
            onOpenCart = {},
            onBack = {},
        )
    }
}
