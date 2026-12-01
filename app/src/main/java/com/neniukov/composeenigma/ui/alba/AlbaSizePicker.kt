package com.neniukov.composeenigma.ui.alba

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neniukov.composeenigma.R
import com.neniukov.composeenigma.ui.theme.AlbaColors as C

@Composable
internal fun AlbaSizePicker(selectedSize: AlbaSize, onSelect: (AlbaSize) -> Unit) {
    val haptics = LocalHapticFeedback.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.alba_size_heading),
            color = C.Ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Row(
            Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AlbaSize.entries.forEach { size ->
                AlbaSizeOption(size, size == selectedSize, Modifier.weight(1f)) {
                    if (size != selectedSize) {
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onSelect(size)
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbaSizeOption(size: AlbaSize, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    val fill = animateColorAsState(if (selected) C.Sand else C.Paper, label = "Size card fill")
    Column(
        modifier
            .heightIn(min = 58.dp)
            .clip(shape)
            .drawBehind { drawRect(fill.value) }
            .border(1.dp, if (selected) C.Moss else C.Line, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            stringResource(size.label),
            color = C.Ink,
            fontSize = 13.sp,
            lineHeight = 17.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            stringResource(R.string.alba_size_width, size.width),
            color = C.Muted,
            fontSize = 11.sp,
            lineHeight = 15.sp,
        )
    }
}
