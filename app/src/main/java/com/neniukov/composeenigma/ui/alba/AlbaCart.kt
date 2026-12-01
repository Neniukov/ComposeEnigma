package com.neniukov.composeenigma.ui.alba

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neniukov.composeenigma.R
import java.text.NumberFormat
import java.util.Currency
import com.neniukov.composeenigma.ui.theme.AlbaColors as C

@Composable
internal fun albaPrice(amount: Long): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale, amount) {
        NumberFormat.getCurrencyInstance(locale).apply {
            currency = Currency.getInstance("EUR")
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }.format(amount)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AlbaCart(cart: AlbaBag, onRemove: (AlbaVariant) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = C.Paper,
        contentColor = C.Ink,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
    ) {
        Column(
            Modifier.align(Alignment.CenterHorizontally).widthIn(max = 510.dp).fillMaxWidth()
                .verticalScroll(rememberScrollState()).padding(start = 22.dp, end = 22.dp, bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                stringResource(R.string.alba_bag_title),
                fontFamily = FontFamily.Serif,
                fontSize = 32.sp,
                lineHeight = 37.sp,
            )
            if (cart.count == 0) {
                Text(stringResource(R.string.alba_bag_empty), color = C.Muted)
            } else {
                cart.lines.forEach { line ->
                    HorizontalDivider(color = C.Line)
                    CartLine(line) { onRemove(line.variant) }
                }
                HorizontalDivider(color = C.Line)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.alba_total))
                    Text(albaPrice(cart.subtotal), fontFamily = FontFamily.Serif, fontSize = 22.sp)
                }
            }
        }
    }
}

@Composable
private fun CartLine(line: AlbaBagLine, onRemove: () -> Unit) {
    val variant = line.variant
    val fabric = variant.fabric
    val thumbnail = remember(fabric) { { AlbaFabricWave(fabric, fabric) } }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(58.dp).clip(RoundedCornerShape(11.dp)).clearAndSetSemantics {}) {
            AlbaFabricPhoto(fabric, variant.material, AlbaView.Chair, compactHeight = false, wave = thumbnail)
        }
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(
                    R.string.alba_cart_variant,
                    stringResource(variant.size.label),
                    stringResource(fabric.label),
                    stringResource(variant.material.label),
                ),
                fontSize = 14.sp,
                lineHeight = 19.sp,
            )
            Text(
                stringResource(R.string.alba_cart_quantity_price, line.count, albaPrice(variant.size.price * line.count)),
                color = C.Muted,
                fontSize = 12.sp,
            )
        }
        TextButton(onClick = onRemove) {
            Text(stringResource(R.string.alba_remove), color = C.Moss, fontSize = 13.sp)
        }
    }
}
