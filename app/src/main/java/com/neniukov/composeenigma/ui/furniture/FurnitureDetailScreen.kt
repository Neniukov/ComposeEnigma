package com.neniukov.composeenigma.ui.furniture

import androidx.annotation.StringRes
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neniukov.composeenigma.R
import com.neniukov.composeenigma.ui.alba.albaPrice
import com.neniukov.composeenigma.ui.theme.MotionStudiesTheme
import com.neniukov.composeenigma.ui.theme.AlbaColors as C

private data class FurnitureSpecifications(
    @param:StringRes val overview: Int,
    @param:StringRes val measurements: Int,
    @param:StringRes val material: Int,
)

@Composable
internal fun FurnitureDetailScreen(
    product: FurnitureProduct?,
    onBack: () -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
) {
    Column(
        Modifier.fillMaxSize().background(C.Linen).windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FurnitureHeader(stringResource(R.string.furniture_back), onBack)
        if (product == null) {
            Text(stringResource(R.string.furniture_unavailable), Modifier.padding(20.dp), color = C.Ink)
            return@Column
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier.widthIn(max = 510.dp).fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                FurniturePhoto(product, aspectRatio = 1f, scope = sharedTransitionScope, showDescription = true)
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(product.type), color = C.Muted, fontSize = 13.sp)
                        Text(
                            stringResource(product.title),
                            Modifier.semantics { heading() },
                            color = C.Ink,
                            fontFamily = FontFamily.Serif,
                            fontSize = 46.sp,
                            lineHeight = 49.sp,
                        )
                    }
                    Text(
                        albaPrice(product.price),
                        color = C.Ink,
                        fontFamily = FontFamily.Serif,
                        fontSize = 24.sp,
                        lineHeight = 28.sp,
                    )
                }
                val specs = product.specifications()
                if (specs != null) {
                    Text(stringResource(specs.overview), color = C.Muted, fontSize = 14.sp, lineHeight = 21.sp)
                    val shape = RoundedCornerShape(20.dp)
                    Column(
                        Modifier.fillMaxWidth().background(C.Paper, shape).border(1.dp, C.Line, shape).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SpecificationRow(R.string.furniture_dimensions, specs.measurements)
                        HorizontalDivider(color = C.Line)
                        SpecificationRow(R.string.furniture_materials, specs.material)
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecificationRow(@StringRes label: Int, @StringRes value: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(stringResource(label), color = C.Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        Text(stringResource(value), color = C.Muted, fontSize = 14.sp, lineHeight = 20.sp)
    }
}

private fun FurnitureProduct.specifications(): FurnitureSpecifications? = when (this) {
    FurnitureProduct.Mysa -> FurnitureSpecifications(R.string.furniture_mysa_overview, R.string.furniture_mysa_size, R.string.furniture_mysa_material)
    FurnitureProduct.Noma -> FurnitureSpecifications(R.string.furniture_noma_overview, R.string.furniture_noma_size, R.string.furniture_noma_material)
    FurnitureProduct.Sora -> FurnitureSpecifications(R.string.furniture_sora_overview, R.string.furniture_sora_size, R.string.furniture_sora_material)
    FurnitureProduct.Alba -> null
}

@Preview(name = "Mysa product", widthDp = 393, heightDp = 852, apiLevel = 36)
@Composable
private fun FurnitureDetailPreview() {
    MotionStudiesTheme { FurnitureDetailScreen(FurnitureProduct.Mysa, onBack = {}) }
}
